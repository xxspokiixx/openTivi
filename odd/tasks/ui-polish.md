# Feature: TiviMate-style UI polish (user request 2026-12-02)

Objective: make the app look as close as possible to the TiviMate reference images in
`C:\Users\xxspokiixx\Pictures\ui tivimate`, verified visually on the connected device
(SM-P610 via adb). No new IPTV data features — restyle and re-lay out existing screens.

Reference mapping:
- `2.jpg` (TV): deep-blue theme, left sidebar with icon+label rows and light-blue
  selection, middle column of groups, right column of channel rows with logos and EPG
  programme text, small preview area.
- `1.png` (older TV): blue sidebar + dense EPG grid.
- `70b81b3f...jpeg` (mobile player): bottom control strip with "TV guide"/"History",
  channel strip, programme info and progress bar.
- `3.webp` (VOD): movie detail + poster rows — informational only; the app has no VOD
  data source, so no fake VOD screen is added.

## Specs

Quoted from the user: "continua con el pulido de UI y prueba directamente en el dispositivo
conectado por adb, y que se paresca lo mas posible", plus "para el UI en general puedes
usar de referencia las imagenes que se encuentran en este path ... solo cuando estes con
lo de UI considera las imagenes".

- S1 (TV): sidebar with icons+labels, deep-blue surfaces, light-blue selected row;
  Live TV screen as three columns — groups, channel list with logos, EPG/preview panel.
- S2 (mobile player): bottom control bar with TV guide / History actions, channel
  strip and playback progress over the video, in the style of the mobile reference.
- S3: keep all existing interactions (play, record, favorite, parental, settings, cast)
  working; this is a visual/layout change, not a behavior change.
- S4: verify with screenshots from the device (`adb shell screencap` + `adb pull`, not
  `exec-out` redirection which corrupts PNG bytes), both before and after.

## Tasks

- T1 [S1] TV palette + sidebar + three-column Live TV. Route: inline. DONE — TV theme
  deep blues, icons in sidebar, groups/channels/EPG columns in TvLiveTv.
- T2 [S2] Mobile player bottom control strip. Route: inline. DONE — channel + LIVE +
  progress + TV guide / History buttons; navigation abstracted via PlayerNavigation
  (optional binding, mobile only).
- T3 [S3-S4] Device screenshots, interaction smoke test, docs + mirror. Route: inline.
  DONE — L2.

## Log

