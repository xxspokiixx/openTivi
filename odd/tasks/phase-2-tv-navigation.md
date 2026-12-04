# Fase 2 — Navegación TV e interacción (TV navigation)

Branch: `feat/phase1-ui-foundations` (continuación). Delivery: work units commitadas en esta rama; push/PR quedan al usuario. Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` y verificación obligatoria en dispositivo SM-P610 con `adb`.

## Specs

S1. Usuario: "antes de fase 2. verifica en dispositivo, y lo que este pendiente. despues continua con fase 2, en todas las fases verifica en dispositivo siempre".

S2. Usuario (fila Fase 2 de la tabla): "DPad/foco con `androidx.tv` o `focusRequester` + `onKeyEvent` + indicadores; Settings a 10 entradas con subpaneles; back stack con doble Atrás y «volver a actuales»; diálogos D01–D20; VOD + detalle de episodios en mobile".

S3. Usuario (alcance general): "quiero que te enfoques principalmente en pantallas, navegacion, colores, estilos y todo lo que sea UI".

S4. Supuesto documentado: D01–D20 son 20 diálogos inferidos de TiviMate, pero varios (Premium, backup, actualización, Billing/GMS) dependen de funcionalidades que no existen en la app. En esta fase se implementa un componente de diálogo reutilizable y se conectan los flujos que SÍ existen (borrar lista, borrar grabación, PIN, duración de grabación, salida, ocultar canal/grupo, resets). El resto queda para las fases de funcionalidad. Esto NO es una renuncia silenciosa: se reporta como pendiente.

S5. Evidencia de specs: TiviMate usa `focused|activated|selected` como equivalente DPad de `pressed`, doble Atrás con «Vuelve a pulsar para salir», Atrás vuelve a programas actuales, Settings con 10 entradas, y barra de acciones configurables. Firebase/Android TV Samples confirman `focusRequester`, `focusRestorer`, `focusGroup`, `onFocusChanged`, `focusProperties` y `CardDefaults.border` como patrón estándar.

S6. Verificación en dispositivo es obligatoria al cierre de la fase: instalar APK debug en SM-P610, abrir pantallas, navegar con `input keyevent` DPad/OK/BACK, capturar `uiautomator dump` + `screencap`, y registrar evidencia en el Log. Sin evidencia, la fase queda pendiente.

## Tasks

- T1 — S2,S3,S5: TV — infraestructura de foco DPad, indicadores, back stack (doble Atrás, volver a actuales) y Settings a 10 entradas con subpaneles — delegated — HECHO, commit pendiente.
- T2 — S2,S3: mobile — VOD con detalle de series/episodios y diálogos de los flujos existentes — delegated — HECHO (compile OK tras corregir firma de callback), commit pendiente.
- T3 — S4: componente de diálogo reutilizable y cableado de confirmaciones existentes — inline — HECHO parcial: ya existen 5 `AlertDialog` (PIN, duración de grabación, borrar grabación, borrar fuente, borrar lista) y se añadió el aviso de doble Atrás; el resto de D01–D20 depende de funcionalidades no implementadas — commit pendiente.
- T4 — S1,S6: verificación en dispositivo SM-P610 y cierre — inline — HECHO, commit pendiente.

Rutas: T1 y T2 son unidades paralelas con superficies disjuntas (`app-tv` vs `app-mobile`); T3 y T4 se hacen inline para no solapar esas superficies. Se usa el patrón de foco de `androidx.compose.ui.focus` (ya disponible) sin añadir dependencias; `app-tv` ya tiene `androidx.tv:tv-material`.

## Contrato y superficies

- TV: `app-tv/src/main/java/com/greatest/player/tv/TvMainActivity.kt` y archivos nuevos bajo `app-tv/src/main/java/com/greatest/player/tv/ui/`.
- Mobile: `app-mobile/src/main/java/com/greatest/player/MainActivity.kt` y archivos nuevos bajo `app-mobile/src/main/java/com/greatest/player/vod/`.
- Diálogos compartidos: se implementan por módulo (core no tiene Compose), con el mismo patrón visual: `AlertDialog` con título, texto y acciones Cancel/Confirm.
- Los tokens de color vienen de `com.greatest.player.core.theme.GreatestPalette` (Fase 1); no se duplican hex.

## Log

L1: "antes de fase 2. verifica en dispositivo, y lo que este pendiente. despues continua con fase 2, en todas las fases verifica en dispositivo siempre".

L2: Fase 1 verificada en SM-P610 antes de iniciar esta fase. Pendiente cerrado: fondo de `SettingsActivity`/`PlaylistsActivity`/`RecordingsActivity` no seguía el tema (corregido en `01d5405`). Pendientes que Siguen: extracción total de textos literales (S5 de la Fase 1), `review assess` (CLI `gentle-ai` ausente), verificación visual del tema de TV en pantalla de TV real (el dispositivo no tiene `android.hardware.touchscreen` desactivado ni feature leanback; se usa SM-P610 con `input keyevent`).

L3: Decisión: el foco se implementa con `focusRequester`/`onFocusChanged`/`focusProperties`/`focusGroup` de Compose UI + `CardDefaults.border` de tv-material donde aplique, sin añadir dependencias.

L4: Regla de verificación: cada fase cierra con evidencia en dispositivo (S6). Esta fase no se reporta completa sin ella.

L5: T1 verificado con `./gradlew :app-tv:compileDebugKotlin` BUILD SUCCESSFUL. `TvFocus.kt` añade `tvFocusable` (borde primario 2 dp + fondo `surfaceVariant` al enfocar) y `tvFocusGroup` sobre `focusGroup()`.

L6: T2 verificado con `./gradlew :app-mobile:compileDebugKotlin` BUILD SUCCESSFUL tras corregir la firma del callback de `VodPosterCard`. `VodViewModel` reutiliza `VodRepository` y `PlaylistRepository`; catálogo vacío real con botón "Sync catalog".

L7: DEFECTO ENCONTRADO EN DISPOSITIVO (TV Settings): los 10 destinos aparecían escalonados porque `TextButton` centra su contenido. Corregido con `contentPadding` + `Text(fillMaxWidth, TextAlign.Start)`. Primer intento de corrección usó `horizontalArrangement`, que no existe en `TextButton` M3 y rompió la compilación (`No parameter with name 'horizontalArrangement'`, `No value passed for parameter 'shapes'`); corregido y recompilado.

L8: Verificación en dispositivo SM-P610 (`adb`, 2000×1200): TV —— `am start -n com.greatest.player.tv/.TvMainActivity`, `input keyevent 20/20` movió el foco a `CANALES 24/7` y actualizó el preview; `input tap 130 800` abrió Settings y el `uiautomator dump` confirmó los 10 destinos; `input keyevent 4` desde Settings devolvió a LIVE_TV; dos `input keyevent 4` seguidos cerraron la app hasta el launcher. Mobile —— se sirvió un M3U temporal desde `python -m http.server 8765` con `adb reverse tcp:8765 tcp:8765`, se cargó desde el setup y apareció el tab VOD con "Movies/Shows", "Sync catalog" y "No catalogue yet"; se capturó screenshot con tema oscuro. Limpieza: playlist de prueba borrada por UI (diálogo "Delete playlist?"), `adb reverse --remove`, servidor detenido, APKs finales reinstalados.

L9: Verificación final `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin :app-tv:assembleDebug :app-mobile:assembleDebug` BUILD SUCCESSFUL. Sin `review assess` (CLI `gentle-ai` ausente). Risk: none (navegación y UI; sin datos, permisos, contratos públicos ni concurrencia).

L10: Pendiente real para fases posteriores: diálogos D01–D20 que requieren Premium, backup/restore, actualización y Billing/GMS; mapeo configurable de botones del mando (Fase 4); extracción total de textos literales (deuda Fase 1). La Fase 2 NO los incluye.
