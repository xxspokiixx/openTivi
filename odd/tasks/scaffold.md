# Feature: greatest scaffold (Android + Android TV IPTV player)

Objective: compile-ready Gradle project per docs/04-own-app-blueprint.md — `:core`, `:app-mobile`,
`:app-tv`, Hilt, Room, Media3, M3U parser with unit test, mobile add-playlist → channel list →
playback vertical slice, minimal TV shell, upscaler extension point (Anime4K GLSL via Media3
effects, documented).
Branch: main (fresh repository) · Delivery strategy: single-pr · Test runner: Gradle (JUnit for :core)

## Specs

- S1: Project builds with `gradlew :app-mobile:assembleDebug` and `:app-tv:assembleDebug` using
  AGP 9.5.3 + Gradle 9.9.2 + Kotlin 2.4.21 (built-in Kotlin, no kotlin-android plugin),
  compileSdk 36, minSdk 26, JDK 17 bytecode target.
- S2: M3U parser reads `#EXTM3U`, `#EXTINF` attributes (`tvg-id`, `tvg-name`, `tvg-logo`,
  `group-title`), `#EXTGRP`, infers names, tolerates malformed lines (skips, never throws).
- S3: Parser has a JUnit test covering a realistic playlist (multi-channel, attributes, EXTGRP,
  malformed line) and it passes (`gradlew :core:test`).
- S4: Room schema: playlists (id, name, url) and channels (playlistId, name, url, logo, group,
  tvgId); repository fetches a playlist URL via OkHttp, parses, stores; channels observable as Flow.
- S5: Mobile app: add-playlist screen (URL field) → channel list (name, group) → tap plays the
  stream fullscreen with Media3 PlayerView (ExoPlayer).
- S6: TV app: leanback launcher activity, Compose-TV channel grid navigable by D-pad, tap plays
  the stream fullscreen.
- S7: Player engine exposes a video-effects extension point (`VideoUpscaler` → player effects
  list) so the Anime4K GLSL upscaler plugs in without touching playback code; default = no-op.
  (Shader implementation itself is a later task — decision + plan in docs/06-upscaler-anime4k.md.)
- S8: Assumption (not user-confirmed): app id/namespace `com.greatest.player`; rename is a
  mechanical follow-up when the final name is chosen.

## Tasks

- T1: S1 — Gradle skeleton — route: inline — DONE, commit bc20ca8 (+catalog fix, see Log L3)
- T2: S2,S3 — M3U parser — route: inline — DONE, RED observed (2 failed with stub), GREEN
  3/3 (M3uParserTest), commit 9a4f515
- T3: S4 — Room store + fetcher + repository + DI — route: inline — DONE, commit 9a4f515
- T4: S5 — app-mobile UI slice — route: inline — DONE, commit ec58b91 (assembleDebug OK)
- T5: S6 — app-tv TV shell — route: inline — DONE, commit 0d9078f (assembleDebug OK)
- T6: S7 — VideoUpscaler hook + docs/06 — route: inline — DONE, commits 9a4f515/1f2aefb
- T7: Docs sync — route: inline — DONE, commit 1f2aefb

Verification evidence (2026-11-26): `gradlew :core:test :app-mobile:assembleDebug
:app-tv:assembleDebug` → BUILD SUCCESSFUL; M3uParserTest 3/3; app-mobile-debug.apk +
app-tv-debug.apk produced.

## Log

- L2 (2026-11-26): Stack corrected during T1 build verification. Hilt 2.60.1 (and 2.59.2)
  rejects AGP 8.x ("Hilt Android Gradle plugin is only compatible with AGP version 9.0.0 or
  higher"). Decision: move to current stable line instead of pinning old Hilt — AGP 9.5.3 +
  Gradle 9.9.2 + built-in Kotlin (kotlin-android plugin removed per AGP 9 migration docs;
  jvmTarget inherits from compileOptions; KGP aligned to 2.4.21 via kotlin-compose plugin
  declaration). minSdk raised 24→26 (adaptive icons without pre-26 fallback; S1 updated).
- L3 (2026-11-26): compileSdk 36→37.2 (Compose BOM 2026.11.01 requires ≥37.1; platform
  android-37.2 installed via sdkmanager; DSL `compileSdk { version = release(37) { minorApiLevel = 2 } }`).
  Hilt requires @AndroidEntryPoint activities to extend androidx.activity.ComponentActivity
  (PlayerActivity migrated; activity-ktx added to core). app-tv needed compose-material3 for
  shared Material3 widgets alongside tv-material. Version catalog missed in first commit — added.
- L1 (2026-11-26): User: "nos ayudaria la parte de emulador + Frida antes de continuar? si no,
  continuemos con el scaffolding, y para el reproductor quiero agregar el upscaler
  https://github.com/TianZerL/Anime4KCPP para el reproductor por default". Decision recorded:
  Frida/emulador NO (formats are public; DexProtector anti-debug cost > value). Upscaler: use
  Anime4K (bloc97, MIT, GLSL) via Media3 GlEffect instead of Anime4KCPP C++ (no Android binding,
  video module GPLv3, CNN-CPU not real-time). Versions verified against Maven metadata (Nov 2026).
