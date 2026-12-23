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
- T3 (S5, S8) — **parcial**: `VideoPlayerSurface` muestra "Connecting..." y "Playback problem" con sugerencia + `errorMessage`; falta etiquetado completo del OSD y verificación de reproducción en TV 32-bit (offline).
- T4 (S6, S7) — **parcial**: Sync status con conteos y "Update all playlists" ya existe en Settings → Playlists; riel sin agrupar (13 entradas) para no romper navegación existente.
- T5 (S9) — **pendiente**: `liveChannels()` paginado y `getNextColumns` para XuGar funcionan, pero el差值 11k vs 9k de MiHogarTV sigue sin cerrarse (`all_Column_key` dinámico).
- T6 (S1-S9) — verificación y commit/push parcial; sin release.

## Log

L1. (petición original) "va, vamos con tu planeacion, empieza con el orden que sugieres, pero cubre todo, los 5 puntos de visual y UX asi como los 3 pendientes. Por lo pronto no te preocupes por los acentos y el requirement de burned red. Primero solucionamos todo y luego ajustamos los colores si es necesario."
