# Fase 6 — Multivista simultánea, persistencia y paridad

Branch: `feat/phase1-ui-foundations`. Delivery: work units commitadas; push pendiente de remote (no configurado). Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` + verificación obligatoria en SM-P610.

## Specs

S1. Usuario: "el multiview deberia de reproducir en 2 paneles al mismo tiempo, y dar la opcion si uno a un lado del otro o uno arriba del otro o 1 mas grande que el otro."

S2. Usuario: "Despues 1,2 y 3 y probamos vien el dispositivo y hacemos commit y push". Los puntos 1-3 son: cerrar huecos de verificación (SAF roundtrip, locale es-MX, CLI `gentle-ai`), persistencia y costuras pequeñas (sleep timer/multiview en prefs, `goto_section` en mobile, `player://play` con `isVod`, cancelación de grabación), y paridad de recursos/animaciones.

S3. Usuario: "en todas las fases verifica en dispositivo siempre".

S4. Restricción técnica: `MpvEnginePlayer` inicializa `MPVLib` una sola vez por proceso y usa observers globales + `loadfile replace`; dos instancias mpv se robarían superficie/observers. El panel secundario usa **ExoEnginePlayer con su propio `PlayerView`** (`useController=false`). El panel primario conserva mpv/Exo según la cadena normal. Esto se muestra en la UI: el segundo panel se etiqueta como `Exo`.

S5. Modos de layout: `SIDE_BY_SIDE` (pesos 1:1 horizontal), `STACKED` (1:1 vertical), `LARGE_SMALL` (2:1 horizontal). Se persisten en `MultiViewPrefs` junto con `enabled`, `secondUrl` y `secondName`. El estado del sleep timer también se persiste (minutos seleccionados y deadline).

S6. Supuesto: "1 mas grande que el otro" = panel principal ocupa 2/3 y secundario 1/3 en horizontal; no se permite invertir el orden en esta entrega.

S8. Usuario (corrección posterior): "en multiview la pantalla que tenga focus sera la que tenga sonido". El panel enfocado lleva un indicador visual y es el único con audio; el otro queda silenciado. El foco se cambia con DPAD_LEFT (panel principal) / DPAD_RIGHT (panel secundario) mientras haya dos paneles, o tocando un panel. Al cerrar el segundo panel, el audio vuelve al principal.

## Tasks

- T1 — S1,S2,S4,S5: `core` — `MultiViewPrefs`, `SleepTimerPrefs`, dual panel en `PlayerActivity`, `DeepLinks` con `vod`, tests — inline — HECHO (`Phase6PrefsTest` 4/4), commit pendiente.
- T2 — S1,S2: TV — selector de layout en el diálogo multi-view, consumo de `goto_section`, deep link `isVod`, recursos/animaciones — delegated — HECHO (compile OK, 273/273 claves), commit pendiente.
- T3 — S1,S2: mobile — selector de layout, `goto_section`, deep link `isVod`, recursos/animaciones — delegated — commit pendiente.
- T4 — S3: verificación en dispositivo (dos paneles simultáneos, tres layouts, locale, SAF), commit y push — inline — pendiente.

Risk: **ítem 4 (concurrencia)** por dos motores reproduciendo a la vez; requiere verifier independiente tras los chequeos propios.

## Log

L1: "el multiview deberia de reproducir en 2 paneles al mismo tiempo, y dar la opcion si uno a un lado del otro o uno arriba del otro o 1 mas grande que el otro."

L2: "Despues 1,2 y 3 y probamos vien el dispositivo y hacemos commit y push".

L3: Mapa: `root` FrameLayout con `textureView`/`playerView` MATCH_PARENT superpuestos; un solo `engine`/`url`/`pendingEngines`; `EnginePlayerFactory` ya abstrae creación por par de vistas; mpv singleton, Exo aislado por `PlayerView`; `goto_section` solo en TV; deep links sin `isVod`; sin `res/anim` en ningún módulo.

L4: Decisión S4: panel secundario Exo; mensaje honesto en la UI. Sin push hasta que el usuario proporcione remote (`git remote -v` está vacío).

L5: Verificador independiente (ítem 4 concurrencia): PASS enmechanismo — dos motores/vistas separadas, segundo siempre Exo, `releaseSecondPanel()` y `onDestroy` liberan ambos, pesos 1:1/1:1/2:1, `STACKED` usa VERTICAL. Un bloqueador de spec: faltaba la etiqueta «Exo» en el segundo panel; corregido con `TextView` en `panelB` que muestra «Exo · <canal>» y recheck limitado PASS. `Phase6PrefsTest` 7/7 (añadí los 3 casos propuestos por el verifier). Advisories: audio focus entre dos Exo y `SleepTimerPrefs` persistido pero no restaurado visiblemente.

L6: DEFECTOS ENCONTRADOS Y CORREGIDOS EN DISPOSITIVO: (1) al cambiar a `STACKED` los `LayoutParams` conservaban `width=0` y los paneles tenían ancho cero → pantalla negra; ahora se ajustan `width/height` según orientación; (2) al recrearse la superficie TextureView por el cambio de layout, mpv no se reenganchaba → se reinicia el stream principal en `onSurfaceTextureAvailable`.

L7: Verificación en SM-P610 (serial R52RC08JS2E; apareció un segundo dispositivo y se fijó serial): `SIDE BY SIDE`, `STACKED` y `LARGE SMALL` mostraron dos paneles reproduciendo simultáneamente (ALF live en el principal, BUG BUNNY en el secundario) con etiqueta «Exo · 24 HORAS | BUG BUNNY LOONEY TUNNES»; capturas `dual2.png`, `stack2.png` y `large.png`. Sleep timer, goto_section mobile, deep link `vod`, animaciones y drawables compilados; paridad de claves 273/273 y 223/223. Quedan sin evidencia el roundtrip SAF completo y la aplicación de es-MX en runtime (Fase 5, ya reportados).

L8: Work units: T1 core inline, T2 TV, T3 mobile, cierre documental. `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin`: BUILD SUCCESSFUL. Risk: ítem 4 (concurrencia), verificado por verifier independiente tras corrección. Push PENDIENTE: no hay remote configurado.

L9: Corrección del usuario (verbatim en S8). Se reabre T1: `EnginePlayer.setAudioEnabled` (mute en mpv, volumen 0 en Exo) y `PlayerActivity.activePanel` con indicador visual; DPAD_LEFT/RIGHT y tap cambian el foco cuando hay dos paneles; al iniciar el segundo panel toma el foco; al cerrarlo vuelve el principal.

L10: Verificador independiente (ítems 3 y 4): PASS en contrato y concurrencia; único sub-item no verificado estáticamente fue tap-to-focus. En SM-P610 se confirmó: borde azul en el panel derecho al iniciar el segundo, DPAD_LEFT lo movió al izquierdo, DPAD_RIGHT lo devolvió, tap en panel izquierdo/derecho movió el foco respectivamente, con ambos streams reproduciendo. `Phase6AudioFocusTest` (3 pruebas de contrato/mute) en verde. El audio real no se pudo medir, solo la ruta de mute/volumen por código.
