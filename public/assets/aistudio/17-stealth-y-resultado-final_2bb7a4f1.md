# 17 — Módulo stealth, supervivencia de la app y resultado final

**Fecha:** 2026-12-04.

## 1. Módulo stealth

Ante la `TerminateException` de DexProtector al detectar Xposed, se creó `com.rea.tvplayerhook.StealthHook` con:

- `Class.forName` y `ClassLoader.loadClass`: lanzan `ClassNotFoundException` para nombres `de.robv.android.xposed`, `org.matrix.vector`, `xposed_init`, `lsposed`, `zygisk_vector`, `neozygisk`.
- `ClassLoader.getResource(s)`, `System.getProperty`, `File.exists/canRead/isFile`: devuelven vacío/falso para esos nombres.
- `Process.killProcess`, `System.exit`, `Runtime.halt`: se neutralizan.
- `Thread.dispatchUncaughtException`: descarta excepciones cuyo nombre contiene `Terminate`/`MEDAQLX`/`MADAQL`.
- Escaneo de memoria interna por chunks de 4 MB sobre `/proc/self/maps` y `/proc/self/mem`.

## 2. Resultados observados

| Intento | Resultado |
|---|---|
| Módulo stealth + app relanzada | **La app sobrevivió** más de 20 s. Logs: `[REA] stealth hook instalado`, `Application.onCreate OK`, `killProcess bloqueado pid=…`, `System.exit bloqueado`. Ya no hubo `TerminateException`. |
| Escaneo interno `RandomAccessFile("/proc/self/mem")` | `EACCES`: SELinux prohíbe a la app leer su propia memoria en Android 16, aunque sea su proceso. |
| Escaneo externo con root (`dd` sobre `/proc/<pid>/mem`, 115 regiones / 3,7 GB) | La app **seguía viva al terminar** (antes del stealth también sobrevivía a este método). Solo aparecieron los mismos `classes2.dex` (547.612 B) y `classes3.dex` (5.617.296 B, con 48 bytes de parcheo ART). Sin dex protegido. |
| Frida adjunto al proceso stealth | `attach` + script mínimo + `ping`: **funcionó**, `send` recibido, app viva. |
| Frida ejecutando `Memory.scan` sobre rangos | `script has been destroyed` y la app murió: el kill es nativo y los hooks Java no lo bloquean. |
| Volcados | Único artefacto nuevo: `dexfile_first.bin`, el dex canary de 300 bytes (`dex\n035\0`, `LCanaryAAAA…;`). |

Nota: varios `hide(...)` fallaron porque la API rechaza nombres de clase como String con classloader nulo; se usaría `Class.forName(..., loader)` y pasar el `Class`. No fue necesario: el bloqueo de `killProcess`/`System.exit` ya mantenía viva la app.

## 3. Conclusión final de la investigación

- Se consiguió ejecutar código propio dentro del proceso y **evadir la terminación por Java** del anti-tamper.
- Aun así **no se recuperó el dex protegido**: el descifrado ocurre en native code, el dex canary es el único que pasa por Java, y el escaneo de memoria solo ve los dex del APK con parches de ART.
- Frida solo sobrevive con un script trivial; al escanar memoria, DexProtector lo mata por vía nativa.
- Por tanto, la lógica de `assets.dat` sigue siendo un bloqueo. La reconstrucción de la app debe apoyarse en la especificación observacional ya documentada (`01`–`11`), no en el código protegido.

## 4. Estado del dispositivo

Se restauraron los módulos temporales: quedan deshabilitados `hosts` (estado original) y `zygisk_lsposed` (incompatible con Android 16, deshabilitado por el instalador de Vector). NeoZygisk (en la entrada `zygisksu`) y Vector siguen instalados. Se detuvo `frida-server` y se limpiaron sus binarios. La app instalada no se modificó.
