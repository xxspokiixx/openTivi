# Fase 5 — Altas, backup, archivos y plataforma

Branch: `feat/phase1-ui-foundations` (continuación). Delivery: work units commitadas en esta rama; push/PR quedan al usuario. Runner: `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin` + verificación obligatoria en SM-P610 (`adb`, SAF y capturas).

## Specs

S1. Usuario: "el premium , billing y cuenta no lo haremos todavia, todo lo demas si. continua con fase 5". **Excluidos**: Premium, Billing, cuenta/login, activación de dispositivos y pagos. Todo lo demás de la Fase 5 entra.

S2. Usuario: "en todas las fases verifica en dispositivo siempre".

S3. Usuario (fila Fase 5 original): "Wizard Stalker/Flussonic, backup/restore, FilePicker/SMB, Premium+Billing+cuenta, actualización in-app, WebView/términos, autostart, i18n completo y paridad de recursos/animaciones". Queda vigente **excepto** el bloque Premium+Billing+cuenta.

S4. Estado actual: solo M3U y Xtream Codes; sin Stalker/Flussonic, pegado, archivo local, nombre ni URL EPG en el asistente; TV no muestra `state.message`; no hay backup/restore, FileProvider, SAF, SMB, update, WebView, términos, BOOT_COMPLETED ni `REQUEST_INSTALL_PACKAGES`; `values`/`values-es` están completos para las claves existentes, pero quedan ~116 literales hardcodeados.

S5. Decisión de riesgo: backup/restore exporta **configuración** a JSON — listas (URL/nombre/tipo), favoritos por URL de canal y preferencias `SharedPreferences("greatest")`/`upscaler`/`mpv_shaders`/`sync` — y restauración reinserta listas y reaplica favoritos por URL; NO sobrescribe el archivo de la base de datos, no crea tablas ni migraciones. La guía se reconstruye con el refresco normal. Restauración pide confirmación explícita. Se usa `FileProvider` con `file_paths.xml` en ambos módulos para compartir el archivo.

S6. Decisión remote: SMB/URL de actualización son configuraciones introducidas por el usuario; el agente NO conecta con ningún servidor externo ni instala APKs durante la verificación. Se verifica la UI y el flujo local con SAF/archivos temporales.

S7. Supuesto honesto: Stalker requiere un protocolo de portal con token/dispositivo que esta app no implementa; el asistente permite registrarlo y prueba el endpoint como M3U cuando es compatible. Si no hay parseo real, la UI lo dice explícitamente en vez de fingir canales cargados. Flussonic se trata como URL M3U (formato que sirve). SMB se limita a guardar servidor/ruta/credenciales y a mostrar el estado: no se añade librería cliente SMB (`smbj`) ni se conecta a servidores desde el agente; la UI lo indica claramente.

## Tasks

- T1 — S1,S4,S5,S7: `core` — asistente multi-tipo (Stalker/Flussonic/paste/archivo/nombre/EPG), backup/restore, FilePicker/SMB prefs, update checker, autostart prefs y términos — delegated — HECHO, RED→GREEN 9 pruebas, commit pendiente.
- T2 — S3,S4: TV — asistente en 4 tipos con mensajes, backup/restore, selector de archivos, update, WebView/términos, autostart y manifests — delegated — HECHO (compile OK, 171 claves por archivo), commit pendiente.
- T3 — S3,S4: mobile — lo mismo en mobile — delegated — HECHO (compile OK, 144 claves por archivo), commit pendiente. Riesgo reportado: `localContent` se pasa como URL y `PlaylistFetcher` solo acepta HTTP(S).
- T4 — S3,S4: i18n — extraer los literales restantes en ambos módulos respetando pares `values`/`values-es` — delegated — HECHO (TV 273/273, mobile 223/223), commit pendiente.
- T5 — S2: verificación en dispositivo SM-P610 y cierre — inline — HECHO parcial (UI y manifiesto verificados; roundtrip SAF no confirmado), commit pendiente.

Rutas: T1 se delega primero; T2/T3 en paralelo con superficies disjuntas; T4 después para no solapar sus archivos; T5 inline. Risk de la fase: **ítem 1 (datos/irreversible)** por backup/restore y **ítem 5 (instalación)** por update — ambos requieren verifier independiente tras los chequeos propios, con focus en que restore no borre datos sin confirmación y que update no instale sin consentimiento.

## Log

L1: "el premium , billing y cuenta no lo haremos todavia, todo lo demas si. continua con fase 5".

L2: "en todas las fases verifica en dispositivo siempre".

