# Feature: v0.4 features (roadmap §4, column v0.4)

Objective: deliver the dependency-free v0.4 items on top of the delivered v0.3.
Branch: main (repo convention) · Delivery: auto-chain work-unit commits · Test runner:
Gradle (`:core:testDebugUnitTest`, both `assembleDebug`, device SM-P610 via adb).

Deferred from the v0.4 column (need user decisions, not code): "Multi-device sync (own
backend, optional)" — requires choosing/building a backend; "Chromecast/second-screen" —
requires adding the Google Cast SDK dependency. Both stay pending until the user asks.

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
  the video aspect ratio while playing; mobile only. Route: inline.
- T2 [S2] Catch-up core: M3U parser catchup attributes, Xtream `tv_archive` mapping,
  ChannelDraft/ChannelEntity + additive migration v7→v8, pure CatchupUrl resolver
  (templates + Xtream timeshift) + JVM RED tests; extend the migrations chain test to v8.
  Route: inline.
- T3 [S2] Catch-up UI: long-press a past guide block → watch from start (mobile + TV);
  fake server timeshift fixture for the device check. Route: inline.
- T4 Close: full suite + APKs, device install and exercise (PiP + catch-up), docs +
  mirror. Route: inline.

## Log

- L1 (2026-12-01): User: "continua con el siguiente paso". Interpreted as the next
  roadmap column (v0.4) following the v0.2/v0.3 pattern; the two items above are the
  dependency-free subset. Chromecast (new SDK dependency) and multi-device sync (own
  backend, marked optional in the blueprint) are deferred pending user decisions.
