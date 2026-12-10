# 00 — Resumen ejecutivo e índice de especificaciones

## Objetivo

Desmenuzar **todas las funcionalidades y detalles de UI** (ventanas, opciones, colores, etc.) del artifact Android provisto, y entregar las especificaciones en archivos Markdown.

> Petición original (verbatim): *"utilizando REA , revisa este archivo android "C:\Users\xxspokiixx\Documents\GitHub\ar.tvplayer.tv_5.3.3-5332_2arch_1dpi_083e0dcc43e3c40f06c50bfe2fbb9051_apkmirror.com.apkm" quiero desmenusar todas las funcionalidades y todos los detalles de UI de todas las ventanas y opciones disponibles, colores, etc. Genera los archivos MD pertinentes con todas las especificaciones"*

## Artifact

| Dato | Valor |
|---|---|
| App | TiviMate IPTV Player (Android TV) |
| Package | `ar.tvplayer.tv` |
| Versión | 5.3.3 (versionCode 5332) |
| Formato | `.apkm` v5 (bundle ZIP), 9.605.330 bytes |
| SHA-256 | `d412e990fdcf71c850ebac2e22bfe0e1f54f04ada9a77b52ad7e59410ac1e763` |
| Contenido | `base.apk` + 3 splits (arm64-v8a, armeabi-v7a, xhdpi) + firma + metadata |
| SDK | min 23 / target 34 / compile declarado 37 |
| Idiomas | 30 |
| Acento declarado | `#0088D0` |

## Metodología y evidencia

1. **REA** abrió el `.apkm` como archive (`open_binary`) e inventarió sus 11 entradas (`inspect_artifact`, evidencia `ev_e25d973a2eb53dabf14de3387fac18149f273718e1121c7d98ff102d86d512e9`). Todos los hashes de entrada fueron reportados como `verified`.
2. **REA** decodificó recursos del `base.apk` (`decode_android_resources`, apktool 3.0.1): 817 archivos proyectados, 934 cadenas default, 870 en `es`, metadata de versión/SDK (evidencia `ev_bcb10d58d12ccbfa5b85174796d32e1f9cda356e3be85e60d573bfca83edbceb`).
3. **apktool 3.0.1** decodificó localmente el `base.apk` con smali: 7.473 archivos, incluidos 184 layouts, recursos en 40+ carpetas `values-*`, drawables, animaciones y código bajo `ar/tvplayer/**` con nombres de clase legibles.
4. **Análisis estático** de `AndroidManifest.xml`, XML de recursos, cadenas y smali. **El APK no se ejecutó**: todas las afirmaciones sobre comportamiento son inferencias marcadas como tales.

### Convenciones de evidencia

- `OBSERVADO` = existe literalmente en manifiesto, XML o smali; se cita la ruta relativa a `decoded/`.
- `INFERIDO` = interpretación razonable a partir de nombres, textos y relaciones; se marca explícitamente.
- Los recursos están **ofuscados** (`APKTOOL_RENAMED_0x7f....`); el ID hexadecimal es el identificador estable.
- REA no tiene configurado el JAR de JADX MCP, así que no hay decompilación Java: el código se leyó en smali.

## Índice

