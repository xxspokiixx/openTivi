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

- T1 [S1] Xtream VOD client/parser + JVM RED tests. Route: inline.
- T2 [S1] Room v9 vod_items + VodRepository + migration/schema tests. Route: inline.
- T3 [S3] IMDb suggestion + optional OMDb metadata parser, Settings key, pure tests.
  Route: inline.
- T4 [S2] TV Movies/TV shows sections + poster rows + detail screen. Route: inline.
- T5 [S4] Fake-server fixtures, device verification, docs + mirror. Route: inline.
