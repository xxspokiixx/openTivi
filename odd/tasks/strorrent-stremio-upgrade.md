# Strorrent — Stremio 1.14.1 parity upgrade (isolated worktree)

Objective: implement every improvement from the Stremio 1.14.1 analysis inside the Strorrent section only, in an isolated copy (`tiviplayer-worktrees/strorrent-upgrade`). Branch `work/strorrent-upgrade`. Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:testDevDebugUnitTest` and `:app:assembleDevDebug`; device tests on TinyDroid (`adb -s localhost:5555`).

## Specs
- S1 HTTP: all Strorrent network I/O uses OkHttp asynchronously (no `HttpURLConnection`), shared client with timeouts, disk cache + memory cache; catalog cache writes stay off the main thread and atomically.
- S2 Playback issues: playback failures surface a typed `PlaybackIssue`; engine fallback chain MPV→Exo (and reverse) runs automatically before showing a structured error card with Retry / Another stream / Change engine.
- S3 State fixes: `lowRam` passed in auto-advance; stable stream keys (`infoHash ?: url ?: title` + ordinal); dialog BACK is explicit (`BackHandler`, no timing hack); streams cleared on selection changes; focus requested once per selection.
- S4 Sources: `StreamSource` abstraction (Direct/HLS/Torrent/Usenet) with resolver registry; Usenet reported as typed unsupported issue.
- S5 Torrent progress: ETA exposed; progressive position prioritization (`prioritizeAt`); tunables (max connections, download limit, prefix MB, seek priority, low-RAM mode) read from Strorrent prefs.
- S6 Health: concurrent HEAD/Range health check for direct URLs, drop 401/403/404, persist known-good/bad keys, boost ranking.
- S7 Startup: warm HTTP/catalog path and baseline profile entries for Strorrent classes.
- S8 Engine abstraction: pure `StrorrentPlaybackPlanner` (engine chain + issue mapping) drives playback; `PlaybackUiState` exposes subtitle state.
- S9 Playback prefs in Strorrent options: engine preference, seek step, next-video notification seconds, Ends-at clock, frame-rate matching & audio passthrough toggles, low-RAM mode.
- S10 Subtitles: subtitle addon protocol + OpenSubtitles REST (optional API key), SRT→VTT conversion, local cache, in-player selector for Strorrent playback, persisted per-video offset (MPV sub-delay).
- S11 Stream filters in the streams panel: quality, language (ES/EN), direct-only; persisted; applied to visible list.
- S12 Addon manager dialog: list with enable/disable, install by manifest URL (`stremio://` or https), remove custom addon, sync status message; streams fetched from enabled addons.
- S13 i18n + a11y: all Strorrent literals in `strings.xml` + `values-es`; content descriptions/semantics on Strorrent controls; responsive dialog sizing.
- S14 Discovery: search history chips, voice search intent, paginated/filterable "Ver todos" grid; episode rows show watch progress.

## Tasks
- T1 Models, codecs, prefs, filters, sources, health, client rewrite (inline)
- T2 Torrent stream bridge upgrades (inline)
- T3 Subtitles + player hooks (inline)
- T4 ViewModel playback orchestration + state fixes (inline)
- T5 Strorrent UI: catalog, streams, options, addons, subtitles dialogs (inline)
- T6 Strorrent-gated fullscreen playback extras (inline)
- T7 Strings en/es + baseline profile (inline)
- T8 Unit tests + build + TinyDroid verification (inline)

## Log
- L1 (2026-12-29): User asked to implement all Strorrent improvements from the Stremio analysis in an isolated worktree/copy and run all tests on TinyDroid, without modifying `C:\Users\xxspokiixx\Documents\GitHub\tiviplayer`.
- L2 (2026-12-29): Implemented isolated copy at `C:\Users\xxspokiixx\Documents\GitHub\tiviplayer-worktrees\strorrent-upgrade` (copy of working tree incl. local changes; original untouched).
  - Core (`app/src/main/java/com/example/strorrent/`): `StremioModels.kt`, `StreamFilters.kt`, `StreamHealth.kt`, `StrorrentPrefs.kt` (+ AddonCodec/SearchHistoryCodec/WatchProgressCodec), `StreamSource.kt` (+ resolver registry), `StrorrentPlayback.kt` (engine chain + issue mapping), `StrorrentPlaybackEngine.kt`, `AddonManager.kt`, `StrorrentSubtitles.kt` (addon protocol + OpenSubtitles REST + SRT→VTT), `StremioClient.kt` (OkHttp async, disk+memory cache, manifest fetch, health-checked streams), `TorrentStreamBridge.kt` (ETA, tunables, prioritizeAt).
  - Player: `PlayerController.kt` (external subtitle config + clear, mpv sub-delay hook, single AudioCapabilitiesFactory for passthrough), `MpvRxController.kt` (sub-add/sid/sub-delay, audio-spdif), `PlaybackUiState` subtitle fields.
  - VM: Strorrent playback session with automatic engine fallback, typed issues, watch progress save/resume, position-priority job, subtitle apply/offset, stable `selectNextStream` by addon id, `isStrorrentPlayback` session flag.
  - UI: rewrote `StrorrentScreen.kt` (filters chips, stable keys, explicit BACK, search history, voice search, paginated/filterable "show all", progress rows, issue card with retry/another/change-engine, responsive dialog); new `StrorrentDialogs.kt` (options, addons manager, subtitles panel); Strorrent-gated fullscreen extras (subtitles modal, Ends-at clock, seek step, next-episode prompt); strings en/es; baseline-prof entries.
  - Tests: `StrorrentUpgradeTest` (14) + existing `StreamRankingTest` (2) + `StremioStreamParsingTest` (1) all pass on JDK 21 (`testDebugUnitTest`). Full suite: 89 tests, 6 failures all pre-existing host-Robolectric DB tests (`no sqliteJni in java.library.path`).
  - TinyDroid 0.11.5 (`localhost:5555`): installed `app-devDebug.apk`; verified catalog load, settings dialog + persistence, addons dialog + toggle persistence, movie streams (Torrentio 165 streams, health/language/size badges), Real-Debrid empty state, series episodes view, direct HLS playback via MPV with Ends-at clock, skip-intro button, OSD, search results, search history chip, filter chip (720p) empty state, watch progress + search history + engine pref persistence across restart. No crashes in logcat.
  - Not verified at runtime: subtitle modal visual (TinyDroid touch injection stops reaching fullscreen overlay after SurfaceView starts; the modal host wiring compiles and shares the same host as Display mode modal), voice intent (no RecognizerService in TinyDroid). ExoPlayer subtitle delay has no public Media3 offset API (MPV only).
