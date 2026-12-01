# Feature: v0.3 features (roadmap §4, column v0.3)

Objective: deliver the four v0.3 roadmap items on top of the delivered v0.2.
Branch: main (repo convention) · Delivery: auto-chain work-unit commits · Test runner:
Gradle (`:core:testDebugUnitTest`, both `assembleDebug`, device SM-P610 via adb).

## Specs

Quoted from the user request "verifica en dispositivo y continua con v0.3 hasta que
termines" and the blueprint §4 v0.3 column (docs/04-own-app-blueprint.md):

- S1: "Recording scheduler with exact alarms + MediaStore output" — the user can schedule
  a recording of a channel (from a channel row or a guide block): either now for a chosen
  duration or at a guide programme's start time for its length. At the scheduled time an
  AlarmManager exact alarm starts a foreground service that downloads the stream (HLS
  media playlist: sequential .ts segment append) into MediaStore Movies/Greatest/, with a
  progress notification and a cancel action. Recordings persist in Room (migration v5→v6,
  additive) with status scheduled/recording/done/failed/cancelled; a Recordings screen
  lists them per app and allows cancelling scheduled/active ones.
- S2: "Playback stats dashboard (buffering %, failures)" — every playback session records
  channel, engine, started-at, watch duration, buffering event count and error count via
  an ExoPlayer analytics listener (migration v5→v7 additive: playback_stats). A Stats
  screen (mobile third tab; TV sidebar section) lists recent sessions with those counters.
- S3: "Themes (accent, density, light/dark)" — a Settings screen (mobile gear on the main
  header; TV sidebar section) controls: theme mode (system/light/dark), accent color from
  a preset palette, and density (compact/regular/comfortable as font scale). Persisted in
  SharedPreferences, applied by both apps' themes immediately.
- S4: "Parental control (PIN per group)" — Settings lets the user set/change a PIN and
  mark channel groups as locked. Locked groups' channels are hidden from channel lists
  and search until the user unlocks with the PIN (once per session). PIN stored hashed
  (salted SHA-256), never in clear.
- S5 (device): after each unit, install on SM-P610 via adb and exercise the feature;
  recording verified with the local fake Xtream server + adb reverse.

## Tasks

- T1 [S1] Recording core: RecordingEntity + DAO + migration v6, pure HlsSegmentWriter
  (media playlist segment enumeration, relative URLs) + tests, RecordingRepository,
  AlarmScheduler (exact with inexact fallback), RecordingService (foreground, MediaStore
  output, cancel action). Route: inline.
- T2 [S1] Recording UI: record actions on channel rows (mobile) / grid (TV) and guide
  blocks, Recordings screen both apps. Route: inline.
- T3 [S2] Stats core: PlaybackStatsEntity + DAO + migration v7, analytics listener wiring
  in ExoEnginePlayer via factory, JVM test for the pure summarizer. Route: inline.
- T4 [S2] Stats UI: mobile third tab + TV sidebar section listing sessions. Route: inline.
- T5 [S3] Themes: ThemePrefs repository (mode/accent/density), apply in GreatestTheme and
  GreatestTvTheme. Route: inline.
- T6 [S3] Settings UI: mobile + TV settings screens (theme controls). Route: inline.
- T7 [S4] Parental: PIN hashing + locked groups (Prefs), list/search gating + unlock
  dialog, setup UI inside Settings. Route: inline.
- T8 Close: Robolectric Room migration test (v3→v5 chain) covering the additive path,
  full suite + APKs, device install and exercise, docs + mirror. Route: inline.

## Log

- L1 (2026-12-01): User: "verifica en dispositivo y continua con v0.3 hasta que termines".
  v0.2 device verification done first (health check 4/4 ok, search filter, playback after
  engine refactor, deep links add+play, PlaylistRefreshWorker scheduled +11h52m, Room
  schema v5 active). Device DB was recreated (old build predates v3): additive-migration
  data preservation to be covered by a Robolectric test in T8.
