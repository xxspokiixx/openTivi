# Feature: Xtream Codes login + EPG (MVP items 2-3)

Objective: load real-provider playlists via Xtream Codes (host/user/pass) and show EPG
data. This unit delivers the Xtream login + live channels slice; EPG sync is the next
unit. Blueprint order: docs/04-own-app-blueprint.md §3 items 2-3.
Branch: main · Delivery strategy: single-pr · Test runner: Gradle (:core test)

## Specs

- S1: Playlist setup offers two modes: "M3U URL" (existing behavior) and "Xtream Codes"
  (fields: server host, username, password) in both app-mobile and app-tv, sharing the
  PlaylistViewModel. Mode defaults to M3U.
- S2: `XtreamClient` fetches `player_api.php?username=U&password=P&action=get_live_streams`
  (and `get_live_categories` for group names) over HTTPS-prefixed host, using the shared
  OkHttp client and the GreatestPlayer User-Agent.
- S3: `XtreamParser` (pure function, Gson-based) parses the JSON arrays into ChannelDraft
  (name, stream URL `host/live/user/pass/{stream_id}.m3u8`, logo `stream_icon`,
  group from category map, tvgId `epg_channel_id`). Malformed/missing fields are skipped,
  never throws. JSON nulls and string/number type variance tolerated.
- S4: `PlaylistRepository.addXtreamPlaylist(host, user, pass)` fetches + parses + stores in
  one transaction; playlist.url stores the player_api base URL for later EPG sync;
  failures surface as error message in UiState (same as M3U path).
- S5: Unit tests: parser handles a realistic get_live_streams fixture (3 items, one with
  missing fields) + category mapping + URL building. `gradlew :core:test` green.
- S6: Playback of a Xtream channel works through the existing PlayerActivity (no player
  changes) because stream URLs are stored fully-formed.

## Tasks

- T1: S2,S3,S5 — XtreamClient + XtreamParser + tests — route: inline — DONE, commit
  57ca864; XtreamParserTest 3/3 (`:core:test` green: 9/9 incl. M3U + Anime4K suites)
- T2: S4 — repository + ViewModel — route: inline — DONE, commit 57ca864; playlist +
  channels stored atomically via `database.withTransaction` (fetch/parse outside the txn)
- T3: S1,S6 — wizard UI in both apps — route: inline — DONE, commit 57ca864; mode chips
  (M3U URL / Xtream Codes) + host/user/pass fields in MainActivity and TvMainActivity
- T4: device verification via adb (SM-P610) — route: inline — DONE: pm clear → Xtream
  wizard → host 127.0.0.1:8765 (fake panel via adb reverse) → "Channels (2)" with both
  fake channels grouped under "Fake Category" (category mapping OK) → Watch →
  PlayerActivity resumed, zero playback errors in logcat, app CPU 67.7% (decoding).
  Fixture fix commit after 57ca864 (see L3).

## Log

- L1 (2026-11-26): User: "continua" after device-verified scaffold + Anime4K v1. Routing
  decision by parent: follow blueprint MVP order (Xtream before CNN upscaler) because it
  makes the app usable with real providers; CNN increment stays queued in anime4k doc.
  Subagent delegation unavailable (runtime permission denial) — inline route declared.
- L2 (2026-11-26): Previous session was interrupted by a provider-side input rejection
  ("input rejected by content safety screening", nvidia/GLM backend filter — not
  workspace-controllable). This session recovered the uncommitted T1-T3 work from git
  status, added the missing S4 transaction, and completed verification. Engram mirror
  write failed with [foreign-project] (runtime session not resolved) — local doc is
  authoritative; mirror pending resync.
- L3 (2026-11-26): Device run found a fixture bug: fake panel served a master playlist
  whose variant was another master → media3 "Loaded playlist has unexpected type"
  {contentIsMalformed=true, dataType=4}. Fixed by pointing variants at real media
  playlists (mux url_0 variant, apple v5/prog_index). Automation gotcha recorded:
  `input keyevent 111` (ESC) does not dismiss the IME on this device — the Load button
  (y≈606) stayed covered and taps silently missed; BACK (keyevent 4) works. M3U control
  flow reproduced first to prove the tap harness.
