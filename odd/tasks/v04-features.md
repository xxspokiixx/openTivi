# Feature: v0.4 features (roadmap §4, column v0.4)

Objective: deliver the dependency-free v0.4 items on top of the delivered v0.3.
Branch: main (repo convention) · Delivery: auto-chain work-unit commits · Test runner:
Gradle (`:core:testDebugUnitTest`, both `assembleDebug`, device SM-P610 via adb).

Deferred initially, then authorized by the user and delivered — see
`odd/tasks/v04-chromecast.md` (Chromecast/second-screen, commits b81d425..f9da36e)
and `odd/tasks/v04-sync.md` (multi-device sync with own backend, commits 8196adc..e912d54).
The whole blueprint §4 v0.4+ column is now complete.

## Specs

Quoted from the user request "continua con el siguiente paso" and the blueprint §4 v0.4
column (docs/04-own-app-blueprint.md):

- S1: "Picture-in-picture phone UX polish" — while playing on the phone, leaving the app
  (home gesture / another app) moves playback into a system Picture-in-Picture window
  instead of stopping it; the window keeps the video's aspect ratio; closing the PiP
  window ends playback normally and the resume position/stats save still runs.
- S2: "Catch-up TV where provider offers it" — channels whose provider offers catch-up
  can replay past guide programmes: on a past programme block the user can watch from
  its start. Providers signal catch-up via M3U extended attributes
  (`catchup`, `catchup-days`, `catchup-source`) or Xtream `tv_archive`/`tv_archive_duration`.
  The replay URL is built from the provider's template (`{utc}`, `{lutc}`, `{duration}`
  placeholders) or, for Xtream, the standard timeshift URL pattern. Stored additively
  (Room migration v7→v8: channels.catchup_source, channels.catchup_days).
- S3 (device): after each unit, install on SM-P610 via adb and exercise the feature;
  catch-up verified with the local fake Xtream server + adb reverse.

## Tasks

- T1 [S1] PiP: manifest `supportsPictureInPicture` + `onUserLeaveHint` entering PiP with
  the video aspect ratio while playing; mobile only. Route: inline. DONE — fd2e957.
- T2 [S2] Catch-up core: M3U parser catchup attributes, Xtream `tv_archive` mapping,
  ChannelDraft/ChannelEntity + additive migration v7→v8, pure CatchupUrl resolver
  (templates + Xtream timeshift) + JVM RED tests; extend the migrations chain test to v8.
  Route: inline. DONE — a23ea4b (RED observed first: unresolved API), schema 9aaf1ec.
- T3 [S2] Catch-up UI: long-press a past guide block → watch from start (mobile + TV);
  fake server timeshift fixture for the device check. Route: inline. DONE — 817121b.
- T4 Close: full suite + APKs, device install and exercise (PiP + catch-up), docs +
  mirror. Route: inline. DONE — verification below (L2).

## Log

- L1 (2026-12-01): User: "continua con el siguiente paso". Interpreted as the next
  roadmap column (v0.4) following the v0.2/v0.3 pattern; the two items above are the
  dependency-free subset. Chromecast (new SDK dependency) and multi-device sync (own
  backend, marked optional in the blueprint) are deferred pending user decisions.
- L2 (2026-12-02) Device verification (SM-P610):
  - Catch-up (S2): fake Xtream panel now advertises tv_archive=1/7 days; guide long-press
    on a PAST programme block ("Fake News Hour") opened the player on the Xtream
    timeshift URL (`/streaming/timeshift.php?username=u&password=p&stream=102&utc=...`);
    playback ran without errors. First attempt failed with the provider's default shape
    because the fake server lacked the timeshift.php route (fixture fixed, 9aaf1ec).
    Future blocks still record (v0.3 behavior), past non-catch-up channels are no-ops.
  - PiP (S1): HOME during catch-up playback moved PlayerActivity into a system PiP
    window (dumpsys: activity mode=pinned, pip_input_consumer + pip-dismiss-overlay
    windows, PlayerActivity frame 347x616).
  - Playlists re-added after `pm clear` (data wipe to force the v8 migration path);
    migration chain test covers 3→8 preserving favorites/positions with nullable
    catch-up columns.
- L3 (2026-12-02) Notes:
  - PiP aspect ratio falls back to 16:9 when the engine cannot report the video size
    (VLC); ExoPlayer reports the real size. Ratio clamped to the system's 1:2.39..2.39:1.
  - Catch-up only activates when the provider signals it (M3U catchup attrs or Xtream
    tv_archive); everything else behaves exactly as before (differential: only the
    long-press on past blocks of capable channels changed).
