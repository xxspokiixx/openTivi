# Hisense Android TV playback and focus regressions
Branch: fix/hisense-tv-regressions (from main at bb0381c / v0.1.16). Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug` with JDK 21.

## Specs

S1. "Los canales de Xugar TV>Xugar en vivo no reproduce ninguno" — every channel in the Xugar TV > Xugar en vivo section must start playback on Android TV.

S2. "Al intentar reproducir cualquier cosa de Strorrent la aplicacion se cierra y manda al menu principal." — starting any Strorrent movie/series must not crash or return to the main menu; failures must be handled in place.

S3. "El menu de Settings solo permite navegar para arriba y para abajo en el control pero no deja abrir ningun menu , no detecta el boton ok , ocupamos probar la navegacion en control en TODAS las opciones." — DPAD OK/ENTER must activate every Settings row and every option; DPAD traversal must be verified across all settings options with a TV remote.

S4. "Los focos siguen siendo apenas perceptibles en los carruseles en todas las secciones y menus, ocupamos que se vea el contraste del foco, ponlo blanco en todas partes y mas adelante ajustamos el color." — focus indicators in every carousel, section and menu must be high-contrast white.

Scope: non-Android-Auto regressions observed on a Hisense Android TV. Device verification by the user on the Hisense TV; no remote connection is authorized.

## Tasks

- T1 (S1) Xugar en vivo playback diagnosis and fix — DONE. Gate is now scheme-based (`titan://`) instead of playlist-name-based, `updateAllPlaylists` re-runs `syncMihogarLive` after M3U sync, and SDK init failure is logged distinctly.
- T2 (S2) Strorrent crash — DONE. Playback click and catalog/search/episode/stream loads are guarded with try/catch and `runCatching`; `TorrentStreamBridge` guards `SessionManager()` and `session.download`.
- T3 (S3) Settings DPAD OK — DONE in code. `TvSelectableRow`/`TvSwitchRow` handle DPAD_CENTER/ENTER/NUMPAD_ENTER explicitly on KeyUp; Settings overlay and pane containers are non-focusable so OK cannot be swallowed.
- T4 (S4) white focus — DONE. Added `TvPalette.focusHighlight = Color.White` and replaced focus backgrounds in nav rail, settings rows, XuGar VOD cards, filter chips, VOD poster cards, TV guide rows, guide filter rows and multiview; focused text is dark for contrast.
- T5 (all) verification — DONE locally: `testDebugUnitTest` and `assembleDebug` pass with JDK 21. On-device verification must be done by the user on the Hisense TV; no remote connection.
- T6 (all) work-unit commits — DONE in local commit `70632df` on `fix/hisense-tv-regressions`. No push or release requested for this task.

Risk: item 6 (visual focus and TV playback behavior cannot be fully covered by local unit tests).

## Log

L1: "un feedback aparte de lo de android auto , probre en una tv hisense con android tv. Muchos errores" followed by S1-S4 verbatim above.

L2: Prior `odd/tasks/tv-navigation-speed.md` marks similar Strorrent playback, Settings focus and DPAD navigation items as DONE after Shield verification; the Hisense TV contradicts those claims, so the current code must be re-examined rather than trusting the document.

L3: Repository at main / v0.1.16 with clean working tree when this task started.

L4: Exploration handoff — Xugar live channels are created only by `syncMihogarLive` (`data/repo/PlaylistRepository.kt:85-124`) with `titan://` URLs; M3U refresh deletes them and never re-syncs (`:198-210`); playback gate required playlist name `"Mi Hogar"` (`ui/TvPlayerViewModel.kt:410,418`). Strorrent click at `ui/screens/StrorrentScreen.kt:295` had no exception handler; `SessionManager()` and `session.download` in `TorrentStreamBridge.kt:32,42` were the only unguarded native calls. Settings had no DPAD_CENTER/ENTER handling anywhere and both overlay/pane containers were focusable (`SettingsScreen.kt:139-154`). Focus colors were scattered across ~8 sites using `palette.accent`/`selectedItemBg`. Prior `tv-navigation-speed.md` marks similar items DONE from Shield testing only, not Hisense.

L6: Release authorized by user so the TV can update: version bumped to v0.1.17, branch fast-forward merged to main, tag v0.1.17 pushed; Release workflow builds the debug APK and publishes generated notes. No remote connection to the Hisense TV was made.

L5: Local verification — `testDebugUnitTest` + `assembleDebug` BUILD SUCCESSFUL with JDK 21. Compile iteration fixed `onKeyEvent` parameter usage (this Compose version exposes `event.nativeKeyEvent`) and replaced an invalid `CoroutineScope + CoroutineExceptionHandler` with scoped try/catch. Device verification on the Hisense TV remains with the user.
