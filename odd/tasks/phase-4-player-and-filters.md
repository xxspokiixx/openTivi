# Fase 4 — Reproductor, filtros y grabación

Branch: `feat/phase1-ui-foundations` (continuación). Delivery: work units commitadas en esta rama; push/PR quedan al usuario. Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` + verificación obligatoria en SM-P610 con `adb` (DPad, `screencap`, `uiautomator dump`).

## Specs

S1. Usuario: "continua con fase 4, pero no olvides que queremos tener los filtros BIEN implementados y funcionando en el reproductor tanto de live tv como de movies y series".

S2. Usuario (fila Fase 4 de la tabla): "UI completa del reproductor (pistas, sleep timer, modos de pantalla, multi-vista, info/propiedades, barra de 7+5 botones); grabación programada con alarmas y márgenes; mapeo configurable de botones + pulsación larga".

S3. Usuario: "en todas las fases verifica en dispositivo siempre".

S4. Defecto actual de filtros (mapa de código): `MpvEnginePlayer` aplica FSRCNNX/SSim/CAS/AdaptiveSharpen desde `MpvShaderPrefs` y reaplica en cada `start()`; `ExoEnginePlayer` solo aplica Anime4K; `PlaybackEngine.setUpscalerEnabled` es no-op en mpv, así que el botón «4K» no hace nada; el badge `FX:` se calcula con `MpvShaders.resolve` incluso en Exo; `refreshShaders()` existe pero nadie lo llama; al hacer fallback de motor los filtros desaparecen. Los cambios de preferencia no se reaplican en caliente.

S5. Requisito de filtros: una selección de filtros debe surtir efecto en **live TV, catch-up, movies y series**, con el mismo `PlayerActivity`. Si se selecciona un shader exclusivo de mpv, la cadena de motores debe intentar MPV primero también en VOD; si el motor activo es Exo, la UI debe mostrar honestamente qué filtros están activos (Anime4K) y cuáles no. El toggle «4K» debe tener efecto real en ambos motores: mpv añade FSRCNNX ligero cuando no hay otro upscaler seleccionado; Exo activa Anime4K.

S6. Decisión (evita migración): grabaciones programadas, márgenes antes/después y mapeo de botones se guardan en `SharedPreferences("greatest")` con Gson, patrón ya usado en Fases 3 y 4. `RecordingEntity`/`GreatestDatabase` no se tocan.

S7. Usuario (corrección posterior): "cambia de canal hasta que encuentre unos que carguem en el historial alf 24/7 carga. el multiview que cargue los mismos canales existentes de la guia por categorias para seleccionar en vez de url directo". Multi-vista DEBE seleccionar canales existentes de la guía agrupados por categoría (`ChannelEntity.groupName`), nunca pedir una URL directa. El canal `24 HORAS | ALF` del historial es la referencia de verificación en dispositivo; se debe navegar canales hasta encontrar streams que carguen.

## Tasks

- T1 — S1,S4,S5: `core` — resolvedor de filtros por motor, reaplicación en caliente, tracks, sleep timer, extras VOD y overlay ruteada también para VOD — delegated — HECHO, RED→GREEN 7 pruebas, commit pendiente.
- T2 — S2,S3: TV — ajustes de filtros con vista previa de efecto real, controles de player por DPad y grabación programada/mapeo de botones — delegated — HECHO (compile OK), commit pendiente.
- T3 — S2,S3: mobile — ajustes de filtros, controles de player, grabación programada y mapeo de botones — delegated — commit pendiente.
- T4 — S1,S3: verificación en dispositivo SM-P610 de filtros en live y VOD + cierre — inline — HECHO, commit pendiente.

Rutas: T1 se delega primero; T2 y T3 después en paralelo con superficies disjuntas (`app-tv` vs `app-mobile`); T4 inline. Risk de la fase: **ítem 3 (contrato compartido)** — `PlayerActivity` y `EnginePlayer` son usados por ambas apps; requiere verifier independiente tras los chequeos propios.

## Contrato (T1 lo implementa, T2/T3 lo consumen)

- `com.greatest.player.core.player.PlayerFilters`: `data class FilterPlan(val shaders: List<String>, val upscaler: Boolean, val badge: String, val supported: Boolean)`; `fun resolve(shaderState: MpvShaderPrefs.State, upscalerEnabled: Boolean, engine: PlaybackEngineId): FilterPlan`. Debe ser puro y testeable.
- `EnginePlayer`: nuevos `fun refreshFilters()`, `fun tracks(): List<PlayerTrack>`, `fun selectTrack(track: PlayerTrack): Boolean`, `fun setAspect(mode: AspectMode)`. `PlayerTrack(id, type: AUDIO|SUBTITLE|VIDEO, label, selected)`.
- `PlayerActivity.start(context, url, channelId, name, isVod: Boolean = false, title: String? = null)`; extra `extra_is_vod`. El overlay completo se muestra cuando `channelId > 0 || isVod`; la reanudación sigue exigiendo `channelId > 0`.
- `SleepTimerPrefs`/estado en memoria: `schedule(minutes)`, `cancel()`, cuenta regresiva en el overlay.
- `RecordingPlanPrefs`: `data class RecordingPlan(val channelId, name, url, startAt, durationMs, beforeMin, afterMin)`; `plans`, `add`, `remove`; el scheduler existente recibe `startAt - beforeMin*60_000` y `duration + (before+after)*60_000`.
- `RemoteButtonPrefs`: `actions: Map<String, String>` por botón y pulsación larga, `set`, `resetDefaults`, orden guardado; defaults: DPAD_OK=Select, DPAD_UP=Guide, DPAD_DOWN=Info, DPAD_LEFT=Rewind, DPAD_RIGHT=Forward, BACK=Back, long-press de OK=Record. Se aplica en `PlayerActivity` y en la navegación TV.

## Log

L1: "continua con fase 4, pero no olvides que queremos tener los filtros BIEN implementados y funcionando en el reproductor tanto de live tv como de movies y series".

L2: Mapa previo: mismo `PlayerActivity` para live/catch-up/VOD; mpv aplica shaders, Exo solo Anime4K; `refreshShaders` sin llamadores; badge engañoso; overlay solo con `channelId>0`; sin sleep timer, tracks, aspecto ni multi-vista; grabación sin márgenes; sin key handling configurable.

L3: Context7 consultado para Media3 (`setVideoEffects` sí permite cambios después de `prepare`, `TrackSelectionOverride`, `Tracks.Groups`) y mpv (`track-list`, `aid`/`sid`, `glsl-shaders`). Sin inventar APIs.

L4: Decisión S6: sin tablasRoom nuevas para márgenes ni mapeo de botones; se usa SharedPreferences como en Fase 3.

L5: Verificación obligatoria en dispositivo al cierre (S3). Sin evidencia, la fase se reporta pendiente.

L6: T1 verificado con RED (imports ausentes) → GREEN (`./gradlew :core:testDebugUnitTest --tests '*PlayerFiltersTest*'`, 7/7). El worker encontró y corrigió un fallo real: un engine de fallback creado después de `onCreate` no heredaba el toggle 4K; ahora todo motor nuevo recibe el estado actual de filtros. MPV usa `track-list/count` y `aid/sid/vid`; Exo usa `TrackSelectionOverride` sobre grupos guardados. El badge FX sale de `PlayerFilters.resolve` con el motor activo.

L7: `PlayerActivity.start` conserva la firma previa con defaults (`isVod=false`), por lo que los llamadores existentes de live/catch-up no cambian. El overlay completo se muestra con `channelId > 0 || isVod`; la reanudación sigue exigiendo `channelId > 0`. Sleep timer en memoria (10/30/60 min), no persistido.

L8: Risk ítem 3 (contrato compartido): `PlayerActivity`/`EnginePlayer` son consumidos por TV y mobile. Verifier independiente: veredicto inicial PASS para el contrato compartido, pero dos ítems unmet — (B1) el mapeo de botones no se aplicaba dentro del reproductor, (B2) no existía multi-vista. Primera corrección: `dispatchKeyEvent` en `PlayerActivity` + botón/diálogo Multi-view + test `SharedPlayerContractTest` (3 pruebas, propuesto por el verifier). Recomprobación: esos dos seguían fallando — `Guide` lanzaba una acción sin actividad receptora y el multi-vista se perdía porque `start()`+`finish()` creaba una instancia nueva. Segunda corrección: `getLaunchIntentForPackage` con `goto_section=GUIDE` y cambio de fuente en caliente con `engine.start(target)` conservando `originalUrl`. Pendiente el recheck final limitado.

L9: Verificación en SM-P610: ajustes de Playback mostraron `MPV: FX: 1` / `EXO: FX: Anime4K`; al activar FidelityFX CAS pasaron a `MPV: FX: 2` / `EXO: FX: limited`, con el texto honesto de que los shaders de mpv requieren MPV (intentado primero en live y VOD). Se abrió una película del catálogo (`Adele (1919)`) y el player VOD mostró overlay completa: `FX: 2`, Tracks, Aspect, Sleep 10/30/60/off, Multi-view, retroceso/pausa/avance/siguiente, TV guide e History; se capturó screenshot. El canal live elegido falló en ambos motores por URL del proveedor («Playback failed on all engines»), no por los filtros. Se corrigió además el rótulo `LIVE` que aparecía en VOD (ahora `ON DEMAND` / `VOD`). Las 129 pruebas de `core` y los compiles de TV y mobile quedaron en verde.

L10: Deuda/pendiente: el sleep timer es estado en memoria (no sobrevive al proceso); los deep links `player://play` no marcan `isVod`, igual que en baseline; la reproducción live real con un stream vigente no se pudo confirmar en este dispositivo. Sin `review assess` (CLI `gentle-ai` ausente).

