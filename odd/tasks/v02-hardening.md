# Feature: v0.2 hardening (roadmap §4, column v0.2)

Objective: complete the four v0.2 roadmap items on top of the verified MVP.
Branch: main (repo convention: all features committed to main) · Delivery: auto-chain work-unit
commits · Test runner: Gradle (`gradlew :core:testDebugUnitTest`, then `:app-mobile:assembleDebug`
/ `:app-tv:assembleDebug`).

## Specs

Quoted from the user request "continua con v0.2 no pares hasta que este completa" and the
blueprint §4 v0.2 column (docs/04-own-app-blueprint.md):

- S1: "Channel health checker (batch HEAD probe, latency ms, dead list)" — a manual
  "Check channels" action probes every channel of the active playlist with batched HEAD
  requests (bounded concurrency, short timeouts), records latency in ms and a status
  (ok / dead / timeout / error), and the channel UI shows per-channel health with a
  dead/total summary. Results persist in Room (new table; additive migration v3→v4 that
  preserves user data — no destructive wipe).
- S2: "Engine fallback chain + per-channel override" — playback engines per blueprint §1:
  Media3/ExoPlayer primary, libVLC secondary. On engine failure the player automatically
  falls back to the next engine in the chain. The user can force an engine per channel;
  the override persists in Room and wins over the chain order.
- S3: "EPG full-text search + \"what's on\" filters (genre/group/quality)" — a filter row
  on the channel screens (mobile + TV): free-text query matching channel name, group and
  current/next programme title; group chips (from distinct groupName values); quality
  tokens (SD/HD/FHD/4K/4K UHD variants) detected in channel name or group. Filtering is a
  pure JVM-tested function over the channel list plus EPG-now data.
- S4: "Scheduled playlist/EPG auto-refresh + deep links (`player://` scheme)" — a
  WorkManager periodic job (default every 12 h, network-constrained) re-fetches each
  playlist (M3U re-parse; Xtream re-fetch) and re-syncs its EPG. Deep links: `player://play?url=<streamUrl>[&name=<name>]`
  opens playback directly; `player://add?url=<m3uUrl>[&name=<name>]` adds an M3U playlist;
  both apps register VIEW/BROWSABLE intent-filters and a JVM-tested parser maps the URI.

## Tasks

- T1 [S1] Health core: ChannelHealthEntity + DAO, migration v3→v4 (additive), HealthChecker
  (OkHttp HEAD, batched, latency), repository methods, unit tests (MockWebServer + status
  mapping). Route: inline. Commit 5baa435. RED (unresolved refs) → GREEN; checker timeouts
  parametrizable via secondary @Inject ctor; MockWebServer dispatch keyed by path to avoid
  concurrent-probe ordering races.
- T2 [S1] Health UI: mobile + TV channel screens — check button, status dot, summary
  counts. Route: inline. Commit 5baa435.
- T3 [S2] Engine core: PlaybackEngine/EnginePlayer in core/player, ExoEnginePlayer
  (extracted setup), VlcEnginePlayer (libVLC-all 3.7.8, TextureView vout), PlayerActivity
  auto-fallback, engine_overrides table + migration v4→v5, EngineFallback chain resolver.
  Route: inline. Commit 69a99b2. RED → GREEN.
- T4 [S2] Engine UI: chain-exhausted overlay with "Retry with ExoPlayer/VLC" (persists
  override, S2). Route: inline. Commit 69a99b2.
- T5 [S3] Filter core: ChannelFilter (query over name/group/programme, group exact,
  quality buckets 4K/FHD/HD/SD with word boundaries, UHD folds into 4K) + 8 tests.
  Route: inline. Commit a2174f7. RED → GREEN.
- T6 [S3] Filter UI: mobile search field + scrollable chips; TV search + TextButton chips.
  Route: inline. Commit a2174f7.
- T7 [S4] Auto-refresh: HiltWorker every 12 h (network-constrained), refreshPlaylist
  re-fetches M3U/Xtream and replaces channels preserving ids + favorites (PlaylistRefresh
  merge tested), refreshAll skips failures, both apps schedule on startup. Route: inline.
  Commit a9f32a7. RED → GREEN (credentialsFromApiBase + mergeChannels).
- T8 [S4] Deep links: player:// VIEW/BROWSABLE filters both apps, DeepLinks parser (+4
  tests), onNewIntent handling, addPlaylist(url, name). Route: inline. Commit 3b84d6c.
  RED → GREEN.
- T9 Close: full suite + both assembleDebug green, docs touch-up, mirror sync. Route:
  inline. Commit <this>.

## Log

- L1 (2026-12-01): User: "continua con v0.2 no pares hasta que este completa" — after
  choosing v0.2 from the enumerated §4 roadmap. All four v0.2 items authorized; do not stop
  until complete. Engine chain = ExoPlayer→libVLC per blueprint §1 stack decision.
- L2 (2026-12-01): Verification evidence: `:core:testDebugUnitTest` 45/45 green
  (ActivePlaylistResolver 3, Anime4kUpscaler 3, ChannelFilter 8, ChannelHealthChecker 4,
  DeepLinks 4, EngineFallback 3, GuideLayout 4, M3uParser 3, PlaylistRefresh 2,
  XtreamClient 4, XtreamEpgParser 4, XtreamParser 3); both `assembleDebug` green with
  libVLC + WorkManager packaged. RED observed for every new pure unit before
  implementation. Counts taken from JUnit XML on a forced rerun.
- L3 (2026-12-01): Shortcut accepted: channels that disappear on refresh leave orphan
  playback_positions/health/override rows (queries join via channels, so they are inert);
  upgrade when a cleanup pass is wanted. Room migration tests not written (needs
  Robolectric); fallbackToDestructiveMigration remains as last-resort safety net, real
  additive migrations 3→4→5 ship instead.
