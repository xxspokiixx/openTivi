# Anime: external scraper playback, search Back bug, Movies/Shows catalog style

Objective: make external anime servers resolve/play, fix keyboard Back while typing in anime search, and render anime catalog like Movies/Shows.
Reference: animeKingdom/KuroStream; branch `feat/ui-ux-overhaul-stremio` (after v0.7.0). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "resuelve lo de los scrapers externos. ademas un bug en el search de anime, al escribir y querer borrar con la tecla back del teclado se abre el player sin nada reproduciendo. tambien muestra el catalogo como se muestran en la seccion de Movies y Shows"
S2. External servers: improve StreamExtractor (JS redirects, packed JS unpack, iframe follow, multi-candidate extraction with verification, media tags/JSON fields, OK/YourUpload/Video hosts) and pass per-stream `Referer` headers to ExoPlayer and mpv (mpv via http-header-fields) so resolved streams play; protocol: AnimeViewModel -> AnimeScreen -> MainActivity `playVodUrl(headers)` -> PlayerController.playMedia(headers) -> ExoPlayer data source / MpvRxController.
S3. Search bug: anime search uses the same tracked text field style as Movies/Shows (`trackTextInput`) and intercepts Back while search is focused/active to clear query + hide keyboard, never opening the player.
S4. Catalog presentation matches Movies/Shows: `SectionSearchField` (debounced all-source search), `FocusableFilterChip` source/xtream chips, `rememberCatalogColumns()` fixed-column grid, `VodPosterCard` cards with title/subtitle/cover; search results grouped by source headers.
S5. Build/tests, QA P610 + Shield, commit/push/release v0.7.1 (versionCode 79), HANDOFF + Engram.

## Tasks
T1 (S2-S4): implement extractor/headers/back/catalog changes.
T2 (S5): verify on device, commit, release.

## Log
L1 (2027-01-01): request quoted in S1.
L2 (2027-01-01): Implemented headers in PlayerController (`playMedia/getOrCreatePlayer/buildExoPlayer(headers)`, activeHeaders preserved on retries/switchEngine), MpvRxController (`http-header-fields`), `playVodUrl(headers)` skipping local HLS proxy when headers present, AnimeViewModel playServer Referer header only (User-Agent omitted: contains comma and broke mpv header parsing -> HTTP 400), AnimeScreen/MainActivity signatures. Rewrote StreamExtractor extraction: JS location redirects, JS unescape, meta/video/source tags, quoted JSON/JS media candidates, base64 fields, packed p,a,c,k,e,d unpack, one-level iframe follow, candidate ordering/verification. Anime UI switched to SectionSearchField (debounced 550ms all-source search, trackTextInput), BackHandler clears query/hides keyboard, FocusableFilterChip chips, rememberCatalogColumns fixed grid with VodPosterCard and source-grouped search headers; made helper composables internal in VodAndContentScreens.
L3 (2027-01-01): QA P610 devDebug: fresh TioAnime episode (YouUpload server) resolved vidcache direct and played video+subtitles in mpvRx with Referer header (no HTTP 400); typing in search + Back hides keyboard without leaving Anime/opening player; catalog renders poster-card grid like Movies/Shows. Earlier dead/DRM servers (StreamSB parked domain, old YourUpload 404, Voe JS/adblock, Okru JS-only embed) still may not resolve.