- L3 (2026-12-29): User asked whether Stremio's next-episode window (thumbnail, show name, episode title, actions) was implemented. It was not (only the existing top-right "Next episode" button timed by `nextVideoNotificationSec`). Implemented now in the copy:
  - Stremio parity evidence: `px0.b`/`rw4` (Compose) render a 300x135dp card with `video.thumbnail` background, `libraryItem.name`, episode label (`dx7.a`), play/close icon buttons; `df5` shows it when bingeWatching and `position >= duration - nextVideoNotificationDuration`.
  - Added `StremioEpisode.thumbnail` (Cinemeta `videos[].thumbnail`), `nextStrorrentEpisode()`, `shouldShowUpNextCard()` predicate, next-episode fields in `TvUiSessionState` (`nextEpisodeSeason/Number/Title/Thumbnail`; fallback to meta backdrop/poster), `StrorrentUpNextCard.kt` (Coil image, scrim, show name, "S#E# • title", Play/Dismiss round buttons with focus ring/semantics), wiring in `FullscreenPlayerOverlay` gated on `isStrorrentPlayback` (replaces the old top-right Next Episode button for Strorrent; Play -> `skipToNextEpisode()`, Dismiss hides per episode).
  - Strings en/es: `strorrent_up_next_play`, `strorrent_up_next_close`.
  - Tests: predicate boundary cases + `nextStrorrentEpisode` (StrorrentUpgradeTest 16/16) and Compose UI test `StrorrentUpNextCardTest` (renders name/label, clicks Play/Dismiss). Runtime capture of the popup in TinyDroid was not achieved (live HLS resume/seek landed near end and auto-advance triggered; fullscreen touch/seek injection not reliable), covered by unit + Compose tests instead.
  - Note: `C:\Users\xxspokiixx\Documents\GitHub\tiviplayer` moved forward independently (commit 0ba3c70) while this copy is based on the earlier snapshot.


- L4 (2026-12-29): Merged into latest upstream (11f753e, v0.3.3, after the parallel tiviplayer agent finished at 17:31) in the strorrent-merge copy; version bumped to 0.3.4 (58).
  - Generalized the Stremio-style up-next card to all VOD sections: Shows (Xtream episodes via playEpisode next-episode lookup, series image fallback) and XuGar Series/Movies (VodXugarScreen passes showName/showImage to playVodUrl; next episode label "E# • name"; backdrop fallback). Strorrent keeps its own metadata path.
  - Replaced the old top-right Skip Intro / Next Episode buttons with the Stremio-style Skip Intro pill ("Skip intro" + skip icon) and round dismiss X, placed bottom-end above the OSD; applied to every VOD section (introEndMs sources unchanged: IntroDB for Strorrent, 90s heuristic for Shows/XuGar; S shortcut kept). Stremio evidence: label_player_skip_intro/label_player_skip_outro, pd3.a/gh4 (skip_forward icon + label + close), od3 visibility (intro window, 15s at start).
  - Verified on SM-P610 (Android 16, tablet, 2000x1200) and SHIELD Android TV (Android 11, 1080p): v0.3.4 installed (versionCode 58), launch, Strorrent catalog/series dialog/streams (Addon Latam direct with health badges), playback with new Skip intro pill + Ends-at clock + OSD Subtitles button, and XuGar Series episode playback with the same skip pill; no FATAL EXCEPTION in logcat. Screenshots: temp/opencode/p610_*.png, shield_*.png.
  - Unit/Compose tests: StrorrentUpgradeTest (16), StreamRankingTest (2), StremioStreamParsingTest (1), StrorrentUpNextCardTest (1), StremioSkipIntroControlTest (1) all pass.
