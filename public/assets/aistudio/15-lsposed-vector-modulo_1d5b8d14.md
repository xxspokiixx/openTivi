# 15 — Módulo LSPosed/Vector propio e intento de inyección

**Fecha:** 2026-12-04.

## 1. Hallazgo del entorno

- El dispositivo es **Android 16 (SDK 36)**.
- El módulo Magisk instalado era `zygisk_lsposed` v1.9.3_mod (7244), que declara soporte hasta Android 14: **no cargaba** (`ps` sin `lspd`, manager mostraba "LSPosed is not installed / API version Not installed").
- Existía `/data/adb/lspd/config/modules_config.db` con módulos y scopes históricos, pero no había daemon activo.
- Instalé el manager incluido en el módulo para confirmarlo; efectivamente reportaba framework no instalado.

## 2. Módulo propio

Compilé un módulo Xposed con Gradle/AGP 8.5.2 y Xposed API 82 (`https://api.xposed.info/`; no está en Maven Central):

- Paquete `com.rea.tvplayerhook`, APK debug de 11.929 bytes, firmado con debug key.
- `xposed_init` → `com.rea.tvplayerhook.Hook`.
- Hooks implementados sobre `ar.tvplayer.tv`:
  - `javax.crypto.Cipher.doFinal` (todas las sobrecarga) → volca entrada y salida.
  - `android.content.res.AssetManager.open` → volca assets `.dat`/`.dex`.
  - `dalvik.system.InMemoryDexClassLoader` (todos los constructores) → volca `ByteBuffer` con dex.
  - `Application.onCreate` → log de confirmación.
- Destino de volcado: `/data/local/tmp/rea_dump/` (creado con permisos 777).

## 3. Framework Vector

- LSPosed 1.9.3 no sirve en Android 16. Instalé su sucesor **Vector v2.2 (3080)**, que declara soporte Android 8.1–17, desde el release oficial de `JingMatrix/Vector` mediante `magisk --install-module`.
- El instalador deshabilitó `zygisk_lsposed` (creó su archivo `disable`) y creó `zygisk_vector`, pero **dejó el módulo incompleto**: faltaban `daemon`, `daemon.apk`, `manager.apk`, `bin/` y `lib/`. Los extraje manualmente del ZIP, los copié con `su` a `/data/adb/modules/zygisk_vector/`, ajusté permisos y contexto, creé `zygisk/arm64-v8a.so` desde `lib/arm64-v8a/libzygisk.so` y quité el marcador `unloaded`.
- Tras reiniciar, `vectord` quedó corriendo y el CLI funciona:

```
Framework Version: 2.2 / Version Code 3080 / API Version 102
Enabled Modules: 5
com.rea.tvplayerhook  10061  enabled
scope: ar.tvplayer.tv  0
```

- Instalé también el manager de Vector (`org.matrix.vector.manager`).

## 4. Resultado de la inyección

| Comprobación | Resultado |
|---|---|
| `am start ar.tvplayer.tv/.ui.MainActivity` tras habilitar módulo y scope, y tras dos reinicios adicionales | La app arranca normalmente (PID válido) |
| `/proc/<pid>/maps` buscando vector/xposed/zygisk | Sin entradas del framework en el proceso de TiviMate |
| `/data/local/tmp/rea_dump/` | Vacío |
| `logcat` filtrando `[REA]` / `XposedBridge` | Sin mensajes del módulo |
| `vector-cli log cat` | Sin entradas relevantes |
| Manager de Vector | Muestra **"Vector Not activated"** aunque `vectord` corre y el CLI responde |

Conclusión: el framework y el módulo están correctamente registrados, pero la inyección Zygisk no ocurre en este dispositivo. El entorno tiene varias implementaciones Zygisk simultáneas (`zygisk_vector`, `zygisksu`, `zygisk_shamiko`) y Zygisk está habilitado y sin denylist para TiviMate; la causa más probable es un conflicto entre esas implementaciones o una incompatibilidad del Zygisk de Magisk 31 con Vector en esta ROM.

## 4.1 Deshabilitar `zygisksu` / `zygisk_shamiko` y reinstalar Vector

Con autorización del usuario se crearon los archivos `disable` en ambos módulos y se reinició. Después se reinstaló Vector con `magisk --install-module`, esta vez completeando correctamente `zygisk/arm64-v8a.so` y `zygisk/armeabi-v7a.so` con permisos del instalador.

Resultado tras otro reinicio:

- `vectord` corre; `cli status` → Framework 2.2, API 102, 5 módulos habilitados; el módulo propio sigue `enabled` con scope `ar.tvplayer.tv`.
- `/proc/<zygote64>/maps` **no contiene `libzygisk.so` ni nada del módulo Vector**: no hay implementación Zygisk cargada en zygote.
- `/proc/<pid de TiviMate>/maps` sin framework; `/data/local/tmp/rea_dump/` vacío; logs sin mensajes del módulo.
- El manager sigue mostrando "Vector Not activated" y `vector-cli log cat` no registra intentos de inyección.

Conclusión: el bloqueo no era solo Shamiko/ZygiskSu. Al deshabilitarlos desapareció el proveedor Zygisk que había en el dispositivo y el Zygisk interno de Magisk 31 no se carga en esta ROM Android 16. El README de Vector indica explícitamente que requiere un entorno Zygisk (p. ej. NeoZygisk). Instalar ese reemplazo es el siguiente paso y cambia nuevamente el stack root.

## 5. Estado y decisión pendiente

- No se descifró `assets.dat`.
- No se modificó la app instalada; se reinició el dispositivo tres veces y se dejó Vector instalado (LSPosed quedó deshabilitado por el propio instalador).
- Para continuar habría que deshabilitar/eliminar `zygisksu` y/o `zygisk_shamiko` (y quizá el propio Vector y reinstalarlo), una cambio del stack root del dispositivo que requiere decisión explícita.
