# Channel name marquee in the channel guide

Objective: overflowing channel names in the TV guide channel cells and in the selected channel header auto-scroll like a carousel to reveal the full name; then commit, push and release.
Branch: `feat/ui-ux-overhaul-stremio` (after `f0d5621`). Runner: JDK 21 gradle wrapper. QA devices: SM-P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`).

## Specs
S1. Quote: "en la guia de canales , en las celdas de canales y arriba en el canal seleccionado, los nombres de los canales incompletos cuando estan muy largos deben empezar a moverse para mostrar el nombre completo (tipo carrusel automatico), al completar haz commit , push y release".
S2. (Updated, see L3) In `TvGuideScreen`, the channel-cell marquee runs only for the channel row that holds focus (`rowFocused`), single-line channel names mode; unfocused overflowing names stay truncated with ellipsis. The selected-channel header (`ProgramDetailsSummaryCard` channel name, shown beside the miniplayer/preview window) keeps the auto marquee for overflowing names; names that fit are unaffected.
S3. Two-line channel titles setting keeps wrapping in cells (no marquee). No behavior change to program titles/cells.
S4. Verify on P610 + Shield, build the release APK, commit, push branch + tag `v0.4.4`, publish the GitHub release. DONE (L2, `a8ce07f`).
S5. Quote L3: marquee in the guide is only for the focused channel and the selected channel title beside the miniplayer window; commit, push and release.

## Tasks
T1 (S2/S3): apply `Modifier.basicMarquee` to guide channel cell name (single-line mode) and selected channel header channel name. DONE `47336fe`.
T2 (S4): QA on P610 + Shield (screenshots at two times showing movement), bump version to 0.4.4 / versionCode 67, build app-debug.apk, commit, push, tag and publish release; update HANDOFF.MD. DONE (evidence in L2).
T3 (S2/S5): limit channel-cell marquee to the focused row; keep header marquee; QA, bump to 0.4.5 / versionCode 68, build, commit, push, tag and publish release; update HANDOFF.MD. DONE `56d87aa` (evidence in L4).

## Log
L1 (2026-12-31): "en la guia de canales , en las celdas de canales y arriba en el canal seleccionado, los nombres de los canales incompletos cuando estan muy largos deben empezar a moverse para mostrar el nombre completo (tipo carrusel automatico), al completar haz commit , push y release"
L2 (2026-12-31): Implemented in `47336fe` using `Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 800/700, repeatDelayMillis = 1200, velocity = 40.dp)` on the guide channel cell name (only when `twoLineChannelTitles` is off; header keeps `softWrap=false`, cell uses `softWrap=!singleLineName`) and on the `ProgramDetailsSummaryCard` channel header (weighted 1f, group label after an 8dp gap). QA P610 `R52RC08JS2E`: guide cells show moving mid-scroll names (e.g. row 7 "ERS ANIMADO", row 1 "| 31 MINUTOS" at 125% font; second frame shows different offsets); selected header for "24 HORAS | BUG BUNNY LOONEY TUNNES" at 145% font shows the mid-scroll "S | BUG BUNNY LOONEY TUNNES" while cells keep scrolling; names that fit remain static. Shield `192.168.100.22:5555`: cells show "24 HORAS | AUTOS LOCO" and "MADO" mid-scroll and header "31 MINUTI" scrolling for the selected "24 HORAS | 31 MINUTOS". `:app:compileDevDebugKotlin` / `:app:assembleDevDebug` OK. Release steps recorded in release commit.
L3 (2026-12-31): "el marquee en la guia es solo para el canal en el focus y en el canal seleccionado (el titulo que se muestra un lado de la ventana del miniplayer ), commit push y release"
L4 (2026-12-31): Implemented in `56d87aa`: cell marquee condition now `singleLineName && rowFocused` (header unchanged). QA P610 `R52RC08JS2E` (145% font): with no guide row focused all cell names are static with ellipsis (two frames byte-identical); focused row 7 shows "ERS ANIMADO" then two seconds later "O     24 HORAS" while rows 6/8/9/10 stay static truncated; selected header "24 HORAS | AUTOS LOCOS" fits so static. Shield `192.168.100.22:5555`: focused row 7 (green) shows "HORAS | AVENGERS ANIN" moving while rows 6/8/9/10 stay static with ellipsis; selected-channel header beside the mini preview shows "TOS LOCO" mid-marquee for "24 HORAS | AUTOS LOCOS". `assembleDevDebug` built and installed on both devices. Release: v0.4.5 / versionCode 68.

