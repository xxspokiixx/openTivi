# UI/UX Audit — openTivi (Android TV / Phone / Tablet)

**Scope:** Read-only audit of the whole app at v0.1.49, against `nextlevelbuilder/ui-ux-pro-max-skill` (Jetpack Compose stack guidelines, `app-interface.csv`, `ux-guidelines.csv`, `ui-reasoning.csv`, 194 reasoning rules, anti-patterns and pre-delivery checklist) plus Android TV / mobile / tablet platform conventions.

**Codebase:** single Gradle module, Jetpack Compose + Material3, `applicationId = com.aistudio.tvplayer.k7m2vx`, minSdk 24 / targetSdk 36, `configChanges` handles orientation without recreation, `LEANBACK_LAUNCHER` + `LAUNCHER`, PiP supported.

---

## 0. How to read this report

- Every item is **read-only recommendation**, not an implemented change.
- `Severity`: **P0** = broken/unusable on a target form factor, **P1** = high-impact usability/accessibility/performance defect, **P2** = consistency/polish, **P3** = nice-to-have.
- Rubric references: `C#` = `stacks/jetpack-compose.csv` row, `A#` = `app-interface.csv` row, `U#` = `ux-guidelines.csv` row.
- Evidence paths are relative to `app/src/main/java/com/example/` (`J/`) or `app/src/main/res/` (`R/`).

---

## 1. Executive summary — the 12 biggest problems

| # | Severity | Finding | Evidence |
|---|---|---|---|
| 1 | P0 | TV focus dies in core surfaces: guide channel/program cells, day chips, theme swatches, fullscreen modals, search result rows and brand/expand controls are clickable but not `focusable()` or lack `tvFocusRing` + `tvDpadActivate`. A TV remote cannot reach or activate them. | `J/ui/screens/TvGuideScreen.kt:482-516,602-613,636-654,1206-1221`; `J/ui/components/PlaylistAndEpgDialogs.kt:284-320`; `J/ui/components/FullscreenModals.kt:210-226`; `J/ui/screens/VodAndContentScreens.kt:879`; `J/ui/components/NavigationRailAndDialogs.kt:118-129,252-262` |
| 2 | P0 | Fixed `GridCells.Fixed(5)` in XuGar and Strorrent renders 5 tiny columns on phones (unreadable posters, ~70dp wide). Only Movies/Shows adapt columns. | `J/ui/screens/VodXugarScreen.kt:213`; `J/ui/screens/StrorrentScreen.kt:238,271`; contrast `J/ui/screens/VodAndContentScreens.kt:172-174,283-285` |
| 3 | P0 | No `semantics{}` / `Role` / `stateDescription` anywhere in the Kotlin tree; TalkBack cannot announce button roles or switch states. `TvSwitchRow` nests an M3 `Switch` inside a focusable row → duplicate focus stops. | `J/ui/components/NavigationRailAndDialogs.kt:420-477`; `A1,A3,A4` |
| 4 | P0 | `TvGuideScreen` channel-row `onFocusChanged` is attached to a non-focusable parent `Row`, so the visible focus highlight never appears on the channel list. | `J/ui/screens/TvGuideScreen.kt:482-516` |
| 5 | P0 | `prefs.language` exists in data layer but is never applied to `Locale`/`AppCompatDelegate` and has no Settings row; ~120 hardcoded English UI strings and toasts appear in a Spanish app. | `J/data/prefs/AppPreferences.kt:91`; `J/data/prefs/PreferencesRepository.kt:25`; `J/ui/screens/StrorrentScreen.kt:218-505`; `J/ui/TvPlayerViewModel.kt:515-1525` |
| 6 | P1 | Contrast failures: `accent.primary #9A342C` on `#232629` = 2.1:1 (slider/switch tracks), `TextDisabled #60FFFFFF` = 3.43:1, `charcoal` accent = 1.72:1; transparency down to 0.25 alpha has no guaranteed scrim over video. | `J/ui/theme/Color.kt:6-73`; `J/ui/theme/Theme.kt:88,107-123`; `A29` |
| 7 | P1 | Default `colorAccentId = "blue"` does not exist in `TvAccentSchemes` → silent fallback to `"burnt"` for every fresh install. | `J/data/prefs/AppPreferences.kt:89`; `J/data/prefs/PreferencesRepository.kt:23`; `J/ui/theme/Theme.kt:85-86` |
| 8 | P1 | Back navigation is inconsistent: root `BackHandler` exits app on first BACK (`finish()`) when `confirmExitBySecondBack=false`; fullscreen disposal destroys section state; dialogs/M3 components register competing `BackHandler`s; Strorrent uses a 500ms timestamp guard. | `J/MainActivity.kt:447-462`; `J/MainActivity.kt:545-567`; `J/ui/screens/StrorrentScreen.kt:312-325`; `A9` |
| 9 | P1 | No reduced-motion support; `isAnimatedTvGuidePreview`/`isAnimatedChannelsScrolling` preferences are loaded but never read; `animateContentSize()` and `animateScrollToPage` run unconditionally. | `J/ui/components/NavigationRailAndDialogs.kt:109`; `J/ui/screens/VodAndContentScreens.kt:859`; `A24`, `U9` |
| 10 | P1 | Compose state/performance issues: `MutableStateFlow` publicly exposed from ViewModel, no `derivedStateOf`, `nowEpochSeconds` updates every 15s through combined `uiState` forcing root recomposition, `PreferencesRepository.update()` reloads ~120 keys on every setter (called from a Slider `onValueChange`), `runBlocking(Dispatchers.IO)` on main thread for DAO reads. | `J/ui/TvPlayerViewModel.kt:266,363-368,255,608,717`; `J/data/prefs/PreferencesRepository.kt:142-145`; `C4,C8,C14,C20` |
| 11 | P1 | Loading/error feedback gaps: no skeleton states for grids/guide, "Connecting..." / "Downloading torrent..." can spin indefinitely with no cancel or ETA, errors are silent or global toast only. | `J/player/VideoPlayerSurface.kt:121`; `J/ui/screens/StrorrentScreen.kt:218,372`; `U10`, `A13,A15` |
| 12 | P2 | Several dialogs have no `widthIn` cap, small interactive controls (<48dp), missing `testTag`, and `contentDescription` in English on icon buttons. | `J/ui/components/ChannelGroupOverlays.kt`; `J/ui/components/MultiviewGrid.kt:516`; `J/ui/screens/TvGuideScreen.kt:564-575` |

---

## 2. Design system & theming

### 2.1 Current state
- `J/ui/theme/Color.kt:6-32` core tokens; `:34-49` `TvAccentScheme` / `TvBackgroundScheme(isLight = false)`; `:51-60` 8 accent schemes; `:62-73` 10 dark-only background schemes. **No light theme**; `isLight` is never read.
- `J/ui/theme/Theme.kt:18-47` immutable `TvPalette` via `staticCompositionLocalOf`; `:78-133` `TiviPlayerTheme` maps background/accent/font-size/transparency to `darkColorScheme` and `buildTvTypography(scale)`; `R/values/themes.xml:3-8` hardcodes black window and transparent system bars.
- `J/ui/theme/Type.kt:11-21` Inter (4 weights) + JetBrainsMono, 12 scaled styles (`:23-98`), font scale `0.88 / 1.0 / 1.14 / 1.28` (`Theme.kt:89-94`).
- `J/ui/theme/Theme.kt:49-51` `tvFocusRing(focused, corner = 8.dp)` = static 3dp white border; `:53-67` `tvDpadActivate` = preview key event for DPAD_CENTER/ENTER/NUMPAD_ENTER.

