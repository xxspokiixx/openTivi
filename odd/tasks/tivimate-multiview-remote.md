# TiviMate 6.0 Multiview + Remote Navigation parity
Branch: feat/ui-ux-overhaul-stremio (existing, uncommitted work preserved). Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug` (JDK 21). Devices allowed for QA: SM-P610 (`R52RC08JS2E`) and NVIDIA Shield if connected. Hisense is BUSY — DO NOT TOUCH.

## Specs
S1. Millimetric Multiview geometry: hard cap 9 simultaneous screens (`C0138.m1300` / `m1279`); exact 16:9 (`height = width*9/16`), 24 dp margin; grid layout 2–4 screens = 2 columns `w = round((W − 3m)/2)`, 5–9 screens = 3 columns `w = round((W − 4m)/3)`; corner layout 2–8 = main full + `n−1` corners `w = round((W − 7m)/4)`, 9 = main full + 8 corners `w = round((W − 6m)/5)`; enlarged 2-screen = `w = round(W * 0.30)` with 24 dp corner margin; 4 corners cycling `(cornerIndex + 1) % 4`; transition 350 ms shrink / 450 ms expand; active screen z-order above others. Evidence: `xuperReA/analysis_tivi600/MULTIVIEW_MILLIMETRIC_SPEC.md`.
S2. Multiview data & persistence: `MultiViewScreen(channelId:Long, groupTypeId:Int, groupPlaylistId:Long, groupId:Long, isEnlarged:Boolean, isKeepingSound:Boolean)` and `MultiViewScreenSet(screens, isCornerLayout)`; all 8 JSON keys required; persisted under `lastMultiViewScreenSet` on normal Multiview exit; `multiViewCorner` key (0..3); `Restore last screens` command. Verified live value: `{"screens":[{"channelId":7651,"groupTypeId":2,"groupPlaylistId":1,"groupId":0,"isEnlarged":false,"isKeepingSound":false},...],"isCornerLayout":false}`.
S3. Multiview command dispatcher mirroring `C0138.m1292(1..10)` with preconditions `m1279`: 1 keep-sound mode (<9), 2 Add screen (<9), 3 let-sound-follow-selection, 4 Remove screen (>1), 5 Enlarge/Reduce (>1), 6 Move to corner (>1), 7 Remove & reselect (>1), 8 Keep sound on this screen (>1), 9 Move to another corner / swap (==2), 10 Restore last screens (==1 and saved set non-empty).
S4. Multiview OSD: `Add screen (Hold Right)`, `Search and add (Hold Back)`, `Change channel (Hold Left)`, `Press OK to show menu`, 4-button screen OSD (`TV guide | History | <current> | Clear`), single audio focus (`isKeepingSound` / `activeAudioSlot`).
S5. Remote key-binding engine: 2 contexts (`TV_GUIDE`, `PLAYER`), exact 33 + 36 default binding tables from `xuperReA/analysis_tivi600/TIVIPLAYER_IMPLEMENTATION_PLAN.md` §1.1–1.2, `KeyBinding(keyCode, scanCode, longPress)`, 84 `remoteButton*Action` preference keys, `Restore to defaults`, conflict validation ("This key can't be added"), capture dialog ("Press a key on your remote control").
S6. Unified `RemoteKeyDispatcher` replacing the 3 competing handlers in `MainActivity.kt:116-178`, `:487-562`, `FullscreenPlayerOverlay.kt:244-341`; `onKeyLongPress` delegates to active screen then Activity fallback; single back-stack owner.
S7. Hold ergonomics: progressive hold-scroll acceleration (3 s/5 s/7 s → ×2/×4/×8), hold-to-seek proportional to pressed duration (1,000 ms idle reset), `onUserInteraction` inactivity guard ("still watching?" → stop).
S8. QA: unit tests for geometry/JSON/preconditions/bindings + `assembleDebug`; install and verify on P610 and Shield only; never touch Hisense.

## Tasks
T1 (S1–S2, inline, commit): `MultiViewSpec.kt` model/JSON/geometry + AppPreferences + PreferencesRepository + unit tests (RED→GREEN).
T2 (S3–S4, inline, commit): `TvPlayerViewModel` 9-screen cap + commands 1..10 + persistence/restore + OSD; `MultiviewGrid.kt` millimetric layout + z-order + animation.
T3 (S5–S6, inline, commit): `RemoteBindings.kt` defaults + `RemoteKeyDispatcher` + MainActivity/FullscreenPlayerOverlay unification + settings UI + unit tests.
T4 (S7, inline, commit): hold-scroll / hold-seek / inactivity guard / back-stack ownership.
T5 (S8, inline): build + device QA on P610 and Shield; update docs.

## Log
L1 (2026-12-28): "con tu investigacion y comparacion, implementa primero el multiview. despues la navegacion de tivimate con control remoto, focos, comandos,etc. Solo prueba en nvidia shield y p610, a hisense no la toques. esta ocupada."
L2: Existing uncommitted work in `Daos.kt`, `PlaylistRepository.kt`, `TorrentStreamBridge.kt`, `EpgCursorWindowTest.kt` must be preserved; only stage files owned by this feature.