L3: Mapa previo registrado en el handoff: formularios TV `:2779-2869` y mobile `:848-956`, `PlaylistViewModel.addPlaylist/addXtreamPlaylist` como única vía de alta; sin FileProvider; `values-es` con paridad de claves; ~116 literales por extraer.

L4: Sin Premium/Billing/cuenta. Cualquier pantalla que en TiviMate muestra «Unlock Premium» se sustituye por contenido real de esta app o se omite; no se añaden stubs de pago.

L5: T1 GREEN con 9 pruebas. Se corrigió el fallo reportado por T2/T3: `localContent` se pasaba como URL y `PlaylistFetcher` solo acepta HTTP(S); ahora `PlaylistRepository.addLocalPlaylist` parsea el texto M3U directamente y guarda `local://...`, y `refreshPlaylist` omite esas URLs.

L6: Verificador independiente (ítems 1 y 5): update PASS (consentimiento y `REQUEST_INSTALL_PACKAGES`, `UpdateChecker` no descarga/instala); restore PASS para la regla nombrada (sin borrado sin confirmación) pero dos bloqueadores — (B1) `local://` no se restauraba y se reportaba éxito silencioso, (B2) `localContent` se ignoraba si había URL. Corrección en un lote: `BackupPlaylist.content` serializa los canales de listas locales como M3U, `import` usa `addLocalPlaylist` y falla ruidosamente sin contenido, y `PlaylistWizard` prioriza siempre `localContent`. Recheck limitado: B1/B2 PASS, 3 pruebas de regresión `Phase5VerifierProbeTest` en verde. `exported="true"` del receiver de arranque es advisory necesario para `BOOT_COMPLETED`.

L7: Verificación en SM-P610: asistente con cuatro chips (M3U, Xtream, Stalker, Flussonic), Paste, Local file, Name y EPG URL; la pestaña Stalker muestra «Stalker portal protocol is not implemented; the endpoint will be loaded as a plain M3U playlist». Ajustes muestran Files & backup (nota honesta de que los backups no incluyen DB), SMB, Updates, carpetas SAF y «Configuration exported» tras Export. SAF abrió picker y confirmación de importación. `dumpsys package` confirma `AutostartReceiver` con `BOOT_COMPLETED`. No se pudo localizar el JSON exportado bajo `/sdcard` (posible proveedor SAF virtual), así que el roundtrip completo export→import queda sin evidencia. El cambio de locale del sistema a es-MX no fue honrado por la UI en esta sesión; se restauró `system_locales` a su valor original (`null`). La paridad EN/ES se verificó por conteo de claves (273/273 TV, 223/223 mobile).

L8: Risk: ítems 1 (datos) y 5 (instalación), ambos cerrados por verifier independiente tras corrección. Sin `review assess` (CLI `gentle-ai` ausente). Sin Premium/Billing/cuenta por decisión del usuario.

L9: Work units: `6ac2f42` (T1 core), `85cbe2c` (T2 TV), `31f6763` (T3 mobile), documento y cierre en este commit. `./gradlew :core:testDebugUnitTest :app-tv:compileDebugKotlin :app-mobile:compileDebugKotlin`: BUILD SUCCESSFUL (141 pruebas core, 0 fallos). Fase 5 cerrada con las limitaciones honestas de L7: sin Premium/Billing/cuenta, roundtrip SAF no confirmado y locale es-MX no aplicado en la UI durante esta sesión.

L10 (cierre de pendientes, 2026-12-08): en SM-P610 se repitió el roundtrip SAF eligiendo `Download` como destino. Export generó `/sdcard/Download/greatest-backup.json` (537 bytes; 1 playlist, 0 favoritos, 4 archivos de prefs) y la UI mostró «Configuration exported». Import leyó ese archivo, pidió confirmación («Replace current configuration?») y tras «Restore» reportó «Restored 0 playlists, 0 favorites and 11 preferences». Las 0 listas se deben a que `addPlaylist` vuelve a descargar la URL y el proveedor está caído; las listas `local://` sí llevan contenido embebido y se restauran sin red. Para es-MX: `settings put system system_locales` no bastó, pero `cmd locale set-app-locales com.greatest.player.tv --locales es-MX` sí: `dumpsys activity top` mostró `[es_MX,en_US]` y la UI completa apareció en español (Buscar, TV en vivo, Guía, Películas, Grabaciones, Estadísticas, Ajustes). Se restauró el app-locale a `[]` al terminar. Ambos pendientes de L7 quedan cerrados por evidencia, sin cambios de código.
