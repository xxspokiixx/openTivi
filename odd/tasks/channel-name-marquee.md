# Channel name marquee in the channel guide

Objective: overflowing channel names in the TV guide channel cells and in the selected channel header auto-scroll like a carousel to reveal the full name; then commit, push and release.
Branch: `feat/ui-ux-overhaul-stremio` (after `f0d5621`). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`).

## Specs
S1. Quote: "en la guia de canales , en las celdas de canales y arriba en el canal seleccionado, los nombres de los canales incompletos cuando estan muy largos deben empezar a moverse para mostrar el nombre completo (tipo carrusel automatico), al completar haz commit , push y release".
S2. In `TvGuideScreen` channel cells (left column of each guide row, single-line channel names mode) and in the selected channel header (`ProgramDetailsSummaryCard` channel name), names that do not fit horizontally loop automatically (marquee) to show the full text; names that fit are unaffected.
S3. Two-line channel titles setting keeps wrapping in cells (no marquee). No behavior change to program titles/cells.
S4. Verify on P610 + Shield, build the release APK, commit, push branch + tag `v0.4.4`, publish the GitHub release.

## Tasks
T1 (S2/S3): apply `Modifier.basicMarquee` to guide channel cell name (single-line mode) and selected channel header channel name. DONE `47336fe`.
T2 (S4): QA on P610 + Shield (screenshots at two times showing movement), bump version to 0.4.4 / versionCode 67, build app-debug.apk, commit, push, tag and publish release; update HANDOFF.MD. DONE (evidence in L2).

## Log
L1 (2026-12-31): "en la guia de canales , en las celdas de canales y arriba en el canal seleccionado, los nombres de los canales incompletos cuando estan muy largos deben empezar a moverse para mostrar el nombre completo (tipo carrusel automatico), al completar haz commit , push y release"
L2 (2026-12-31): Implemented in `47336fe` using `Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 800/700, repeatDelayMillis = 1200, velocity = 40.dp)` on the guide channel cell name (only when `twoLineChannelTitles` is off; header keeps `softWrap=false`, cell uses `softWrap=!singleLineName`) and on the `ProgramDetailsSummaryCard` channel header (weighted 1f, group label after an 8dp gap). QA P610 `R52RC08JS2E`: guide cells show moving mid-scroll names (e.g. row 7 "ERS ANIMADO", row 1 "| 31 MINUTOS" at 125% font; second frame shows different offsets); selected header for "24 HORAS | BUG BUNNY LOONEY TUNNES" at 145% font shows the mid-scroll "S | BUG BUNNY LOONEY TUNNES" while cells keep scrolling; names that fit remain static. Shield `192.168.100.22:5555`: cells show "24 HORAS | AUTOS LOCO" and "MADO" mid-scroll and header "31 MINUTI" scrolling for the selected "24 HORAS | 31 MINUTOS". `:app:compileDevDebugKotlin` / `:app:assembleDevDebug` OK. Release steps recorded in release commit.

