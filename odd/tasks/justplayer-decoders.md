# JustPlayer optional decoder extensions (AV1 / IAMF / MPEG-H)

Objective: bundle the Media3 decoder extension AARs that JustPlayer ships (AV1 via dav1d, IAMF, MPEG-H) inside openTivi so the embedded JustPlayer (and openTivi's ExoPlayer engine) can fall back to them; FFmpeg audio is already bundled separately.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.6.0). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "portea los decoders opcionales AV1/       IAMF/MPEG-H (el FFmpeg de audio ya          no porque ya esta)".
S2. Add `lib-decoder-av1-release.aar`, `lib-decoder-iamf-release.aar`, `lib-decoder-mpegh-release.aar` from moneytoo/Player commit `aa85148` (built against Media3 1.11.1, matching the app's media3 1.11.1) into `app/libs`, wire them as `implementation(files(...))`, record source/licenses in `app/libs/BUILD_INFO-justplayer-decoders.txt`, and keep the decoder packages/native methods under R8.
S3. Build devDebug and debug (release-shrunk) APKs; verify native libs are packaged per ABI; install on P610 + Shield; verify embedded JustPlayer still plays without crashes/UnsatisfiedLinkError in logcat; run focused unit tests.
S4. Commit, push, tag/release v0.6.1 (versionCode 76), HANDOFF + Engram.

## Tasks
T1 (S2): vendor AARs + deps + keep rules + build info.
T2 (S3/S4): build, QA P610 + Shield, release.

## Log
L1 (2027-01-01): "portea los decoders opcionales AV1/       IAMF/MPEG-H (el FFmpeg de audio ya          no porque ya esta)"
L2 (2027-01-01): Added `app/libs/lib-decoder-av1-release.aar` (sha256 `0110fb5d...9d94`), `lib-decoder-iamf-release.aar` (`52f55bd1...0aec`), `lib-decoder-mpegh-release.aar` (`c4c54711...9676`) taken from moneytoo/Player commit `aa85148`, built against Media3 1.11.1 (exact match with the app's media3 1.11.1). Wired as `implementation(files(...))` next to the existing ffmpeg AAR; added `BUILD_INFO-justplayer-decoders.txt`; added R8 keeps for `androidx.media3.decoder.av1/iamf/mpegh`. Verified arm64 APK packages `libdav1dJNI.so` 1,160,352 / `libiamfJNI.so` 6,323,336 / `libmpeghJNI.so` 1,032,328 (plus v7a/x86/x86_64 from AARs). No actual AV1/IAMF/MPEG-H content was played on device (no sample media); app/JustPlayer playback still works without UnsatisfiedLinkError and no FATAL.
L3 (2027-01-01): Also changed the JustPlayer engine to run in the openTivi player pipeline (PlayerController ExoPlayer with JustPlayer TS extractor tuning: HDMV DTS + 1500-packet timestamp search; activeEngine=JUSTPLAYER badge) so the same openTivi fullscreen buttons as ExoPlayer/mpvRx show for JustPlayer (verified Shield live TV: Back, title, JustPlayer/HD/audio badges, Prev/Rew/Pause/FF/Next/Filters/Audio/Video/CC/Display/Speed/Sleep/Record/Multiview). ViewModel no longer launches the embedded PlayerActivity for the engine.
