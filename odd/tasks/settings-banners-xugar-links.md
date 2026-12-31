# Settings update banners, Mi Hogar -> Xugar rename and Stremio vs Strorrent link comparison

Objective: show update banners for manual playlist/EPG updates in Settings, rename the Mi Hogar list to Xugar everywhere visible, and compare link results between Stremio and Strorrent for a movie and a series (fix the cause if any). Then commit, push and release.
Branch: `feat/ui-ux-overhaul-stremio` (after `66ff018`). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`).

## Specs
S1. Quote: "1. en Settings>Playlists: al hacer 'Update all playlists' o 1 por 1 , mostremos el banner como el que mostramos al abrir la app de 'Updating playlists and catalogs' (ingles) 'Actualizando listas y catalogos' (espanol)."
S2. Quote: "2. en Settings>EPG: al hacer 'Update EPG' mostremos un banner que diga 'Updating EPG...' (ingles) y 'Actualizando EPG...' (espanol)."
S3. Quote: "3. La lista 'Mi Hogar' cambiale el nombre a 'Xugar' , y reemplaza en todas las partes visibles que mostremos 'Mi Hogar' por 'Xugar'"
S4. Quote: "4. Haz una comparacion de resultados de links con una serie y una pelicula entre stremio y strorrent, encuentra por que en stremio se ven muchisimos mas links que en strorrent, si hay algo que resolver aplicalo, si es normal explicame por que?."
S5. Quote: "Al cubrir todo al 100% , commit, push y release." QA only on P610 and SHIELD.

## Tasks
T1 (S1): manual playlist updates (`updateAllPlaylists`, `updatePlaylist`) show the bottom-right catalog banner while running (same text as startup) and "Update complete!" for 3 s on success, hiding on failure. DONE.
T2 (S2): `updateAllEpg` shows a persistent banner "Updating EPG..." / "Actualizando EPG..." while running, hidden when finished. DONE.
T3 (S3): rename the seeded/visible Mihogar playlist to "Xugar" and migrate the existing stored playlist name; keep legacy detection for old name; update visible occurrences/tests. DONE.
T4 (S4): compare stream counts for a movie and a series episode between Stremio-style Torrentio and Strorrent configs, fix the root cause found, document evidence. DONE.
T5 (S5): tests, build, QA on P610 + Shield, bump version, commit, push, tag and publish release; update HANDOFF.MD. DONE (evidence in L2).

## Log
L1 (2026-12-31): "tarea nueva:
1. en Settings>Playlists: al hacer 'Update all playlists' o 1 por 1 , mostremos el banner como el que mostramos al abrir la app de 'Updating playlists and catalogs' (ingles) 'Actualizando listas y catalogos' (espanol).
2. en Settings>EPG: al hacer 'Update EPG' mostremos un banner que diga 'Updating EPG...' (ingles) y 'Actualizando EPG...' (espanol).
3. La lista 'Mi Hogar' cambiale el nombre a 'Xugar' , y reemplaza en todas las partes visibles que mostremos 'Mi Hogar' por 'Xugar'
4. Haz una comparacion de resultados de links con una serie y una pelicula entre stremio y strorrent, encuentra por que en stremio se ven muchisimos mas links que en strorrent, si hay algo que resolver aplicalo, si es normal explicame por que?.

Al cubrir todo al 100% , commit, push y release. 

Todas tus pruebas las puedes hacer en p610 y nvidia shield"
L2 (2026-12-31): Implementation + QA:
- Banners: `StartupUpdateBanner` adds `PLAYLISTS_UPDATING` and `EPG_UPDATING`. `updateAllPlaylists`/`updatePlaylist` show PLAYLISTS_UPDATING until completion then COMPLETE 3 s (null on failure); `updateAllEpg` shows EPG_UPDATING until completion then hides. New string `epg_update_in_progress` EN "Updating EPG..." / ES "Actualizando EPG..."; MainActivity maps it. P610: single playlist update showed "Updating playlists and catalogs..." in the bottom-right banner; EPG update showed "Updating EPG..." (persisted across screens) and disappeared when finished. Shield: "Update all playlists" showed "Updating playlists and catalogs..." and "Update EPG" showed "Updating EPG..."; both cleared at the end.
- Rename: `MIHOGAR_PLAYLIST_NAME = "Xugar"` with legacy "Mi Hogar" still recognized by `isMihogarPlaylist`; `ensureMiHogarPlaylist` migrates an existing stored row name to "Xugar". P610 and Shield Settings > Playlists now list "Xugar" (MIHOGAR, 13186 ch) instead of "Mi Hogar"; nav/strings already used "XuGar TV".
- Link comparison (movie The Batman tt1877830; series The Last of Us S01E01 tt3581920:1:1; same P610 Real-Debrid key): Torrentio raw default = 500 / 439 streams (Strorrent Torrentio tab after language+dedupe = 489 / 431); Torrentio + `realdebrid=KEY` without limit = 226 / 194; Strorrent Real-Debrid tab config `limit=3|realdebrid=KEY` = 17 / 16; Comet (ours) = 162 / 68; Jackettio (ours, maxTorrents=8) = 8 / 8; LatinoBox = 30 / 9. Root cause: `limit=3` in `StremioClient.streamBaseFor(REAL_DEBRID)` caps Torrentio debrid results per provider/resolution (~10x fewer links), and `StrorrentScreen.visibleStreams` had `.take(60)` hiding extra results. Fixed by removing `limit=3` and the `.take(60)` cap. P610 UI after fix: The Batman -> Torrentio (489), Real-Debrid (224), Comet (75), LatinoBox (29), Spanish Streams (15), Addon Latam (13), Jackettio (8). Residual difference vs Stremio raw counts: our language filter drops ~2% non ES/EN/multi streams and dedupe collapses duplicate hashes, which is intentional.
- Tests: `VodSubtitlesAndAddonsTest` (Torrentio debrid base URL without limit), `StremioStreamParsingTest`, `ZappingSectionScopeTest`, `CatalogSnapshotStoreTest` green; `assembleDevDebug` installed on P610 + Shield.

