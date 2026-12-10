# 12 — Intento de recuperación del dex protegido: Frida y heap completo

**Fecha:** 2026-12-04. **Objetivo:** comprobar si el código cifrado en `assets/assets.dat` (DexProtector) podía recuperarse en memoria para convertir inferencias de UI/code en observaciones.

---

## 1. Frida: instalación y resultado

| Paso | Resultado |
|---|---|
| Entorno Python | `frida-tools 14.13.2`, `frida 17.30.2`, `frida-dexdump 2.0.1` instalados en un venv aislado (`%TEMP%\opencode\frida-venv`). El pip global está bloqueado por PEP 668, por eso el venv. |
| Servidor | `frida-server-17.30.2-android-arm64.xz` descargado del release oficial de Frida, descomprimido, subido a `/data/local/tmp/frida-server` y ejecutado como root (Magisk). Proceso verificado en `ps -A`. |
| API confirmada | Documentación oficial consultada antes de escribir el script: `Process.enumerateRanges({protection, coalesce})`, `Memory.scan(address, size, pattern, callbacks)` (devuelve Promise), `Device.spawn()/resume()` y `Script.exports_sync`. |
| Adjuntar por PID | `dev.attach(pid)` funcionó una vez; al cargar el script y ejecutar el escaneo, Frida reportó `InvalidOperationError('script has been destroyed')` y el proceso de la app desapareció. |
| Adjuntar en modo spawn | `dev.spawn('ar.tvplayer.tv')` → attach → load → `resume` → el mismo resultado: script destruido. |
| `frida-dexdump` | Lanzado con `-U -p <pid> -o …`; la primera ejecución fue cancelada por un reinicio del servidor y las siguientes no produjeron archivos porque la app moría al adjuntar. |

**Conclusión sobre Frida:** el instrumentation funciona a nivel de transporte, pero el proceso de TiviMate termina en cuanto se inyecta el script. El comportamiento es compatible con la protección anti-instrumentación de DexProtector identificada en la investigación previa (`libdexprotector.so` + verificación de certificado). No se obtuvo volcado por esta vía.

---

## 2. Heap completo por `/proc/<pid>/mem` (root)

A diferencia de Frida, la lectura con `dd` como root **no** mató a la app: el PID `20251` siguió vivo antes y después del escaneo.

Metodología:
1. Se leyó `/proc/<pid>/maps` del PID vigente (no de una captura anterior: un primer intento con un mapa obsoleto y un buffer reutilizado produjo 64 falsos positivos; se corrigió regenerando el mapa y borrando `/sdcard/hs.bin` antes de cada región).
2. Se filtraron regiones legibles (`r--`, `rw-`) de hasta 512 MB, excluyendo `.so`, `/system/`, `/apex/` y bitmaps; se ordenaron por tamaño.
3. Se volcó cada región con `dd if=/proc/<pid>/mem bs=4096 skip=… count=…`, se descargó y se buscaron los magic `dex\n035\0`, `037`, `039`, `034`.
4. Cuando un magic tenía un `file_size` válido mayor que 100 KB, se extrajo el dex completo y se calculó su SHA-256.

**Cobertura:** 303 regiones, 2.782 MB en la ejecución final (una pasada anterior cubrió 327 regiones / 3.836 MB).

### Resultados

| Dex recuperado | Tamaño | SHA-256 | Comparación |
|---|---:|---|---|
| `dex_0x729B35F000.dex` | 547.612 | `d5659b15c0351eff8d952731a9c3e078f0f61550b5c57f7e3b216a44a17eec60` | **Idéntico** a `classes2.dex` del APK |
| `dex_0x729AE03000.dex` | 5.617.296 | `cc62b5402c1ebb8bc3375088d0ae8e69f77ab1937589a271eaa59b7b427861d8` | Mismo tamaño que `classes3.dex`, pero hash distinto |

Análisis byte a byte del segundo frente al `classes3.dex` original (`acdc73a6…`):

- **48 bytes diferentes** de 5.617.296.
- 23 bytes en el header: `checksum` (offset `0x8`) y `signature` SHA-1 (offset `0x15`).
- 5 grupos de 5 bytes en `0x407973`, `0x40798F`, `0x407AD7`, `0x407AEF`, `0x407B13`, con valores que cambian de `7f a7 9e …` a `ce 57 92 …`.
- `file_size` (5.617.296) y `class_defs` (6.066) idénticos.

Ese patrón es compatible con **parcheo en memoria hecho por ART** al cargar/relacionar el dex (checksum recalculado y unas pocas celdas reescritas), **no** con un dex descifrado distinto. No aparecieron clases ni métodos nuevos.

En una pasada anterior se vio un magic en `[anon:13c8]` a `0x72461F2A80` (región de 608 KB), pero no se reprodujo en las pasadas posteriores y su tamaño declarado era pequeño: probablemente otro fragmento dex, no el cargador protegido.

---

## 2.1 Intento de evasión adicional (2026-12-04, segunda ronda)

