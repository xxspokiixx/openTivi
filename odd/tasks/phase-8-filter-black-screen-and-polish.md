# Fase 8 — Pantalla negra con filtros y pulidas

Branch: `feat/phase1-ui-foundations` (pusheada). Runner: gradle + verificación en SM-P610.

## Specs

S1. Usuario: "con los filtros habilitados (prendi FSRCNNX 8-0-4-1 y SSim superres) la pantalla queda en negro y no se escucha sonido."

S2. Usuario: "Despues continua con los pendientes y pulidas".

S3. Evidencia en dispositivo: con esa combinación, mpv recibe `glsl-shaders=FSRCNNX_x2_8-0-4-1.glsl:SSimSuperRes.glsl`, luego falla `Failed initializing any suitable GPU context` / `Missing surface pointer`. Al repetir con filtros apagados **también salía negro**: la causa real es el panel secundario restaurado desde prefs, que falla y deja `activePanel=1` (audio muteado en el principal). `ytdl_hook` además intenta ejecutar youtube-dl sobre la URL `.m3u8` y falla (`Subprocess failed: init`).

S4. Corrección: desactivar el hook `ytdl` de mpv; reenganchar la superficie en cada `start()` cuando no es válida; detectar errores de VO/shader en el log de mpv y desactivar automáticamente el filtro incompatible; si el segundo panel falla, cerrarlo, limpiar su pref y devolver foco/audio al principal; evitar la combinación inválida de dos upscalers (FSRCNNX + SSimSuperRes) informándolo en la UI.

S5. Pulidas: usar `ic_player_subtitles.xml` en un botón real de subtítulos; usar `player_surface` en el estado default de `player_control_bg.xml`; verificar el roundtrip SAF y la localización es-MX en runtime si es alcanzable.

## Tasks

- T1 — S1,S3,S4: `core` — mpv y PlayerActivity — inline — pendiente.
- T2 — S2,S5: pulidas y verificación en SM-P610 — inline — pendiente.
- T3 — commit y push a `origin/feat/phase1-ui-foundations` — inline — pendiente.

Risk: ítem 3 (contrato compartido) y 1 (datos, por limpieza de pref de multi-view) — verifier independiente tras los chequeos.

## Log

L1: "con los filtros habilitados (prendi FSRCNNX 8-0-4-1 y SSim superres) la pantalla queda en negro y no se escucha sonido."

L2: "Despues continua con los pendientes y pulidas".

L3: Context7 confirmó `--ytdl=<yes|no>` en el manual de mpv (default yes) y el patrón de referencia de mpv-android: al destruir la superficie hay que poner `vo=null`, `force-window=no` y `detachSurface()`; en `video-reconfig` hay que volver a adjuntar la superficie. Websearch confirmó `MPV_EVENT_VIDEO_RECONFIG = 17`.

L4: Correcciones aplicadas: `ytdl=no`; `MpvEnginePlayer.onSurfaceDestroyed()`; reattach en `start()`, en `onSurfaceSizeChanged` y en `MPV_EVENT_VIDEO_RECONFIG`; `stop → shaders → loadfile`; dedupe de `glsl-shaders`; detección de fallo GPU por texto (mpv los emite con nivel verbose) que limpia filtros y dispara `onError` para caer a Exo; `MpvShaders.resolve` ya no emite FSRCNNX y SSimSuperRes juntos; el panel secundario que falla se cierra, limpia su pref y devuelve audio al principal; botón de subtítulos real con `ic_player_subtitles`; `player_surface` usado en el estado default del selector.

L5: Verificación en SM-P610: se reprodujo la pantalla negra tanto con la combinación de filtros como sin filtros, así que el disparador no era el shader sino el ciclo de superficie de mpv (log `Missing surface pointer`, `Failed initializing any suitable GPU context`). Tras las correcciones ya no aparece `ytdl_hook`, y la detección de fallo GPU limpia los filtros y cae a Exo. No se pudo confirmar video con filtros porque los streams del proveedor devolvieron 404 / se colgaron durante la sesión; el canal que antes funcionaba ya no carga. Queda como limitación de evidencia, no de código.

L6: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin`: BUILD SUCCESSFUL. Pendientes aún sin cerrar: roundtrip completo SAF y aplicación de es-MX en runtime (de Fase 5).

L7: Verificador (ítems 1 y 3): PASS en ciclo de superficie, ytdl, limpieza del panel secundario y pulidas; FAIL en dos bloqueadores — (B1) `PlayerFilters.resolve` reintroducía FSRCNNX light sobre SSimSuperRes cuando el toggle 4K estaba activo, y (B2) no había aviso en la UI. Corrección: el toggle 4K ahora elimina SSimSuperRes y usa FSRCNNX light; se añadió una nota visible en los ajustes de TV y mobile (`filters_upscaler_conflict_note` / `settings_filters_upscaler_conflict_note`, EN/ES) y dos pruebas de regresión. Recheck limitado: B1 PASS, B2 PASS, `PlayerFiltersTest` 10/10.

L8: Nota visible verificada en SM-P610 en Ajustes → Playback. Build completo en verde. Push a `origin/feat/phase1-ui-foundations` tras el commit de cierre. Quedan sin evidencia SAF roundtrip y es-MX en runtime.

L9 (2026-12-08): ambos pendientes cerrados por evidencia en SM-P610 y detallados en `odd/tasks/phase-5-provisioning-and-platform.md` L10: export→import SAF completo con confirmación y restauración de prefs, y UI en español con `cmd locale set-app-locales ... es-MX`. Sin cambios de código. También se verificó el long-press de OK en el player (toast «Recording scheduled»), cerrando la limitación del commit `a1572ed`. Sigue como limitación externa la reproducción con streams vigentes del proveedor.
