# UI/UX quality pass + MiHogarTV parity
Objetivo: mejorar calidad visual y usabilidad en los 5 puntos auditados y cerrar los 3 pendientes (foco, contenido MiHogarTV, reproducción MiHogarTV). Branch: main | Entrega: commits por unidad de trabajo | Runner: `testDebugUnitTest assembleDebug`.

## Specs

S1. Foco del panel de Ajustes: al abrir Ajustes el foco DPAD debe entrar al panel y recorrer sus filas sin escapar al riel; OK activa la fila enfocada en TV 32-bit. Anillo de foco visible de alto contraste.
S2. Contraste de encabezados de categoría en Movies/Shows: títulos legibles sobre fondo oscuro, sin tocar el acento global burned red `#9A342C` por ahora (usuario: "Por lo pronto no te preocupes por los acentos y el requirement de burned red").
S3. Guía EPG balanceada: preview compacta, más ancho para el nombre del canal, celdas de programa alineadas con la línea de tiempo y estado de "sin información" claro.
S4. Estados de carga/vacío amigables: progreso y conteo durante la sincronización, sin pantalla negra con "No channels" ni "Loading playlists..." sin contexto.
S5. OSD del reproductor: controles con etiquetas legibles, estado del motor/playback y mensajes de error claros en vez de pantalla negra o "Source error".
S6. Riel de navegación limpio: agrupar proveedores (XuGar TV, Movies XuGar, Series XuGar, Strorrent) para reducir la lista principal y evitar que se oculten secciones en horizontal.
S7. Sync status: conteo de canales/películas/series y acción manual de actualización, para hacer observable la paridad con MiHogarTV (>11k canales).
S8. Reproducción de todo el contenido MiHogarTV en la TV 32-bit: `libranger-jni.so` armeabi-v7a incluido, con mensajes de estado verificables.
S9. Paridad de catálogo MiHogarTV: investigar `all_Column_key` / columnas live y cargar el lineup completo en cada arranque.

## Tasks

- T1 (S1) — **completado**: `firstRowFocus` por categoría + `clearFocus()` + borde blanco de foco; causa raíz del OK encontrada en Shield: `onPreviewKeyEvent` debe ir **antes** de `focusable()` en el modificador. Verificado DPAD_DOWN + OK entra a Playlists en Shield.
- T2 (S2, S3, S4) — **completado**: encabezados de categoría en `textPrimary` (contraste), `channelColWidth` ampliado (300/210 dp), spinner + texto en carga, estado vacío con acción "Update playlists".
- T3 (S5, S8) — **completado en Shield; pendiente reproducción en TV 32-bit (offline)**: `VideoPlayerSurface` muestra "Connecting..." y "Playback problem" con sugerencia; OSD con etiquetas cortas de ancho fijo y DPAD OK activando controles, badges de motor/resolución/audio. APK contiene `libranger-jni.so` en `arm64-v8a` y `armeabi-v7a`.
- T4 (S6, S7) — **completado**: Sync status en Settings → Playlists con totales (`sumOf` de `channelCount`/`movieCount`/`seriesCount`), conteo por playlist y "Update all playlists". Riel vertical sin agrupar: las 10 secciones + Ajustes caben completas en 1080p, sin ocultarse en horizontal; se conserva para no romper DPAD ni testTags.
- T5 (S9) — **completado**: `MihogarDirectClient.liveChannels()` resuelve dinámicamente `all_Column_key` vía `/v3/getColumnContents` (sin `columnId` → `masnew_live`=76175 → 38 subcolumnas), consulta `/v6/getLiveData` en paralelo (4 hilos) con dedupe por `channelCode`, reintento en `post()` y caché local `mihogar_live_cache.json` si el portal falla. Verificado en Shield: `MihogarLive: synced=1087 added=1087`, sección MiHogar "All channels" = **10126 canales** (9039 M3U + 1087 live).
- T6 (S1-S9) — `testDebugUnitTest assembleDebug` OK, instalado en Shield/tablet/nubia; commit/push de la ronda; **sin release** hasta verificar reproducción en la TV 32-bit (`192.168.100.26:5555` offline).

## Log

L1. (petición original) "va, vamos con tu planeacion, empieza con el orden que sugieres, pero cubre todo, los 5 puntos de visual y UX asi como los 3 pendientes. Por lo pronto no te preocupes por los acentos y el requirement de burned red. Primero solucionamos todo y luego ajustamos los colores si es necesario."

L2. "continua con los 3 pendientes". Evidencia del portal: `/v3/getColumnContents` sin `columnId` devuelve root con `code=masnew_live` (`id=76175`); sus 38 columnas hijo suman 2547 entradas / 1087 `channelCode` únicos vs 1034 de `columnId=76182` fijo. MiHogarTV no carga un M3U de 11k: combina 9039 canales del M3U bundled + ~1087 canales dinámicos SDK-proxied (`titan://`). En Shield se verificaron 10126 canales en Total y `MihogarLive: synced=1087`.

L3. Crash reportado en nubia Z70 (v0.1.33, 2026-12-22 20:46): `files/crash-last.txt` (y copia en `/sdcard/Android/data/.../files/`) con `java.lang.IllegalArgumentException: Key "547429" was already used` en LazyColumn de la guía. Causa raíz: `PlaylistRepository.channels` combina 10 flows con `LIMIT 2000 OFFSET n`; al insertar 1087 canales live durante la sync, los re-queries OFFSET de cada chunk se desplazan y duplican filas, chocando con `itemsIndexed(..., key = { it.id })`. Fix v0.1.34: `distinctBy { it.id }` en el flow combinado y en `getAllLight()`.

L4. TV 32-bit `SmartTV_4K_FFM` (`192.168.100.16:5555`, `armeabi-v7a`) con v0.1.34: `libranger-jni.so` carga y `RangerVodBridge` inicializa/llama `playLive` correctamente, pero el canal `titan://` devuelve `mem://127.0.0.1:<puerto>` y ExoPlayer no renderiza video (pantalla negra). S8 sigue parcial para live en 32-bit.
