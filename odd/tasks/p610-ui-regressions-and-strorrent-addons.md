# P610 UI regressions and Strorrent addons

Objective: fix TV/Movies/Shows selection and catalog regressions plus Strorrent Real-Debrid/tabs/addons on all devices, verified primarily on Samsung SM-P610 tablet. Branch: main. Runner: `testDebugUnitTest` (JDK 21) + on-device ADB verification on R52RC08JS2E.

## Specs

S1. "en todos los dispositivos al abrir la app carga por default 'TV' con la categoria '24/7' como es de esperarse, pero despues de unos segundos quita todo y muestra no channels, unos segundos/minutos despues regresan los canales pero la categoria dice 'all channels' y no responde el boton de categorias. El search no encuentra nada. Las secciones 'Shows' y 'Movies' muestran los catalogos pero no abren nada de lo que se selecciona al igual de que si se muestran las categorias pero no se pueden seleccionar (se da click/tap y no se selecciona ni cambia el catalogo)"

S2. "Xugar Tv, Xugar Movies, Xugar Series, Strorrent si estan funcionando bien esos no ocupan que los toques para nada."

S3. "Agregue un api key de real debrid pero no se muestra en los resultados. los resultados de strorrent hay que mostrarlos por tabs de torrentio, real-debrid y spanish streams. Por cierto estoy viendo que no esta mostrando streams spanish streams y ademas agrega este otro https://stremio-addons.net/addons/enorozco (addon latam)"

S4. "Prueba todo en la tablet conectada samsung p610"

## Tasks

- T1 (S1, S4) — Fix frozen `session`/`prefs`/`playback`/`programsByChannelXmlId` in MainActivity `scoped` memoization; atomic sync transactions so channels never blank; keep default 'CANALES 24/7' selection when group IDs are recreated. Route: inline. Status: done.
- T2 (S1, S4) — Verify TV categories, Search, Movies/Shows category and item selection on P610. Route: inline. Status: done.
- T3 (S3, S4) — Fix Real-Debrid key usage, Spanish Streams streams, add per-addon tabs (Torrentio, Real-Debrid, Spanish Streams, Addon Latam/enorozco) and add the enorozco Latam addon. Route: inline. Status: done.
- T4 (S1-S4) — Full unit tests, build, release and install/verify on P610 (primary) and smoke-check other devices. Route: inline. Status: in progress.

## Log

L1 (verbatim): "en todos los dispositivos al abrir la app carga por default 'TV' con la categoria '24/7' como es de esperarse, pero despues de unos segundos quita todo y muestra no channels, unos segundos/minutos despues regresan los canales pero la categoria dice 'all channels' y no responde el boton de categorias. El search no encuentra nada. Las secciones 'Shows' y 'Movies' muestran los catalogos pero no abren nada de lo que se selecciona al igual de que si se muestran las categorias pero no se pueden seleccionar (se da click/tap y no se selecciona ni cambia el catalogo)

Xugar Tv, Xugar Movies, Xugar Series, Strorrent si estan funcionando bien esos no ocupan que los toques para nada.

Agregue un api key de real debrid pero no se muestra en los resultados. los resultados de strorrent hay que mostrarlos por tabs de torrentio, real-debrid y spanish streams. Por cierto estoy viendo que no esta mostrando streams spanish streams y ademas agrega este otro https://stremio-addons.net/addons/enorozco (addon latam)

Prueba todo en la tablet conectada samsung p610"

L2: Root cause of S1 found on P610 via uiautomator + code: `MainActivity.kt:573-577` memoized `uiState.excludingMihogar()` with keys limited to list references, omitting `uiState.session`, `uiState.prefs`, `uiState.playback`, `uiState.programsByChannelXmlId`. Every `sessionState` change (toggleGroupsPanel, selectGroup, VOD category/item selection, search) produced a new `uiState` with identical list references, so all screens receiving `scoped` got a frozen `session`. Tap coordinates verified working on nav rail and Watch button; group toggle button [111,244][301,316] did not open sidebar. Also `syncM3uPlaylist`/`syncXtreamPlaylist` delete and reinsert in separate DAO calls, exposing an empty 'No channels' intermediate state and recreating group IDs (stale `groupSelection` falls back to AllChannels). P610 crash-last.txt shows duplicate LazyColumn key `82fec2f121680636439bee10d32d814fcf5bdefe` (hex/hash-like).

L3: Root causes of S3 (Strorrent) from read-only exploration + live checks:
- `StrorrentScreen.kt:87-92` read `realdebrid_key` once via `remember`, so adding the key in Settings did not refresh streams.
- `StremioClient.kt:184-220` merged Spanish Streams and Torrentio into one flat list, sorted/truncated to 40 rows with `infoHash ?: title` keys; Torrentio flooded Spanish Streams out and identical infoHashes across addons caused duplicate-key crashes.
- `https://stremio-addons.net/addons/enorozco` resolves to Addon Latam manifest `https://addonlatam.duckdns.org/Gi-Ipl_szz0ltFgZvyLWfWjp/manifest.json` (verified live).

L4: Implemented fixes (v0.1.40):
- Added all non-list fields (`prefs`, `playback`, `session`, `programsByChannelXmlId`) to MainActivity `scoped` remember keys; re-pick default 'CANALES 24/7' by name when a sync recreates group IDs.
- Wrapped M3U/Xtream/MiHogar live sync delete+insert in `db.withTransaction` (single atomic Room invalidation, no empty intermediate state).
- `StremioAddon` enum (Torrentio, Real-Debrid, Spanish Streams, Addon Latam/enorozco) tags each `StremioStream`; all 4 addons fetched in parallel via `coroutineScope { async }`; RealDebrid error rows filtered; per-addon dedupe by infoHash/title; tabs UI with counts and unique index-based LazyColumn keys; `debridKey` re-read on every recomposition so Settings updates take effect.
- Added `StremioStreamParsingTest` (Robolectric) covering RD error filtering and infoHash dedupe.

L5: Verification on Samsung SM-P610 (R52RC08JS2E):
- TV default 'CANALES 24/7' survives sync; no 'No channels' blanking; groups sidebar opens and selecting 'CANALES 24/7 USA' changes list to 188 channels.
- Search 'ALF' returns 9 results; Movies category selection changes catalog and card tap opens details; Shows category selection changes catalog and series tap opens episodes.
- Strorrent 'Dune: Part Two' streams show tabs Torrentio (471), Real-Debrid (0 without key / 13 with a test key), Spanish Streams (29), Addon Latam (9); Spanish Streams and Addon Latam tabs display Latino streams; test key removed afterwards.
- Full `testDebugUnitTest` (26 tests) + `assembleDebug` + `assembleDevDebug` pass with JDK 21.
