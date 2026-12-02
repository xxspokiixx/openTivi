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
  output, cancel action). Route: inline. DONE — 5328e64.
- T2 [S1] Recording UI: record actions on channel rows (mobile) / grid (TV) and guide
  blocks, Recordings screen both apps. Route: inline. DONE — 12597a6; mobile guide
  long-press record added during device verify — 6889185 (was missing, TV had it).
- T3 [S2] Stats core: PlaybackStatsEntity + DAO + migration v7, analytics listener wiring
  in ExoEnginePlayer via factory, JVM test for the pure summarizer. Route: inline.
  DONE — b1be94d.
- T4 [S2] Stats UI: mobile third tab + TV sidebar section listing sessions. Route: inline.
  DONE — 24537a0.
- T5 [S3] Themes: ThemePrefs repository (mode/accent/density), apply in GreatestTheme and
  GreatestTvTheme. Route: inline. DONE — d2a1c96.
- T6 [S3] Settings UI: mobile + TV settings screens (theme controls). Route: inline.
  DONE — a79b307.
- T7 [S4] Parental: PIN hashing + locked groups (Prefs), list/search gating + unlock
  dialog, setup UI inside Settings. Route: inline. DONE — 05ec1a1; dialog-close fix
  19d6b04.
- T8 Close: Robolectric Room migration test (v3→v7 chain) covering the additive path,
  full suite + APKs, device install and exercise, docs + mirror. Route: inline.
  DONE — 0e47866, fa77955; device verification below (L2-L3); lost-write fix 513b6de;
  guide active-playlist fix 48e70f8.

## Log

- L1 (2026-12-01): User: "verifica en dispositivo y continua con v0.3 hasta que termines".
  v0.2 device verification done first (health check 4/4 ok, search filter, playback after
  engine refactor, deep links add+play, PlaylistRefreshWorker scheduled +11h52m, Room
  schema v5 active). Device DB was recreated (old build predates v3): additive-migration
  data preservation to be covered by a Robolectric test in T8.
- L2 (2026-12-01) Device verification (SM-P610, R52RC08JS2E), all via uiautomator dumps:
  - Stats (S2): played a channel; Stats tab shows sessions with engine (VLC via fallback
    chain), buffering and error counters, timestamps. 2 sessions listed.
  - Themes (S3): Settings shows mode/accent/density + parental; tapping Light persisted
    theme_mode=LIGHT in SharedPreferences (verified via run-as).
  - Parental (S4): PIN set; stored as salted hash (salt:sha256 format, verified hash of
    the entered PIN matches); locking group "Test" hid its 4 channels and showed a
    "Locked (1)" chip; unlock via PIN restored the channels for the session; wrong PIN
    shows "Wrong PIN".
  - Recording (S1): Recordings screen + record-now dialog (15/30/60/120m presets);
    record-now on Mux test stream: status scheduled→recording with a growing .ts in
    MediaStore Movies/Greatest/, reached done at the 15-min deadline. Cancel action on a
    second recording → cancelled. Scheduling from guide blocks (fake Xtream EPG): alarm
    fired at programme start and the service ran; entries failed because the adb reverse
    tunnel was down at fire time (test infrastructure, not app code).
  - Akamai test channel recording failed with HTTP 404 on its variant playlist:
    reproduced from the host; the public test stream is dead. Environmental.
- L3 (2026-12-01) Fixes found by device verification (each committed + rebuilt +
  re-verified on device):
  - 513b6de fix(player): onStop save ran in lifecycleScope whose launch is cancelled
    before running on destroy — real lost-write race observed; moved resume + stats
    saves into an injected app-lifetime CoroutineScope.
  - 19d6b04 fix(parental): correct PIN unlocked the session but left the dialog open;
    PinDialog now dismisses on successful verify (mobile + TV).
  - 6889185 feat(guide): mobile guide blocks had click-to-play only; added long-press
    record-programme wiring (mirrors the verified TV path). Verified: long-press
    scheduled "Fake Xtream Channel - Morning Show" entries.
  - 48e70f8 fix(guide): GuideViewModel used the first stored playlist instead of the
    active one; guide now follows observeActivePlaylistId. Verified: guide shows the
    selected playlist's channels and EPG blocks.
- L4 (2026-12-01) Exceptions and notes:
  - No Compose UI test infra exists in the app modules; the applicable check for the
    dialog/guide changes was functional device verification (above). GuideViewModel
    active-playlist change has no JVM RED: constructing it requires the full
    repository/Room graph (no existing scaffolding); covered functionally on device.
  - EPG on plain M3U playlists is not supported by design (only Xtream syncs EPG); guide
    blocks for M3U channels are "No guide data" and long-press is a no-op there (guard:
    startMs/stopMs null).
  - Fake Xtream server + adb reverse tcp:8765 is the EPG/recording test rig (testdata/
    fake_xtream_server.py); adb daemon restarts drop the reverse mapping.
