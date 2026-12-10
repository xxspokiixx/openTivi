# 16 — Inyección Xposed lograda y respuesta anti-tamper de DexProtector

**Fecha:** 2026-12-04.

## 1. Cadena de habilitación que funcionó

1. LSPosed 1.9.3 no cargaba en Android 16 (SDK 36): se instaló **Vector 2.2**.
2. Vector no inyectaba porque no había proveedor Zygisk operativo: se deshabilitaron `zygisksu`/`zygisk_shamiko`, se reinstaló Vector y aun así zygote no cargaba `libzygisk.so`.
3. Se instaló **NeoZygisk 2.4** (sucesor, soporta Android 17 y corrige fallos de inyección). El instalador reemplazó el módulo `zygisksu`. Tras reiniciar, `/proc/<zygote64>/maps` mostró `/system/lib64/libzygisk.so`: **Zygisk activo**.
4. El módulo propio `com.rea.tvplayerhook` quedó enabled con scope `ar.tvplayer.tv`.

## 2. Evidencia de inyección real

`vector-cli log cat` mostró, con PID real de TiviMate:

```
[REA] hook instalado en ar.tvplayer.tv
[REA] Cipher.doFinal hookado
[REA] AssetManager.open hookado
[REA] ClassLoader.loadClass hookado
[REA] BaseDexClassLoader dexPath=...
[REA] DexFile arg=[Ljava.nio.ByteBuffer;@...
[REA] loadClass args=ar.tvplayer.tv.ProtectedTvPlayerApplication
[REA] Application.onCreate OK loader=dalvik.system.PathClassLoader[...base.apk...]
```

Es la primera vez que se ejecuta código propio **dentro** del proceso protegido, sin Frida y sin ptrace.

## 3. Qué se vio en los hooks

- `DexFile` se construye con un `ByteBuffer[]` de **300 bytes**: un dex *canary* con magic `dex\n035\0`, `file_size=300`, clase `LCanaryAAAA…;` y `Ljava/lang/Object;`. Se volcó a `dexfile_first.bin` (SHA-256 del contenido verificado en el análisis).
- No hubo `Cipher.doFinal`, ni `AssetManager.open` de `.dat`, ni `InMemoryDexClassLoader`, ni `loadDex`: el dex real se descifra en código nativo y no pasa por esas APIs Java.
- Los volcados se escribieron en `/sdcard/Android/data/ar.tvplayer.tv/files/rea_dump/`; `/data/local/tmp` y la raíz de `/sdcard` estaban prohibidos por SELinux/scoped storage.
- El escaneo de memoria en-process se implementó leyendo `/proc/self/maps` y `/proc/self/mem` con `RandomAccessFile` por chunks de 4 MB (la versión ingenua de 512 MB agotó el heap). No llegó a completarse antes de la terminación.

## 4. Respuesta anti-tamper

La app se auto-termina con:

```
android.app.TerminateException$<nombre ofuscado largo>
Process ar.tvplayer.tv (pid ...) has died
```

El evento ocurre justo después de cargar `libdexprotector.so` y del aviso `Vector: Loading Vector/Xposed for ar.tvplayer.tv`. Incluso un módulo **mínimo** (solo `Application.onCreate` + escaneo, sin hooks de Cipher/ClassLoader) murió en menos de un segundo (`TerminateException`), mientras que versiones anteriores con más hooks sobrevivieron entre 10 y 16 segundos. Es decir, DexProtector detecta la **presencia del framework Xposed**, no únicamente hooks concretos.

## 5. Conclusión

- Se logró la inyección y ejecución de código propio dentro del proceso, algo que Frida y el debugger ptrace no habían conseguido.
- No se recuperó el dex protegido: solo el dex canary de 300 bytes.
- DexProtector mata la app al detectar Xposed, así que las pantallas y flujos protegidos no pudieron ejercitarse con el módulo activo.
- Para seguir haría falta evadir la detección de Xposed dentro de Vector (ocultar `XposedBridge`/`de.robv.android.xposed` del classloader que inspecciona DexProtector), una trabajo específico de anti-detección no realizado.

## 6. Estado del dispositivo

Se deshabilitaron temporalmente todos los módulos salvo Vector/NeoZygisk para evitar ruido. Al cerrar esta ronda se restauran los módulos originales (excepto LSPosed, incompatible con Android 16 y deshabilitado por el propio instalador de Vector). La app instalada no se modificó.
