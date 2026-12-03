# Feature: VOD (movies & series) with IMDb metadata (user request 2026-12-03)

Objective: add the TiviMate-style VOD screen from reference `3.webp` using the user's real
Xtream account, with movie/series metadata from IMDb. Branch: main (repo convention) ·
Delivery: work-unit commits · Runner: Gradle + device SM-P610 via adb.

User quote: "la cuenta xtream si tiene datos VOD tanto peliculas como series, puedes usar
esas para la pantalla VOD y la informacion de las peliculas y series sacarlas de imdb".
The user explicitly authorizes reading their Xtream account for this feature. Do not store
or print the account credentials in repo files or logs.

Verified from the real panel (read-only, 2026-12-03): 45 VOD categories, 22,674 movies,
13 series categories, 2,666 series. Actions: `get_vod_categories`, `get_vod_streams`,
`get_series_categories`, `get_series` (NOT get_series_streams), `get_vod_info`,
`get_series_info`. Movie streams: stream_id, title, year, stream_icon, rating, category_id,
container_extension. Series streams additionally include plot, cast, director, genre,
backdrop_path, cover.

Metadata sources (verified live): IMDb public suggestion endpoint
`https://v2.sg.media-imdb.com/suggestion/<first-letter>/<title>.json` (poster, year, cast,
imdbID — no key), and OMDb `https://www.omdbapi.com/?t=...&y=...&apikey=...` for plot,
director and IMDb rating when the user supplies a free API key in Settings. Both are
third-party/public endpoints; no official IMDb API key is presumed.

## Specs

- S1: VOD catalog is fetched from the active Xtream panel and cached locally (Room), with
  movies and series separated and grouped by the panel's categories.
- S2: TV sidebar gains "Movies" and "TV shows" sections; each shows poster rows grouped
  by category in the style of `3.webp`; selecting an item opens a detail screen with
  backdrop, title, year, genre, plot, cast and a Play action.
- S3: IMDb metadata enriches each detail (poster/backdrop, year, cast, imdbID; plot/rating
  via OMDb when a key is set). Missing metadata never blocks playback.
- S4: device verification against the real account + screenshots compared with `3.webp`.

## Tasks

- T1 [S1] DONE — 37684c2 (Xtream VOD client/parser + JVM RED tests). Route: inline.
- T2 [S1] DONE — 41fee0c (Room v9 vod_items + VodRepository + migration/schema tests). Route: inline.
- T3 [S3] DONE — d938028 (IMDb suggestion + optional OMDb metadata parser, Settings key, pure tests). Route: inline.
- T4 [S2] DONE — 10e94aa (TV Movies/TV shows sections + poster rows + detail screen). Route: inline.
- T5 [S4] DONE — 6cd2b90 (device verification + episode-id playback fix + docs/mirror). Route: inline.
- T6 [S2] DONE — series seasons/episodes: SeriesInfoParser (RED test), VodRepository.seriesInfo/episodeUrl, TV detail season tabs + episode list. Route: inline.
- T7 [S2] DONE — episode carousel per reference 5.jpg (image + synopsis + badge + date) and live TV Guide/History cards per 4.jpeg (logged in odd/tasks/ui-polish.md L5). Route: inline.

## Log

- L1: "la cuenta xtream si tiene datos VOD tanto peliculas como series, puedes usar esas para la pantalla VOD y la informacion de las peliculas y series sacarlas de imdb".
- 2026-12-03: S1 verified against real panel: 45 VOD categories / 22,674 movies, 13 series categories / 2,666 series. Device catalog sync loaded 25,336 movies and 2,666 series into Room v9.
- 2026-12-03: S2/S3 device-verified on SM-P610: Movies and TV shows sidebar sections, poster rows grouped by category, detail screen with panel backdrop/plot/cast/director plus IMDb IDs (Alita tt0437086, Avatar tt0417299) and PLAY action.
- 2026-12-03: Bug found on device — series PLAY failed on all engines. Root cause: Xtream panel resolves episodes by concrete episode id from get_series_info; series_id/season/episode URL returned 404. Fix: SeriesEpisodeResolver (RED test greens) + seriesUrl(episodeId) in XtreamClient + detail reset on section change. Verified: Avatar S01E01 plays (206 video/mp4, watermark visible, progress advancing).
- Checks: :core:testDebugUnitTest and :app-tv:compileDebugKotlin BUILD SUCCESSFUL; :app-tv:installDebug reinstalled on device; screenshots compared with 3.webp reference (TiviMate-style rows) — layout matches.
- 2026-12-03: T6 device-verified — Avatar detail shows seasons [1]/2/3 with E1..E20 rows; tapping E3 plays that exact episode (episode id URL). Panel "season 0" has no episodes array, so UI lists only seasons with episodes and opens season 1.
- Risk: none (VOD-only code paths; no existing playback behavior changed).
