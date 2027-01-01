# JustPlayer as a selectable player engine (alongside ExoPlayer and mpvRx)

Objective: make JustPlayer a third selectable Player engine in Settings > Playback (and the engine chips in mpvRx filters), usable for openTivi playback on devices where JustPlayer (`com.brouken.player`) is installed.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.5.0). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "agrega justplayer como player usable en la app, asi como tenemos exoplayer y mpv"
S2. `PlayerEngine` adds `JUSTPLAYER("justplayer")`; Settings > Playback > Player engine cycles ExoPlayer -> mpvRx -> JustPlayer -> ExoPlayer and shows `engine_justplayer`; mpvRx filters dialog engine chips include JustPlayer. Selecting JustPlayer without the app installed shows a clear status and leaves the engine unchanged; manifest `<queries>` declares `com.brouken.player`.
S3. When JustPlayer is selected, playback routes to JustPlayer via `PlayerController.openInExternalPlayer` (which targets `com.brouken.player` first) for live channels, Movies, Shows episodes and XuGar Movies/Series; resume position passed via `position` extra for JustPlayer API. When JustPlayer is launched no in-app fullscreen state is left behind; returning to openTivi lands on the previous screen. Internal engines stay unchanged when ExoPlayer/mpvRx selected.
S4. Build, unit tests, QA on P610 + Shield (engine cycle + JustPlayer launch for live and VOD), commit, push, release.

## Tasks
T1 (S2/S3): PlayerEngine enum, preferences parsing, Settings cycle/strings, MpvRxFiltersSheet chip, manifest queries, PlayerController JustPlayer availability + external intent position extra, ViewModel routing for live/movie/episode/XuGar, switchEngine guard, OSD badge.
T2 (S4): unit tests + build devDebug/release, QA P610 + Shield, release v0.5.1 (versionCode 74), HANDOFF/Engram.

## Log
L1 (2027-01-01): "agrega justplayer como player usable en la app, asi como tenemos exoplayer y mpv"
L2 (2027-01-01): Implemented:
- `PlayerEngine.JUSTPLAYER("justplayer")`; Settings > Playback cycles ExoPlayer -> mpvRx -> JustPlayer and shows `engine_justplayer` ("JustPlayer (External)"/"JustPlayer (Externo)"); mpvRx Filters & Shaders engine chips include JustPlayer (FlowRow); OSD badge shows "JustPlayer".
- Manifest `<queries>` declares `com.brouken.player`; `PlayerController.isJustPlayerAvailable()` guards selection: without JustPlayer installed `setPlayerEngine` shows `justplayer_not_installed` and keeps the current engine.
- Playback routing when engine is JustPlayer: live channels (after titan bridge if needed), Movies, Shows episodes, XuGar Movies/Series and Strorrent direct streams launch JustPlayer through `openInExternalPlayer` (title + optional resume `position` extra); `switchEngine` leaves the current internal stream alone; `playMedia` keeps falling back to ExoPlayer for internal paths (recordings/multiview).
- `StrorrentPlaybackPlanner.engineChain` with global default JustPlayer uses `[JUSTPLAYER, EXOPLAYER, MPVRX]` for non-local streams `auto`; local torrent files keep mpv first; `playStrorrentStream` clears dialog `playbackOpen` after launching external.
- Strorrent detail dialog layout fix (reported: links hidden under More like this): compact inline More like this row (150x44dp cards with 30x36 poster, label on the same row), taller dialog (0.92 height for both modes), smaller 56dp backdrop in episodes mode so stream links and episodes grid show with room and stay scrollable.
L3 (2027-01-01): QA Shield + P610 (devDebug): Settings shows JustPlayer (External) and persists `playerEngine=justplayer`; JustPlayer launched for live channel on both (Watch -> `com.brouken.player/.PlayerActivity`), Strorrent King stream on Shield played in JustPlayer; Strorrent dialog shows compact More like this + 2-3 visible links on Shield and 3 on P610, episodes mode shows backdrop/plot/More like this/seasons/episode grid; unit tests `StrorrentUpgradeTest` (incl. JustPlayer chain), `SettingsSliderNavigationTest` green. Restored prefs (Shield exoplayer, P610 mpvrx; external off).
