# 13 — APK modificado e intento de hook nativo sobre `assets.dat`

**Fecha:** 2026-12-04.

## 1. El APK modificado no es más legible

Archivo: `C:\Users\xxspokiixx\Documents\GitHub\tivimate-rea-specs\TiviMate_5.3.3 (Ian NoMod-Mod~).apk`

| Dato | Valor observado |
|---|---|
| Tamaño | 45.318.377 bytes (APK universal, 1.058 entradas) |
| SHA-256 | `323cb76dbef5b5e90ba23ca05c8963dd66dc4ee470badad224cc7f637481c84d` |
| Firma | `META-INF/IPTVAPPS.RSA` / `.SF` (distinta del original) |
| `classes.dex` | 568.636 bytes; contiene `ProtectedTvPlayerApplication` pero **no** cadenas legibles `ar.tvplayer.tv`, `settings/ui` ni `core/domain2` |
| Librerías | 28 entradas `lib/*`, 7 por ABI (arm64-v8a, armeabi-v7a, x86, x86_64), incluido `libdexprotector.so` |
| Blobs cifrados | `assets/classes.dat` (5.649.774 B), `assets/se.dat` (1.133.831 B), `assets/ic.dat` (6.086 B) |

Los tres blobs tienen entropía alta **desde el byte 0**; no contienen `dex\n`, ELF, `PK`, `AES`, `RSA` ni texto plano. `assets.dat` del APK original tampoco tiene cabecera (1.792.629 B, entropía alta, sin magic). Por tanto cambiar al APK modificado **no facilita la lectura**: solo renombra los contenedores cifrados.

## 2. Hook nativo mínimo con Frida

Servidor renombrado (`.cfgstore`) como root, puerto propio `47111` y `adb forward`; esta configuración ya había permitido `ping`. Script nativo de pocos KB sin bridge Java, con intercepciones sobre:

- `libc.so`: `openat`, `read`, `pread64` — seguimiento de fds de archivos `.dat`/`.apk` y volcado de lecturas >8 KB.
- `libandroid.so`: `AAssetManager_open`, `AAsset_read` — volcado de lecturas de assets por nombre.

Pruebas por niveles y modos:

| Prueba | Resultado |
|---|---|
| `HOOK_LEVEL=0` (solo `rpc.exports.ping`) | `ping` responde 1-2 veces; la app muere ~2 s después de adjuntar |
| `HOOK_LEVEL=1` (hooks libc) | Igual: muere, 0 buffers capturados |
| `HOOK_LEVEL=2` (hooks libc + libandroid) | Igual: muere, 0 buffers capturados |
| Modo `spawn` (hooks instalados antes de que la app lea el archivo) | `spawn` → attach → load → `resume` → `ping 0` → muerte; 0 buffers |

Conclusión: el anti-instrumentación actúa ~1-2 s después de inyectar Frida, independientemente del tamaño del script o de que los hooks estén presentes desde el arranque. No se capturó ninguna lectura de `assets.dat` ni buffer descifrado.

## 3. Volcado de regiones ejecutables (sin Frida)

Con root y `/proc/<pid>/mem` (método que no mata la app) se escanean las regiones con permiso `x` anónimas:

- 2 regiones, 0,6 MB totales, ambas `[anon:13c8]`: 608 KB en `0x7245158000` y 16 KB en `0x7245200000`.
- Cadenas tipo dex recuperadas: `Lar/tvplayer/tv/MessageGuardException;`, `Ljava/lang/Object;`, `Ljava/lang/Runnable;`, `Ljava/lang/RuntimeException;`, `Ljava/lang/String;`, `[Ljava/lang/StackTraceElement;`.
- Es código JIT compilado en caliente, no el dex protegido completo; no revela la lógica de cifrado ni claves.

## 4. Conclusión

No existe una vía probada para descifrar `assets.dat` con los recursos disponibles:

- El archivo no tiene cabecera ni material de clave; el algoritmo vive en código descifrado en ejecución.
- Frida se inyecta pero la app se auto-termina antes de cualquier lectura útil.
- El APK modificado usa contenedores cifrados equivalentes.
- El volcado de memoria solo expone código JIT parcial.

La única alternativa restante sería capturar el buffer plaintext en el instante exacto de descifrado con un debugger/parche que evite la detección, o disponer de la clave privada de firma para reconstruir la cadena de confianza. Ninguna está disponible. El dex protegido sigue sin recuperarse y los MD anteriores mantienen sus inferencias.

## 5. Limpieza

No se modificó la app instalada. Se detuvo `frida-server`, se eliminaron los forwards ADB y no quedan dumps con datos personales en el dispositivo. Los scripts y volcados temporales quedan en `%TEMP%\opencode\tvplayer_rea\runtime\`.
