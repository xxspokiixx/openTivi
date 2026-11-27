# Feature: Xtream Codes login + EPG + player features (MVP items 2-6)

Objective: own IPTV player per docs/04-own-app-blueprint.md §3: Xtream login (2), EPG (3),
multi-playlist + favorites + resume (4), TV app complete (5), plus a TiviMate-style UI
pass (user request). Blueprint §4 roadmap items stay post-MVP unless asked.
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
- S8: `PlaylistRepository.syncEpg(playlistId)` fetches the panel XMLTV (URL derived from
  the stored player_api base), parses and replaces that playlist's programmes in one
  transaction. Best-effort after a Xtream playlist add: failure keeps the playlist and
  surfaces a message.
- S9: Room schema v2: `EpgEntity` (playlistId, tvgId, start, stop, title, desc; indices
  playlistId, tvgId) + `EpgDao` (observeNowForPlaylist, observeForWindow, replace).
  fallbackToDestructiveMigration already configured.
- S10: Channel rows (mobile + TV) show the current programme title when one matches
  (start <= now < stop) via the shared PlaylistViewModel state.
- S11: Unit tests: XMLTV fixture (2 channels, 3 programmes, one malformed, one missing
  stop), gzip and xz variants, timestamp conversion, URL building. `gradlew :core:test`.
- S12: `EpgDao.observeForWindow(playlistId, windowStart, windowEnd)` returns programmes
  overlapping [windowStart, windowEnd) ordered by start;
  `PlaylistRepository.observeGuideForPlaylist` combines channels + window programmes.
- S13: `GuideLayout` (pure, JVM-testable): clamps programmes to the window, builds
  per-channel blocks (width from duration at 3dp/min, min 64dp), marks the block
  containing `now`, formats "HH:mm" labels, computes header ticks every 30 minutes.
  Shortcut (documented): gaps between programmes collapse visually; filler blocks
  deferred.
- S14: Mobile `GuideActivity`: 30-min tick header + channel rows with shared horizontal
  scroll, now-highlighted block, tapping a block plays that channel; "Guide" button on
  the mobile channel screen.
- S15: `gradlew :core:test :app-mobile:assembleDebug` green; device verification: grid
  renders blocks, tapping one starts playback.
- S16: Active playlist selection is shared state: stored in SharedPreferences
  ("greatest", key `active_playlist_id`); missing/deleted stored id falls back to the
  first playlist (pure resolver unit-tested). Both apps' channel lists follow it.
- S17: Mobile Playlists screen: lists playlists with channel counts, tap row sets it
  active, per-row delete with confirmation (active row marked). Entry via "Playlists"
  button; adding stays on the main screen via an "Add playlist" toggle. TV keeps
  current behavior until unit 6.
- S18: Deleting a playlist also deletes its EPG rows (orphan cleanup).
- S19: Device verification: two playlists added, switch between them, delete one,
  active selection persists across app restart.
- S20: Room schema v3 (one migration for both 4b+4c): `ChannelEntity.isFavorite`
  (Boolean, default false) + `PlaybackPositionEntity` (channelId PK, positionMs,
  durationMs, updatedAt). Destructive fallback already configured.
- S21: `ChannelDao.setFavorite(channelId, favorite)`; favorites filter in the mobile
  channel list (chip toggling "Favorites only"); star toggle per channel row. TV gets
  favorites in unit 6 (item 5).
