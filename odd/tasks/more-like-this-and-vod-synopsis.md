# More like this on all VOD detail dialogs + missing synopsis for Xtream Movies/Shows/episodes

Objective: add a "More like this" row to the description window of XuGar Movies, XuGar Series, Shows, Movies and Strorrent; and show description/synopsis for movies, series and episodes in the Xtream Movies and Shows sections.
Branch: `feat/ui-ux-overhaul-stremio` (after `0cdef56`, v0.4.9). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "en xugar movies, xugar series, shows, movies y strorrent agregar un 'more like this' en la ventana de descripcion.
- en movies y shows falta agregar descripcion y sinopsis de la pelicula o serie y capitulo

Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
S2. XuGar Movies/Series detail dialog includes a "More like this" horizontal row of same-type items from the same category (excluding the current title and other seasons of the same series); selecting one switches the dialog to that item.
S3. Movies/Shows detail dialogs include a "More like this" row from the same playlist+category (excluding itself); selecting one switches the detail dialog to that movie/series.
S4. Strorrent description dialog (movie/series/episode view) includes a "More like this" row drawn from the catalogs containing the current title (same type, excluding itself); selecting one opens its detail dialog.
S5. Movies section: opening a movie fetches Xtream `get_vod_info` when synopsis/genre/year/duration is missing, updates the movies row and shows the full plot/synopsis plus metadata in the detail dialog.
S6. Shows section: opening a series fetches Xtream `get_series_info` to fill series plot/genre/cast/year/rating when missing and stores/updates episode plot and duration; episode rows in the series dialog show the episode synopsis.
S7. Existing behavior preserved: unit tests green, existing dialogs/focus work, commit/push/release and HANDOFF update.

## Tasks
T1 (S5/S6): XtreamApiClient `fetchVodInfo` + series/episode info DTO parsing + parse helpers; unit tests.
T2 (S5/S6): DAO update methods + PlaylistRepository `loadMovieDetails` / `loadSeriesDetails` (cache to DB, preserve episode progress/ids) + ViewModel inspectMovie/inspectSeries.
T3 (S2/S3/S4/S6): UI: similar rows and helpers for XuGar, Movies/Shows dialogs, Strorrent dialog; episode synopsis in SeriesDetailDialog; strings EN/ES; unit tests for similar helpers.
T4 (S1): build devDebug, QA on P610 + Shield (Movies/Shows synopsis + episodes + More like this; XuGar Movies/Series; Strorrent), release v0.5.0 (versionCode 73), CHANGELOG/HANDOFF.

## Log
L1 (2027-01-01): "en xugar movies, xugar series, shows, movies y strorrent agregar un 'more like this' en la ventana de descripcion.
- en movies y shows falta agregar descripcion y sinopsis de la pelicula o serie y capitulo

Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
L2 (2027-01-01): Implemented:
- Xtream: `XtreamApiClient.fetchVodInfo` (get_vod_info: plot/description, title/o_name, genre, cast, director, year, duration, rating, trailer, image) + extended `get_series_info` DTOs (series info + episode info plot/overview/description/duration); `PlaylistRepository.loadMovieDetails` and `loadSeriesDetails` fetch on demand, cache into DB (`updateMovieDetails`, `updateSeriesDetails`, `insertEpisode`/`updateEpisode` preserving progress/ids), fallback to Cinemeta synopsis using title/o_name/year (also episode fallback); ViewModel `inspectMovie`/`inspectSeries` update the dialog when the fetch returns.
- More like this: `VodSimilar.kt` helpers (`similarMovies`/`similarSeries` same playlist+category, `similarXugar` same type/category collapsing series seasons, `similarStremio` same-type items from catalogs containing the title/search fallback). Rows added to Movie/Series detail dialogs (scrollable, heightIn 460dp), XuGar Movies/Series AlertDialog (verticalScroll, compact cards), Strorrent meta dialog (both episodes and streams views), with EN/ES `more_like_this` string.
- Shows episode rows now show episode synopsis (from provider info/Cinemeta fallback).
L3 (2027-01-01): QA on P610 + Shield (devDebug builds):
- Movies: provider plot/synopsis shows (e.g. Otro viernes de Locos, Buitres, Weapons); Juego sucio (provider description empty) gets Cinemeta fallback synopsis from title/o_name "Play Dirty" (verified on P610: "A ruthless thief and his expert crew stumble onto the heist of a lifetime."); More like this row switches dialogs on both devices.
- Shows: series synopsis, episode synopses (e.g. Treadstone E1/E7, Paralelos desconocidos S01E01/02, La Busqueda S01E01/02), seasons, More like this row; dialog scrolls with D-pad on both.
- Xugar Movies dialog shows plot + compact More like this; Strorrent dialog (King -> Irandu Vaanam) show plot + More like this and clicking a similar opens its detail.
- Unit tests: `XtreamApiClientTest` (vod/series parsing + duration/year), `VodSimilarTest` green.
L4 (2027-01-01): User report: "en strorrent no se alcanzan a ver los links con la seccion de more like this donde esta, acomodalo para que los links se vean bien y ademas se muestre la seccion". Fixed in `StrorrentScreen.kt` (see `odd/tasks/justplayer-engine.md`): compact inline More like this row, dialog 0.92 height both modes, 56dp episodes backdrop; links and episodes show with room on Shield + P610.