### 2.2 Findings & changes
| ID | Sev | Finding | Recommended change | Rubric |
|---|---|---|---|---|
| DS-1 | P1 | Default accent `"blue"` missing from `TvAccentSchemes` (`AppPreferences.kt:89`, `PreferencesRepository.kt:23`, `Theme.kt:85-86`). | Change default to `"burnt"` or add `"blue"` scheme; add a unit test verifying every default scheme ID resolves. | C22 |
| DS-2 | P1 | `accent.primary #9A342C` on `#232629` = 2.1:1; `TextDisabled #60FFFFFF` = 3.43:1; `charcoal #4A4A4A` = 1.72:1; `black.light #757575` = 3.3:1; `ash #8A8A8A` = 4.41:1. | Raise primary accent lightness for dark backgrounds (≥4.5:1 for text, ≥3:1 for UI tracks/controls), raise disabled text to ≥4.5:1 or mark explicitly decorative, add a contrast-token unit test. | A29, C22 |
| DS-3 | P1 | `uiTransparencyPct` up to 75 → alpha 0.25 (`Theme.kt:88`) over live video with no scrim except Settings (`SettingsScreen.kt:146`). | Always enforce a minimum dark scrim (`Color.Black.copy(alpha = 0.45f)`) behind translucent panels; cap transparency at 60% on TV. | A29 |
| DS-4 | P2 | Hardcoded colors bypass `TvPalette` in 10+ files (`NavigationRailAndDialogs.kt:360,440,474`, `TvGuideScreen.kt:514`, `MultiviewGrid.kt:406`, `FullscreenPlayerOverlay.kt:427,450,510`, `SettingsScreen.kt:146`, `VodAndContentScreens.kt:956`, `ChannelGroupOverlays.kt:324,396,401,458,488,537`, `VideoPlayerSurface.kt:128,132,148`). | Add tokens `focusRingWhite`, `scrimOverlay`, `guidePlayhead`, `disabledText` and migrate all hardcoded values. | C22, C34 |
| DS-5 | P2 | `TvShapes` (`Theme.kt:69-75`) defined but dialogs/sheets use ad-hoc `RoundedCornerShape(8/12/16/20/28.dp)`; no shared spacing/elevation scale. | Introduce `TvSpacing` (4/8/12/16/24/32.dp) and `TvShapes.dialog/sheet/chip/card`, migrate screens one batch at a time. | C22, C32 |
| DS-6 | P2 | `NavigationRailAndDialogs.kt:139` hardcodes `16.sp`/`20.sp`, bypassing `fontSizeOption` scaling. | Use `MaterialTheme.typography` or `LocalTvTypography`. | C34 |
| DS-7 | P3 | 10 dark background schemes + 8 accents yield 80 combinations with no smart default or "reset to default" shortcut in `ThemeColorPickerDialog`. | Add a "Reset to recommended" action and preview contrast badge on each swatch. | U28 |

---

## 3. Form-factor matrix (Android TV / Phone / Tablet)

### 3.1 Current responsive logic
- Phone defined by `smallestScreenWidthDp < 600` in `MoviesScreen` (`VodAndContentScreens.kt:172-174`) and `ShowsScreen` (`:283-285`): columns 3 (portrait phone), 4 (landscape phone), 5 (tablet/TV); `VodPosterCard` (`:920,937,960`) switches poster aspect `1f` vs `2/3f`, padding 6 vs 10.dp.
- `TvGuideScreen` `isWide = maxWidth >= 700.dp` (`TvGuideScreen.kt:212`): top preview row 132.dp vs stacked Column 120.dp; channel column 300.dp wide / 210.dp narrow (`:412`); sidebar 248.dp fixed (`:834`); 30-min timeline cell 156.dp (`:204`).
- `TvNavigationRail` `compact = maxHeight < 480.dp` (`NavigationRailAndDialogs.kt:102-103`): spacing 6 vs 12.dp, icons 20 vs 22.dp, width 216 expanded / 64 collapsed (`:107`).
- `FullscreenPlayerOverlay` `isLandscape = maxWidth >= maxHeight` (`:342`); `MultiviewGrid` split ratios 2.3/1 landscape vs 2.2/1 portrait, slot order permutations (`:145,201,259-263`).
- Dialog caps: Settings drawer 440.dp, fullscreen modals 420, movie detail 520, series/MpvRx filters 560, Strorrent `fillMaxWidth(0.92f)`, others 440-520; several uncapped.

### 3.2 Android TV (10-foot UI, DPAD)
| ID | Sev | Finding | Recommended change | Rubric |
|---|---|---|---|---|
| TV-1 | P0 | Missing focus rings / DPAD activation listed in §1 #1 across guide, modals, theme swatches, search rows, chips, brand toggles. | Apply canonical `tvDpadActivate(focused, onClick).tvFocusRing(focused)` **before** `focusable()` to every interactive composable; create `FocusableTvItem` / `FocusableTvChip` helpers and replace ad-hoc inline implementations. | C16, A30, A31 |
| TV-2 | P0 | `TvGuideScreen.kt:482-516` `onFocusChanged` on non-focusable parent Row → channel focus never highlights. | Move `.onFocusChanged`, `.focusable()`, `.tvDpadActivate`, `3.dp` white border onto the same focusable Row as `combinedClickable` (`minimumInteractiveComponentSize` already present at `:502`). | C1,C3 |
| TV-3 | P0 | `PlaylistAndEpgDialogs.kt:284-320` 40.dp theme swatches are `.clickable` only, no focus/ring/DPAD/contentDescription. | Make each swatch 48.dp minimum, `focusable()`, `tvFocusRing`, `tvDpadActivate`, `contentDescription = label`, and request focus on current swatch on open. | A1,A6,A11 |
| TV-4 | P0 | `FullscreenModals.kt:210-226` group chips `.clickable{}.focusable()` wrong order, no ring/DPAD/testTag; rows lack initial `FocusRequester`. | Reorder modifiers, apply canonical focus helpers, request focus on first modal row via `LaunchedEffect(modal, activeGroup)`. | C3,C9,A30 |
| TV-5 | P1 | `NavigationRailAndDialogs.kt:118-129,252-262` brand and expand controls `.focusable().clickable` without `tvDpadActivate` or visible focus border. | Use canonical focus pattern; add `contentDescription` and `testTag`. | C3,A1 |
| TV-6 | P1 | `TvGuideScreen.kt:636-654,602-613,1206-1221` program cells, no-info cells, day chips are clickable-only. | Make program/no-info cells focusable with ring; convert `DayFilterChip` to `FocusableFilterChip` equivalent with tag. | A30 |
| TV-7 | P1 | `VodAndContentScreens.kt:879` `SearchResultRow` clickable-only; raw `FilterChip` at `:700,1043`. | Reuse `FocusableFilterChip` and `TvSelectableRow`. | C33 |
| TV-8 | P1 | `MultiviewGrid.kt:404-416` tile focusable with custom border but no `tvDpadActivate`; long-click opens menu without visible keyboard alternative. | Add `tvDpadActivate` for OK = select/toggle menu, plus explicit menu button (already at `:457-499`); ensure Enter/DPAD_CENTER reaches it. | A30,A31 |
| TV-9 | P1 | `NavRailItem` (`NavigationRailAndDialogs.kt:287-334`) uses `2.dp` accent border instead of canonical 3dp white `tvFocusRing`, and DPAD_RIGHT/DOWN stays trapped in rail (`input keyevent 21` test on P610/Hisense). | Standardize to `tvFocusRing`; add explicit focus transition from rail to content (`FocusRequester` on first content focusable when DPAD_RIGHT pressed on selected rail item). | C16,A9 |
| TV-10 | P1 | `TvGuideScreen.kt:204` 156.dp 30-min cells + `channelColumn` 210/300.dp assume ≥700.dp; on 32-bit TV with 1.8GB RAM, 12 horizontal slots × many rows can jank. | Use `WindowSizeClass` + `derivedStateOf` for visible window, keep virtualization, avoid `.find` per recomposition (`TvGuideScreen.kt:157-174`). | C8,C20,C28 |
| TV-11 | P2 | `FullscreenPlayerOverlay` OSD auto-hide `infoPanelTimeoutSec` default 5s (`AppPreferences.kt`) may be too fast for 10-foot reading of long control labels. | Default 8s on TV, keep 5s on phone; expose in Settings → Remote control (currently not exposed). | U11 |
| TV-12 | P2 | `TvGuideScreen.kt:564,572,582` 28/30.dp reorder/close buttons, `MultiviewGrid.kt:516` 22.dp `TvTileIcon`, `TvGuideScreen.kt:962` 28.dp — below 48dp TV target. | Enforce `minimumInteractiveComponentSize()` or 48.dp box on every icon button. | A6 |
| TV-13 | P2 | All M3 `Button`/`IconButton`/`TextButton`/`Slider`/`OutlinedTextField` lack `tvFocusRing` (Settings, dialogs, player OSD). | Provide a `TvButton`/`TvIconButton`/`TvTextButton` wrapper that applies canonical focus ring + DPAD activation. | C22,C33 |
| TV-14 | P3 | Overscan / safe area not considered; `enableEdgeToEdge()` applies to TV too. | Apply 16-24dp safe padding on Leanback devices (`UiModeManager.UI_MODE_TYPE_TELEVISION`). | A28 |

