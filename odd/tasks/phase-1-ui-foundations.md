# Fase 1 — Cimientos visuales (UI foundations)

Branch: `feat/phase1-ui-foundations`. Delivery: work units commitadas en esta rama; push/PR quedan al usuario. Runner: `./gradlew :core:testDebugUnitTest`, `./gradlew :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin`.

## Specs

S1. Usuario (turno actual): "comienza con fase 1".

S2. Usuario (turno anterior, fila Fase 1 de la tabla de fases): "Token compartido de color/tipografía/dimensión; alinear acento a `#2196F3` y superficies a `#232629`/`#333639`/`#E0E2E4`; 17 acentos + 17 fondos con triplet 38 % y control de transparencia; `strings.xml` es-MX/en; arreglar `PlaylistsActivity`/`RecordingsActivity` que usan `MaterialTheme` plano".

S3. Usuario (turno anterior, alcance general): "quiero que te enfoques principalmente en pantallas, navegacion, colores, estilos y todo lo que sea UI".

S4. Evidencia de specs (no requisito nuevo): `04-colores-y-estilos.md` documenta 17 bets de acento y 17 de fondo con triplet claro/principal/38 %, y `10-evidencia-runtime.md` mide acento `#2196F3`, panel `#232629`, cabecera `#333639`, seleccionado `#E0E2E4`. Los valores de las familias no medidas explícitamente se derivan de la familia documentada aplicando la misma regla de triplet 38 %; no se presentan como observados.

S5. Excepción de cobertura: los textos literales preexistentes fuera de los archivos tocados en esta fase NO se extraen; `strings.xml` establece la base para esta fase. Esto queda registrado como deuda explícita, no como localización completa.

## Tasks

- T1 — S2,S4: paleta compartida y preferencias en `core` (acceso a datos + test) — delegated (unidad paralela) — HECHO, RED→GREEN 9 pruebas, commit pendiente.
- T2 — S1,S2,S3: `Theme.kt` de TV y sección de ajustes de tema en `TvMainActivity.kt` — delegated (unidad paralela) — HECHO, compilación OK, commit pendiente.
- T3 — S1,S2,S3: `Theme.kt` mobile, ajustes de tema, y theme wrapper en `PlaylistsActivity`/`RecordingsActivity` — delegated (unidad paralela) — HECHO, compilación OK, commit pendiente.
- T4 — S2,S5: `strings.xml` (values + values-es) en ambos módulos — inline — HECHO (6 claves por módulo), commit pendiente.
- T5 — S1,S2,S3,S4: verificación y cierre de fase — inline — HECHO (core tests + compilación de ambos módulos), commit pendiente.

 Rutas: T1/T2/T3 se delegan porque son tres unidades de comportamiento independientes con superficies de edición disjuntas (core / app-tv / app-mobile), cada una con varios archivos y más de ~100 líneas. T4/T5 quedan inline: son cambios pequeños y su superficie se solapa con T2/T3.

## Contrato compartido (API que T2 y T3 consumen de T1)

- `com.greatest.player.core.theme.GreatestPalette`: `val ACCENT: Int`, `ON_ACCENT`, `BACKGROUND`, `SURFACE`, `SURFACE_VARIANT`, `SELECTED`, `MUTED`, `EPG_DATE_ACTIVE`, `PROGRAM_ACTIVE` (ARGB `Int`, convertir con `androidx.compose.ui.graphics.Color(Int)`).
- `AccentSwatch(label: String, light: Int, primary: Int, dim: Int)`; `AccentPalette.ALL` con 17 entradas (primera "Blue"), `AccentPalette.DEFAULT_LABEL`, `AccentPalette.forName(name): AccentSwatch`.
- `BackgroundSwatch(label: String, light: Int, primary: Int, dim: Int)`; `BackgroundPalette.ALL` con 17 entradas (primera "TiviMate" = `#2c333c/#232629/#333639`), `BackgroundPalette.DEFAULT_LABEL`, `BackgroundPalette.forName(name): BackgroundSwatch`.
- `ThemeSettings(mode, accent: String, background: String, uiAlpha: Float, density)`. `accent`/`background` son NOMBRES, no hex. Valores antiguos hex en `SharedPreferences` caen al default. Persistencia en `SharedPreferences("greatest")` con claves `theme_mode`, `theme_accent`, `theme_background`, `theme_ui_alpha`, `theme_density`.
- `uiAlpha` en `[0.4f, 1f]`; se aplica a `surface`/`surfaceVariant`; default `1f`.
- Nombres de recursos para T4 (ambos módulos): `settings_title`, `settings_theme_mode`, `settings_accent`, `settings_background`, `settings_transparency`, `settings_density`.

## Log

L1: "comienza con fase 1".

