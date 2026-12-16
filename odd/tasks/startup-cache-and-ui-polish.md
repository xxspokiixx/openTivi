# Startup cache, Strorrent loading and header polish
Branch: fix/startup-cache-ui (from main at 88c0020 / v0.1.17). Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug` with JDK 21.

## Specs

S1. "Cuando abramos la app para dar una sensacion de carga rapida, que queden en cache los canales e imagenes de las secciones y de fondo corra el update de listas y vod." — cached channels and section images must be shown immediately at open; playlist and VOD updates must run in the background.

S2. "cuando seleccionemos un torrent para reproducir desde Strorrent, agrega una animacion de loading en lo que carga o inicia el torrent (si marca true o false a iniciar) pq da la sensacion de que no se dio click o no funciona." — selecting a Strorrent stream must show a visible loading animation while the torrent resolves/starts, and clear it on success or failure.

S3. "Verifica que tanto movies como shows y TV y EPG se cargan al abrir la app ." — movies, shows, TV channels and EPG data must be loaded when the app opens.

S4. "La barra con fondo gris en TV y Xugar TV, donde esta el boton de categorias, Group options, y fecha, reducela apenas 5 pixeles por encima y por abajo de estos elementos, es mucho espacio desperdiciado, sobre todo en celular y tablet" — reduce the grey header bar in TV and Xugar TV by ~5dp above and below the categories/Group options/date elements.

## Tasks

- T1 (S1) startup cache and background list/VOD refresh — DONE. Channels/movies/series already arrive through reactive Room flows; added a bounded Coil prefetch (64 distinct logos/posters) after `playlistsLoaded` and a 2 s-delayed background `playlistRepo.updateAllPlaylists()` on `Dispatchers.IO` with failure logging.
- T2 (S2) Strorrent loading animation — DONE. Added `isResolving` state, a visible `CircularProgressIndicator` + "Starting torrent..." row at the top of the Strorrent screen, and set/clear in the stream click's `try/finally` so it covers `TorrentStreamBridge.resolve` on success and failure.
- T3 (S3) verify movies/shows/TV/EPG — DONE at code level. All four are fields of `TvPlayerScreenState` fed by the `combine` of `coreDataFlow`, `vodDataFlow` and `epgProgramsFlow` in `TvPlayerViewModel.kt:215-274`; screens read those fields directly. Fresh installs with no Xtream playlist or EPG sources remain empty by design (content availability, not a load failure).
- T4 (S4) header spacing — DONE. `TvGuideScreen.kt:348` vertical padding 6.dp → 1.dp; `MiHogarScreen` reuses `TvGuideScreen`, so Xugar TV gets the same reduction.
- T5 (all) verification — DONE locally: `testDebugUnitTest` and `assembleDebug` pass with JDK 21. On-device verification by the user.
- T6 (all) work-unit commits — DONE in local commit `85e29a9` on `fix/startup-cache-ui`. No push or release requested for this task.

Risk: item 6 (visual spacing and startup timing cannot be fully covered by local unit tests).

## Log

L1: User feedback verbatim above, delivered after v0.1.17 release.

L2: Prior `odd/tasks/strorrent.md` and `mihogar-catalog.md` already contain 12 h catalog cache and in-memory Xugar list decisions; reuse them instead of reimplementing.

L3: Repository at main / v0.1.17 with clean working tree when this task started.

L4: Exploration handoff — `TvPlayerViewModel.kt:215-274` combines core/vod/activity Room flows into `uiState` (`stateIn WhileSubscribed 5s`); channels/catalogs are reactive, not a synchronous first-frame read. No custom Coil ImageLoader or preload existed; 12h disk catalog cache (`StremioClient.kt:106-146`) and in-memory Xugar VOD cache (`VodXugarScreen.kt:76-100`) already exist and were not duplicated. `updateAllPlaylists()` was not called at startup. Strorrent `loading` covered only stream lookup, not torrent resolution, and the status text lived inside a dialog already dismissed by `meta = null`. Grey toolbar is `TvGuideScreen.kt:344-348` with `vertical = 6.dp`; `MiHogarScreen.kt:89-94` reuses it.

L5: Compile iteration — added missing `Modifier.size` import in StrorrentScreen; `testDebugUnitTest` + `assembleDebug` BUILD SUCCESSFUL with JDK 21. No remote connection made.
