# 01 — APK Identity & Analysis Report

Target: **TiviMate IPTV Player (Android TV) 5.3.3**, from an APKMirror `.apkm` split bundle.
Analysis pipeline: REA (identity validation) + jadx 1.5.7 (decompilation of `base.apk`).

## 1. Artifact identity (verified)

| Field | Value |
|-------|-------|
| Bundle | `ar.tvplayer.tv_5.3.3-5332_2arch_1dpi_083e0dcc43e3c40f06c50bfe2fbb9051_apkmirror.com.apkm` (9.6 MB) |
| Contents | `base.apk` (10.7 MB), `split_config.arm64_v8a.apk`, `split_config.armeabi_v7a.apk`, `split_config.xhdpi.apk` |
| base.apk SHA-256 | `5a3701ed9a1b3fad02ca96ce67c6e0bf0fdaf03d6626cbc33b3ce132074ba8cb` |
| Package | `ar.tvplayer.tv` |
| Version | 5.3.3 (versionCode 5332), posted 2026-06-23 |
| Signing cert (embedded check) | SHA-256 `cafa2c5e0affcc243b4df23d1a69720a78a92412afc210a051b88ca68fca2c5b` |

## 2. Platform profile

| Field | Value |
|-------|-------|
| minSdk | 23 (Android 6.0+) |
| targetSdk | 34 (Android 14) |
| compileSdk | 37 |
| Form factor | **Android TV / leanback required** (`uses-feature leanback=true`, `reqNavigation=dpad`, `LEANBACK_LAUNCHER` category), touchscreen NOT required |
| Orientation | landscape only, `supportsPictureInPicture=true` |
| Classes (base dex) | 4,530 — only **3 readable** in `ar.tvplayer.tv`; 5,465 obfuscated in `defpackage` |
| Multi-APK | Play split APKs (`base__abi`, `base__density`), stamped Play distribution |

## 3. Manifest components (the feature map survived obfuscation)

### Application
`ar.tvplayer.tv.ProtectedTvPlayerApplication` — DexProtector stub: verifies signing cert →
loads `libdexprotector.so` → native `c()` decrypts the real app from `assets/assets.dat`.
A `LibTvPlayerApplication` class exposes hundreds of native bridge methods (`a(int, Object…)`).

### UI shell (single main activity + focused settings activities)
| Component | Purpose |
|-----------|---------|
| `ui.MainActivity` | THE app: launcher + leanback launcher, singleTop, PiP |
| `reminders.ui.ReminderPopupActivity` | EPG reminder popups (separate task, excludes from recents) |
| `settings.ui.general.SelectBackupActivity` / `RestoreBackupActivity` | **backup / restore** (restore also via file `VIEW` intent) |
| `settings.ui.playlists.wizard.PlaylistWizardActivity` | multi-playlist setup wizard |
| `settings.ui.playlists.PlaylistNameActivity` / `DeletePlaylistActivity` | playlist management |
| `settings.ui.tvguide.TvGuideUrlActivity` / `TvGuideSourceNameActivity` / `DeleteTvGuideSourceActivity` | **multiple EPG sources** |
| `settings.ui.appearance.LogosFolderActivity` | custom channel logos folder |
| `settings.ui.other.RecordingsFolderActivity` | recordings location |
| `settings.ui.groupoptions.ResetPositionsActivity` / `settings.ui.commons.ResetWatchTimeActivity` | resume positions / watch-time stats |
| `tvguide.ui.CreateChannelGroupActivity` / `CopyChannelsActivity` | channel groups management |
| `unlock.ui.UnlockPremiumActivity` | premium purchase flow |
| `base.ui.filepicker.FilePickerActivity` / `SmbActivity` | local + **SMB network** file picking |
| `base.ui.UpdateAppActivity` / `WebViewActivity` / `TermsOfUseActivity` | in-app update, web content, terms |
| `com.parse.ui.login.ParseLoginActivity` | **Parse BaaS account login** (email as username) |

### Background
| Component | Purpose |
|-----------|---------|
| `base.ScreenOnService` (specialUse FGS) | "app auto-start on device wake-up for quick access" |
| `base.BootReceiver` (priority 999) | boot start |
| `core.data.repositories.ReminderAlarmReceiver` | exact-alarm EPG reminders |
| `core.data.repositories.RecordingAlarmReceiver` | **scheduled recordings** via exact alarms |
| `core.domain2.ScheduleExactAlarmPermissionReceiver` | reacts to alarm-permission changes |
| `core.util.RestartProcessActivity` in process `:ar.tvplayer.phoenix` | separate **"phoenix" process** to restart the app |
| `androidx.work` SystemForegroundService (`mediaPlayback|dataSync`) | WorkManager-driven playback/data sync |
| Room + Room3 `MultiInstanceInvalidationService` | multi-process database invalidation |

## 4. Permissions

- Network: `INTERNET`, `ACCESS_NETWORK_STATE`
- Storage/media: `READ/WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES/VIDEO/AUDIO`, `requestLegacyExternalStorage` + `preserveLegacyExternalStorage` (recordings/logos on old devices)
- Services: `FOREGROUND_SERVICE` (+ `MEDIA_PLAYBACK`, `DATA_SYNC`, `SPECIAL_USE`), `WAKE_LOCK`
- Scheduling: `SCHEDULE_EXACT_ALARM` (reminders & recordings), `RECEIVE_BOOT_COMPLETED`
- Extras: `SYSTEM_ALERT_WINDOW`, `RECORD_AUDIO` (voice search), `com.android.vending.BILLING`
- `usesCleartextTraffic=true` — deliberate: most IPTV streams are plain HTTP

## 5. Native libraries (arm64-v8a split)

| Library | Role |
|---------|------|
| `libffmpegJNI.so` (1.4 MB) | **FFmpeg decoder JNI bridge** — custom software decoding pipeline |
| `libavutil.so` (400 KB) | FFmpeg utilities |
| `libdexprotector.so` (443 KB) | DexProtector runtime (dex decryption, integrity, anti-tamper) |
| `libsqliteJni.so` (1 MB) | custom/native SQLite (encrypted database layer) |
| `libdatastore_shared_counter.so` | Jetpack DataStore multi-process counters |

## 6. Embedded SDK inventory (from packages + manifest)

- **Player**: androidx.media3 (common, database, datasource, decoder, exoplayer, extractor, ui) + FFmpeg JNI
- **Network**: Retrofit2, OkHttp3 (+ PublicSuffix list), cronet absent
- **Data**: Room (x2 invalidation services), DataStore, WorkManager, Gson, Tink (`com.google.crypto`)
- **Files/shares**: SMBJ (`com.hierynomus`) + junixsocket (`com.rapid7`), zip4j (encrypted zips → backups), apache commons, **xz** (`org.tukaani` → EPG compression), BouncyCastle (crypto)
- **Images**: Glide + OkHttp integration
- **Events**: mbassy event bus (`net.engio`)
- **Backend**: Parse (login/sync), Firebase (Crashlytics, Analytics, RemoteConfig, Sessions), Play **Billing 9.1.0**
- **Startup**: baseline profile (`dexopt/baseline.prof`), ProfileInstaller

## 7. Protected payload

- `assets/assets.dat` (1.8 MB) — DexProtector-encrypted dex containing the real application
  (`ar.tvplayer.core.*`, `ar.tvplayer.tv.ui.*`, repositories, domain). Decrypted in memory at
  runtime by `libdexprotector.so` after the certificate check. **Not recoverable by static decompilation.**
- Resources are renamed too (`@string/f5`, styles `_4p1_res_0x…`), 935 strings with obfuscated keys.