L2: Decisión de arquitectura: `core` no tiene Compose, así que los tokens se guardan como ARGB `Int` en `core` y cada módulo los convierte a `Color(Int)`. Evita añadir Compose al módulo compartido.

L3: Decisión de default: acento "Blue" `#2196F3` y fondo "TiviMate" `#232629`/`#333639`/`#E0E2E4` (valores medidos en runtime). El resto de bets se derivan de las familias documentadas con triplet 38 %.

L4: Corrección a inventario previo: `app-tv/build.gradle.kts` SÍ contiene `implementation(libs.tv.material)` (`androidx.tv:tv-material`); el inventario inicial dijo lo contrario. No afecta a esta fase.

L5: T4 creó `values/strings.xml` y `values-es/strings.xml` en ambos módulos con 6 claves (`settings_title`, `settings_theme_mode`, `settings_accent`, `settings_background`, `settings_transparency`, `settings_density`). Se usa `values-es` (no `values-es-rMX`) para que el fallback de `es-MX` funcione por idioma. Los textos preexistentes fuera de los archivos de esta fase siguen literales (S5).

L6: T1 verificado con RED (`Unresolved reference 'GreatestPalette'` en `:core:compileDebugUnitTestKotlin`) y GREEN (`./gradlew :core:testDebugUnitTest --tests '*ThemePaletteTest*'`, BUILD SUCCESSFUL, 9 pruebas / 0 fallos). `ThemeMode` y `ThemeDensity` quedaron sin cambios. El clamp de `uiAlpha` vive en el límite de persistencia (`update`/`read`), no en el constructor, por restricción del compilador.

L7: T2 verificado con `./gradlew :app-tv:compileDebugKotlin` BUILD SUCCESSFUL. No hay tests Compose UI en `app-tv`: excepción explícita a test-first, se usó compilación como chequeo estructural. Advertencia nueva de deprecación por el overload clásico de `Slider`; se conservó la firma del spec. El contrato del documento se corrigió a los tipos reales `AccentSwatch`/`BackgroundSwatch` (sin campo `hex`).

L8: T3 verificado con `./gradlew :app-mobile:compileDebugKotlin` BUILD SUCCESSFUL; excepción de test-first equivalente a T2. Revisión de costuras del parent encontró dos desviaciones: el esquema claro y el oscuro de mobile no igualaban los de TV (faltaban tokens secundarios/terciarios), y 17 swatches en una sola `Row` se recortaban. Se corrigió usando los mismos tokens en ambos módulos y envolviendo ambas filas en `horizontalScroll`.

L9: Verificación final del parent: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` BUILD SUCCESSFUL (9 pruebas de paleta, 0 fallos). Chequeo de API obsoleta: sin `swatch.hex`, sin `AccentPalette.Swatch`, sin `MaterialTheme {` plano en los módulos. `gentle-ai` no está instalado en este entorno (`CommandNotFoundException`), así que no se pudo ejecutar `review assess`: el cambio es de riesgo bajo y no tiene ítem de alto riesgo nominado, por lo que no se activó verifier independiente. Sin verificación visual en dispositivo.

L10: Work unit 1 = `756799d` (T1 paleta/preferencias/test + T4 `strings.xml` + documento). Work unit 2 = integración de tema en TV y mobile (T2/T3/T5). Risk: none (cambio de tema y recursos; sin datos, permisos, contratos públicos ni concurrencia).

L11: Verificación en dispositivo SM-P610 (SM-P610 / R52RC08JS2E, 2000×1200, Android con `adb`). Se instaló el APK debug y se abrieron pantallas con `am start`/`uiautomator dump`/`screencap`. Confirmado: 17 acentos y 17 fondos visibles, acento `#2196F3`, slider 100 %, `theme_mode=DARK` persistido. DEFECTO ENCONTRADO: `SettingsScreen`, `PlaylistsScreen` y `RecordingsScreen` no pintaban `MaterialTheme.colorScheme.background`, por lo que mostraban el fondo blanco de la Activity con texto negro aunque el esquema fuera oscuro (`MaterialTheme.colorScheme.background` sí era `#232629`). Corregido añadiendo `.background(MaterialTheme.colorScheme.background)` a las tres columnas. Recapturado en dispositivo: fondo `#232629` y texto claro. Se usó `android:exported="true"` temporal en el manifest solo para abrir `SettingsActivity` (no exportada); revertido y verificado que `git status` no muestra cambios en el manifest. Preferencias modificadas durante la prueba (`DARK`/`Red`) restauradas a `SYSTEM`/`Blue`/`TiviMate`/`1.0`.

L12: Regla nueva del usuario: "en todas las fases verifica en dispositivo siempre". Se aplica a partir de esta fase; la Fase 2 debe cerrarse con evidencia en SM-P610.
