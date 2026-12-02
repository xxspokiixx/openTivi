# Feature: Multi-device sync (roadmap §4, column v0.4)

Objective: sync favorites and playback positions across devices through a user-provided
sync server (own backend). Branch: main (repo convention) · Delivery: auto-chain
work-unit commits · Test runner: Gradle (`:core:testDebugUnitTest`, both `assembleDebug`,
device SM-P610 via adb).

Design decisions (v1, smallest complete):
- Server: `sync-server/greatest_sync_server.py`, Python stdlib only, single file:
  `POST /sync/<token>/merge` (push local state, returns merged state) and
  `GET /sync/<token>/state`. State persisted to a JSON file; token chosen by the user.
- Identity: channels are keyed by **URL** across devices (local autoincrement ids do not
  match between installs).
- Semantics: playback positions = last-write-wins by updatedAt; favorites = set union
  (a favorite propagates; un-favoriting does not beat another device's favorite in v1).
- Client: `SyncPrefs` (url/token/deviceId), pure `SyncMerge` (JVM-tested), `SyncEngine`
  (one OkHttp POST per sync; runs on app start, after favorite/position changes with a
  60 s debounce, and from Settings "Sync now").
- Cleartext HTTP to a user-configured host is the same trust model as IPTV panels.

## Specs

Quoted from the user request "continua con chromecast y luego sync multi-dispositivos"
and the blueprint §4 row "Multi-device sync (own backend, optional)":

- S1: with a sync server configured, a device's favorites and playback positions
  propagate to other devices sharing the same token; on app start a device pulls the
  merged state and applies it.
- S2: Settings (mobile and TV) expose sync server URL, token, device id (read-only), a
  "Sync now" action and the last sync result.
- S3: without a sync server configured, both apps behave exactly as before.
- S4 (device): two-device simulation on SM-P610 — sync a favorite + position, clear app
  data (fresh device id), reconfigure, verify they come back on the first sync.

## Tasks

- T1 [S1] Server: `sync-server/greatest_sync_server.py` + README (run instructions).
  Route: inline.
- T2 [S1] Core sync: payload models + pure `SyncMerge` (RED tests first), SyncPrefs,
  SyncEngine (OkHttp), Hilt bindings. Route: inline.
- T3 [S2] Settings UI both apps + wiring (app start, favorite toggle, position save).
  Route: inline.
- T4 [S3-S4] Differential + device two-device simulation + docs + mirror. Route: inline.