| Intento | Resultado observado |
|---|---|
| Servidor Frida renombrado (`.cfgstore`) en puerto propio `47111`, ejecutado como root (uid 0) y con `adb forward` | Adjuntó: `ping` devolvió `1` y la app siguió viva inmediatamente después. Es la única configuración que logró inyectar y ejecutar código antes de la muerte del proceso. |
| Carga del bridge Java de Frida (`frida_tools/bridges/java.js`, 237 KB) para `Java.enumerateLoadedClasses` | La app murió al cargar el script (`TransportError: the connection is closed`). No se enumeraron clases. |
| Realm `emulated` / `frida.init()` | No disponibles: el realm emulated no es soportado en arm64 y `frida.init()` no existe en esta build (17.30.2). El bridge se carga manualmente por ser un módulo separado. |
| Gadget embebido vía `DT_NEEDED` sobre `libdexprotector.so` (LIEF 1.0.0 + `frida-gadget 17.30.2 arm64`) | Se generaron `libgadget.so`, `libgadget.config` (listen `127.0.0.1:47112`, `on_load=resume`) y `libdexprotector.so` parcheado con `DT_NEEDED=libgadget.so`. **No se pudo desplegar:** `android:extractNativeLibs="false"` (`AndroidManifest.xml:44`) hace que las librerías se carguen desde dentro del APK; `/data/app/.../lib/arm64` está vacío. La ruta restante sería reempaquetar el split y reinstalar. |

**Bloqueo del reempaquetado:** DexProtector valida el certificado firmante (`libdexprotector.so` + `ProtectedTvPlayerApplication`, confirmado en la investigación previa). Reinstalar un APK firmado por otra clave rompería esa comprobación, y la clave privada original (`CN=Alexey Rabets`) no está disponible. Por eso la vía de gadget embebido no es viable sin esa clave. No se modificó la app instalada: no se creó el backup ni se copiaron archivos al directorio nativo (comandos que fallaron), se eliminó el forward ADB y no queda `frida-server` corriendo.

## 2.2 Análisis con Ghidra (2026-12-04, tercera ronda)

Ghidra 12.1.4 (JDK 25) ejecutado en modo headless sobre `libdexprotector.so` (arm64, extraído del split). Script Java propio (`DumpAntiDebug.java`) que enumeró funciones, buscó llamadas/strings de interés y volcó la descompilación completa (`ghidra_dump.txt`, 2.233 líneas).

Resultado:

- **29 funciones** en total; la mayoría son rutinas de memcpy/mmap de un *stub* empaquetador.
- `_INIT_0` (`0x100380`) recorre los `PT_LOAD` del ELF y llama a `FUN_0010243c` (mapeo) para fijar un puntero global `DAT_0010b238`; si algo falla devuelve `0x194`.
- `JNI_OnLoad` (`0x100448`) solo comprueba `DAT_0010b230` y salta a `(*DAT_0010b238)(vm, 0)`, devolviendo `0x10004`. No contiene ninguna comprobación de entorno.
- **Cero coincidencias** de `ptrace`, `TracerPid`, `/proc`, `frida`, `gum`, `xposed`, `debug`, `dlopen`, `dlsym`, `fopen` ni cadenas legibles relacionadas en todo el volcado. Los pocos strings del binario están ofuscados y el código real no está en este archivo.
- Búsqueda adicional en memoria del proceso (310 regiones, 3.834 MB) buscando magic ELF (`\x7fELF`): **0 resultados**. No hay un módulo nativo descifrado expuesto como ELF en el heap.

Conclusión de esta ronda: `libdexprotector.so` es únicamente el cargador; parchearlo no desactiva la anti-instrumentación. La lógica que mata al proceso al inyectar Frida reside en código descifrado en tiempo de ejecución (dentro del dex/nativo protegido), al que no se llegó con el análisis estático ni con el volcado de memoria disponible.

## 3. Conclusión

- **Se hicieron** Frida (instalación, servidor root, attach por PID y spawn) y el escaneo completo del heap.
- **No se recuperó** el dex protegido. Lo único extraído son los dex `classes2`/`classes3` que ya estaban en el APK; el segundo solo tiene parches de runtime.
- Por tanto, las secciones marcadas como INFERIDAS en `02`, `03`, `07` y `10` siguen siéndolo. Lo que sí quedó confirmado por evidencia directa es lo de `10` (UI real) y `11` (preferencias y esquemas).
- Se probaron las evasiones planteadas: servidor oculto/renombrado (adjunta y ejecuta `ping`, pero muere al cargar el bridge Java), gadget embebido vía `DT_NEEDED` (bloqueado por `extractNativeLibs=false` y por la validación del certificado firmante) y análisis de `libdexprotector.so` con Ghidra (resulta ser un stub cargador sin lógica anti-debug). Sin la clave privada original ni el código descifrado, no hay ruta viable para instrumentar esta build.

## 4. Limpieza

Se detuvo `frida-server` y se eliminó `/data/local/tmp/frida-server` del dispositivo. El venv, el binario descargado y los dex recuperados permanecen en `%TEMP%\opencode` como evidencia temporal; no se copiaron al directorio de entregables por ser artifacts binarios.
