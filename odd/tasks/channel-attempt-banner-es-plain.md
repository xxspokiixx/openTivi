# Channel attempt banner, Hisense filters engine switch, Spanish plain-ASCII strings

Objective: show a bottom-right live attempt banner (`Intento 1/3` + countdown seconds) while a channel opens/reconnects, fix playback error when changing player from the Filters sheet on Hisense, and replace accented letters/ñ in Spanish UI text with plain ASCII letters/n.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.6.1). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim):
"- el conectando o connecting cuando un canal se esta abriendo o reconectando, muestra abajo a la derecha un banner que diga 'intento 1/3' jusnto con una cuenta regresiva (8 segundos creo es) en el primer intento,  al 2do intento cambia el banner a 'intento 2/3' y asi hasta el ultimo.
- en hisense cuando cambio el player desde 'filters' marca un error de reproduccion.
- en espanol, reemplaza todos las letras con acentos y simbolo especial como la ñ por la letra sin acento y n en vez de ñ
Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
S2. While a live channel is opening/reconnecting (buffering), a banner at bottom-right shows the current attempt as `Intento 1/3 - 8s` (EN `Attempt 1/3 - 8s`) with a per-second countdown from 8; each 8s timeout or playback error advances to attempt 2/3 then 3/3; playback start hides it and resets; after 3/3 fails the existing variant switch/no-signal flow runs. Banner hidden for VOD, multiview, driving guard, no-signal.
S3. Changing the player engine from the Filters sheet while playing must not raise a playback error (Hisense report): live engine switches re-open the channel through the ViewModel resolver (`startLivePlayback`, fresh URL/Titan license, mpv-required handling) instead of replaying PlayerController's last URL; VOD still uses `switchEngine`.
S4. Spanish resources (values-es in app, justplayer, android-file-chooser) contain no accented letters/ñ/special symbols: repaired double-encoded mojibake and converted to plain ASCII Spanish (`Peliculas`, `Guia`, `Configuracion`, etc.); hardcoded Spanish UI strings likewise.
S5. Build, unit tests, QA P610 + Shield (banner attempts/countdown, engine switch from Filters while live, Spanish text), commit/push/release v0.6.2 (versionCode 77), HANDOFF + Engram.

## Tasks
T1 (S2/S3): attempt state/banner + live engine-switch rerouting.
T2 (S4): normalize Spanish resources and hardcoded Spanish UI.
T3 (S5): tests, device QA, release.

## Log
L1 (2027-01-01): request quoted in S1.
L2 (2027-01-01): Implemented:
- Attempt state: `TvUiSessionState.channelAttempt` / `channelAttemptSecondsLeft`; constants `CHANNEL_MAX_ATTEMPTS=3`, `CHANNEL_ATTEMPT_TIMEOUT_MS=8000`. `beginChannelAttempt` sets 1..3 and ticks every second from 8; timeout without playback triggers `triggerChannelRecovery`; `onPlaybackStateForChannelRecovery` starts attempt 1 on buffering, hides/resets attempt on `isPlaying && !buffering`, and advances attempts on error; `recoverLiveChannel` advances 2/3 and 3/3 then variant/no-signal; after success next failure restarts at 1/3. Banner in `FullscreenPlayerOverlay` bottom-right (`channel_attempt_banner`, EN `Attempt %1$d/3 - %2$ds`, ES `Intento %1$d/3 - %2$ds`, `testTag=channel_attempt_banner`), hidden for VOD/multiview/no-signal/driving.
- Hisense engine switch fix: `TvPlayerViewModel.setPlayerEngine` now re-opens live channels through `startLivePlayback(channel, fullUrlFor(channel))` (fresh resolved/Titan URL, mpv-required handling, attempt reset+banner) instead of `PlayerController.switchEngine` replaying the stale PlayerController URL; VOD keeps `switchEngine`. Added catch-up in `triggerChannelRecovery` finally to retrigger if an error arrived during recovery.
- Spanish: repaired double-encoded/mojibake Spanish resources and converted to plain ASCII in `app/src/main/res/values-es/strings.xml`, `values-es/justplayer_strings.xml`, `android-file-chooser/src/main/res/values-es/strings.xml` (0 non-ASCII chars left; e.g. `Peliculas`, `Guia de TV`, `Configuracion`, `Sin senal`) plus hardcoded `Ultimas actualizaciones` in `VodXugarScreen.kt`.
L3 (2027-01-01): QA P610 + Shield devDebug: P610 live shows `Attempt 1/3 - 6s` countdown while Connecting, Auto advances: wifi-off test logged `attempt 2/3` and `attempt 3/3` with banner `Attempt 2/3 - 8s`; filters sheet engine switch JustPlayer -> ExoPlayer while live replayed with video and no playback error/FATAL; Shield live shows `Attempt 1/3 - 7s` then plays. P610 prefs restored to mpvrx via run-as, Shield stays exoplayer.
