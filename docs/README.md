# openTivi — Project Documentation

Reference workspace for building **our own IPTV player app for Android & Android TV**
("with more options"), based on reverse-engineering TiviMate 5.3.3.

## Analyzed artifact (verified)

| Field | Value |
|-------|-------|
| Source bundle | `ar.tvplayer.tv_5.3.3-5332_2arch_1dpi_...apkmirror.com.apkm` (APKMirror split bundle) |
| Extracted to | `apkm-extracted/` (`base.apk` + arch/dpi splits) |
| App | **TiviMate IPTV Player (Android TV)** |
| Package | `ar.tvplayer.tv` |
| Version | 5.3.3 (versionCode 5332) |
| base.apk SHA-256 | `5a3701ed9a1b3fad02ca96ce67c6e0bf0fdaf03d6626cbc33b3ce132074ba8cb` |

## Document index

| File | Contents |
|------|----------|
| [01-apk-identity-and-analysis.md](01-apk-identity-and-analysis.md) | Verified identity, manifest, permissions, SDK inventory, native libs |
| [02-architecture.md](02-architecture.md) | Observed architecture + the DexProtector protection model (what is and is NOT visible) |
| [03-feature-inventory.md](03-feature-inventory.md) | TiviMate feature surface from the manifest/resources + gap analysis |
| [04-own-app-blueprint.md](04-own-app-blueprint.md) | Blueprint for **our own app**: stack, modules, MVP, "more options", roadmap (Android + Android TV) |
| [05-analysis-repro.md](05-analysis-repro.md) | How to reproduce the analysis; IDA/Kuna/native-analysis status |

## TL;DR

1. TiviMate is a **leanback-first TV app**: one `MainActivity` (landscape, PiP, D-pad), Android 6.0+ (minSdk 23), targetSdk 34.
2. Its playback engine is **Media3/ExoPlayer + bundled FFmpeg JNI** (`libffmpegJNI.so`, `libavutil.so`).
3. Data layer: **Room + SQLite JNI** (encrypted), **Retrofit/OkHttp** for playlists/EPG, **SMBJ** for network shares, **zip4j** for encrypted backups, **xz** for EPG.
4. The core code (`ar.tvplayer.core.*`, `ui.*`) is **packed with DexProtector**: encrypted dex in `assets/assets.dat`, decrypted at runtime by `libdexprotector.so` after a signing-certificate check. Static decompilation stops at the shell; the feature surface comes from the manifest, resources and bundled libraries.
5. Monetization: **Play Billing 9.1.0 premium unlock** (no ads in TiviMate — a key differentiator decision for our app).