### 3.3 Android phone (touch, portrait/landscape)
| ID | Sev | Finding | Recommended change | Rubric |
|---|---|---|---|---|
| PH-1 | P0 | `VodXugarScreen.kt:213` and `StrorrentScreen.kt:238,271` hardcode `GridCells.Fixed(5)` → 5 columns on portrait phone (~65dp poster cards), unreadable and below touch target. | Compute columns from `WindowSizeClass`/`smallestScreenWidthDp` exactly as Movies/Shows: 3 portrait phone, 4 landscape phone, 5 tablet/TV; use responsive `VodCard`/`StremioCard` aspect. | A6, C30 |
| PH-2 | P1 | Nav rail always occupies 64dp on the left even on portrait phone (10 sections + settings + brand), eating horizontal space and remaining a focus trap for touch. | On phone portrait use Material3 `NavigationBar` (3-5 primary items + More/Settings) or bottom sheet menu; keep rail for tablet/TV. | A10 |
| PH-3 | P1 | `SearchResultSection` (`VodAndContentScreens.kt:781-827`) hardcodes 2 columns × 10 rows per page and 640.dp `HorizontalPager` height; `Column` loops `:833-848` compose every item eagerly. | Replace eager `Column` loops with `LazyVerticalGrid` inside the pager (or horizontal `LazyRow` carousels) and derive page count from item count; adapt to phone width. | C19,C28,A20 |
| PH-4 | P1 | Touch targets below 48dp (see TV-12) and 8dp touch spacing not consistently enforced in chip rows. | Apply 48dp min + 8dp spacing globally on phone/tablet. | A6,A7 |
| PH-5 | P1 | TextFields (`StrorrentScreen.kt:208`, `VodXugarScreen.kt:423`, `VodAndContentScreens.kt:147`, `MiHogarScreen.kt:81`, `SettingsScreen.kt:657`) lack `keyboardOptions` (search/URL/password/number), `imeAction` Next/Done, and visible labels (placeholder only). | Set `keyboardType` + `imeAction`, add visible labels or `contentDescription`, support password visibility toggle for Xtream/RealDebrid keys. | A2,A16,A17,A19,A32 |
| PH-6 | P1 | Fullscreen player controls row (`FullscreenPlayerOverlay.kt:557-712`) has ~13 icon buttons in one horizontal row → overflow/clipping on portrait phone. | Put primary controls (play/rew/ff/back) in a compact bottom bar; move secondary controls (Filters/Audio/Video/CC/Display/Speed/Sleep/Multi/PiP/Open) into an overflow "More" sheet on phone. | A10,A11 |
| PH-7 | P1 | Dialogs sized for TV (`max 520-560.dp`, `heightIn(max = 420.dp)`) exceeding phone screen width/height; `StrorrentScreen` dialog `fillMaxWidth(0.92f)` has no vertical cap and no scroll safety on small phones. | Use `fillMaxWidth(0.95f)` + `fillMaxHeight(0.85f)` + internal `LazyColumn` on phone; keep width caps on tablet/TV. | A11 |
| PH-8 | P2 | `FullscreenPlayerOverlay` Skip Intro / Next Episode buttons at top-end overlap status bar/notch on phones with cutouts. | Apply `WindowInsets.safeDrawing` / `statusBarsPadding()` + 16dp margin. | A28 |
| PH-9 | P2 | System back gesture conflicts with player OSD toggle and dialog dismissal (`onDismissRequest` in Strorrent with 500ms guard). | Use predictable `BackHandler` stack: dialog > player OSD > fullscreen > section > exit; no timestamp hacks. | A9,A30 |
| PH-10 | P2 | Dialogs with `verticalScroll` inside `AlertDialog` (`ChannelGroupOverlays.kt:82,198`) can trap phone back gesture / nested scroll. | Use single scroll container per dialog and explicit Close button. | C29 |
| PH-11 | P3 | Voice search (`SearchScreen`) requires `RECORD_AUDIO` runtime permission; no fallback explanation when denied. | Show inline rationale + manual search fallback. | A15 |

### 3.4 Android tablet (600-840dp, landscape/portrait)
| ID | Sev | Finding | Recommended change | Rubric |
|---|---|---|---|---|
| TB-1 | P1 | `isWide = maxWidth >= 700.dp` boundary splits 600-840dp tablets differently in portrait vs landscape (stacked vs row preview); fixed `GridCells.Fixed(5)` in XuGar/Strorrent ignores 600dp breakpoint. | Use `WindowSizeClass` (compact/medium/expanded width) consistently: 3-4 columns portrait tablet, 5 landscape tablet, 5 TV. | C30 |
| TB-2 | P1 | Rail `isExpanded` is user-controlled via `toggleNavExpanded` but starts collapsed (64dp) with no label, so all 10 sections are icon-only guesses. | Default expanded on tablet/TV (216dp), compact on phone; animate with reduced-motion check. | A3,C42 |
| TB-3 | P2 | `TvGuideScreen` Groups sidebar fixed 248.dp leaves ~350dp for the timeline on portrait tablet, showing <2 time slots. | Collapse sidebar into a top dropdown/sheet on medium width; keep 248dp only on expanded/TV. | C30 |
| TB-4 | P2 | `SettingsDrawerOverlay` 440.dp over full-height tablet leaves large empty backdrop; no two-pane settings master/detail. | On medium/expanded width use two-pane master (categories) + detail (rows) to reduce navigation depth. | C33 |
| TB-5 | P2 | `MultiviewGrid` 2/3/4-slot layout has no dedicated portrait-tablet 2x2 or 1+3 arrangement. | Add WindowSizeClass-driven layouts for expanded portrait. | C30 |

### 3.5 Cross-form-factor recommendation: centralize responsive decisions
Create a single `rememberAppWindowSizeClass()` / `LocalFormFactor` provider (TV via `UiModeManager`, phone/tablet via `WindowSizeClass`) exposing:
`columnsForCatalog`, `isTv`, `isPhone`, `railMode`, `dialogMaxWidth`, `dialogMaxHeight`, `osdLayout`, `guideLayout`, `minTouchTarget`.
Replace all scattered `smallestScreenWidthDp < 600`, `maxWidth >= 700.dp`, `compact = maxHeight < 480.dp` checks. Add `@Preview` at phone / tablet / TV widths for every screen (`C37`).

---

## 4. Section-by-section audit

### 4.1 TV / TV Guide (`TvGuideScreen.kt`, `MainActivity.kt:585-591`)
**Windows:** empty-playlist hero, guide grid, groups sidebar, preview player, program details sheet, channel options sheet, group options sheet, custom recording dialog, PIN prompt, reminder popup.
**Options:** group filter (All / Favorites / History / custom / playlist), 5 `ChannelSortOrder`s, day offset (yesterday/today/tomorrow), channel reorder up/down, hide/show, block/unblock, rename, assign EPG, external player per channel, catchup, Watch/Favorite/Reminder/Record.

| ID | Sev | Finding | Change |
|---|---|---|---|
| TVG-1 | P0 | Channel row focus highlight broken (`onFocusChanged` on non-focusable parent `:494`); program/no-info cells and day chips not focusable (§3.2 TV-2, TV-6). | Fix focus modifier chain; canonical focus helpers. |
| TVG-2 | P1 | EPG "No information" on bundled `CANALES 24/7` channels: DB has 97,096 programs and 876 matched playlist channels (e.g. `VIENDO MOVIES *FHD` → `VMOV`), but the 24H block's M3U `tvg-id` values are misaligned with XMLTV IDs (Hisense evidence). | Provider-side data fix is required; in-app add an optional **verified alias map** from `tvg_channels.xmltvChannelId → displayName → channels.name` only when the mapping is unique, and show "EPG unavailable for this channel" instead of generic "No information" when unmatched. Do not guess programs from shifted names. |
| TVG-3 | P1 | `.find` over channels/programs/recordings on every recomposition (`:157-174`); `nowEpochSeconds` tick every 15s recomposes root. | `derivedStateOf` for focusedChannel/programs; isolate clock into a small composable so only the playhead redraws. |
| TVG-4 | P1 | `horizontalScroll(gridScrollState)` nested in `LazyColumn` (`:434` + `:599`) can conflict with DPAD/touch flinging. | Use a single `LazyColumn` with a horizontal `LazyRow` timeline per row and synchronized scroll state, or a single 2D `LazyVerticalGrid` with sticky channel column. |
| TVG-5 | P2 | Program details actions (Watch/Remind/Record) are M3 buttons without TV focus ring; `ProgramDetailsSummaryCard` `:1047-1175` duplicate of `ProgramDetailsDialog`. | Consolidate into one `ProgramActions` composable with canonical focus. |
| TVG-6 | P2 | `DayFilterChip` `:1206` hardcoded label/color, no `testTag`; `filterAndSortChannels` `:1223` returns unfiltered `uiState.channels` for AllChannels including hidden channels when `showAllChannels=false`? (verify against `showAllChannels` pref). | Reuse `FocusableFilterChip`, add tags, respect visibility preferences explicitly. |
| TVG-7 | P2 | `GroupsSidebarPanel` `:808` fixed 248.dp, no initial focus request when opened. | Request focus on first group row on open; collapse on medium width (TB-3). |
| TVG-8 | P3 | `PreviewPlayerCard` `:970` uses `VideoPlayerSurface` inside a 132.dp preview with live `Date()` clock each recomposition. | Throttle clock to 1 min; pause preview when guide is scrolled (`isAnimatedTvGuidePreview` pref is unused — wire it). |

