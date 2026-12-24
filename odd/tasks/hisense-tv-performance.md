# Hisense TV performance investigation and fixes

Objective: make openTivi fast and stable on the weakest device (Hisense SmartTV_4K_FFM, armeabi-v7a, 1.8 GB RAM), matching TiviMate / MiHogarTV / Xuper. Branch: main. Runner: `testDebugUnitTest` (JDK 21) + on-device verification via ADB on 192.168.100.16:5555.

## Specs

S1. "tarea nueva, quiero que investigues e implementes mejoras conforme a los resultados de la investigacion, por que en la hisense tv nuestra app es tan lenta a diferencia de tivimate, mihogartv o xuper que son rapidas y estables. tomate tu tiempo para investigar y encontrar soluciones aplicables, prueba principalmente en hisense tv que es el dispositivo mas 'debil' de los 4 que hemos estado usando (siguen de menor a mayor, tablet p610, nvidia shield y nubia z70)"

S2. Measured performance must be compared against TiviMate (`ar.tvplayer.tv`), MiHogarTV (`com.aistudio.kurostream.mwxkqt`) and Xuper (`com.xuper.netxxus`) on the Hisense TV, and fixes verified primarily on the Hisense TV, then smoke-checked on P610, Shield and Nubia Z70.

## Tasks

- T1 (S1, S2) — Investigate: baseline cold start, PSS/Dalvik RAM, Choreographer/JIT logs vs the 3 reference apps; room row counts; map hot paths. Route: inline + read-only explorer. Status: done.
- T2 (S1) — Decouple high-frequency playback progress from global `uiState` so 500 ms/MPV position updates do not recompute the EPG `groupBy` or recompose the whole screen tree. Route: inline. Status: done.
- T3 (S1) — Cache `excludingMihogar()` and EPG `groupBy` by input reference to eliminate repeated full-list copies. Route: inline. Status: done.
- T4 (S1) — Bound Coil memory cache on low-RAM devices via `ImageLoaderFactory`. Route: inline. Status: done.
- T5 (S1) — Root cause of the 6.2 s cold start and 3 s navigation freezes: non-debuggable APK (ART AOT) + targeted `syncMihogarLive` query/batch writes + low-RAM EPG window and full-sync throttle. Route: inline. Status: done.
- T6 (S1, S2) — Unit tests, build, release and on-device verification/benchmark on Hisense + smoke on the other 3 devices. Route: inline. Status: done.
- T7 (S1) — Skipped-items follow-up: confirm ART dexopt status via `dumpsys package` and add debuggable `devDebug` variant to keep `run-as` available without regressing the shipped AOT build. Route: inline. Status: done.

## Log

L1 (verbatim): "tarea nueva, quiero que investigues e implementes mejoras conforme a los resultados de la investigacion, por que en la hisense tv nuestra app es tan lenta a diferencia de tivimate, mihogartv o xuper que son rapidas y estables. tomate tu tiempo para investigar y encontrar soluciones aplicables, prueba principalmente en hisense tv que es el dispositivo mas 'debil' de los 4 que hemos estado usando (siguen de menor a mayor, tablet p610, nvidia shield y nubia z70)"

L2: Investigation evidence (2026-12-23):
- Hisense DB `/data/data/com.aistudio.tvplayer.k7m2vx/databases/TvPlayer.db` = 50 MB; 16,482 channels, 206,343 total EPG programs, 129,389 programs inside the 3-day EPG window, 22,737 movies, 2,723 series.
- `TvPlayerViewModel.kt:254-284`: global `uiState` combines `playerController.uiState`; `vodEpg.programs.groupBy { it.xmltvChannelId }` (129k rows) runs on every emission.
- `PlayerController.kt:618-646`: `positionMs` ticker updates `_uiState` every 500 ms while ExoPlayer plays; `MpvRxController.snapshot` emits position updates into `_uiState` too (`PlayerController.kt:120-138`).
- `MainActivity.kt:573,577`: `uiState.excludingMihogar()` runs twice per recomposition, each doing 13 full-list filters/copies (`SectionScoping.kt:6-25`).
- `PlaylistRepository.kt:50-52`: `channels` combines 10 `observeChunk(2000, i*2000)` Flows with `flatMap + distinctBy`; `TvPlayerViewModel.kt:335-341` calls `updateAllPlaylists()` on every launch.
- No custom Coil `ImageLoader`: default memory cache is 25% of heap with `android:largeHeap="true"` (`AndroidManifest.xml:38`).
- Initial PSS sample: openTivi 124,472 KB (Dalvik 19,959 KB), TiviMate 76,104 KB (13,182 KB), MiHogar/Kuro 110,082 KB (10,131 KB).

