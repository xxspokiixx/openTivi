# Fase 7 — Fidelidad de UI del reproductor

Branch: `feat/phase1-ui-foundations`. Push autorizado a `https://github.com/xxspokiixx/openTivi.git` (rama `feat/phase1-ui-foundations`, sin PR). Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` + verificación en SM-P610.

## Specs

S1. Usuario: "nuestro UI del reproductor es lo mas parecido posible al de tivimate? botones, iconos, etc?".

S2. Usuario: "si hazlo y el repo sera este https://github.com/xxspokiixx/openTivi.git".

S3. Comparación verificada: TiviMate tiene barra inferior con **7 `ImageButton`**, `HorizontalScrollView` de botones, **bloque central de 5 botones** y **panel superior derecho** (`03-pantallas-y-navegacion.md:93,351`); usa ~70 iconos vectoriales Leanback/Android TV y 2 propios (`05-recursos-graficos.md:109-111`); estados `focused/activated/selected` y animaciones 150–220 ms (`04-colores-y-estilos.md`). Nuestro player tiene 4 iconos `android.R.drawable.ic_media_*` y una fila de botones de texto (`PlayerActivity.kt:991-1063`), sin set propio, sin bloque central, sin panel superior derecho y sin selectores de foco.

S4. Alcance: crear set de iconos vectoriales propios en `core/src/main/res/drawable`, selector de foco/pressed, animaciones 150–220 ms; reestructurar el overlay con 7 iconos inferiores, tira horizontal desplazable con iconos, bloque central de 5 botones, panel superior derecho y diálogo de propiedades con datos reales (motor, tamaño de vídeo, shaders, sleep). Sin Premium/Billing/cuenta.

S5. La semántica exacta de los iconos de TiviMate está inferida por ofuscación; se persigue la estructura y el lenguaje visual, no una copia pixel a pixel.

## Tasks

- T1 — S3,S4,S5: `core` (recursos + `PlayerActivity`) — iconos, selectores, animaciones y reestructuración del overlay — inline — pendiente.
- T2 — S1,S2: verificación en SM-P610, commit y push — inline — pendiente.

Risk: ítem 3 (contrato compartido) si cambian rutas del player usadas por ambas apps; verifier independiente tras los chequeos propios si aplica.

## Log

L1: "nuestro UI del reproductor es lo mas parecido posible al de tivimate? botones, iconos, etc?".

L2: "si hazlo y el repo sera este https://github.com/xxspokiixx/openTivi.git".

L3: Respuesta honesta previa: estructura parecida, botones/iconos no; sin push porque no había remote. Ahora remote explícito.

L4: Implementado en `core`: 16 iconos vectoriales (`ic_player_*`), `player_control_bg.xml` con estados pressed/focused/default, colores `player_*` y animaciones `player_fade_in` (150 ms) / `player_slide_up` (220 ms). Overlay reestructurado: 7 iconos inferiores (rew, play/pause, ff, stop, prev, next, record), bloque central de 5, panel superior derecho (guía, propiedades, multi-view, PiP), tira horizontal desplazable con iconos+texto y diálogo de propiedades con datos reales. `togglePlayback()` sincroniza ambos botones de play.

L5: Verificado en SM-P610: captura `fidelity.png` con los 7 iconos, el bloque central, el panel superior derecho y la tira con iconos; `props2.png` con propiedades reales (`Engine: MPV`, `Video filters: FX: off`, `Sleep timer: off`, `Panels: 2`). El multi-view persistido del fase anterior se restauró en el segundo panel. `Video: ? x ?` porque `MpvEnginePlayer.videoSize()` no está implementado: se muestra honestamente como desconocido.

L6: Push pendiente: `git remote -v` estaba vacío; el usuario proporcionó `https://github.com/xxspokiixx/openTivi.git`. Risk: ítem 3 (contrato compartido), verifier independiente en curso.