### 4.2 Mi Hogar (`MiHogarScreen.kt`)
**Windows:** same guide filtered to Mi Hogar playlist, local search field, group defaults.
| ID | Sev | Finding | Change |
|---|---|---|---|
| MH-1 | P1 | Reuses `TvGuideScreen` wholesale → inherits every TVG focus/performance finding. | Fix shared guide once; Mi Hogar benefits automatically. |
| MH-2 | P2 | `onRestoreBackup = {}` no-op (`:31`), while TV guide passes real restore. Either expose restore here or hide backup affordance. | Pass real callback or hide action. |
| MH-3 | P2 | Local search forces `GroupSelection.AllChannels` (`:60-65`) silently, discarding the user's group selection without explanation. | Show a "Searching all channels" chip with a clear button that restores previous group. |
| MH-4 | P2 | Search `OutlinedTextField` `:81` has tag `:87` but no keyboardOptions/label/clear button. | Same as PH-5. |

### 4.3 Movies / Shows (`VodAndContentScreens.kt:166,277`)
**Windows:** catalog grid with category chips + section search, `MovieDetailDialog`, `SeriesDetailDialog`.
**Options:** category filter (All + provider categories), search by name/genre/cast, favorite toggle, resume / play from start, season chips, episode rows with resume label.
| ID | Sev | Finding | Change |
|---|---|---|---|
| VOD-1 | P1 | Duplicate search/category/filter implementation in MoviesScreen and ShowsScreen (and third variant in `SectionSearchXugar`). | Extract shared `SectionCatalogHeader(search, categories, selectedCategory)` + `filterCatalog()` helper; eliminates drift (the `remember` key bug fixed in v0.1.47 happened once already). |
| VOD-2 | P1 | `MovieDetailDialog` `:971` / `SeriesDetailDialog` `:1013` raw `FilterChip` season chips (`:1043`) lack focus ring/DPAD; dialog widths 520/560 unbounded on phone. | Use `FocusableFilterChip`; responsive width/height. |
| VOD-3 | P2 | No empty-search-state message distinct from empty catalog (`no_movies` / `no_shows` shown for both). | Show "No movies match '<query>'" with Clear action. |
| VOD-4 | P2 | `VodPosterCard` `:909` progress fraction only for movies; shows no watched indicator on series cards. | Show next-episode / progress badge on series cards from `lastEpisodeId`. |
| VOD-5 | P2 | No loading/skeleton state while VOD sync runs; catalog flashes empty before sync. | Show skeleton cards on first sync, keep cached data while refreshing. |
| VOD-6 | P3 | Category chip row is horizontal scroll without edge fade/scroll affordance on TV. | Add focus-based auto-scroll to keep focused chip visible. |

### 4.4 Movies XuGar / Series XuGar (`VodXugarScreen.kt`)
**Windows:** catalog (Novedades carousels "Estrenos 2026"/"Últimas actualizaciones" + 5-col grouped grid), search, category chips, detail `AlertDialog` with backdrop/season chips/episode chips/Play+Close.
| ID | Sev | Finding | Change |
|---|---|---|---|
| XG-1 | P0 | `GridCells.Fixed(5)` (`:213`) unusable on phone (PH-1). | Responsive columns. |
| XG-2 | P1 | Uses legacy M3 `AlertDialog` with English literals (`:210,307-313,329,354,427,432`) and `CategoryChipXugar` (`:485`) without canonical focus ring/DPAD check. | Localize strings; standardize focus on chips/cards; migrate to `Dialog`+`Surface` where custom layout is needed. |
| XG-3 | P1 | Episode chips (`:324-326`) show only `E<number>`, no episode title or watched state; no "Continue watching" entry point. | Show `E# • name` or tooltip, persist `lastEpisodeId`, add Resume button. |
| XG-4 | P1 | `SectionSearchXugar` `:423` is a third duplicated search implementation; TextField has no keyboardOptions/search action. | Share `SectionSearchField`. |
| XG-5 | P2 | No loading state while `RangerVodBridge.playVod` resolves license (up to 10s): only `loading` boolean disables "Play" label, spinner not shown in dialog. | Show inline progress indicator + cancel. |
| XG-6 | P2 | `VodCarouselXugar` `:399` horizontal carousel with no focus request on first item when opened. | Request focus for TV navigation. |

