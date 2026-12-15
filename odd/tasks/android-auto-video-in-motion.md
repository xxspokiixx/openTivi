# Android Auto video-in-motion with projection
Branch: feat/android-auto-video-in-motion (created from main). Prior uncommitted work in `StremioClient.kt`, `TorrentStreamBridge.kt`, `NavigationRailAndDialogs.kt`, `VodXugarScreen.kt` and `odd/tasks/tv-navigation-speed.md` is untouched. The pre-existing focus fix inside `SettingsScreen.kt` shares a file with this feature and is included in its commit; no content was discarded. Runner: `java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug`. Delivery strategy: ask-on-risk.

## Specs

S1. "quiero que mi app implemente el mecanismo que investigaste junto con reproduccion de video y navegacion. Donde le indico que revise o lea para implementarlo?" — port the investigated XtreamPlayer video-in-motion mechanism into tiviplayer together with video playback and in-car navigation support, using the read list already delivered to the user (APK SHA-256 `39765cd56476ddf70027dfc9893000cea5105b242a3d7eb4eec27369d6abf26e`; `VideoMotionGuard`, `MainActivityPrefs`, `SettingsFragment`, `HostActivityDelegate`, `MainCarActivity`, `LocationSpeedProvider`, `PlaybackSessionCallback`, manifest services).

S2. "la opcion 2 contiene lo de la opcion 1?, tengamos en cuenta que los demas dispositivos como android tv y celulares android no estaran root" — the chosen scope includes the core guard of option 1 plus the Android Auto projection layer of option 2; Android TV and Android phone devices are NOT rooted. Xposed/LSPosed hooks from the source APK cannot be reproduced there. `android.car.permission.CAR_SPEED` is privileged and will not be granted to a normal app, so GPS (`LocationManager`) is the required speed fallback. The projection layer must degrade gracefully when the Android Auto host does not accept the app.

S3. "AA completo con proyección" — add a CarAppService with navigation/projection registration and a surface-based session that can render video, in addition to the core guard.

S4. Investigated behavior that defines the core guard (static observations from REA/JADX, not runtime proof): `VideoMotionGuard.isGuarded(speed)` returns `false` immediately when the `VIDEO_IN_MOTION` preference is enabled; otherwise it guards when `abs(speed) > VIDEO_IN_MOTION_THRESHOLD / 3.6f` m/s, with a 1 km/h default when the threshold is <= 0. The guard overlay reads "VIDEO DISABLED WHILE DRIVING. CHANGE VIDEO IN MOTION IN SETTINGS > VIDEO SETTINGS." and is drawn both as a full-screen black view and directly on the car `SurfaceContainer`. Speed sources are car hardware speed, GPS/network location, and a 1 s polling fallback. Opt-in goes through a disclaimer with "Enable, I am responsible".

S5. Existing seams to preserve (observed in tiviplayer): both playback routes (`player/PlayerController.kt:399-449` for UI playback and `auto/TvAutoMediaService.kt:165-175,278-298` for Android Auto media) must be covered; prefs follow `data/prefs/AppPreferences.kt`, `data/prefs/PreferencesRepository.kt:20-150`, `ui/screens/SettingsScreen.kt`; new settings rows must use `TvSwitchRow`/`TvSelectableRow` from `ui/components/NavigationRailAndDialogs.kt:333-443` to inherit DPAD focus and the burnt-red accent.

## Tasks

