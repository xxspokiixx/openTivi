# Anime section (KuroStream sources + Xtream tab + all-source search)

Objective: add an Anime section after Shows (before Recordings) matching KurStream/animeKingdom: source tabs, Xtream "Experimental" tab renamed to the user's Xtream playlist name (hidden when no Xtream), and search across all anime sources.
Source reference: `C:\Users\xxspokiixx\Documents\GitHub\animeKingdom`. Branch: `feat/ui-ux-overhaul-stremio` (after v0.6.2). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "agrega una nueva seccion despues de Shows y antes de Recordings que se llamara 'Anime'. Esta seccion sera iguala la de anime de la app kurstream (C:\Users\xxspokiixx\Documents\GitHub\animeKingdom) se muestren los tabs de los sources de anime como en kurostream, solo el tab 'Experimental' cambiara el nombre al nombre que el usuario le haya puesto a su xtream , si el usuario no usa xtream no se mostrara.\nel search buscara en todos los sources de la seccion anime (actualmente en kurostream busca en el source seleccionado)"
S2. New `MainSection.ANIME` nav entry labeled `Anime` between `Shows` and `Recordings`, with `AnimeScreen` (source tabs, Xiream Live/Movies/Series sub-tabs, feed grid with load more, search field, detail dialog with synopsis/episodes/servers, playback through openTivi player).
S3. Sources match KuroStream anime tabs order: AnimeFLV, TioAnime, JKAnime; the Xtream source (`AnimeSource.EXPERIMENTAL`) is appended only when the user has an enabled XTREAM playlist in openTivi, and its tab label is that playlist's name instead of "Experimental".
S4. Search queries every available anime source (including Xtream when present), merges/distincts results and labels the result count; it does not restrict to the selected source.
S5. Port scrapers (TioAnime, JKAnime, AnimeFLV), HttpClientProvider/WebViewFetcher, StreamExtractor, XtreamClient (adapted to openTivi Room Xtream playlist credentials), models/source enum; Xtream direct stream URLs reuse openTivi playlist credentials. Playback opens via `TvPlayerViewModel.playVodUrl`.
S6. Build, unit tests (`AnimeSourceTest`), QA P610 + Shield, commit/push/release v0.7.0 (versionCode 78), HANDOFF + Engram.

## Tasks
T1 (S3-S5): port scrapers/extractor/models/repository + AnimeViewModel + AnimeScreen + nav/MainActivity wiring + deps/strings.
T2 (S6): tests, QA, release.

## Log
L1 (2027-01-01): request quoted in S1.
L2 (2027-01-01): Ported `model/CatalogModels.kt`, `AnimeSource`/`AnimeXtreamCredentials`, `data/remote` `HttpClientProvider`, `WebViewFetcher`, `StreamExtractor`, `TioAnimeScraper`, `JkAnimeScraper`, `AnimeFlvScraper`, `XtreamClient` (credentials from openTivi's first enabled XTREAM playlist via `AnimeXtreamRuntime`), `AnimeRepository` (feed/filters/searchAll parallel/detail/servers/direct resolve), `AnimeViewModel` (sources, xtream label, categories, feed/loadMore, searchAll, detail/episodes/servers/play), `AnimeScreen` TV UI, `MainSection.ANIME` nav rail item between Shows and Recordings, MainActivity dispatch via `viewModel()` + `playVodUrl`; deps jsoup 1.24.1 + kotlinx-serialization-json 1.10.0; strings EN/ES (ASCII).
L3 (2027-01-01): QA P610: Anime nav visible between Shows and Recordings; tabs AnimeFLV/TioAnime/JKAnime/Provider (Xtream playlist name), Xtream tab shows Live/Movies/Series and Provider items; search "naruto" returned "Search results from all sources (39)"; detail Naruto (TioAnime) shows synopsis/episodes/servers (StreamSB/Amus/Okru/Mepu/YourUpload). Server direct resolution failed for StreamSB/Okru/YourUpload on that episode (host protection/extraction), so playback not verified for Tio servers.
L4 (2027-01-01): QA Shield: release/debug install and app launch clean; nav rail scrolls to Anime (same compose screen). New unit test `AnimeSourceTest`.