- S22: `PlaybackDao.upsert` + `byChannel`; `PlaybackRepository` wraps it.
- S23: PlayerActivity: receives channelId extra; on open seeks to the saved position
  when 5s <= saved < duration - 10s; saves position on stop. Channel rows show a thin
  progress indicator when a position exists. (The unit-2 S2 "PlayerActivity MUST NOT be
  edited" ban was scoped to the upscaler unit; this unit owns player edits.)
- S24: Device verification (4b+4c): toggle star + filter + restart persistence; play a
  channel, exit, reopen — playback seeks near the saved position (logcat evidence).
- S25: TV app (item 5): left sidebar navigation (Live TV, Guide, Favorites, Playlists)
  driven by D-pad focus; Guide screen reuses GuideLayout with its own TV ViewModel;
  Favorites lists starred channels of the active playlist; Playlists lists playlists
  with select + delete. Channel cards show logos and now-playing.
- S26: `gradlew :app-tv:assembleDebug` green; device verification of the TV app on the
  tablet via adb D-pad keyevents: navigate sidebar, open guide, play a channel.
- S27: UI overhaul (TiviMate-style, user request "UI muy similar y bonita"): shared dark
  design language on both apps — deep dark background (#0E1116 family), dark surfaces,
  blue accent, 12-16dp rounded cards, consistent typography; channel logos via Coil
  (AsyncImage, placeholder = initial circle); mobile: top app bar with playlist switcher
  + bottom navigation (Live TV / Guide); TV: styled sidebar + cards. No new features.
- S28: Both apps assembleDebug green; structural device check (UI hierarchy dump);
  visual fidelity is verified by the user on device (agent cannot read screenshots in
  this runtime).

## Tasks

Unit 1 — Xtream login + live channels (DONE):
- T1: S2,S3,S5 — XtreamClient + XtreamParser + tests — inline — DONE, commit 57ca864
  (XtreamParserTest 3/3)
- T2: S4 — repository + ViewModel — inline — DONE, commit 57ca864 (atomic store)
- T3: S1,S6 — wizard UI both apps — inline — DONE, commit 57ca864
- T4: S6 device verification — inline — DONE (fake panel + playback; see L3)

Unit 2 — EPG sync (DONE):
- T5: S7,S11 — XtreamEpgParser + tests — inline — DONE, commit 1b27339 (4/4, RED first)
- T6: S8,S9 — sync + Room v2 — inline — DONE, commit 1b27339 (XtreamClientTest 2/2)
- T7: S10 — now-playing rows — inline — DONE, commit 1b27339
- T8: device verification — inline — DONE (Now: rows on device; 2 bugs fixed e06bbed, L5)

Unit 3 — Guide grid (DONE):
- T9: S13 — GuideLayout + tests — inline — DONE, commit 950e48b (4/4, RED first)
- T10: S12 — window query + flow — inline — DONE, commit 950e48b
- T11: S14 — GuideActivity + entry — inline — DONE, commit 950e48b
- T12: S15 — device verification — inline — DONE (grid + tap-to-play, 0 errors)

Unit 4a — Multi-playlist management (DONE, commit d0de72f):
- T13: S16 — ActivePlaylistResolver + prefs-backed state — DONE (ActivePlaylistResolverTest 3/3)
- T14: S18 — deletePlaylist EPG cleanup + counts query — DONE
- T15: S17 — PlaylistsActivity + entries — DONE
- T16: S19 — device: two playlists (Xtream fake + M3U test), manager shows "2 channels /
  4 channels", switch changes chip + channels both ways, active persists in prefs

Unit 4b — Favorites (DONE, commit c70c4e4):
- T17: S20,S21 — schema v3 (isFavorite + playback_positions in one migration) — DONE
- T18: S24 — device: star toggles (content-desc Favorite→Unfavorite), Favorites filter
  shows exactly the starred channel, isFavorite=1 persisted in DB

Unit 4c — Resume positions (DONE, commit c70c4e4):
- T19: S22,S23 — PlaybackDao/Repository + PlayerActivity channelId extra, resume seek,
  save on stop, row progress — DONE
- T20: S24 — device: saved 6903ms on exit; reopen continued from it (311230 → 312687
  monotonic across stops; delta test decisive — without resume the next save would be
  ~5s). Apple advanced stream reports an offset position on restore (PTS mapping); the
  monotonic continuation is what S23 pins.

Unit 5 — TV app complete (DONE, commit 142cf20):
- T21: S25 — TV sidebar (Live TV/Guide/Favorites/Playlists) + add form — DONE
- T22: S26 — device: TV app fetched its own Xtream playlist, grid shows cards with
  Now-playing, Guide renders ticks+blocks, playback from grid 0 errors (one transient
  failure was a dead adb reverse tunnel, not app code)

Unit 6 — UI overhaul (DONE, commits c70c4e4 + 142cf20):
- T23: S27 — shared dark scheme both apps, coil logos, top bar + playlist chip, filter
  chips, bottom nav, cards with initial/logos, TV sidebar styling — DONE
- T24: S28 — device structural checks passed (UI dumps above); visual fidelity left to
  the user on device (agent cannot read screenshots in this runtime)

## Log

- L1 (2026-11-26): User: "continua" after device-verified scaffold + Anime4K v1. Parent
  routing: blueprint MVP order (Xtream before CNN upscaler); CNN increment stays queued
  in anime4k doc. Subagent delegation unavailable (runtime permission denial) — inline.
- L2 (2026-11-26): Previous session interrupted by provider-side input rejection
  ("input rejected by content safety screening", nvidia/GLM backend — not workspace-
  controllable). Recovered uncommitted T1-T3 from git status; added missing S4
  transaction; completed verification. Mirror failure noted (later resolved, see L9).
- L3 (2026-11-26): Device run found fixture bug: fake panel master→master nesting →
  media3 "Loaded playlist has unexpected type". Fixed with real media-playlist variants.
  Gotcha: keyevent 111 (ESC) does not dismiss the IME on this device; BACK (4) works.
- L4 (2026-11-26): User: "continua". Unit 2 (EPG sync) per blueprint item 3. Scope split
  by parent: XMLTV parse + sync + now-playing rows; guide grid as later unit.
- L5 (2026-11-26): Two device-only bugs: (1) fetchBytes returned the stream outside
  withContext(IO) → NetworkOnMainThreadException swallowed by runCatching-to-empty
  parser; fixed by parsing inside Dispatchers.IO. Lesson: runCatching-to-empty hides
  Android-only exceptions; JVM tests cannot catch threading violations. (2) Fixture used
  time.gmtime with %z (local offset) → stamps ~16h in the future; fixed with localtime.
  Also: a stale python http.server held port 8765 — check the port owner first.
- L6 (2026-11-26): User: "continua". Unit 3 (guide grid) per blueprint item 3. Shortcut
  recorded: gaps collapse (no filler blocks). Engram mirror degraded this session.
- L7 (2026-11-26): User: "continua". Unit 4a (multi-playlist) started: blueprint item 4
  split by parent into 4a management / 4b favorites / 4c resume.
- L8 (2026-11-26): User: "continua con todos los items y fases hasta que cubras todo,
  tambien crea un UI muy similar y bonito para el usuario." Parent interpretation:
  finish blueprint items 4-5 and apply a TiviMate-style UI overhaul (project reference
  app); roadmap §4 items stay post-MVP. Assumption noted: "similar" = TiviMate look.
- L9 (2026-11-26): Engram mirror recovered mid-session (obs-4c79947b44ae942b saved);
  screening-discovery memory also persisted (obs-d9dd04fcca3d21e8).
- L10 (2026-11-26): Full-device pass findings: (1) adb reverse tunnels die on adb
  reconnect — re-check `adb reverse --list` before blaming playback code (one TV
  playback "Source error: Failed to connect" was exactly this). (2) combine() accepts
  max 5 typed flows; 6 falls to the Array<Any?> overload — nest combines instead.
  (3) material-icons-core is no longer a transitive dep of material3 in BOM 2026.11.01.
  (4) Icons.Outlined.Star is an extension property — aliasing the import breaks the
  receiver. (5) PowerShell background syntax: `cmd &` is invalid; use the runtime's
  background flag. All 8 blueprint MVP items (§3) + TiviMate-style UI (S27) delivered.
