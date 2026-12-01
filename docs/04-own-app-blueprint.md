# 04 — Blueprint: Our Own IPTV Player (Android + Android TV)

Goal: a TiviMate-class IPTV player that also runs beautifully on phones/tablets, with the
"more options" from `03-feature-inventory.md §C`. Single codebase, two UI surfaces.

## 1. Tech stack (decisions)

| Concern | Choice | Why |
|---------|--------|-----|
| Language | **Kotlin** (2.x) | default for modern Android |
| UI | **Jetpack Compose** + Compose for TV (androidx.tv) | one UI framework, leanback components included |
| Architecture | MVVM + unidirectional flow, feature modules | matches the `core`/`app` split observed in TiviMate, testable |
| DI | Hilt | standard |
| Player | **Media3/ExoPlayer** primary, **libVLC** (org.videolan.libvlc) secondary, FFmpeg extension optional later | covers ~everything; auto-failover chain is a differentiator |
| Networking | Retrofit + OkHttp | playlist/EPG/Xtream APIs |
| Parsing | custom M3U/M3U8 parser + XMLTV parser (SimpleXML/XmlPull, xz + gzip inputs) | IPTV-specific formats |
| Data | Room (playlists, channels, EPG cache, recordings, resume) + DataStore (settings) | proven combo |
| Security | EncryptedSharedPreferences / Tink for provider credentials | never store IPTV creds in plain |
| Files | SAF + SMBJ (network shares), MediaStore for recordings | TiviMate parity |
| Reminders/recordings | AlarmManager exact alarms + WorkManager | TiviMate parity |
| Billing | Play Billing Library 9.x | premium unlock |
| Min/target | minSdk 24, targetSdk latest stable | Android 7+ covers old TV boxes; TV leanback min 21 wasted effort |

## 2. Project structure

As scaffolded (2026-11-26): three Gradle modules. `core` is a single library module with
clean internal packages; it splits into separate modules only when a boundary stabilizes
(lazy-senior rule). `feature/` packages will become modules later if needed.

```
app-tv/            ← leanback UI (Compose + androidx.tv Material, D-pad focus)
app-mobile/        ← phone/tablet UI (touch, Compose Material3)
core/
├── domain/        ← models (ChannelDraft…)
├── data/
│   ├── db/        ← Room: playlists, channels (GreatestDatabase)
│   └── network/   ← M3uParser, PlaylistFetcher (OkHttp)
├── playlists/     ← PlaylistRepository, shared PlaylistViewModel
├── player/        ← PlayerActivity (ExoPlayer+PlayerView), VideoUpscaler extension point
└── di/            ← Hilt CoreModule
```

Build config: AGP 8.13.2, Gradle 8.14.8, Kotlin 2.4.21, compileSdk 36, **minSdk 26**
(raised from the 24 draft to skip adaptive-icon fallbacks; Android 8+ covers active TV
boxes), JDK 17 bytecode. Upscaler decision: Anime4K (bloc97, MIT) GLSL via Media3
effects — see docs/06-upscaler-anime4k.md.

## 3. MVP scope (v0.1 — order of work)

1. **Core pipeline**: M3U parse → Room → channel list (mobile UI first) → playback via ExoPlayer.
2. Xtream Codes login variant (host/user/pass → API) alongside URL playlists.
3. EPG: XMLTV (gzip/xz) parse, per-playlist mapping, guide grid (mobile).
4. Multi-playlist management + favorites + resume positions.
5. TV app: leanback UI for the same features (guide, channels, player, D-pad).
6. Settings: backup/restore (zip4j encrypted), logos folder, recordings folder.
7. Reminders (exact alarms) + premium unlock (single playlist free / premium unlimited).

Definition of done for MVP: playlist load < 10 s on 10k channels; EPG sync survives
process death; playback fails over ExoPlayer→libVLC on codec error; D-pad navigation
complete in TV UI; backup round-trips encrypted.

## 4. "More options" roadmap (post-MVP)

> Status: v0.2 column delivered 2026-12-01 (commits 5baa435..3b84d6c): channel health
> checker, engine fallback chain (ExoPlayer→libVLC) with per-channel override, EPG search
> + what's-on filters, scheduled playlist/EPG auto-refresh and `player://` deep links.

| v0.2 | v0.3 | v0.4+ |
|------|------|-------|
| Channel health checker (batch HEAD probe, latency ms, dead list) | Recording scheduler with exact alarms + MediaStore output | Multi-device sync (own backend, optional) |
| Engine fallback chain + per-channel override | Playback stats dashboard (buffering %, failures) | Chromecast/second-screen |
| EPG full-text search + "what's on" filters (genre/group/quality) | Themes (accent, density, light/dark) | Picture-in-picture phone UX polish |
| Scheduled playlist/EPG auto-refresh + deep links (`player://` scheme) | Parental control (PIN per group) | Catch-up TV where provider offers it |

## 5. Key risks & mitigations

- **10k+ channel playlists** → Room with paging (Paging 3), parse off main thread, EPG batch inserts.
- **Codec hell on IPTV streams** → FallbackEngine design from day one (interface in `core/player`).
- **Plain-HTTP providers** → `usesCleartextTraffic` only for user-configured hosts (network security config), never globally for app APIs.
- **Play policy** → recordings to MediaStore; premium via Play Billing only; no self-update sideload in the Play variant.
- **TV focus bugs** → Compose for TV focus APIs + manual D-pad test pass per feature.

## 6. Immediate next steps

1. Scaffold the Gradle project (Kotlin 2.x, Hilt, Media3, Room, both app modules).
2. Implement `core/data/network` M3U parser + Room schema (playlist → channels).
3. Mobile channel list + ExoPlayer playback of a test playlist.
4. Then follow MVP order above.
