# 03 — Feature Inventory (TiviMate 5.3.3)

Source of truth: **manifest components + bundled libraries + public product knowledge**.
The packed dex hides implementation details, but the component list is a reliable feature map.

## A. TiviMate feature surface (observed in the APK)

| Area | Features (evidence) |
|------|---------------------|
| Playlists | Multiple playlists, add/edit/delete, setup wizard, per-playlist names (`settings.ui.playlists.*`) |
| EPG | Multiple EPG sources with independent URL/name/delete (`settings.ui.tvguide.*`), XMLTV, gzip/xz support (org.tukaani), reminders with popup (`reminders.ui.ReminderPopupActivity`) |
| Playback | Media3/ExoPlayer + FFmpeg software fallback (libffmpegJNI), PiP, landscape-locked TV UI, voice search (RECORD_AUDIO) |
| Channel management | Channel groups (create/copy channels across groups — `tvguide.ui.CreateChannelGroupActivity`, `CopyChannelsActivity`), custom logo folders |
| Recording | Scheduled recordings via exact alarms (`RecordingAlarmReceiver`), user-selected recordings folder |
| Resume/history | Resume positions per channel, watch-time statistics, reset controls (`ResetPositionsActivity`, `ResetWatchTimeActivity`) |
| Backup | Full backup/restore (zip4j encrypted), restore via file open (`RestoreBackupActivity` VIEW intent) |
| Network shares | SMB browsing (`base.ui.filepicker.SmbActivity`, SMBJ) for playlists/EPG/recordings |
| Accounts | Parse login (email-as-username) — cloud sync of premium/settings |
| Premium | Play Billing 9.1.0, `UnlockPremiumActivity` — one-time unlock (multi-playlist, recording, etc.) |
| TV-box UX | Boot auto-start (`BootReceiver` + `ScreenOnService`), D-pad, leanback banner, keep-screen-on |
| Self-maintenance | In-app update (`UpdateAppActivity`), phoenix self-restart process, Crashlytics/RemoteConfig |

## B. Known TiviMate behaviors (public knowledge — NOT extracted from this APK)

- Single premium unlock covers multiple playlists + recording; free tier = 1 playlist, no recording.
- TV guide grid with time-shift, "what's on now" row, favorites, recently watched, catch-up where the provider supports it.
- No ads, telemetry kept minimal (Crashlytics + basic analytics).
- Android TV only (no official phone variant; phone use is a side effect of leanback compat).

## C. Gap analysis → what "more options" means for OUR app

### 1. Form factor (user scope decision)
**Both Android and Android TV from one codebase**: TiviMate is TV-only; we ship a
phone/tablet UI (portrait, touch-first) *and* a leanback UI (D-pad, overscan-safe)
sharing one core. This alone is a bigger offering than TiviMate.

### 2. Feature gaps to exploit
| Gap in TiviMate | Our option |
|-----------------|------------|
| No playlist health/diagnostics | Channel checker: dead-stream detection, latency, codec report per channel |
| EPG search is basic | Full-text EPG search + "what's on" filters (genre, group, HD/4K) + watch history timeline |
| No auto-failover | Per-channel engine fallback chain (ExoPlayer → FFmpeg → libVLC) with auto-retry |
| Backup only manual/zip | Optional cloud sync (own backend) + scheduled local backups |
| No theming | Dark/light + accent themes, layout density options |
| Premium paywalls basics | Free core: multiple playlists + reminders; premium only for advanced (recording, sync) |
| No per-playlist credentials vault | Secure credential storage (EncryptedSharedPreferences/Tink), per-playlist user-agent/connection limits |
| No stats | Playback stats dashboard (buffering %, failures, engine used) |
| Single language config | Same 30-language breadth from day one via standard resource localization |

### 3. Non-goals (deliberate)
- No account backend in v1 (avoid Parse-style dependency; local-first).
- No anti-tamper packer (we are not protecting a paid binary the same way; Play Billing handles licensing).
- No root probing, no overlay systems beyond PiP.
