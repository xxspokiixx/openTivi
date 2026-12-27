# UI/UX overhaul + Stremio-inspired playback and storage
Branch: feat/ui-ux-overhaul-stremio (created from main). Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug assembleDevDebug` with JDK 21. Delivery strategy: ask-on-risk.

## Specs

S1. "primero aplica todas las mejoras de ui ux que sugieres." — Implement every finding in `docs/UI_UX_AUDIT.md` (P0/P1/P2/P3) across Android TV, phone and tablet: canonical focus/DPAD, responsive WindowSizeClass/form-factor provider, semantics/accessibility/reduced motion, in-app localization, contrast tokens, navigation/back stack, performance, loading/error feedback, settings/search improvements.

S2. "despues, probe en la hisense, la serie lord of the rings, spanish streams y tarda muchisimo en empezar la rwproduccion y la navegacion se pone lentisima. podemos debuggear eso?" — Reproduce and fix slow start and sluggish navigation on Hisense SmartTV 4K FFM (armeabi-v7a, 1.8GB RAM) when playing The Lord of the Rings: The Rings of Power S1E1 from Spanish Streams.

S3. "este es el repo de stremio https://github.com/Stremio, revisalo para que adoptemos la navegacion de torrents, de episodios, peliculas , del player, como maneja el storage en equipos debiles como la hisense, como muestra cuando esta intentando reproducir." — Adopt applicable Stremio patterns: stream ranking/labels, addon grouping, weak-device torrent swarm/cache policies, buffering progress overlay (capped heuristic + peers/speed/MB), structured error layer, next-episode/intro/outro popups.

S4. "el reproductor de stremio funcionaria mejor que exoplayer o mpv? agregalo para mejorar la reproduccion." — Evaluate Stremio's player engine against ExoPlayer/mpv from primary sources and act on the conclusion (do not add a redundant engine if Stremio uses ExoPlayer/Media3 + mpv).

S5. "compara toda nuestra app en general y agrega todas las mejoras que encuentres." — Cross-app comparison and additional improvements discovered during implementation/device verification.

## Tasks

- T1 (S1 P0) Canonical focus/DPAD helpers and migration, responsive form-factor provider + phone/tablet/TV layouts, accessibility semantics + reduced motion, localization switcher + string migration — inline, done.
- T2 (S1 P1-P3) Contrast/theme tokens, navigation/back stack, performance, loading/error feedback, Settings two-pane/search, recording delete confirmation — inline, done.
- T3 (S2-S5) Stremio-inspired stream ranking, torrent progress + storage/bandwidth policies + MP4 moov handling, buffering overlay, structured errors — inline, done.
- T4 (all) Unit tests (41 passed), assembleDebug + assembleDevDebug, native review assess, on-device verification on Hisense and P610 — inline, done.
- T5 (all) Work-unit commits, push and release v0.1.50 (explicitly authorized in L8) — inline, done.

## Log

L1: "primero aplica todas las mejoras de ui ux que sugieres. despues, probe en la hisense, la serie lord of the rings, spanish streams y tarda muchisimo en empezar la rwproduccion y la navegacion se pone lentisima. podemos debuggear eso? otra cosa, este es el repo de stremio https://github.com/Stremio, revisalo para que adoptemos la navegacion de torrents, de episodios, peliculas , del player, como maneja el storage en equipos debiles como la hisense,como muestra cuando esta intentando reproducir. el reproductor de stremio funcionaria mejor que exoplayer o mpv? agregalo para mejorar la reproduccion. compara toda nuestra app en general y agrega todas las mejoras que encuentres."

L2: Exploration handoff — `docs/UI_UX_AUDIT.md` (full audit, 12 top issues, all sections/windows/options/routes). Stremio research: stremio-video/src/StremioVideo/selectVideoImplementation.js:14-72 (Exo/HTML5/mpv, no custom Android engine), stremio-shell/mpv.cpp:141-181 (libmpv desktop), Stremio/media branch = Media3 1.11.1 bump only, enginefs/enginefs.js:69-86,158-197,237-282,485-565,687-762 (timeouts, swarm cap, writeQueue pause, piece priority, verified-piece progress), stremio-web/src/routes/Player/useStatistics.ts:6-21 (capped loading progress), stremio-core/src/models/player.rs:941-962,1914-2065 (intro/outro/ended), stremio-web/src/routes/Player/Player.js:60,94-96,324-336,621-634,1147-1149 (polling, errors, metadata timeout).

L3: Hisense reproduction (devDebug v0.1.49) — Strorrent → Series → "The Lord of the Rings: The Rings of Power" S1E1 → Spanish Streams first entry = `The.Rings.Of.Power.S01.COMPLETE.2160p.Dolby.Vision...x265.MP4-BEN.THE.MEN` season pack; TorrentStreamBridge resolved a 4 MB prefix of S01E02 MP4 without the `moov` atom; mpv probed 10 MB for 13.5 s (`[lavf:v] No format found`, `[cplayer:error] Failed to recognize file format`); app process 573 MB RES / 120% CPU, kswapd0 27%, 701 MB swap used → navigation lag. `playback-active.txt` showed `engine=MPVRX title=The Lord of the Rings: The Rings of Power S1E2 url=file://...2160p.Dolby.Vision...x265.MP4`.

