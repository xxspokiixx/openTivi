# Strorrent dialogs, TV focus and Movies/Shows section search
Branch: main. Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug` with JDK 21. Delivery strategy: ask-on-risk.

## Specs

S1. "strorrent: 1. Tanto para movies como para series hay que aplicar el anillo de foco blanco como en xugar movies y shows." — catalog cards and interactive dialog items in Strorrent use the canonical `tvFocusRing` (3dp white) + `tvDpadActivate` pattern from `VodCardXugar`/Shows.

S2. "2. Al seleccionar una serie hay que mostrar la ventana de capitulos como se hace ya en 'shows' y 'xugar series', que se muestra la sinopsis de la serie con imagen." — selecting a Strorrent series opens an episodes dialog showing series synopsis and image (poster/backdrop), season chips and episode rows, analogous to `SeriesDetailDialog` and the XuGar series dialog.

S3. "3. Al seleccionae un capitulo se abre una siguiente ventana que muestra la sinopsis del capitulo y los links disponibles como ya se muestran por tabs. Tambien el focus debe cargarse en la primera opcion que se muestre para empezar a navegar" — selecting an episode opens a second dialog showing the episode synopsis and the available streams organized by the existing addon tabs, with focus requested on the first visible stream option.

S4. "4. Si el link no carga (marca error de reproduccion) o el usuario quiere regresar a seleccionar otro link presionando 'BACK' debe regresar a la ventana del capitulo y links. Actualmente esta accion cierra todo y manda al usuario a la ventana principal de strorrent." — a playback error or BACK from Strorrent series/movie playback returns to the episode/streams dialog instead of closing it to the main Strorrent catalog.

S5. "Movies: 1. Agregar un search para solo esta seccion" — MoviesScreen gets a section-scoped search field filtering its catalog.

S6. "Shows 2. Agregar un search para solo esta seccion" — ShowsScreen gets a section-scoped search field filtering its catalog.

S7. "prueba todo en la tablet p610, y al tener todo verificado al 100% , commit, push y release" — verify every S# on the connected SM-P610, then commit, push and publish a release.

## Tasks

- T1 (S1-S4) Strorrent focus rings, series/episodes/streams dialogs with synopsis, initial focus, back/error return, Cinemeta synopsis parsing — DONE inline.
- T2 (S5-S6) Section-scoped search in Movies and Shows — DONE inline.
- T3 (all) Full suite, assembleDebug — DONE inline (no runnable RED for Compose UI dialogs/focus; verified functionally on device).
- T4 (S7) On-device verification on SM-P610 for all behaviors — DONE inline.
- T5 (S7) Version bump v0.1.47, native review assess (medium/under_budget), commit, push, tag and release — DONE (`e00cfe6`, tag `v0.1.47`, workflow `51931149574` success).

## Log

L1: "Siguiente update:
- strorrent: 
  1. Tanto para movies como para series hay que aplicar el anillo de foco blanco como en xugar movies y shows.
 2. Al seleccionar una serie hay que mostrar la ventana de capitulos como se hace ya en 'shows' y 'xugar series', que se muestra la sinopsis de la serie con imagen.
 3. Al seleccionae un capitulo se abre una siguiente ventana que muestra la sinopsis del capitulo y los links disponibles como ya se muestran por tabs. Tambien el focus debe cargarse en la primera opcion que se muestre para empezar a navegar
 4. Si el link no carga (marca error de reproduccion) o el usuario quiere regresar a seleccionar otro link presionando 'BACK' debe regresar a la ventana del capitulo y links. Actualmente esta accion cierra todo y manda al usuario a la ventana principal de strorrent.

- Movies: 
 1. Agregar un search para solo esta seccion
- Shows
 2. Agregar un search para solo esta seccion"

L2: "prueba todo en la tablet p610, y al tener todo verificado al 100% , commit, push y release"

L3: Exploration handoff — `ui/theme/Theme.kt:50-67` canonical `tvFocusRing`/`tvDpadActivate`; `ui/screens/VodXugarScreen.kt:356-370,423-438` reference focus/search patterns; `ui/screens/VodAndContentScreens.kt:119-247,250-350,978-1033` MoviesScreen, ShowsScreen, SeriesDetailDialog; `ui/screens/StrorrentScreen.kt:69-441` single-dialog state (`meta`, `dialogMode`, `seriesEpisodes`, `streams`, `activeTab`), stream click clears `meta = null` and calls `playVodUrl`; `strorrent/StremioClient.kt:16-47,77-89,162-173,221-245` Cinemeta parsing (no synopsis parsed today).

L4: Implementation and device findings — `StremioMeta` gained `plot`/`backdrop`, `StremioEpisode` gained `description`, plus `StremioClient.details()` fallback. `TvPlayerViewModel.strorrentDialog` (MutableStateFlow<StrorrentDialogState>) holds dialog state because `MainActivity.kt:545-567` disposes section content during fullscreen playback; local state was lost on BACK/error. Device-verified on SM-P610: Movies search "Friendship" -> 1 result (needed `filteredMovies` as `remember` key in `groupedMovies`, same for Shows "Treadstone"); Strorrent movie/series cards and dialog items use canonical focus ring; series selection shows image + synopsis + season/episode rows; episode selection shows episode synopsis + addon tabs with first stream auto-focused; BACK from movie and series playback returns to the episode/links dialog with previous tab and focus. Fixed Kotlin interpolation bug `"$current.name"` -> `"${current.name}"` caught on device. Full `testDebugUnitTest` + `assembleDebug` pass, native assess medium/under_budget, final debug APK installed on P610.

L5: Released v0.1.47 (commit e00cfe6, Release workflow 51931149574 success, app-debug.apk published on GitHub Releases, pushed to origin/main).

L6: "findings del ultimo update: cuando abro una serie en strorrent y selecciono un episodio, la ventana se cierra y no muestra nada. prueba y soluciona en p610, commit , push y release al estar 100% probado y solucionado. ademas busca en github e interner la funcionalidad de skip intro de netflix y el play next episode tambien de netflix. si la encuentras implementala y pruebala. si queda probada y verificada al 100% commit, push y release. prueba solo en p610" — Root cause of the close/blank: Material3 AlertDialog's internal focus-loss dismissal cleared `meta` on fast episode selection, and onDismissRequest's BACK step-back was blocked by the dialog's own BackHandler; replaced with `Dialog` + `Surface` whose `onDismissRequest` ignores dismissals within 500ms of a panel transition and otherwise steps BACK (streams -> episodes -> catalog), plus clearing stale streams on episode switch. Research: Netflix about.netflix.com (server-provided intro markers, single-purpose one-click Skip Intro button, 'S' shortcut), IntroDB / api.introdb.app public segments API (intro/outro/recap timestamps by IMDb). Implemented Skip Intro button + 'S' shortcut in FullscreenPlayerOverlay, intro markers via StremioClient.introSegment() for Strorrent, 90s heuristic fallback for Shows/XuGar, verified on 'no_intro' flag. Play Next Episode (auto-advance + credits button) was already implemented and preserved. All verified on SM-P610 only, v0.1.48.
