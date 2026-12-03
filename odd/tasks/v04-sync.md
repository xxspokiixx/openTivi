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
  Route: inline. DONE — 8196adc.
- T2 [S1] Core sync: payload models + pure `SyncMerge` (RED tests first), SyncPrefs,
  SyncEngine (OkHttp), Hilt bindings. Route: inline. DONE — 8196adc (7 new merge tests).
- T3 [S2] Settings UI both apps + wiring (app start, favorite toggle, position save).
  Route: inline. DONE — 0b88c69.
- T4 [S3-S4] Differential + device two-device simulation + docs + mirror. Route: inline.
  DONE — L2.

## Log

- L2 (2026-12-02) Device verification (SM-P610), two-device simulation on one device:
  - Device A (dev-testa): favorite set on "Apple via Xtream"; Settings → Sync now →
    "Synced (1 fav, 2 pos)"; server state.json holds the favorite URL and both playback
    positions (last-write-wins payloads).
  - Device B (dev-testb): `pm clear` (fresh id), same M3U playlist re-added via deep
    link + fake Xtream playlist re-added (matching URLs), sync configured; the app-start
    pull ran automatically (last_sync_at written without any tap) and Settings → Sync now
    applied "Synced (1 fav, 2 pos)" — the favorite came back (row star shows
    "Unfavorite" = favorited). Positions for matching URLs were upserted.
  - A favorite whose URL is not present on a device is correctly skipped (device B
    before the Xtream playlist existed).
  - Unconfigured behavior unchanged (S3): all v0.3 flows ran before sync was configured.
- L3 (2026-12-02) Fixes found during verification:
  - Manifest regression from the cast edit: `android:usesCleartextTraffic` ended up
    orphaned outside `<application>` — cleartext silently blocked ("CLEARTEXT
    communication ... not permitted"), caught by the first sync attempt. Restored inside
    the tag; this also un-blocked http IPTV playlists generally.
  - SyncPrefs needed `@ApplicationContext` (Dagger MissingBinding on raw Context).
  - adb `input text` mangles URLs through PowerShell quoting — the device check wrote
    shared_prefs directly (debug build) to configure sync; the Settings UI itself is
    plain text fields.
- L4 Notes: favorites = set union in v1 (an un-favorite does not beat another device's
  favorite); positions = LWW by updatedAt; the sync server is single-file Python stdlib
  with a JSON file store, run behind TLS for internet use.