L11: Work units: `58ffa15` (T1 core), `6d436fe` (T2 TV), `d0df952` (T3 mobile), documento y cierre en este commit. Recheck final del verificador: B1 y B2 PASS, sin bloqueadores; único advisory no bloqueante: `goto_section` no se consume en `MainActivity` de mobile (sí en TV, que es el objetivo DPad). Fase 4 cerrada con verificación en dispositivo.

L12: Corrección del usuario (verbatim en S7). Se reabre T1 para el multi-view: se reemplaza el campo de URL directa por un selector de dos pasos — primero categorías derivadas de `overlayChannels.groupName`, luego canales de esa categoría — y el cambio de fuente se hace en caliente con `switchSource`, conservando `originalUrl`/`originalChannelName` para volver al canal inicial. Se reabre T4 para verificar en dispositivo con `24 HORAS | ALF` y otros canales del historial hasta encontrar streams que carguen.

L13: Corrección verificada en SM-P610: desde History se abrió `24 HORAS | ALF` (CANALES 24/7) y SÍ cargó video real. Multi-view mostró categorías reales (ARGENTINA, BRASIL, CANALES 24/7, CANALES 24/7 USA, CANALES LITE, CINEMA | HD | HQ, PLUTO TV | ITALIA) y, al elegir `CANALES 24/7`, listó `24 HORAS | ALF`, `BUG BUNNY LOONEY TUNNES`, `ALADDIN` y `POKEMON`; al seleccionar BUG BUNNY el stream cambió en caliente. Se corrigió además que el título de la overlay no se actualizaba tras el cambio de fuente (`overlayNameText`/`overlayEpgTitle`) y que el botón 4K solo existía en el controlador de Media3: ahora está en la overlay compartida. Con el canal live reproduciendo, al pulsar `4K OFF` el badge pasó de `FX: off` a `FX: 1` (FSRCNNX ligero) y el vídeo siguió cargando. Preferencia `upscaler.enabled` restaurada a `false`. `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin`: BUILD SUCCESSFUL.
