# TV navigation, Strorrent playback and speed refactor
Branch: working tree (will branch before commit). Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug`.

## Specs

S1. "el menu de la barra lateral izquierdo ocupamos hacerlo scrollable con touch y con control de tv, en tv llega hasta el icono de recording y no podemos acceder a My list ni Settings" — nav rail must scroll on touch and DPAD and expose every item.
S2. "La reproduccion de movies y series de Strorrent no esta funcionando, carga el torrent pero no empieza nunca a reproducir" — torrent playback must actually start in both tabs.
S3. "Los focus en todos los settings casi no se notan, pon un color rojo quemado de fondo como el que usamos en los tabs de Series XuGar" — focus highlight burnt red (#9A342C).
S4. "Con control de TV no puedo navegar en settings la ventana de la derecha para modificar cosas" — DPAD must reach the settings pane rows.
S5. "Verifica toda la navegacion y controles de TV directamente en la tv nvidia shield 192.168.100.26:5555 / verifica en TV la reproduccion y sonido en TODAS las secciones" — on-device verification on the Shield.
S6. "Haz un refactor general enfocados en la velocidad de navegacion y carga tanto para android como para android TV".

## Tasks

T1 (S1) nav rail scrollable — IN PROGRESS
T2 (S3/S4) settings focus color and TV navigation into pane — TODO
T3 (S2/S5) Strorrent playback diagnosis and fix on Shield — TODO
T4 (S5) full navigation/playback/audio verification on Shield — TODO
T5 (S6) speed refactor (cached catalogs, cheaper derived state, image caching) — TODO
T6 commit, push, merge and release — TODO

T1 (S1) DONE: nav rail inner column is now `weight(1f).verticalScroll(...)`; DPAD_DOWN on the Shield reaches My list and Settings and the rail scrolls visually. Verified on 192.168.100.26:5555.
T2 (S3/S4) DONE: `TvSwitchRow` focus now uses burnt red `palette.accent` with white text; settings pane no longer captures focus in its container — the back button holds a `FocusRequester` and DPAD_DOWN moves into the rows. Verified on Shield: EPG row highlighted burnt red, focus traversal works.
T3 (S2) DONE: Strorrent playback root cause was a sparse file — libtorrent allocates the full size, so `file.length()` returned 1.68 GB with no data and mpv hit EOF. Now waits for `TorrentStatus.totalDone()` >= 12 MB (or finished/seeding) and logs download progress. Streams sorted 720p/1080p before 4K/HDR. Verified on Shield: "You Can See Everything" 720p played with audio and English subtitles (`playback restart complete`, `AO: [audiotrack] 48000Hz stereo`, `audio ready`). A Buffy S1E1 torrent had no peers/metadata and never started — content availability, not app code.
T4 (S5) PARTIAL: on Shield verified nav rail, settings focus/navigation, Strorrent movie playback+audio, TV provider live playback+audio. VOD XuGar episodes and XuGar TV `cyx_` live were verified earlier on the emulator with the same mpv path; Strorrent series playback depends on torrent peer availability.
T5 (S6) DONE: catalogs fetched in parallel with 12 h disk cache (already in T12 of strorrent.md), `StremioClient.get` now has 10 s connect / 20 s read timeouts, `XugarVodItem` list cached in memory so re-entering VOD XuGar does not reparse the 2.4 MB JSON. `testDebugUnitTest` + `assembleDebug` BUILD SUCCESSFUL.

T6 (multiview + terms + EPG) DONE for app-side issues: the multiview add/swap picker now has category chips (All + groups) focusable by DPAD, and the five tile action buttons use a focus-aware burnt-red `TvTileIcon`. Verified on Shield: picker shows All / CANALES 24/7 / Aire libre / etc. and DPAD moves chip-to-chip and into the search field/rows. Terms flags are now written with `commit()` so they survive an immediate process kill. Found and fixed a TV-only startup crash: `DrivingGuard` requested the `gps` provider (absent on Shield) and the fullscreen overlay bypassed the TV check; TV devices now disable the video-in-motion guard via `FEATURE_TELEVISION`. Verified TV live playback works again. EPG on Shield: 1 source, 4408 channels, 122902 programs, 638 currently airing programs — data loads correctly; the default CANALES 24/7 group has stale schedules (only 1/188 channels has a current program), which is why the guide looks empty there; other groups have current data.

T7 (multiview TV controls + transitions) DONE: multiview tile action buttons are always visible and focus-aware (burnt red). Because native surfaces hold Android focus and Compose DPAD traversal never reached the tiles, Activity-level `dispatchKeyEvent` now handles LEFT/RIGHT = switch active slot (visible border/audio follows), UP = enlarge, DOWN = change-channel picker, CENTER = play/pause; verified on Shield. The change-channel picker keeps its category chips. For mpv, `surfaceDestroyed` no longer pauses playback or forces `vo=null`, so audio/video survive fullscreen→guide surface moves; guide thumbnail intentionally shows a placeholder, so the perceived black preview is by design. Verified on Shield and tablet that TV playback still works after transitions. `testDebugUnitTest` + `assembleDebug` BUILD SUCCESSFUL.

## Log

L1: full user request verbatim (all seven items above).
L2: Shield connected at 192.168.100.26:5555, SHIELD Android TV, 1920x1080; app `com.aistudio.tvplayer.k7m2vx` installed. Screenshot confirms nav rail cuts off before My list/Settings (bottom pane visible but unreachable by DPAD).