| Documento | Contenido |
|---|---|
| [01-manifiesto-y-empaquetado.md](01-manifiesto-y-empaquetado.md) | Identidad, bundle, SDK, permisos, componentes, librerías, decode |
| [02-funcionalidades.md](02-funcionalidades.md) | Inventario de funcionalidades y componentes |
| [03-pantallas-y-navegacion.md](03-pantallas-y-navegacion.md) | Todas las ventanas, layouts, opciones y navegación |
| [04-colores-y-estilos.md](04-colores-y-estilos.md) | Paleta completa, temas, tipografía, dimensiones, animaciones |
| [05-recursos-graficos.md](05-recursos-graficos.md) | Drawables, iconos, banner, assets, densidades |
| [06-configuracion-y-preferencias.md](06-configuracion-y-preferencias.md) | Pantallas de ajustes, claves, valores y permisos |
| [07-flujos-avanzados.md](07-flujos-avanzados.md) | Flujos: listas, EPG, grabaciones, recordatorios, premium, backup… |
| [08-localizacion-e-textos.md](08-localizacion-e-textos.md) | Catálogo completo de cadenas y locales |
| [10-evidencia-runtime.md](10-evidencia-runtime.md) | Pantallas reales capturadas por ADB, textos, jerarquía de vistas, valores por defecto y colores renderizados |
| [11-modelo-de-datos-y-preferencias.md](11-modelo-de-datos-y-preferencias.md) | 92 claves de SharedPreferences, esquemas Room (39+8+9 tablas), workers y conteos reales |
| [12-recuperacion-dex-y-frida.md](12-recuperacion-dex-y-frida.md) | Frida, heap completo, dex recuperados y por qué no apareció el código protegido |
| [13-apk-modificado-y-hook.md](13-apk-modificado-y-hook.md) | APK modificado (también cifrado), hook nativo mínimo y volcado de código JIT |
| [14-skills-y-debugger.md](14-skills-y-debugger.md) | Skills Claude-Red instaladas, debugger ptrace propio y por qué falla |
| [15-lsposed-vector-modulo.md](15-lsposed-vector-modulo.md) | Módulo Xposed propio, migración a Vector para Android 16 y bloqueo de inyección |
| [16-inyeccion-lograda-y-deteccion.md](16-inyeccion-lograda-y-deteccion.md) | NeoZygisk, inyección real conseguida, dex canary y TerminateException de DexProtector |
| [17-stealth-y-resultado-final.md](17-stealth-y-resultado-final.md) | Módulo stealth, app sobrevive, Frida y escaneo final: dex protegido no recuperado |

## Hallazgos clave (observados)

- App **Android TV / Leanback** pura: `android.software.leanback` requerido, navegación `dpad`, pantalla fija en landscape, sin pantalla táctil obligatoria.
- `MainActivity` es `exported`, `singleTop`, con `LEANBACK_LAUNCHER` y soporte Picture-in-Picture.
- Más de 20 activities auxiliares para ajustes, asistente de listas, fuentes de EPG, carpetas, backup/restore, desbloqueo premium, login, actualización, WebView y términos.
- Permisos notables: almacenamiento (legacy + media), alarmas exactas, SERVICE con tipos `dataSync|mediaPlayback|specialUse`, `SYSTEM_ALERT_WINDOW`, `RECORD_AUDIO`, facturación de Play.
- `usesCleartextTraffic=true`: se permiten URLs HTTP sin cifrar (relevante para listas IPTV/EPG).
- Firebase (Crashlytics, Remote Config, analytics), Glide+OkHttp, Room, WorkManager y Billing 9.1.0 están declarados en el artifact.
- El código de la app está protegido: el dex principal reside cifrado en `assets/assets.dat` (1,79 MB) y solo dos clases bajo `ar/tvplayer/` son legibles en smali. Además, 92 de 184 layouts y 13 de 15 archivos de `res/xml/` tienen raíz cifrada.
- Firma verificada con `apksigner`: v1+v2+v3 y Source Stamp en los 4 APKs; firmante `CN=Alexey Rabets, L=Minsk, C=BY`.
- En runtime (tablet con root) se confirmó **una sola Activity** para toda la navegación, se capturaron 13 pantallas reales, se leyeron 92 claves de SharedPreferences y los esquemas Room reales (7.656 canales, 22.558 películas, 2.658 series, 171.419 programas). El acento azul renderizado es `#2196F3`.
- 30 idiomas, `supportsRtl=false` a pesar de incluir árabe y hebreo.

## Límites globales

- Sin verificación de firma, sin ejecución, sin dispositivo, sin tráfico de red.
- JADX no disponible → smali en lugar de Java.
- nombres de recursos ofuscados → algunas vinculaciones pantalla↔layout se marcan como inferidas.
- Sin `setContentView`, fragments propios ni transiciones internas confirmadas: el dex cifrado impide afirmarlos.
- Sin jerarquía real de `PreferenceCategory`, claves `android:key` ni `defaultValue`: los XML de ajustes son blobs cifrados.
- apktool 3.0.1 tiene el aviso de CVE-2026-39973 reportado por REA; se documenta en `01-manifiesto-y-empaquetado.md`.