L4: Fix verified on Hisense (devDebug v0.1.49) — `StremioClient.rankStreams(streams, lowRam=true)` promoted `ESDLA Los Anillos De Poder - Temporada 1 [HDTV 720p][Cap.101][AC3 5.1 Castellano][www.AtomoHD.wf]`; `TorrentStreamBridge` prioritized MP4 tail `moov` pieces, capped swarm/bandwidth and 30 s metadata timeout. Playback started in ~25 s with progress overlay + Cancel; app 312 MB RES / 66% CPU (vs 573 MB / 120%), no swap pressure or navigation lag.

L5: UI/UX batch completed and verified — canonical `TvUi.kt` (`FormFactor`, `rememberCatalogColumns`, `rememberReducedMotion`, `FocusableTvBox`, `FocusableTvChip`), TV focus migration across guide/modals/dialogs/rail, `TvSwitchRow` single `Role.Switch` target, `minimumInteractiveComponentSize`, semantics/liveRegion, contrast tokens + WCAG `ThemeContrastTest` (8 accent schemes >= 3:1), default accent `"burnt"`, scrim floor 0.55, in-app language switcher (`MainActivity.attachBaseContext` + Appearance row, verified switching to Español on Hisense), clock isolated in `clockSeconds`, incremental prefs patching, immutable `strorrentDialog` StateFlow, Strorrent dialog sizing/stable stream keys/skeleton, OSD secondary controls weight, expanded rail default on TV/tablet, `confirmExitBySecondBack = true`. `testDebugUnitTest` (41 tests) + `assembleDebug` + `assembleDevDebug` BUILD SUCCESSFUL; on-device Hisense (language, focus, theme) and P610 (tablet rail, Strorrent 5-column grid) verified.

L6: Deliberately deferred (ponytail, low value / high churn): NAV-2 fullscreen section disposal (would require hiding the entire composed subtree from DPAD traversal), PERF-5 `runBlocking` DAO refactor (12 synchronous call sites, ~1 ms single-row reads, not the Hisense bottleneck), SET-2 two-pane Settings/search, TVG-2 verified provider-side EPG alias map (the `CANALES 24/7` "Sin información" is provider `tvg-id` mismatch, not app code), PL-6 full overflow sheet on phone (replaced with weighted scroll row + 48dp buttons preventing clipping).

L7: Work-unit commits on `feat/ui-ux-overhaul-stremio`: `688f6d8` (UI focus/responsive/contrast/localization, 409+151), `080b7a6` (Stremio-inspired playback/torrent/progress UX, 281+110), `15ed156` (navigation/prefs/clock + ODD docs, 539+29). `gentle-ai review assess` on every slice from `bd45a68`: `risk=medium`, `review_due=false` (`under_budget`); no native review ceremony required per ODD. No push, PR or release performed.

L8 (2026-12-27): "continua con lo que puedas seguir de skipped. al tener 100% commit, push y release" — Reopen deferred items feasible without provider-side data changes: Settings two-pane/search, NAV-2 section state preservation, PERF-5 runBlocking DAO refactor, PL-6 phone OSD overflow sheet, plus remaining audit polish. Once complete: commit, push and release.

L9: All reopened items implemented and verified:
- PERF-5: `fullUrlFor`, `playChannel`, `playMovie`, `playEpisode`, 3 multiview methods now use `viewModelScope.launch` + `withContext(Dispatchers.IO)`; no `runBlocking` remains in ViewModel. Fixed a real TOCTOU race in `addMultiviewScreen` (reserve slot before IO suspension so 4-screen cap holds); Robolectric tests updated to settle async dispatch.
- PL-6: phone OSD compact row with canonical "More controls" overflow sheet; TV/tablet keeps inline secondary controls.
- NAV-2: section search queries/tabs preserved with `rememberSaveable` (scroll states already saveable) instead of keeping a hidden focusable subtree during fullscreen.
- SET-2/SET-11: two-pane Settings on TV/tablet (200dp category master + detail) with global search across all categories via `LocalSettingsSearch`; fixed LazyColumn key collisions when all categories are composed; fixed DPAD focus loss into search field by moving `focusProperties { canFocus = false }` onto background content only while an overlay is active.
- TV-9: removed `BoxWithConstraints` (SubcomposeLayout) from `TvNavigationRail` — root cause of DPAD_RIGHT focus trap; verified on Hisense that DPAD_RIGHT now enters content. Canonical 3dp white focus ring on rail items.
- TVG-2: generic "No information" replaced with "EPG unavailable for this channel" / "Guía EPG no disponible para este canal".
- Polish: OSD timeout setting (default 8s on TV), engine/car-host helper subtitles, Mi Hogar search keyboard options + clear button, dialog width caps (`UpdateDialog`, `RenameTextDialog`), delete confirmation for recordings/reminders.
- Verification: `testDebugUnitTest` (41 tests) + `assembleDebug` + `assembleDevDebug` BUILD SUCCESSFUL; Hisense and P610 smoke tests with no new crashes; Settings two-pane/search and DPAD_RIGHT verified on Hisense.

L10: Work-unit commits `c00f9a6` (perf/viewmodel + multiview race + section state) and `eb63bcf` (Settings two-pane/search + focus/EPG/dialog polish + v0.1.50 bump); native `review assess`: `medium` / `under_budget`, `review_due=false` on both slices. Pushed `feat/ui-ux-overhaul-stremio` and tag `v0.1.50`; GitHub Actions `release.yml` run `52040378073` completed `success` and published Release `v0.1.50` with `app-debug.apk` (111,474,713 bytes). Only remaining unaddressed audit item is TVG-2's provider-side `tvg-id` correction (external to this repo).
