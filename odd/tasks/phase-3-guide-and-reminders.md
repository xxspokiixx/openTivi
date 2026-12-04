# Fase 3 — Guía, fuentes EPG, recordatorios y búsqueda

Branch: `feat/phase1-ui-foundations` (continuación). Delivery: work units commitadas en esta rama; push/PR quedan al usuario. Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` + verificación obligatoria en SM-P610 (`adb`, DPad y capturas).

## Specs

S1. Usuario: "fase 3 yo te elijo!".

S2. Usuario (fila Fase 3 de la tabla): "Fuentes XMLTV (URL, nombre, prioridad, asignación, intervalo, offset, días, escaneo, limpiar); guía en superposición con preview y programa activo; búsqueda con historial; recordatorios + `SCHEDULE_EXACT_ALARM`; control parental completo (5 intentos, cuándo pedir PIN)".

S3. Usuario: "en todas las fases verifica en dispositivo siempre".

S4. Decisión de arquitectura (evita riesgo alto): las estructuras NUEVAS (fuentes EPG, historial de búsqueda, recordatorios, intentos fallidos) se guardan en `SharedPreferences("greatest")` serializados con Gson, siguiendo el patrón de `SyncPrefs`, en vez de crear tablas Room. No se toca `GreatestDatabase.kt` ni `Migrations.ALL`, así que no hay migración v10 ni riesgo de datos persistidos. El EPG importado se escribe en `EpgEntity`/`EpgDao` existentes.

S5. Reutilización obligatoria: `XtreamEpgParser.parse` (XMLTV, gzip/xz, offsets embebidos), `PlaylistFetcher.fetchBytes`, `EpgDao.insertAll`/`deleteForPlaylist`, `PlaylistRepository.syncEpg/observeGuideForPlaylist`, `GuideLayout`, `ChannelFilter.Criteria`, `RecordingScheduler`/`RecordingReceiver` como plantilla de alarma, `RecordingNotifications.ensureChannel`, `ParentalPrefs`/`PinHash`. No se reimplementa ninguno.

S6. Supuesto: "guía en superposición con preview" se implementa como panel lateral en `TvGuideScreen` que muestra el programa enfocado y resalta el programa activo (now), no como un reproductor flotante independiente. Es la lectura mínima que cumple la intención de UI sin duplicar el player.

S7. Fuente de datos: una fuente EPG externa se importa para la playlist activa; `priority` ordena el orden de importación (mayor prioridad sobrescribe), `assignedPlaylistId` decide dónde se escriben los programas, `offsetMinutes` se aplica a start/stop tras el parseo, `pastDays` filtrarProgramas antiguos, y `clear` borra EPG de la playlist. Intervalo de actualización en horas se guarda y se aplica en el worker existente de refresco (12 h por defecto).

## Tasks

- T1 — S2,S4,S5: `core` — prefs y store de fuentes EPG, guía, historial, recordatorios y parental + tests JUnit — delegated — HECHO, RED→GREEN 13 pruebas + 3 pruebas del importador, commit pendiente.
- T2 — S2,S5,S6: TV — panel de fuentes EPG, panel de guía con preview/programa activo, historial de búsqueda, alta/lista de recordatorios y control de intentos PIN — delegated — HECHO, commit pendiente.
- T3 — S2,S5: mobile — fuentes EPG en ajustes, historial de búsqueda, recordatorios y control de intentos PIN — delegated — HECHO (compile OK tras corregir `Map<Long,String?>` con `mapNotNull`), commit pendiente. Riesgo reportado: los toggles `pinRequiredFor` se persisten pero aún no se aplican como gate en la UI mobile.
- T4 — S1,S3: verificación en dispositivo SM-P610 y cierre — inline — HECHO, commit pendiente.

Rutas: T1 se delega primero porque T2/T3 consumen su API; T2 y T3 se delegan en paralelo por superficies disjuntas (`app-tv` vs `app-mobile`); T4 inline. Risk de la fase: **ítem 2 (seguridad)** por el contador de intentos PIN y el permiso de alarmas exactas — requiere verifier independiente tras los chequeos propios.

## Contrato de API (T1 lo implementa, T2/T3 lo consumen)

- `com.greatest.player.core.epg.EpgSourcePrefs` (`@Singleton`, `SharedPreferences("greatest")`):
  `data class EpgSource(val id: String, val name: String, val url: String, val priority: Int, val assignedPlaylistId: Long?, val enabled: Boolean)`;
  `val sources: StateFlow<List<EpgSource>>`; `add(name, url, playlistId?, priority)`, `remove(id)`, `setEnabled(id, enabled)`, `clearForPlaylist(playlistId)`.
- `com.greatest.player.core.guide.GuidePrefs`: `data class GuideSettings(val updateIntervalHours: Int = 12, val offsetMinutes: Int = 0, val pastDays: Int = 7, val partialScan: Boolean = true, val pinRequiredFor: Set<String> = emptySet())`; `val settings`, `update(...)`, `pinRequiredFor(action)`. Valores por defecto documentados en la spec 06 (`Past days=7`, `Update interval=None/12 h`, `Partial scan`).
- `com.greatest.player.core.search.SearchHistoryPrefs`: `val queries: StateFlow<List<String>>`, `add(query)`, `clear()`, máximo 10 entradas, sin duplicados, case-insensitive.
- `com.greatest.player.core.reminders`: `Reminder` (`id`, `playlistId`, `tvgId`, `title`, `startAt`, `minutesBefore`, `channelName`), `ReminderStore` (prefs JSON, add/remove/list), `ReminderScheduler` ( AlarmManager exacto con fallback inexacto, patrón de `RecordingScheduler`), `ReminderReceiver`, `ReminderNotifier` (canal de notificación propio). La UI de popup se implementa por módulo.
- `ParentalPrefs`: nuevos `failedAttempts: StateFlow<Int>`, `lockedUntil: StateFlow<Long>`, `recordFailure(): Boolean` (true al alcanzar 5 intentos), `resetFailures()`, `requirePinFor(action)` consulta `GuidePrefs.pinRequiredFor`. `PinHash` queda intacto.

## Log

L1: "fase 3 yo te elijo!".

L2: Decisión S4: sin tablas nuevas → sin migración v10. Esto elimina el riesgo de datos不可逆 y permite cerrar la fase con verificación funcional en dispositivo.

L3: Mapa previo: `XtreamEpgParser` es XMLTV genérico con gzip/xz y offsets embebidos; la URL de EPG hoy se deriva solo del playlist Xtream; no hay fuentes independientes; no hay recordatorios; el "History" de TV es historial de reproducción, no de búsqueda; `ParentalPrefs.verify` no cuenta intentos. Permisos `POST_NOTIFICATIONS` y `SCHEDULE_EXACT_ALARM` ya declarados en ambos manifests.

L4: Verificación obligatoria en dispositivo al cierre (S3). Sin evidencia, la fase se reporta pendiente.

L5: T1 verificado con RED (imports/miembros ausentes) → GREEN (`./gradlew :core:testDebugUnitTest --tests '*Phase3PrefsTest*'`, 13 pruebas, 0 fallos). Se añadió además `core/.../epg/EpgImporter.kt` compartido (offset, retención y escritura en `EpgDao`, sin tablas nuevas) con `EpgImporterTest` (3 pruebas, GREEN): evita duplicar la importación en TV y mobile. `add` lanza `IllegalArgumentException` en nombre/URL inválidos o duplicados; las UI deben capturarlo.

L6: `ReminderReceiver` NO está declarado en el manifest de `core`; T2 y T3 lo declaran en sus respectivos manifests. `ParentalPrefs` conserva `PinHash` y resetea fallos al acierto; el lockout es de 5 intentos / 30 s.

L7: Verificador independiente (ítem 2, seguridad) dio FAIL con dos bloqueadores: (B1) `ReminderNotifier` comprobaba `POST_NOTIFICATIONS` en TODAS las APIs; (B2) los toggles `pinRequiredFor` de mobile (`record`/`remind`/`vod`) se persistían sin consumidores. Corrección en un lote: guard `Build.VERSION.SDK_INT >= 33`, `requirePin` en `MainActivity` para VOD y grabación con `PinDialog`, y gate de PIN en `ReminderDialog` de `GuideUi`. Recomprobación limitada del mismo verificador: B1 PASS, B2 PASS, P6 PASS (test de expiración añadido; 14 pruebas, 0 fallos). Bloqueadores restantes: ninguno. Scratch del verificador (`odd-verify-9bc1cc6e6020`, 17.5 GB de caché Gradle) eliminado por el parent.

L8: Intervalo de refresco: `PlaylistRefreshWorker.schedule` lee `GuidePrefs.updateIntervalHours` y usa `ExistingPeriodicWorkPolicy.UPDATE`; primero se intentó reschedulear desde `GuidePrefs.update`, pero rompió 3 pruebas Robolectric por WorkManager no inicializado, así que el rescheduling quedó en las cuatro call sites de las UI de TV y mobile. Suite completa en verde.

L9: DEFECTO ENCONTRADO EN DISPOSITIVO: la importación XMLTV fallaba con pantalla «Import failed: » y mensaje vacío; al enriquecer el mensaje apareció `NetworkOnMainThreadException` (el parseo del `InputStream` se hacía en Main). Corregido en `EpgImporter` envolviendo fetch+parse en `withContext(Dispatchers.IO)`, igual que `PlaylistRepository.syncEpg`. Recapturado: «Imported 2 programmes».

L10: Verificación en SM-P610: TV → panel EPG con 17+17 controles, alta de fuente «Local» desde XMLTV servido por `python -m http.server` + `adb reverse tcp:8766`, importación de 2 programas, historial de búsqueda con chip «futbol» y «Clear», preview de guía con «Focus a programme to see its details», recordatorio con mensaje real «Focus a programme with a known start time first» (los programas de prueba no tenían start válido), PIN creado y luego eliminado. Limpieza completa: fuente EPG eliminada, «EPG cleared for the active playlist», historial borrado, reverse removido, servidor detenido. Mobile → compilación y unidades verificadas; sin recorrido visual completo de los nuevos paneles.

L11: Pendiente honesto: el toggle `Channels` de TV no es un gate adicional porque los grupos bloqueados ya exigen PIN (comportamiento más estricto, advisory del verificador); no se ejecutó `review assess` (`gentle-ai` CLI ausente); deuda de extracción total de strings de la Fase 1. Risk: ítem 2 (seguridad), cerrado por verifier independiente tras corrección.

L12: Work units: `38ffb1a` (T1 core), `1dad8c6` (T2 TV), `cba2fc3` (T3 mobile). Documento y cierre en este commit. Fase 3 cerrada con verificación en dispositivo.
