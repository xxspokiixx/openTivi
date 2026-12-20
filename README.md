# openTivi v0.1.23

![openTivi banner](banner.jpeg)

A full-featured IPTV player for Android TV and Android Auto. Bring your own M3U playlist, local playlist file, or Xtream Codes portal: openTivi organizes live channels, EPG, movies and shows into one fast, keyboard/remote-first interface.

> openTivi is a player, not a content provider. It does not ship, host, or endorse any streams, playlists, or EPG data.

## Highlights

- **Xtream Codes + M3U + local files** with full catalog sync, auto-refresh, and category mapping.
- **Live TV with EPG**: channel groups, favorites, catch-up, reminders, and TS recording.
- **Real VOD libraries**: movies and series with categories, posters, progress tracking, favorites, and on-demand episode lists.
- **Two playback engines**: ExoPlayer (Media3) and mpvRx (libmpv) with hardware decoding, track selection, filters and shaders.
- **Search across everything**: channels, programs, movies and shows with artwork, grouped sections with artwork, 10 results per column and a two-column carousel; voice input included.
- **Built for the TV remote**: D-pad navigation, fullscreen overlays, multiview with per-tile play/pause and a long-press options menu, sleep timer, parental PIN.
- **Android Auto video**: a separate Car App entry ("openTivi Video") renders the current stream on the car surface while the media session keeps audio. **Video in motion** in Settings → Playback disables the speed-based driving guard with an explicit opt-in disclaimer; when no speed source exists (TV, denied location, no fix) playback is treated as parked. **Accept any Android Auto host** is on by default so non-certified head units can connect; turn it off to restrict binding to the signed Google host allowlist.
- **Self-update**: checks GitHub releases on startup and installs a newer APK from inside the app.
- **Adaptive layouts**: all playlist source tabs stay reachable on phone-sized screens; the live preview stays compact so the guide has room.
- **Recordings**: start and stop from the guide or player, then play completed recordings locally.

## Screenshots

All screenshots are real captures from an Android TV device using a live Xtream portal.

| | |
|---|---|
| ![TV guide and EPG](docs/screenshots/01-tv-guide.png) | ![Movie library](docs/screenshots/02-movies.png) |
| *TV guide with live channels and EPG* | *Movie library with provider categories* |
| ![Movie details](docs/screenshots/03-movie-detail.png) | ![Shows library](docs/screenshots/04-shows.png) |
| *Movie details, resume and favorites* | *Series library filtered by category* |
| ![Episode list](docs/screenshots/05-series-detail.png) | ![Fullscreen playback](docs/screenshots/06-player.png) |
| *Season and episode list from `get_series_info`* | *Fullscreen playback overlay* |
| ![Playback settings](docs/screenshots/07-playback-settings.png) | ![Playlists](docs/screenshots/08-playlists.png) |
| *Engine, decoders, buffer and AFR settings* | *Synced portal: channels and VOD counts* |
| ![Search](docs/screenshots/09-search.png) | ![My list](docs/screenshots/10-my-list.png) |
| *Unified search: channels, programs, movies, shows* | *Favorites, watchlist and history* |
| ![Add playlist](docs/screenshots/11-add-playlist.png) | |
| *Add M3U, local file, or Xtream portal* | |

## Features

### Sources and EPG

- Add playlists from an M3U URL, a local M3U/M3U8 file, or an Xtream Codes portal (server, user, password).
- Choose whether a playlist contributes TV channels and/or VOD; update everything at once or a single playlist.
- XMLTV EPG sources with time offset, past-days retention, description storage, and scheduled synchronization via WorkManager.
- Channel groups (including custom groups), reordering, copy/move, visibility, blocklists, manual TVG ID override, and UDP/RTP proxy rewriting.
- Backup and restore of preferences, playlists and EPG sources as JSON.

### Live TV

- Channel zapping with previous-channel recall, number/position ordering and per-channel custom names.
- EPG grid by day with "now" marker, program details, reminders and one-tap recording.
- Catch-up support (default, append, flussonic, shift) with configurable catch-up window.
- TS/HTTP recording into a user-selected folder, with scheduled, ongoing, completed and failed states.
- Parental PIN with configurable unlock duration and blocked channels.

### Movies and shows

- Full Xtream VOD catalog: categories, posters, ratings, year, genre, plot and cast.
- Movies with **resume playback**, progress bars, favorites and "My list" integration.
- Series with lazily loaded seasons/episodes, last-episode memory and per-episode resume.
- VOD detection in M3U playlists by URL pattern or media extension, plus VOD-only playlists.
- Unified search over channels, EPG programs, movies and shows, with mic input.

### Playback

