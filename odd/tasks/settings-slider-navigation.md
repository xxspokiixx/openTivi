# Settings Appearance sliders: D-pad navigation vs edit mode

Objective: on Android TV, Up/Down over the Settings > Appearance font size slider (and transparency slider) must keep moving focus through the menu instead of changing the slider; Left/Right only adjust the slider after pressing OK on the field.
Branch: `feat/ui-ux-overhaul-stremio` (after `bff93b5`, v0.4.8). Runner: JDK 21 gradle wrapper. QA devices: SHIELD (`192.168.100.22:5555`) and SM-P610 (`R52RC08JS2E`); also confirm EPG still loads on Hisense (`192.168.100.28:5555`).

## Specs
S1. User report (verbatim): "bug en settings>appareance: en android tv al bajar con el control remoto y llegar a font size arriba y abajo con el control remoto mueven la barra en vez de seguir navegando por el menu. arregla para que no capture la navegacion, y solo izquierda y derecha muevan la barra SOLO despues de darle ok con el control en el campo. prueba en shield y p610, commit, push y release"
S2. Outside edit mode, Up/Down/Left/Right on the slider field do not change the value and are not consumed (Compose focus navigation continues). OK/DPAD_CENTER enters edit mode; Left/Right then adjust by one step (5 units) and are consumed; OK again exits and commits; Up/Down exit edit and move focus, committing. Focus loss commits. Touch dragging still works on phones/tablets.
S3. Same behavior for both Appearance sliders (font size and UI transparency); value label shows draft while editing with a left/right hint.
S4. EPG still loads on Hisense after the v0.4.8 low-RAM retention/WAL changes. Verify on the device.

## Tasks
T1 (S1/S2/S3): add `TvSliderRow` in SettingsScreen and replace both raw Material3 sliders.
T2 (S4): verify Hisense guide/EPG data (DB row counts + UI guide screenshot) after v0.4.8.
T3 (S1): build devDebug/release, exercise D-pad keys on Shield and P610 with adb keyevents + UI checks; commit, push, release v0.4.9; update HANDOFF.

## Log
L1 (2026-12-31): "bug en settings>appareance: en android tv al bajar con el control remoto y llegar a font size arriba y abajo con el control remoto mueven la barra en vez de seguir navegando por el menu. arregla para que no capture la navegacion, y solo izquierda y derecha muevan la barra SOLO despues de darle ok con el control en el campo. prueba en shield y p610, commit, push y release"
L2 (2026-12-31): Also asked: "pero si cargara el epg en la hisense??" - confirm EPG still loads with v0.4.8 low-RAM retention.
L3 (2026-12-31): Implemented `TvSliderRow` (internal, in SettingsScreen.kt): a focusable row replaces raw Material3 Slider (Slider has `focusProperties { canFocus = false }`, so it never captures remote keys). Outside edit mode OK/Enter enters editing; arrows are not consumed. While editing, Left/Right adjust by step 5 and are consumed; OK commits and exits; Up/Down are not consumed so focus leaves and commits; focus loss commits. Value text shows `◀ X% ▶` while editing; accent border marks editing. Both Font size (75..150, steps 14, step 5) and UI transparency (0..75, steps 0, step 5) use it. Added Compose Robolectric test `SettingsSliderNavigationTest` (green).
L4 (2026-12-31): Device QA:
- Shield (`192.168.100.22:5555`, 1920x1080): Settings > Appearance, Font 100%: Down from Color theme focused Font; Right (not editing) left 100% unchanged; Up moved to Color theme, Down/Down focused Transparency with Font still 100%; OK entered edit (`◀ 100% ▶` + accent border), Right once then Left twice showed 95%; OK exited edit and committed 95%; Right afterwards stayed 95%. Transparency: OK, Right x2 -> `◀ 10% ▶`, OK committed; restored to 0%. Font restored to 100%.
- P610 (`R52RC08JS2E`, 2000x1200): Font was 145% (restored) and Transparency 0%: Down navigation moved focus Font -> Transparency without changing Font value (145% unchanged); Right outside edit left 145%; OK entered edit, Left -> `◀ 140% ▶`; slow-paced OK committed and exited (rapid adb keyevents on the slow tablet raced recomposition, so QA used 600ms waits and verified state); restored to 145%. No crashes; prefs preserved.
- Hisense (`192.168.100.28:5555`, v0.4.8): pulled DB after prune showed 12 EPG sources, 136,380 `tvg_programs` (6,099 active in the current hour-window), so EPG data still loads within the low-RAM 12h/72h retention. The guide category visible (`tivi` provider `CINEMA | HD | HQ`) shows "Guía EPG no disponible" for channels like GOLDEN EDGE *HD because source 1 (`tivi EPG`) has programs for only 104 distinct xmltv ids (pre-existing provider EPG coverage, not the retention change); matching by tvgId data exists for 188/240 channels only when that source has programs.
