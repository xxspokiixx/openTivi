# Feature: Chromecast / second screen (roadmap §4, column v0.4)

Objective: cast live playback from the phone to a Cast receiver (Chromecast / Android TV
with Chromecast built-in) using the Google Cast SDK with the default media receiver.
Branch: main (repo convention) · Delivery: auto-chain work-unit commits · Test runner:
Gradle (`:core:testDebugUnitTest`, both `assembleDebug`, device SM-P610 via adb).

Scope decision: the user asked for Chromecast on 2026-12-02 ("continua con chromecast"),
authorizing the `play-services-cast-framework` dependency. Cast lives in :app-mobile only
(the TV app IS a second screen); core gets a small `CastController` abstraction so
`PlayerActivity` stays cast-SDK-free and the TV app binds nothing.

## Specs

Quoted from the user request "continua con chromecast y luego sync multi-dispositivos"
and the blueprint §4 row "Chromecast/second-screen":

- S1: while watching on the phone, the player offers a Cast route button; picking a
  receiver moves playback there (default media receiver, HLS live stream) and the local
  engine stops.
- S2: when the Cast session ends, local playback resumes at the remote position; closing
  the player during a cast keeps the session running on the receiver.
- S3: without Google Play Services the player behaves exactly as before (no cast UI, no
  crash); TV app unchanged.
- S4 (device): install on SM-P610 and exercise; full playback handoff requires a real
  Cast receiver on the same network — if none is reachable, verify button/availability/
  no-crash and record the limitation.

## Tasks

- T1 [S1] Cast core wiring: dependency + CastOptionsProvider + manifest meta-data;
  `CastController` abstraction (core) + `@BindsOptionalOf`; `AndroidCastController`
  (app-mobile) with session listener and RemoteMediaClient load. Route: inline.
- T2 [S1-S2] Player integration: MediaRouteButton overlay in PlayerActivity, channel
  name extra, session handoff (local stop on cast start, local resume on cast end).
  Route: inline.
- T3 [S3-S4] Differential + device: app builds and behaves without Play Services path,
  install + exercise on SM-P610, docs + mirror. Route: inline.
