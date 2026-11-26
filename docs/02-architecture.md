# 02 — Observed Architecture (TiviMate 5.3.3)

Reconstructed from the manifest, surviving package names, native libraries and decompiled
shell code. The business logic itself is DexProtector-packed (see §4), so this is the
*observable* architecture — enough to model our own, not a source-level map.

## 1. Module layout implied by surviving namespaces

```
ar.tvplayer
├── core                      ← packed (domain + data layer)
│   ├── data.repositories     ← ReminderAlarmReceiver, RecordingAlarmReceiver live here
│   ├── domain2               ← newer domain package ("2" = in-place evolution)
│   └── util                  ← RestartProcessActivity
└── tv                        ← app shell (only 3 readable classes)
    ├── ProtectedTvPlayerApplication / LibTvPlayerApplication  ← DexProtector stubs
    └── (ui.*, settings.*, tvguide.*, reminders.*, unlock.*, base.*) ← all packed
```

Pattern: a clean `core` module (domain/data, framework-free naming) + a `tv` app module
(UI). Package suffixes (`domain2`, `base.ui`) show incremental refactoring in place.

## 2. App-level patterns (observable)

### Single-activity TV shell
One `MainActivity` (singleTop, landscape, PiP) is the whole UI; settings screens are
dedicated lightweight activities (keeps the main task lean on low-RAM TV boxes). Reminder
popups run in their own task with `excludeFromRecents`.

### Multi-process design
A `:ar.tvplayer.phoenix` process hosts `RestartProcessActivity` — the app can hard-restart
itself (crash recovery / license re-validation / self-update). Room multi-instance
invalidation confirms database access from more than one process.

### Exact-alarm scheduling for time-driven features
`SCHEDULE_EXACT_ALARM` + dedicated receivers for reminders and recordings; a permission
state receiver re-syncs schedules when the user revokes/grants the alarm permission.

### WorkManager as the data-sync engine
`mediaPlayback|dataSync` foreground service type — playlist/EPG refresh and recording
jobs run through WorkManager with a persistent notification.

### Boot/keep-alive UX
`BootReceiver` (priority 999) + `ScreenOnService` ("app auto-start on device wake-up for
quick access") — TV-box-first behavior: the player is always available.

### Encrypted persistence
Native `libsqliteJni.so` (encrypted SQLite) + Tink (com.google.crypto) + zip4j (encrypted
zip exports — the backup/restore feature). Settings via DataStore (multi-process counters).

### In-app update + account sync
`UpdateAppActivity` (sideload self-update path) and Parse login (email-as-username) —
TiviMate syncs premium/backup state through its own backend.

## 3. Playback pipeline (inferred)

```
M3U / Xtream API ──► playlist sync (Retrofit/OkHttp) ──► Room DB (channels, EPG, groups)
                                                            │
EPG: XMLTV (gzip/xz via org.tukaani) ──► EPG parser ────────┤
                                                            ▼
                            Media3/ExoPlayer (datasource, extractor, ui)
                                        │ fallback/software codecs
                                        ▼
                            libffmpegJNI.so + libavutil.so (FFmpeg decode)
```

Media3's `decoder` + `extractor` modules and a bundled FFmpeg JNI indicate per-stream
fallback: hardware MediaCodec first, FFmpeg software decode when the device codec fails —
the classic IPTV reliability trick.

## 4. Protection model (DexProtector) — what static analysis can and cannot see

| Visible | Hidden |
|---------|--------|
| Full manifest (all components, permissions, intent-filters) | All business logic (`core.*`, `ui.*`) |
| Component package names (feature map) | Database schema, models, network endpoints |
| Third-party SDK inventory | License/premium logic |
| Native lib list & sizes | EPG/playlist parsing details |
| Signing-certificate hash (`ProtectedTvPlayerApplication.b()`) | String resources (renamed keys) |

Mechanism: `attachBaseContext` → SHA-256 of the signing cert checked against a hardcoded
value → `System.loadLibrary("dexprotector")` → `onCreate` → native `c()` decrypts
`assets/assets.dat` (1.8 MB) in memory and merges the hidden dex. `LibTvPlayerApplication`
bridges hundreds of method calls through native dispatch (`a(int methodId, Object… args)`).

Consequence for this project: **do not plan around reading TiviMate's source.** The
valuable, legally clean material is the feature surface (§03) and the observable
architecture above. Going deeper (memory dumps on an emulator, native analysis of
`libdexprotector.so`) is reverse-engineering of protection machinery — unnecessary for
building our own player and out of scope unless explicitly requested.

## 5. What we copy vs. avoid

**Copy:** core/app module split · single-activity shell + small settings activities ·
exact alarms for reminders/recordings · WorkManager for sync · FFmpeg fallback decoding ·
SMB + local file pickers · encrypted backups · boot auto-start (TV) · baseline profiles.

**Avoid/decide:** Parse-based account backend (we'd pick something modern or skip sync v1);
obfuscated resources; self-update sideload path (Play Policy-sensitive); `phoenix` process
complexity unless we need crash recovery.