- ExoPlayer (Media3) with HLS/DASH support, configurable buffer sizes, hardware/software decoders, tunneling, surround preference, decoder fallback, and HTTP 404 stream fallback (`.ts` ↔ `.m3u8`).
- mpvRx (libmpv) with GPU output, hardware decode modes, debanding, deinterlacing, HDR tone mapping, brightness/contrast/saturation/gamma/hue controls, and user-provided GLSL shader chains.
- Audio, video and subtitle track selection, playback speed, seek by remote keys, sleep timer, auto frame rate, audio passthrough, and external player handoff.
- Fullscreen player overlay with resolution/codec/FPS badges, progress and quick controls.
- **Multiview** with up to three additional synchronized tiles: all tiles keep playing, audio focus follows the selected tile, each tile has play/pause and a long-press options menu, and the channel picker searches all channels across every category.

### Platform

- Android TV Leanback launcher banner and D-pad-first Compose UI (also usable on touch devices).
- Android Auto media browser service with playlists, groups, favorites and browsable folders.
- English and Spanish UI strings, material palette with multiple accent/background schemes.
- Terms of use gate, clear "no content provided" disclaimer, no account or telemetry required.

## Verified catalog

Against a real Xtream portal, openTivi synced **22,674 movies**, **45 VOD categories**, **2,688 series**, and **7,861 live channels**. Both engines were exercised on a real device with VOD (`.mkv`) and live (`.ts`) streams, with no source or stream-unavailable errors.

## Build

Requirements: Android SDK 36, JDK 21, Android Studio (optional).

```bash
# local.properties
sdk.dir=/path/to/Android/Sdk

# debug keystore expected by the build (never commit it)
keytool -genkeypair -v -keystore debug.keystore -alias androiddebugkey \
  -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

The Gradle wrapper in this repository is the POSIX script. On Windows, invoke it through Java:

```bash
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain assembleDebug
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest
```

Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Unit tests need JDK 21 because Robolectric validates SDK 36 against Java 21.

## Mi Hogar catalog

The dedicated **Mi Hogar** section ships a bundled playlist at `app/src/main/assets/mihogar.m3u`, built from Mi Hogar TV's cached TV-Más catalogs. The generator prefers direct HLS URLs and skips signed/temporary ones, so streams do not expire:

```bash
python tools/build_mihogar_from_tvmas.py <decrypted-catalog-1.json> [decrypted-catalog-2.json ...]
```

The section has three tabs (channel guide, movies, series), alphabetically sorted category chips and a channel search scoped to this section only. The imported playlist carries its own `User-Agent` (`Mozilla/5.0`) because some hosts reject the default VLC agent.

## Stack

Kotlin, Jetpack Compose + Material 3, Room, WorkManager, OkHttp + Moshi, Media3 ExoPlayer, libmpv (mpvRx), Coil, Kotlin Coroutines/Flow.

## Releases

Pushing a version tag such as `v0.1.15` triggers the `Release` GitHub Actions workflow, which builds the debug APK and publishes a GitHub Release with generated notes for every significant change.

Recent releases:

- **v0.1.23** — Channel lists are read in 2,000-row chunks and combined, so no SQLite cursor exceeds Android's 2 MB CursorWindow limit during playback.
- **v0.1.22** — Lightweight channel, movie, series and episode queries avoid Android's 2 MB CursorWindow limit; full stream URLs are fetched on demand at playback. TV/Xtream and XuGar categories stay scoped separately.
- **v0.1.21** — Fixes the oversized channel row that crashed playback, restores forced mpvRx for XuGar live and torrent playback, and keeps TV/Xtream and XuGar categories strictly separated across TV, movies, shows, search and lists even if the playlist is renamed.
- **v0.1.20** — Phones no longer force the native mpvRx engine for XuGar live or torrent files; an unclean playback exit is recorded in `Android/data/com.aistudio.tvplayer.k7m2vx/files/crash-last.txt` for diagnosis.
- **v0.1.19** — Phone playback stability: bounded startup image prefetch, background refresh deferred during playback, guarded live/mpv paths, and a persistent last-crash stack trace for diagnosis.
- **v0.1.18** — TV and XuGar TV categories are always scoped separately; XuGar en Vivo is first and the default category in XuGar TV. Also warms startup images, refreshes lists in the background, shows a loading spinner while a torrent starts, and tightens the guide toolbar.
- **v0.1.17** — Android TV fixes: Xugar en vivo channels restored after playlist refresh, Strorrent playback errors no longer close the app, Settings DPAD OK activates every row, and focus is high-contrast white.
- **v0.1.16** — car video accepts any Android Auto host by default (switch to restrict to the signed Google allowlist), treats unknown speed as parked so playback works without a location fix, and hardens the Car App host validation path.
- **v0.1.15** — distinguishes the Car App entry from the audio-only media player and reloads the car video surface when the channel URL changes.
- **v0.1.14** — shows video in Android Auto from the media-session playback source.
- **v0.1.13** — multiview controls, launcher icon and Strorrent playback fixes.

The car video service uses the Car App Library signed-host allowlist only when **Accept any Android Auto host** is off. With the default on, any car host can bind — this is intentional for compatibility with non-certified units and Desktop Head Unit; the tradeoff is that a local app could impersonate a host, so restrict it on devices where the host identity is known.

## License

See [LICENSE](LICENSE).