### 4.5 Strorrent (`StrorrentScreen.kt`)
**Windows:** catalog (Movies/Series tabs, search, cached/fresh catalogs, "Ver todos" expanded grid), two-panel `Dialog` (episodes window with synopsis+image+season chips+episode rows; streams window with episode synopsis+addon tabs+stream list), playback error/status inline.
**Options:** type tab, search, season tabs, addon tabs (Torrentio / Real-Debrid / Spanish Streams / Addon Latam), up to 60 streams, Back/Close, RealDebrid key hint.
| ID | Sev | Finding | Change |
|---|---|---|---|
| ST-1 | P0 | `GridCells.Fixed(5)` on both catalog and expanded grid (`:238,271`) (PH-1). | Responsive columns. |
| ST-2 | P1 | `Dialog(onDismissRequest)` uses a 500ms `lastDialogTransitionMs` guard to ignore focus-loss dismissals; brittle heuristic for BACK step navigation. | Replace with a dedicated `BackHandler` registered inside the dialog content (child of Dialog's own BackHandler) or switch to a custom `Dialog` without internal dismissal and own the BACK stack explicitly; add instrumented tests for BACK from streams/episodes/playback. |
| ST-3 | P1 | `visibleStreams` key uses index `"${s.addon.name}:$idx"` (`:443`), so focus/selection state jumps when streams refresh. | Use stable key (`infoHash ?: url ?: title`) + ordinal suffix for duplicates. |
| ST-4 | P1 | `loading` state shows stale `d.streams` from previous episode until new fetch finishes (fixed once by clearing on episode click). | Always clear streams + status on episode/season/type change; show skeleton. |
| ST-5 | P1 | Up to 60 streams per tab with no quality/language/size filter or "trusted source" ordering; 480p/4K/HDR mixed. | Add quick filter chips (480p/720p/1080p, language, direct-link vs torrent) and prefer direct URLs on low-RAM TVs. |
| ST-6 | P1 | Torrent download has no progress %, speed, ETA or Cancel button; "Downloading torrent..." can spin up to 180s. | Expose `TorrentStreamBridge` progress StateFlow (done/total, pieces) to the dialog, show a progress bar + Cancel. |
| ST-7 | P2 | `firstStreamFocus.requestFocus()` runs on `visibleStreams` change including tab switches, stealing focus if user was navigating tabs. | Request focus only on initial dialog open for a tab, not on incidental recomposition. |
| ST-8 | P2 | All labels/literals hardcoded English (`:218-505`); `contentDescription` missing on FocusableTvBox children. | Move to `strings.xml`/`values-es`; add semantics. |
| ST-9 | P2 | `StremioCard` `:532` width fixed 180.dp; on 5-col phone layout overflows. | Responsive width via `Modifier.fillMaxWidth()` inside grid cell. |
| ST-10 | P2 | "Ver todos" expanded view has no pagination/search within the 100+ items of a category. | Add lazy grid + local filter. |

### 4.6 Fullscreen player (`FullscreenPlayerOverlay.kt`, `VideoPlayerSurface.kt`, `FullscreenModals.kt`, `MpvRxFiltersSheet.kt`)
**Windows:** OSD top bar + bottom transport row, Skip Intro / Next Episode floating buttons, DrivingGuard black overlay, 9 fullscreen modals, MPVRX filters sheet (560×640), PiP.
**Options:** play/pause, prev/next channel, rew/ff step, Filters, Audio, Video, CC, Display, Speed (0.25-2x), Sleep (off/10/30/60/120), Record, Multi, PiP, Open external, Options, Skip Intro (button + `S`), Next Episode, mpv presets + brightness/contrast/saturation/gamma/hue/sharpness/deband/tone-mapping/shaders.

| ID | Sev | Finding | Change |
|---|---|---|---|
| PL-1 | P0 | OSD bottom row has ~13 controls on one line (`:557-712`) → clipping on phone (PH-6), dense on TV. | Split into primary/secondary + overflow modal on compact widths. |
| PL-2 | P1 | Skip Intro / Next Episode buttons at `Alignment.TopEnd` padding 72dp (`:717-757`) do not apply `safeDrawing` insets; overlap status bar/cutout on phone. | Add `windowInsetsPadding(WindowInsets.safeDrawing)` or `statusBarsPadding()`. |
| PL-3 | P1 | OSD auto-hide `infoPanelTimeoutSec` not exposed in Settings; `interactionNonce++` on every key event resets timer even for ignored keys. | Expose setting; increment nonce only for handled interactions. |
| PL-4 | P1 | `DrivingGuard` black screen (`:423-435`) has no explanation of how to disable or dismiss; `videoInMotion` disclaimer exists only in Settings. | Show reason + shortcut to Settings → Playback when guard engages. |
| PL-5 | P1 | Fullscreen modals lack initial `FocusRequester` and canonical focus helpers (TV-4). | Apply focus helpers + initial focus. |
| PL-6 | P1 | "Connecting..." spinner (`VideoPlayerSurface.kt:121`) and buffering/error states have no Cancel/Back-to-catalog affordance; errors shown as a raw string. | Add structured error card with Retry / Choose another link / Back. |
| PL-7 | P2 | `MpvRxFiltersDialog` `:72` has ~20 sliders/chips, no reset confirmation, no A/B preview; `filterFocus` only on first chip. | Group into tabs (Picture / Shaders / Deband), add reset confirmation and focus per tab. |
| PL-8 | P2 | Short control labels "Rew"/"FF"/"CC" hardcoded English; `contentDescription` English (`FullscreenPlayerOverlay.kt:574,593,733,749`). | Localize via `strings.xml`. |
| PL-9 | P2 | `formatDurationMs` `:787` uses `Locale.US` for digits; fine, but `SimpleDateFormat` with `Date()` on each recomposition (`:224-225`) is cheap but unnecessary. | Hoist clock formatting to a 1-minute tick. |
| PL-10 | P2 | OSD title `session.currentVodTitle` can be very long (Xtream includes full filename), truncated to 1 line without tooltip. | Store separate `seriesName` and `episodeLabel` for clean title/subtitle display. |

### 4.7 Multiview (`MultiviewGrid.kt`)
| ID | Sev | Finding | Change |
|---|---|---|---|
| MV-1 | P1 | `MultiviewTile` `:404-416` lacks `tvDpadActivate`; long-click only opens menu (A30/A31). | Add OK activation for menu + visible menu button (already present `:457-499`). |
| MV-2 | P1 | `TvTileIcon` `:516` 22.dp icon button below 48dp target. | 48dp hit area with 22.dp icon. |
| MV-3 | P2 | `MainActivity.dispatchKeyEvent:112-174` Activity-level key handling bypasses Compose semantics while in multiview, causing double handling risk with Compose `onPreviewKeyEvent`. | Unify key routing in one place; log/instrument test. |
| MV-4 | P2 | Menu bar 5 items (`:108-142`) hardcoded English; no `testTag` on group chips (`:210-226`). | Localize, add tags/focus. |

### 4.8 Search (`VodAndContentScreens.kt:621-899`)
| ID | Sev | Finding | Change |
|---|---|---|---|
| SR-1 | P1 | `SearchResultRow` `:870` clickable-only, no focus/ring/DPAD. | Use `TvSelectableRow`. |
| SR-2 | P1 | Eager `Column` loops `:833-848` + `HorizontalPager` 640.dp fixed + 2 columns hardcoded (`:781-827`). | `LazyVerticalGrid` / `LazyRow` per page, responsive columns/height. |
| SR-3 | P2 | Voice search permission denial has no inline rationale; `preferVoiceSearch` pref unused in UI. | Explain permission; wire pref to show/hide mic button. |
| SR-4 | P2 | Search history chips (`:700`) raw `FilterChip` without focus ring. | `FocusableFilterChip`. |
| SR-5 | P2 | `splitSearchPages` `:781` splits 10 per column × 2 columns; last page may contain 1 orphan item. | Compute balanced pages. |

### 4.9 Recordings & Reminders (`VodAndContentScreens.kt:388-529`)
**Windows:** 4 tabs (All/Ongoing/Scheduled/Reminders), folder picker, custom recording dialog, reminder popup.
| ID | Sev | Finding | Change |
|---|---|---|---|
| RR-1 | P1 | Tab row (`:406`) uses raw `FilterChip` without TV focus ring. | `FocusableFilterChip`. |
| RR-2 | P1 | `CustomRecordingDialog` (`ChannelGroupOverlays.kt:409`) has no `widthIn` cap and inline delay/duration chips without focus ring. | Responsive width + canonical focus chips. |
| RR-3 | P2 | `ReminderOverlayPopup` (`NavigationRailAndDialogs.kt:641`) auto-dismisses with countdown; no accessible live region announcing imminent recording. | Add `semantics { liveRegion = LiveRegionMode.Polite }`, pause countdown on focus. |
| RR-4 | P2 | Delete recording/reminder has no confirm dialog for irreversible deletion. | Add confirmation (protects stored data). |
| RR-5 | P2 | Recordings folder picker (`recordingsFolderLauncher`) shows no current folder path in Settings → Other (`:549` displays "App private" literal instead of localized string). | Localize + show current path. |

### 4.10 My List (`VodAndContentScreens.kt:531-619`)
| ID | Sev | Finding | Change |
|---|---|---|---|
| ML-1 | P2 | Mojibake `"Favorites Â· Channels"` at `:556`. | Replace with `stringResource(R.string.favorites_channels)` correct UTF-8. |
| ML-2 | P2 | "Clear watch history" (`:~600`) has no confirmation. | Add confirm dialog. |
| ML-3 | P2 | Empty state for each of the 3 sections has no CTA to navigate to catalog. | Add "Browse channels/movies/shows" button. |

### 4.11 Settings (`SettingsScreen.kt`, 10 categories)
**Windows:** drawer (440dp), `ThemeColorPickerDialog`, `TermsOfUseDialog`, `MpvRxFiltersDialog`, video-in-motion disclaimer, threshold picker, generic string editor, reset-watch-time confirm.
| ID | Sev | Finding | Change |
|---|---|---|---|
| SET-1 | P0 | Theme swatches are clickable-only, 40.dp, no focus/ring/DPAD/contentDescription (`PlaylistAndEpgDialogs.kt:284-320`). | See TV-3. |
| SET-2 | P1 | Drawer is a single column even on tablet (TB-4); 10 root categories + ~60 rows across subcategories require many DPAD presses. | Two-pane on tablet/TV + search within Settings. |
| SET-3 | P1 | `SettingsScreen` does not import `tvFocusRing`/`tvDpadActivate`; relies on `TvSwitchRow`/`TvSelectableRow` for most rows but M3 `IconButton`/`TextButton`/`Slider`/`OutlinedTextField` are unringed (`:174,280,283,330,349,534,617,623,651,663-687`). | Apply `TvButton`/`TvSlider`/`TvTextField` wrappers. |
| SET-4 | P1 | `uiTransparencyPct` Slider `onValueChange` calls `prefsRepo.setInt` → `update()` reloads all ~120 keys synchronously on every drag frame (`PreferencesRepository.kt:142-145`). | Debounce/commit on `onValueChangeFinished`; make `update()` update only the changed key in `_state`. |
| SET-5 | P1 | `prefs.language` has no Settings row and is never applied (§1 #5). | Add "Language" row (System / Español / English) + `AppCompatDelegate.setApplicationLocales` on API ≥33 / `LocaleManager` compat; wrap `Locale` on lower APIs; apply before `setContent`. |
| SET-6 | P1 | `infoPanelTimeoutSec`, `isAnimatedTvGuidePreview`, `isAnimatedChannelsScrolling`, `stayOnTvGuideInPreview`, `showBlackScreen`, `maxConnections`, `shouldUpdateTvGuideOnPlaylistsChange` are stored preferences with no UI control and some never read. | Either expose in the relevant category or remove dead prefs; wire animation prefs to reduced-motion setting. |
| SET-7 | P2 | `parentalEnabled` row displays `"ON"/"OFF"` literal (`:214`); `recordingsFolder` displays `"App private"` literal (`:549`); `preferVoiceSearch` title in English (`:559`); `settingsCategoryTitle` `:694` has mixed literal/string. | Localize all via `strings.xml`. |
| SET-8 | P2 | `TermsOfUseDialog` is implemented (`SettingsScreen.kt:599`, `NavigationRailAndDialogs.kt:482`) and `TvPlayerViewModel.acceptTerms:439` exists, but no root first-run gate calls them; `About → privacy_policy` points to `https://example.org/tiviplayer/privacy` (`:580`). | Wire first-run terms gate or remove dead code; replace placeholder privacy URL with real policy. |
| SET-9 | P2 | `MpvRxFiltersDialog` `:603` and video-in-motion AlertDialog `:611-628` have no `widthIn` cap on phone. | Responsive width. |
| SET-10 | P2 | Playback engine toggle (`:404`) switches between Exo/MPVRX without explaining tradeoffs or warning about restart; `carHostAllowAny(true)` (`:461`) is a security tradeoff buried in Playback. | Add short helper text; move car-host option to Remote control / Android Auto with explicit warning. |
| SET-11 | P3 | Settings search absent; 10 categories × ~60 rows hard to navigate on TV. | Add search filter across setting labels. |

**Complete settings row inventory (for coverage checking):** ROOT 9 navigation rows; GENERAL 5; PLAYLISTS 3 + per-item; EPG 6 + per-item; APPEARANCE 16 + theme/font/transparency/clear-cache; PLAYBACK 14; REMOTE_CONTROL 7; PARENTAL_CONTROLS 11 + RealDebrid key; OTHER 6; ABOUT 4 — ~75 interactive rows total. Every one needs canonical focus, `contentDescription`/label, `testTag`, localized title, and responsive width.

### 4.12 Overlays & system dialogs
`ActiveOverlay` values (`TvPlayerViewModel.kt:149-161`): None, ChannelOptions, GroupOptions, ProgramDetails, Settings, AddPlaylistWizard, AddEpgSource, ManageGroups, CopyMoveChannels, CustomRecording, PinPrompt — dispatched at `MainActivity.kt:640-712`.

| ID | Sev | Finding | Change |
|---|---|---|---|
| OV-1 | P1 | `AddPlaylistWizardDialog` (`PlaylistAndEpgDialogs.kt:65-229`) 3 types × ~8 fields, no `KeyboardType` (URL/password), no password visibility toggle, no inline validation on blur, no `widthIn` cap. | Apply A15-A19, A32; step-by-step wizard or responsive two-column layout. |
| OV-2 | P1 | `PinPromptDialog` (`NavigationRailAndDialogs.kt:544-639`) PICKER columns use custom +/- buttons without 48dp min size or canonical focus; KEYPAD field has no password transform. | 48dp targets, focus ring, `visualTransformation` for PIN. |
| OV-3 | P1 | `ChannelOptionsSheet` / `GroupOptionsSheet` / `ManageGroupsDialog` / `CopyMoveChannelsDialog` / `ProgramDetailsDialog` (`ChannelGroupOverlays.kt`) — many rows and icon buttons without canonical focus ring; hardcoded colors `:324,396,401,458,488,537`; English literals. | Apply shared focus helpers, tokens, localization. |
| OV-4 | P1 | `UpdateDialog` (`UpdateDialog.kt:24`) and `RenameTextDialog` (`ChannelGroupOverlays.kt:513`) have no `widthIn` cap. | Cap at 440.dp / `fillMaxWidth(0.9f)`. |
| OV-5 | P2 | `showStatus` toast (`TvPlayerViewModel.kt:1605`, `MainActivity.kt:761-779`) is a single global banner that can overlay fullscreen video and dialogs, never announced to TalkBack. | Respect modal/fullscreen bounds; `semantics { liveRegion = LiveRegionMode.Polite }`. |
| OV-6 | P2 | `AddEpgSourceDialog` returns to `Settings` on dismiss (`MainActivity.kt:657`), losing the EPG subcategory context. | Return to `ActiveOverlay.Settings` with `settingsCategory = EPG`. |

---

## 5. Navigation & back-stack audit

### 5.1 Current paths
- **Root BACK** (`MainActivity.kt:447-462`): `!isFullscreen && activeOverlay == None` → groups panel closes → if `section != TV` select TV → `confirmExitBySecondBack` shows hint then `finish()` within 2500ms → else `finish()` immediately (P1: accidental exits on phone/TV).
- **Fullscreen BACK** (`FullscreenPlayerOverlay.kt:151-160`): multiview → `exitMultiview`, VOD → `exitVodPlayback`, else `setFullscreen(false)`.
- **Section switch** (`TvPlayerViewModel.selectSection:448`): PIN gate for TV; `MainActivity.kt:545-567` replaces the whole content branch with `FullscreenPlayerOverlay` during fullscreen → **disposes** the section composable and all its local state (this is why Strorrent dialog state had to move to ViewModel).
- **Global keys** (`MainActivity.kt:469-544`): MENU, GUIDE, CHANNEL_UP/DOWN, PAGE_UP/DOWN, MEDIA_PLAY/PAUSE/PLAY_PAUSE/STOP/NEXT/PREV/FF/RW, INFO, digits 0-9 → numeric channel buffer.
- **Strorrent BACK**: dialog `onDismissRequest` with 500ms guard steps streams → episodes → close; playback BACK restores streams/episodes dialog via `StrorrentDialogState` in ViewModel.
- **Settings BACK**: `SettingsDrawerOverlay:135` ROOT → closeOverlay, subcategory → ROOT.

### 5.2 Recommendations
| ID | Sev | Finding | Change |
|---|---|---|---|
| NAV-1 | P1 | Root exits on first BACK when `confirmExitBySecondBack=false` (default). | Default `confirmExitBySecondBack = true` on all form factors; never `finish()` on first BACK from a nested section. |
| NAV-2 | P1 | Content branch disposal during fullscreen (`MainActivity.kt:545-567`) destroys scroll position, search query, active filters and expanded catalog state in every section. | Keep section content composed underneath the player overlay (use `Box` with overlay on top, `Modifier.alpha(0f)` or `Modifier.pointerInput` blocking when fullscreen) or hoist section UI state into ViewModel/`rememberSaveable`. |
| NAV-3 | P1 | Competing `BackHandler`s: `MainActivity` root, `FullscreenPlayerOverlay`, `SettingsDrawerOverlay`, Material3 `Dialog`/`AlertDialog` internal handlers, and Strorrent's timestamp guard. | Establish one documented priority chain (dialog > player OSD > settings > fullscreen > section > exit) and verify with instrumented BACK tests on phone/tablet/TV. |
| NAV-4 | P2 | `dispatchKeyEvent` Activity-level multiview handling (`:112-174`) bypasses Compose key handling. | Route through a single `onPreviewKeyEvent` owner; keep Activity dispatch only for unreachable native SurfaceView focus. |
| NAV-5 | P2 | `useBackForQuickProgramsReturn` pref exists but behavior is not visible in Settings → Remote control description. | Add helper text or remove dead pref. |
| NAV-6 | P2 | No deep links to sections (`SectionScoping`, `watch_channel_id` intent exists for channels only). | Add `openTivi://section/<name>` / `<series|movie>/<id>` deep links for Search/My List/Reminder actions. |
| NAV-7 | P2 | Navigation rail has 10 items + Settings; no "More" overflow on phone, no labels when collapsed on tablet. | Bottom bar with 3-5 items + More on phone; expanded labeled rail on tablet/TV (PH-2, TB-2). |
| NAV-8 | P3 | `firstRowFocus` requesters exist in Settings (`SettingsScreen.kt:127-133`), but not consistently in dialogs/sections after navigation. | Request focus on first interactive item on every section/dialog entry so TV users never start with lost focus. |

---

## 6. Accessibility & localization

### 6.1 Accessibility
| ID | Sev | Finding | Change | Rubric |
|---|---|---|---|---|
| A11Y-1 | P0 | Zero `semantics{}`, `Role`, `stateDescription`, `isHeading`, `clearAndSetSemantics` in the entire codebase. | Add semantics to custom focusable rows: `Role.Button`, `stateDescription = if (selected) "Selected" else ...`, `isHeading` for section headers, `clearAndSetSemantics` for custom icon buttons. | A1,A3,A4,C41 |
| A11Y-2 | P0 | `TvSwitchRow` (`NavigationRailAndDialogs.kt:420-477`) nests M3 `Switch` inside focusable/clickable Row → duplicate focus target and no announced state. | Make the row the single focusable target with `toggleable(value = checked, role = Role.Switch)` and hide inner Switch from semantics (`clearAndSetSemantics`). | A3,A4 |
| A11Y-3 | P1 | `contentDescription` missing on theme swatches, `GroupSidebarRow` lock (`TvGuideScreen.kt:959`), several chips; English descriptions hardcoded. | Every interactive element gets a localized `contentDescription`; decorative icons `null` + `clearAndSetSemantics`. | A1,A5 |
| A11Y-4 | P1 | No `minimumInteractiveComponentSize()` on most icon buttons; 22-40dp controls exist. | Global 48dp minimum touch target + 8dp spacing. | A6,A7 |
| A11Y-5 | P1 | No reduced-motion support (`MotionDurationScale` / `LocalMotionScale` ignored; two animation prefs dead). | Respect `Settings.Global.ANIMATOR_DURATION_SCALE` via `CompositionLocalProvider(LocalMotionScale)`; wire animation prefs; disable `animateContentSize`/`animateScrollToPage` when reduced. | A24,U9 |
| A11Y-6 | P2 | Async status updates (torrent progress, EPG sync, playback errors, reminders) are not announced to TalkBack. | `semantics { liveRegion = LiveRegionMode.Polite }` on status/error text. | A4 |
| A11Y-7 | P2 | `testTag` missing on `DayFilterChip`, `FullscreenModals` group chips, Settings Slider, many dialog buttons. | Add stable tags to every interactive element to enable Compose UI tests. | C36 |

### 6.2 Localization
| ID | Sev | Finding | Change |
|---|---|---|---|
| LOC-1 | P0 | `prefs.language` stored but never applied; no Settings row; ~120 hardcoded English literals in composables and ViewModel toasts. | Implement in-app language switcher + apply locale; migrate literals to `strings.xml`/`values-es/strings.xml`. |
| LOC-2 | P1 | `values-es/strings.xml` has 349 keys vs 350 in `values/strings.xml` (missing `auto_video_app_name` used in manifest `:108`); `nav_vodxugar` = "Movies XuGar" untranslated; `pip_mode` = "Picture-in-picture"; `seeking_options` = "Opciones de búsqueda" (should be "Opciones de avance/retroceso"); `pin_locked_message` hardcodes "cinco veces" instead of `%d`; `update_permission_needed` uses "volvé" (voseo) vs formal "usted" elsewhere. | Add missing key, fix translations, use `%d` plural-aware strings, unify register (neutral Spanish for UI). |
| LOC-3 | P2 | No `<plurals>` for channel/movie/series/episode counts; string concatenation `"$category ($count)"`, `"$name (${group.size})"` etc. hardcodes English format. | Use `pluralStringResource` + localized templates. |
| LOC-4 | P2 | `AutoPlayNextEpisodeTest` and player labels "Next episode"/"Skip intro" are hardcoded English (v0.1.46/v0.1.48). | Add `skip_intro`, `next_episode`, `loading_streams` strings in both locales. |

---

## 7. State, performance & architecture (Compose rubric)

| ID | Sev | Finding | Change | Rubric |
|---|---|---|---|---|
| PERF-1 | P1 | `val strorrentDialog = MutableStateFlow(...)` publicly exposes mutable state (`TvPlayerViewModel.kt:266`). | `private val _strorrentDialog` + `val strorrentDialog: StateFlow<StrorrentDialogState> = _strorrentDialog.asStateFlow()` + `fun updateStrorrentDialog(...)`. | C14 |
| PERF-2 | P1 | Zero `derivedStateOf`; `TvGuideScreen.kt:157-174` runs `.find` over channels/programs/recordings on every recomposition. | `val focusedChannel by remember(focusedChannelId, uiState.channels) { derivedStateOf { ... } }` and similar for programs. | C8,C20 |
| PERF-3 | P1 | `nowEpochSeconds` updated every 15s through combined `uiState` (`TvPlayerViewModel.kt:363-368`) → root `MainActivity` recomposition of all sections. | Move clock to a dedicated `StateFlow<Long>` collected only by the guide header/playhead composables. | C12,C18 |
| PERF-4 | P1 | `PreferencesRepository.update()` (`:142-145`) reloads all ~120 prefs on every setter; Settings slider calls it per drag frame. | Update only the changed key in `_state.value = _state.value.copy(...)`, or debounce slider commits to `onValueChangeFinished`. | C20 |
| PERF-5 | P1 | `runBlocking(Dispatchers.IO)` for DAO lookups in ViewModel (`TvPlayerViewModel.kt:255,608,717`) blocks the main thread during playback start. | Replace with `suspend` + `viewModelScope.launch`, or precompute URL/episode list on IO before updating session state. | C13,C20 |
| PERF-6 | P1 | `VodAndContentScreens.kt:833-848` eager `Column` loops inside `HorizontalPager`; `SearchResultRow` not virtualized. | Use `LazyVerticalGrid`/`LazyRow` with stable keys. | C19,C28 |
| PERF-7 | P2 | `TvGuideScreen` `gridScrollState` shared between `horizontalScroll` (`:434`) and `LazyColumn` (`:599`) → nested scroll containers. | Split scroll ownership or use a single 2D lazy layout. | C29 |
| PERF-8 | P2 | `StrorrentScreen.kt:443` uses list index in stream `key`; `SettingsScreen.kt:640` unkeyed items. | Stable keys. | C19 |
| PERF-9 | P2 | Monolithic files: `TvPlayerViewModel.kt` ~1650 lines, `TvGuideScreen.kt` ~1250, `SettingsScreen.kt` ~700, `FullscreenPlayerOverlay.kt` ~790. | Feature-based modularization (`:feature:tv`, `:feature:vod`, `:feature:player`, `:feature:settings`) or at least split into smaller composables + UseCases. | C2,C13,C44 |
| PERF-10 | P2 | `TvPlayerViewModel` instantiated directly in `MainActivity:107` (`viewModel()` without Hilt) and passes itself into every screen. | Introduce Hilt `@HiltViewModel` + scoped UseCases; expose narrow interfaces to screens. | C38,C39,C45 |
| PERF-11 | P3 | No `@Preview` functions, no Compose UI tests for screens/dialogs; only 7 Robolectric unit tests. | Add `@Preview` at phone/tablet/TV widths + `createComposeRule` tests for focus traversal, BACK chain and dialogs. | C35,C36,C37 |
| PERF-12 | P3 | No `RecompositionCount` / Layout Inspector baseline recorded. | Profile low-RAM Hisense TV with recomposition counters before/after PERF-2/3/4. | C51,C52 |

---

## 8. Feedback, loading & error states

| ID | Sev | Finding | Change | Rubric |
|---|---|---|---|---|
| FB-1 | P1 | No skeleton loading states for catalog grids, search results, guide, streams or EPG sync; first launch shows "Loading playlists and catalog..." black screen for seconds. | Add shimmer/skeleton placeholders (respecting reduced motion) and keep cached content visible while refreshing. | U10,A13 |
| FB-2 | P1 | Torrent resolution shows "Downloading torrent..." for 13-180s with no progress, speed, ETA or Cancel. | Expose progress from `TorrentStreamBridge` and add Cancel. | U10,A13 |
| FB-3 | P1 | Player errors (`errorMessage`) are raw strings with no recovery actions; on Strorrent, `playbackOpen` closes player on error and restores links dialog without explaining why. | Structured error card: message + Retry / Choose another link / Back; announce via live region. | A15 |
| FB-4 | P2 | Successful actions (playlist added, favorite toggled, reminder set, EPG cleared, settings saved) are silent or use a single global toast that can overlay dialogs. | Brief non-blocking confirmation banner scoped to surface + live region. | A14,OV-5 |
| FB-5 | P2 | Form validation (playlist URL, EPG URL, Xtream credentials, PIN) happens only on submit with generic status text. | Inline validation on blur/submit with field-level error text. | A16,A15 |

---

## 9. Complete option / function coverage checklist

Use this to verify no control is missed when implementing the changes above. Every item needs: canonical focus (TV), ≥48dp target (phone/tablet), localized label + `contentDescription`, `testTag`, loading/error state, and BACK behavior.

### 9.1 Navigation rail (10 sections + settings + brand/expand)
Search · TV · Mi Hogar · VOD XuGar · Series XuGar · Strorrent · Movies · Shows · Recordings · My List · Settings · Brand toggle · Expand/collapse.

### 9.2 TV Guide / Mi Hogar
Day chips (Yesterday/Today/Tomorrow) · Groups panel (Groups/Favorites/All/History/channel groups/Manage/Close) · Group options (sort 5 modes, reorder, copy/move, create, hide/show, block/unblock, rename, reset positions) · Channel row (Watch, Focus, Long-click options, Reorder up/down) · Program cell (Watch, Details, Catchup, live progress) · Program details (Watch, Favorite, Reminder, Record/Stop, Channel options) · Channel options (Watch, Favorite, Hide/Show, Block/Unblock, Rename, Assign EPG, external player switch, Open external, Custom recording) · Custom recording (title, delay, duration, repeat) · Mi Hogar local search.

### 9.3 Movies / Shows / XuGar / Strorrent catalogs
Section search (Movies, Shows, Mi Hogar, XuGar, Strorrent) · Category chips · All category · Sort/group headers · Poster cards · Detail dialogs (synopsis, backdrop/poster, favorite, seasons, episodes, resume/play) · XuGar carousels (Estrenos 2026, Últimas actualizaciones) · Strorrent type tabs, "Ver todos", addon tabs, stream rows, Back/Close.

### 9.4 Player & modals
Back · MENU · DPAD hidden-OSD navigation/seek/zap · media keys (play/pause/stop/next/prev/FF/RW) · `S` skip intro · Skip Intro button · Next Episode button · Prev/Rew/Play-Pause/FF/Next · Filters · Audio tracks · Video tracks · Subtitles · Display mode · Speed (0.25-2x) · Sleep timer (off/10/30/60/120) · Record · Multiview · PiP · Open external · Channel options · MPVRX filters (engine, 7 presets, brightness/contrast/saturation/gamma/hue/sharpness, shader preset, deband mode/iterations/threshold/range/grain, tone mapping, deinterlace, reset) · Multiview menu (Add screen, Change channel, Enlarge, Full screen, Exit multiview) · Multiview tile (play/enlarge/change/fullscreen/remove) · DrivingGuard overlay · Skip intro window / credits window / autoplay preference.

### 9.5 Settings (10 categories, ~75 rows)
**ROOT:** General, Playlists (count), EPG (count), Appearance, Playback, Remote control, Parental (ON/OFF), Other, About.
**GENERAL:** turnOnLastChannel, switchToPipOnHome, confirmExitBySecondBack, userAgent, udpProxy.
**PLAYLISTS:** Add playlist wizard (M3U URL / Local / Xtream: name, URL+paste, optional EPG, VOD-only, server/user/pass/includeVod), Update all, per-playlist Refresh/Delete.
**EPG:** Add EPG source (name, url, offset −12..+12h), Update EPG, Clear EPG, interval (0/2/4/8/12/24h), storeProgramDescriptions, updateOnAppStart, per-source Delete.
**APPEARANCE:** background scheme (10), accent scheme (8), font size (4), transparency (0-75%), showChannelNumbers, showChannelNames, twoLineChannelTitles, twoLineProgramTitles, dimPastProgramsInChannelsList, highlightCurrentChannelInColor, highlightCurrentPrograms, showClockInInfoPanel, isPlayerClockEnabled, showMediaPropertiesInInfoPanel, showAllChannels, showFavorites, showFavoriteChannelsFirst, Clear logos cache.
**PLAYBACK:** player engine (Exo/MPVRX), MPvRx filters, buffer size, audio decoder, video decoder, auto frame rate, surround audio, passthrough, tunneled playback, external player, autoPlayNextEpisode, videoInMotion (+ disclaimer), threshold (150-200 km/h step 5), carHostAllowAny.
**REMOTE_CONTROL:** useRwFfPauseInCatchup, useLeftRightForVideoSeeking, useDownUpForVideoSeeking, useBackForQuickProgramsReturn, FF step (10/15/30/60/120), RW step (5/10/15/30/60).
**PARENTAL_CONTROLS:** enable, create/change PIN, PIN input method (PICKER/KEYPAD), unlock duration, requirePinForSettings/Playlists/TvGuide/ChannelOptions/GroupOptions, RealDebrid API key.
**OTHER:** recordings folder, globalChannelSorting, showSearchHistory, preferVoiceSearch, backup, restore, reset watch time (+ confirm).
**ABOUT:** version, update check, Terms of Use, privacy policy.

### 9.6 Other overlays & dialogs
Add playlist wizard · Add EPG source · Theme color picker · Channel options · Group options · Manage groups · Copy/move channels · Custom recording · Program details · Rename text · PIN prompt (picker/keypad) · Terms of use · Video-in-motion disclaimer · Threshold picker · Generic string editor · Reset watch time confirm · Update dialog · Reminder popup · Status banner toast.

---

## 10. Prioritized implementation roadmap (suggested, not executed)

| Phase | Scope | Acceptance check |
|---|---|---|
| **P0-1** | Canonical `FocusableTvItem` / `FocusableTvChip` / `TvButton` / `TvSlider` helpers; migrate every interactive composable in guide, modals, theme picker, search, dialogs; fix `TvGuideScreen:494` focus chain. | DPAD reaches and activates 100% of controls on Hisense TV and Shield; automated focus test. |
| **P0-2** | Responsive `WindowSizeClass` + `LocalFormFactor` provider; fix XuGar/Strorrent phone grids; phone nav bar / overflow OSD; responsive dialogs; 48dp touch targets. | Screenshots at 360dp phone, 800dp tablet, 1920dp TV; no horizontal overflow, no <48dp targets. |
| **P0-3** | Accessibility semantics (`Role`, `toggleable`, `liveRegion`), switch duplicate focus fix, reduced-motion support. | TalkBack traversal test; Compose semantics assertions; `ANIMATOR_DURATION_SCALE=0` behavior verified. |
| **P0-4** | In-app language switcher + full string migration (`strings.xml`/`values-es`), fix es gaps, mojibake, `<plurals>`. | Every label localized in both locales; zero hardcoded English literals in UI; lint check. |
| **P1-1** | Theme token contrast fixes, default accent fix, scrim behind transparency, remove hardcoded colors. | WCAG AA contrast test for all 80 scheme combinations; token-only color audit. |
| **P1-2** | Navigation BACK stack unification, avoid fullscreen content disposal, default double-back exit, Settings two-pane on tablet, initial focus per screen/dialog. | Instrumented BACK tests for all 10 sections × dialogs × player × multiview. |
| **P1-3** | Performance: `derivedStateOf` in guide, isolate clock tick, incremental prefs update, lazy search results, suspend DAO calls, immutable `strorrentDialog` Flow. | Recomposition counts and cold-start time on Hisense 32-bit TV before/after. |
| **P1-4** | Loading skeletons + structured error/retry/cancel cards (torrent progress, stream errors, EPG unmatched). | Simulated offline/slow network test on P610 and Hisense. |
| **P2** | Feature modularization, Hilt DI, `@Preview` matrix, Compose UI test suite, deep links, Settings search, history confirmations, dead-pref cleanup, real privacy policy + first-run terms gate. | Module graph check; preview matrix; UI test suite green. |

---

## 11. Pre-delivery checklist (from `ui-ux-pro-max-skill`)

- [ ] Contrast ≥ 4.5:1 for text, ≥ 3:1 for UI controls across all 8 accents × 10 backgrounds, with transparency scrim.
- [ ] Every interactive control has canonical TV focus ring, `tvDpadActivate` before `focusable()`, and initial focus on screen/dialog entry.
- [ ] Every touch target ≥ 48dp with ≥ 8dp spacing on phone/tablet.
- [ ] No hardcoded colors — all via `TvPalette` / Material3 tokens.
- [ ] No hardcoded UI strings — all via `strings.xml` + `values-es`.
- [ ] `semantics`/`Role`/`stateDescription`/`liveRegion` on custom and async components; no duplicate focus in `TvSwitchRow`.
- [ ] Reduced motion respected (`LocalMotionScale`), animated preferences wired.
- [ ] Safe areas/insets applied (notch, gesture bars, TV overscan).
- [ ] Loading, empty, and error states for every async surface, with recovery actions.
- [ ] BACK stack predictable on TV, phone, tablet; no modal focus traps or accidental first-BACK exit.
- [ ] `collectAsStateWithLifecycle`, immutable StateFlow, `derivedStateOf`, stable Lazy keys, no `runBlocking` on main.
- [ ] `@Preview` at phone/tablet/TV widths + Compose UI tests for focus/back/dialogs.
- [ ] Verified on real devices: Hisense 32-bit TV, Samsung P610 tablet, phone (portrait + landscape), Nvidia Shield.

---

*Generated from source inspection of openTivi v0.1.49 + `nextlevelbuilder/ui-ux-pro-max-skill` rubric. No source files were modified by this audit.*