L3: Root cause (2026-12-23): `dumpsys package` showed openTivi was the ONLY app with `DEBUGGABLE` flag; TiviMate, MiHogarTV and Xuper are non-debuggable. ART installs debuggable apps without AOT and JIT-compiles hot methods at runtime. Logcat on Hisense TV showed `JIT allocated 51KB / Compiler allocated 8163KB to compile kotlin.Unit com.example.ui.screens.TvGuideScreen...`, `Choreographer: Skipped 174 frames`, `OpenGLRenderer: Davey! duration=3616ms` during first draw and navigation. Also `syncMihogarLive()` loaded all 16k channels via `channelDao().getAll()` and ran ~900 single-row inserts/updates, twice per launch.

L4: Implemented fixes (v0.1.39):
- `PlayerController.progress` StateFlow decoupled from `uiState`; 500 ms ExoPlayer ticker and MPV position snapshots no longer invalidate global `uiState`; `FullscreenPlayerOverlay` collects `progress` locally.
- `TvPlayerViewModel` caches `programsByChannelXmlId` by list reference; `MainActivity` remembers `excludingMihogar()`.
- `OpenTiviApplication` (`ImageLoaderFactory`) caps Coil memory cache at 8 MB on <2 GB devices.
- Low-RAM adaptive behavior: 24 h EPG window (59k rows vs 131k), 12 h full playlist sync throttle with manual refresh still available, MiHogar live licenses still refresh every launch.
- `syncMihogarLive` uses targeted `getTitanByPlaylist` + batch `insertAll`/`updateAll`; removed duplicate sync per launch.
- **Key fix**: `debug { isDebuggable = false }` with the same `debugConfig` signing key so ART AOT-compiles the shipped APK.

L5: Verification on Hisense SmartTV_4K_FFM (192.168.100.16:5555):
- Cold start: 6,191 ms -> **1,565 ms** (TiviMate 2,459 ms, MiHogarTV 2,124 ms).
- JIT/Compiler allocated logs: eliminated; 12 DPAD navigation events produced **0 skipped frames / 0 slow draws** (previously 144-174 skipped frames and 2.9-3.9 s Davey draws).
- PSS after settle: 154,669 KB -> 105,604 KB (-32%); during playback 95-118 MB, Dalvik 27-57 MB, no ANR/OOM.
- Full `testDebugUnitTest` + `assembleDebug` pass with JDK 21.
- Merged b767ad1 to main, tag `v0.1.39` released (workflow 51408086915 success, app-debug.apk 111 MB), installed v0.1.39 on all 4 devices.

L6: Follow-up on skipped items (2026-12-23):
- ART dexopt check via `dumpsys package`: TiviMate and MiHogarTV show `[status=speed-profile] [reason=bg-dexopt]`; openTivi shows `[status=verify] [reason=install]` with `Compiler stats: base.apk - 16157` methods. `cmd package compile -m speed-profile` succeeds but does not immediately change status (bg-dexopt runs when idle). Runtime JIT/Compiler allocation logs and navigation freezes are gone regardless.
- Added `devDebug` buildType (`initWith(debug)`, `isDebuggable = true`, same package and debugConfig signature) so `run-as` works for local inspection/debugging while `assembleDebug` remains non-debuggable. Verified on SM-P610: `devDebug` shows `DEBUGGABLE` and `run-as ... ls files` works; reinstalling `app-debug.apk` removes `DEBUGGABLE` cleanly. Committed d7c1d13 on main (no new release needed since shipped runtime is identical to v0.1.39).
- Tried deferring VOD/EPG Flow emissions with `onStart { emit(emptyList()) }` on low-RAM to shave the remaining ~1 s first draw, but it broke the synchronous Robolectric `MultiviewMpvAndAutoTest` harness; reverted rather than weaken tests.
