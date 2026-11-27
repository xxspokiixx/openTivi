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
- S7: `XtreamEpgParser` streams an XMLTV document (never DOM) into ProgrammeDraft
  (channel `tvgId`, start/stop epoch millis from `yyyyMMddHHmmss Z` timestamps, title,
  desc). Accepts plain, gzip (0x1f 0x8b magic) and xz (0xFD '7zXZ' magic) byte input.
  Malformed entries/elements are skipped, never throws.
- S8: `XtreamClient.epgUrl(host, user, pass)` builds `xmltv.php?username=U&password=P`;
  `PlaylistRepository.syncEpg(playlistId)` fetches the panel XMLTV, parses and replaces
  that playlist's programmes in one transaction. Triggered best-effort after a Xtream
  playlist add succeeds: a sync failure must not fail the playlist add and surfaces as a
  separate message.
- S9: Room schema v2: `EpgEntity` (playlistId, tvgId, start, stop, title, desc; indices
  on playlistId and tvgId) + `EpgDao` (replaceForPlaylist, observeNowForPlaylist(now)).
  fallbackToDestructiveMigration already configured.
- S10: Channel rows (mobile + TV) show the current programme title when one matches
  (start <= now < stop) via the shared PlaylistViewModel state. Full guide grid is a
  later task, not this unit.
- S11: Unit tests: XMLTV fixture with 2 channels and 3 programmes (one malformed, one
  missing stop), gzip and xz variants, timestamp conversion, URL building. `gradlew
  :core:test` green; both apps assembleDebug.
- S12: `EpgDao.observeForWindow(playlistId, windowStart, windowEnd)` returns programmes
  overlapping [windowStart, windowEnd) ordered by start;
  `PlaylistRepository.observeGuideForPlaylist` combines channels + window programmes.
- S13: `GuideLayout` (pure, JVM-testable): clamps programmes to the window, builds
  per-channel blocks (width from duration at 3dp/min, min 64dp), marks the block
  containing `now`, formats "HH:mm" labels, computes header ticks every 30 minutes.
  Known simplification (shortcut: gaps between programmes collapse visually, upgrade
  when the grid needs filler blocks).
- S14: Mobile `GuideActivity` (core/guide, declared in app-mobile manifest like
  PlayerActivity): 30-min tick header + channel rows with shared horizontal scroll,
  now-highlighted block, tapping a block plays that channel; "Guide" button on the
  mobile channel screen. TV entry stays for blueprint item 5.
- S15: `gradlew :core:test :app-mobile:assembleDebug` green; device verification with
  the fake panel: grid renders programme blocks and tapping one starts playback.

## Tasks (unit 3: guide grid, mobile)

- T9: S13 — GuideLayout + tests (RED → GREEN) — route: inline — DONE, commit 950e48b;
  GuideLayoutTest 4/4 (clamping+now, null stop, placeholder, ticks); RED observed as
  2 failures (zone mismatch in the test itself — fixed by injecting UTC)
- T10: S12 — DAO window query + repository flow — route: inline — DONE, commit 950e48b
- T11: S14 — GuideActivity + GuideViewModel + manifest + Guide button — route: inline —
  DONE, commit 950e48b; placed in app-mobile (core has no Compose deps; TV is item 5)
- T12: S15 — device verification — route: inline — DONE: fresh wizard run → Guide button
  → grid renders ticks every 30 min from 17:30, both channels with 5 clamped blocks
  ("Sports Prime 17:24" = clamped to window start), tap "Movie Marathon" → PlayerActivity
  resumed, 0 playback errors, CPU 126% decoding.

## Tasks (unit 2: EPG sync)

- T5: S7,S11 — XtreamEpgParser + tests (RED → GREEN) — route: inline — DONE, commit
  1b27339; XtreamEpgParserTest 4/4 (plain, gzip, xz, garbage), RED observed as compile
  failure before the parser existed
- T6: S8,S9 — epgUrl + fetchBytes + EpgRepository sync + Room v2 — route: inline — DONE,
  commit 1b27339 (schema 2.json exported); XtreamClientTest 2/2 for epgUrlFromApiBase
- T7: S10 — now-playing in channel rows (mobile + TV) — route: inline — DONE, commit
  1b27339; UiState.epgNow map (tvgId -> title) via EpgDao.observeNowForPlaylist
- T8: device verification: fake panel serves XMLTV, guide shows on device — route:
  inline — DONE: fresh pm clear → Xtream wizard → both rows show current programme
  ("Now: Apple Morning Show", "Now: Fake News Hour"). Two bugs found on device and
  fixed in commit e06bbed (see L5).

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
- L4 (2026-11-26): User: "continua". Unit 2 (EPG sync) started per blueprint item 3
  ("EPG: XMLTV (gzip/xz) parse, per-playlist mapping, guide grid (mobile)"). Scope split
  by parent: this unit = XMLTV parse + sync + now-playing rows; full guide grid stays a
  later unit (UI-heavy, also touches TV item 5).
- L5 (2026-11-26): Two device-run bugs, both invisible to JVM tests. (1) fetchBytes
  returned the OkHttp stream outside withContext(IO), so the parser read the network on
  the Main thread → NetworkOnMainThreadException swallowed by the parser's runCatching
  into an empty list: empty epg table, no error message. Fix: parse inside
  withContext(Dispatchers.IO) in syncEpg. Lesson: a runCatching-to-empty parser hides
  Android-only exceptions; JVM suites cannot catch threading violations. (2) Fixture
  generator used time.gmtime (UTC wall clock) with %z (local offset) → programme epochs
  ~16h in the future; fixed with time.localtime. Also: a stale python http.server from
  a previous session held port 8765 and served the old fixture — check the port owner
  before blaming the app.
- L7 (2026-11-26): User: "continua". Unit 3 (guide grid, mobile) implemented: pure
  GuideLayout (clamping/widths/ticks, zone injected for determinism) + GuideActivity in
  app-mobile with shared horizontal scroll across rows. Known simplification (S13
  shortcut): gaps between programmes collapse — filler blocks deferred. Engram mirror
  degraded ([foreign-project] + HTTP degradation notices) — local doc authoritative.
