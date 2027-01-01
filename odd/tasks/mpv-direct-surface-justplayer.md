# mpv direct MediaCodec Surface output + JustPlayer as default external player

Objective: configure the mpvRx engine like mpv.conf `hwdec=mediacodec` + `vo=mediacodec_embed` (direct Surface rendering, no OpenGL) and prefer JustPlayer (`com.brouken.player`) whenever openTivi opens an external player; improve 32-bit/armeabi-v7a playback.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.4.9). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "agregar a mpv.conf: hwdec=mediacodec + vo=mediacodec_embed (render directo a Surface, sin OpenGL). 
- agregar el player justplayer como default https://github.com/moneytoo/Player buscamos mejorar para v7a de 32 bits

Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
S2. mpvRx hardware mode uses `hwdec=mediacodec` and `vo=mediacodec_embed` (no gpu/opengl vo), including surface activation/reassert; software-decoder fallback keeps the gpu path so software decode can still display.
S3. `openInExternalPlayer` launches `com.brouken.player` (JustPlayer) directly when installed (title extra included), falling back to the system `ACTION_VIEW` chooser/VLC when JustPlayer is absent.
S4. Existing behavior preserved; QA playback on P610 + Shield (mpv direct Surface + JustPlayer external launch); commit, push and release v0.5.0.

## Tasks
T1 (S2): MpvRxController direct-surface options and vo selection for hw/sw paths; skip GPU-only filters when direct Surface vo is active.
T2 (S3): PlayerController preferred JustPlayer intent with fallback.
T3 (S4): install JustPlayer on P610 + Shield for QA, verify mpv direct playback and external launch on both; final release v0.5.0 (versionCode 73) with assets and HANDOFF/Engram.

## Log
L1 (2027-01-01): "agregar a mpv.conf: hwdec=mediacodec + vo=mediacodec_embed (render directo a Surface, sin OpenGL). 
- agregar el player justplayer como default https://github.com/moneytoo/Player buscamos mejorar para v7a de 32 bits

Prueba solo en p610 y nvidia shield, commit , push y release al cubrir al 100%"
L2 (2027-01-01): Implemented:
- `MpvRxController`: hardware mode now sets `hwdec=mediacodec` and `vo=mediacodec_embed` on surface activation/reassert/update (mpv.conf equivalent; no GPU/OpenGL vo). Software decoder preference keeps `hwdec=no` + `vo=gpu` fallback. GPU-only mpv filters/shaders are skipped while direct mediacodec_embed vo is active.
- `PlayerController.openInExternalPlayer`: launches JustPlayer package `com.brouken.player` directly (ACTION_VIEW video/* + title extra + read uri grant) and falls back to the system `ACTION_VIEW` handler when JustPlayer is not installed.
L3 (2027-01-01): QA on Shield + P610 (JustPlayer v0.220 installed on both for QA):
- mpvRx: Shield movie `Weapons` -> log `VO: [mediacodec_embed]`/`vo="mediacodec_embed"`, video playing (Domain Entertainment logo screenshot); P610 live TV `24 HORAS | 31 MINUTOS` -> log `VO: [mediacodec_embed] 1280x720 mediacodec`, audio=playing video=playing, preview renders video.
- JustPlayer: with 'Use external video player' ON, playing movie on Shield launched `com.brouken.player/PlayerActivity` with title Weapons; on P610 Watch button launched JustPlayer (`com.brouken.player/.PlayerActivity`). Restored prefs (external off both; Shield engine back to exoplayer; P610 left mpvrx as found).