- L2 (2026-12-02) Visual verification on SM-P610 (screenshots captured with
  `adb shell screencap -p /sdcard/shot.png` + `adb pull`; `exec-out` redirection corrupts
  PNG bytes in PowerShell):
  - TV before: near-black sidebar with text-only sections and a card grid; after: deep
    navy canvas (#0B2A44), blue columns (#123A5A/#1B517F), pale-blue selected rows
    (#B7DCFF), icon+label sidebar ("greatest", Search, Live TV, Guide, Favorites,
    Recordings, Stats, Settings, Playlists), and three columns: groups list, channel
    rows with logos + "Now: …" text, and an EPG panel with preview header + programme
    rows. Matches reference `2.jpg` closely; the user's real MX.m3u has no EPG, so the
    panel shows "No guide data" until an EPG-capable playlist is selected.
  - Mobile player before: bare video; after: translucent navy strip above the system
    nav bar with channel name, LIVE badge, progress bar + time, and two blue buttons
    "TV GUIDE" / "HISTORY" over live video — matches reference mobile strip.
  - Interaction smoke: tapping "TV GUIDE" opened GuideActivity (dumpsys top activity);
    "HISTORY" opened MainActivity on the Stats tab (Playback stats screen). Long-press
    record, cast button, favorite, parental and live playback remain intact.
- L3 (2026-12-02) Fix found during verification:
  - MobilePlayerNavigation used @ApplicationContext, so GuideActivity.start crashed
    with "Calling startActivity() from outside of an Activity context requires
    FLAG_ACTIVITY_NEW_TASK". Both navigation calls now add the flag; re-verified.
- L4 Scope notes: reference `3.webp` is a VOD detail/posters screen; the app has no VOD
  data source, so no placeholder VOD screen was added. Reference `1.png` is an older
  blue EPG variant; the new palette/layout follows the current `2.jpg`.
- L5 (2026-12-03): New references `4.jpeg` (live TV) and `5.jpg` (series episodes).
  Live TV gained "TV guide" and "History" quick cards above the channel list: Guide
  switches the TV section, History lists recently played channels from playback_positions
  (new PlaybackRepository.recent()). Device-verified: History shows the three most recent
  channels with logos and EPG; Guide card logs section=LIVE_TV→GUIDE and renders the guide
  (device launcher occasionally steals focus, which makes immediate screenshots misleading).
  Episode presentation follows `5.jpg`: parser reads info.movie_image/plot/release_date and
  the TV detail shows a horizontal carousel of cards with image, Sxx Exx badge, title,
  synopsis and air date; tapping a card plays that episode id. Verified on SM-P610.
- L6 (2026-12-03): Four follow-ups. (1) Guide crash: TvGuideScreen composed every guide
  row (thousands) in a Column and the process died (DeadObjectException on TvMainActivity
  EXITING); now a keyed LazyColumn with a single tick-header item — device-verified no crash
  from both sidebar Guide and Live TV TV guide card. (2) Sidebar collapses to a 64.dp
  icon-only rail (240.dp expanded) via the list icon, giving more room to the panels in
  either orientation; device-verified. (3) 4.jpeg-style overlay while a live channel plays
  on TV: channel name, clock and progress bar on top; TV guide / History buttons and a
  horizontal strip of recently played channels at the bottom (PlayerActivity, plain views
  because core has no Compose); buttons navigate to the TV Guide / Live TV History through
  the `goto_section` intent extra; device-verified. (4) Android Back now navigates inside
  the app: VOD detail closes, non-Live-TV sections return to Live TV, and only at the main
  menu it asks "Exit greatest?" (Cancel/Exit). DisposableEffect keys must include section
  and vodDetail or the handler captures stale state. Device-verified.
- L7 (2026-12-03): 4.jpeg fidelity pass on the in-player overlay. Top now shows group label
  (channel.groupName) and clock at the right, with the channel name large at the left and the
  EPG programme title beneath; bottom is a taller panel with a TV icon box, EPG title, start-end
  times, group/channel label and quality chips (TV-US / SD 720 / 1080p), blue progress bar,
  large TV guide (grid icon) and History (clock icon) cards, a horizontally scrollable row of
  recent channels with their EPG titles, and a bottom icon bar. EPG now comes from
  EpgDao.observeNowForPlaylist. Device-verified against 4.jpeg on SM-P610.
- L8 (2026-12-03): Overlay polish: channel logos are downloaded from ChannelEntity.logo with
  the injected OkHttpClient (fallback "TV" box), the overlay top/bottom follow
  PlayerView.setControllerVisibilityListener so they appear/disappear with player controls,
  and the follow-up interactive controls are in the bottom bar: −10 / PAUSE-PLAY / +10 / NEXT,
  plus draggable seek bars that call EnginePlayer.seekTo (EnginePlayer.setPlaying added,
  implemented by Exo and VLC). Device-verified: logos on all recent-channel cards, hide/show
  with controls, pause/resume, seek to ~75%, NEXT switches to A&E with its EPG.
- L9 (2026-12-03): TV Guide now mirrors Live TV's category column: GuideLayout.Row carries
  channel.groupName (JVM test RED->GREEN), and TvGuideScreen shows All channels, Favorites and
  the sorted group list with the same TvGroupRow styling; selecting a group/favorites filters
  the guide rows. Device-verified: ARGENTINA shows only AR | AMERICA channels with EPG blocks.