- T1 (S1-S5) feature document and Engram mirror — DONE (this file; mirror topic `odd/android-auto-video-in-motion/tasks`).
- T2 (S2,S4,S5) guard logic + preferences + RED unit tests — DONE; RED observed (unresolved reference), GREEN after `VideoMotionGuard.kt` and pref fields; focused test passes.
- T3 (S2,S4,S5) overlay and wiring into both playback routes — DONE; `DrivingGuard` GPS speed source, `PlayerController` guard at start and in ticker, `TvAutoMediaService` guard in `onAddMediaItems`/`zapAutoChannel`, black overlay in `FullscreenPlayerOverlay`.
- T4 (S2,S3) Android Auto projection service, manifest registration, dependencies, graceful degradation — DONE; `CarVideoService`/`CarVideoSession`/`CarVideoScreen`, `androidx.car.app:app:1.7.0`, NAVIGATION category, `ACCESS_SURFACE`/`NAVIGATION_TEMPLATES`, `SurfaceCallback` with guard drawing; `HostValidator.ALLOW_ALL_HOSTS_VALIDATOR` is development-only.
- T5 (S4,S5) Settings rows, disclaimer and localized strings with TV focus — DONE; `TvSwitchRow`/`TvSelectableRow` and opt-in `AlertDialog` in Playback category, English/Spanish strings.
- T6 (all) verification: focused tests, `testDebugUnitTest`, `assembleDebug`, on-device check if a device is available — DONE except on-device: focused test and `assembleDebug` pass with Java 17; full `testDebugUnitTest` fails on Java 17 (Robolectric SDK 36 requires Java 21) and passes with JDK 21 at `C:\Program Files\Java\jdk-21.0.12.1`. On-device verification NOT run: connecting to the Shield would be remote execution and the user has not authorized it for this feature.
- T7 (all) work-unit commits, native review assessment and closure — PARTIAL. Commits `af460e8` (feature) and `34fd51f` (bounded correction) exist on `feat/android-auto-video-in-motion`. Native review lineage `review-0330cad88f2049c4` → recovered successor `review-5d390fd3805536d9`: first round corroborated R3-1/R3-2/R4-01 and was fixed in `34fd51f`; the recheck produced NEW blockers, so the native rule forbids a second correction in this lineage. Blocker list below remains open.

Risk: item 6 (no local test can prove Android Auto host acceptance of a non-certified projection app) and item 5 (new Android Auto dependency and manifest permissions). No root-dependent hook will be added.

## Log

L1: "usando rea y decepticon, analiza todas las funciones del apk en esta carpeta. principalmente la opcion de playback en android auto en movimiento" (original investigation request, completed read-only).

L2: "quiero que mi app implemente el mecanismo que investigaste junto con reproduccion de video y navegacion. Donde le indico que revise o lea para implementarlo?"

L3: "si es tiviplayer" (confirmed target repository).

L4: "la opcion 2 contiene lo de la opcion 1?, tengamos en cuenta que los demas dispositivos como android tv y celulares android no estaran root"

L5: "AA completo con proyección" (selected scope, includes option 1).

L6: Exploration handoff — tiviplayer is a single Gradle module, Compose, applicationId `com.aistudio.tvplayer.k7m2vx`, minSdk 24 / targetSdk 36. Android Auto today is media-only (`automotive_app_desc.xml:2-4` `<uses name="media"/>`), with `TvAutoMediaService` (`AndroidManifest.xml:86-97`) using its own ExoPlayer. No `androidx.car.app`, `CarAppService`, `CarHardwareManager`, `LocationManager` or driving-speed code exists. Playback choke points: `PlayerController.kt:399-449` and `TvAutoMediaService.kt:278,334`. Prefs: `SharedPreferences("ar.tvplayer.tv_preferences")` via `PreferencesRepository.kt:10-18,20-150`, data class defaults `AppPreferences.kt:86-215`. Settings rows `SettingsScreen.kt:215-544`; focus rows `NavigationRailAndDialogs.kt:333-443`. Tests: `app/src/test/java/com/example/*.kt` (Robolectric `@Config(sdk=[36])`); runner recorded in `odd/tasks/tv-navigation-speed.md:2`.

L8: Native review recheck blockers (all candidate-caused, new findings after the single bounded correction, therefore unfixed): R1-1 fail-open — with no location permission or a cold car-host session, speed stays Float.NaN and `VideoMotionGuard.isGuarded` returns false, so the guard is inactive and video plays; R3-1 — `EXTRA_VIDEO_URL` is declared and consumed by `CarVideoService` but no producer populates it, so the projection session never calls `setMediaItem/prepare/playWhenReady` and the requested projection video playback is a no-op; R3-2 — `TvAutoMediaService` owns its own ExoPlayer and only guards discrete events (`onAddMediaItems`, `zapAutoChannel`), so a channel already playing when the vehicle starts moving is never stopped. Warnings also noted: `HostValidator.ALLOW_ALL_HOSTS_VALIDATOR` on an exported service, unvalidated URL from the intent extra, speed staleness with no reset, and no tests for the enforcement wiring. These require a new work unit / review lineage, not another correction here.

L7: Working tree on main had uncommitted edits in `StremioClient.kt`, `TorrentStreamBridge.kt`, `NavigationRailAndDialogs.kt`, `SettingsScreen.kt`, `VodXugarScreen.kt` plus untracked `odd/tasks/tv-navigation-speed.md` from prior work. They must be preserved and excluded from this feature's commits.
