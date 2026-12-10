# TiviMate 5.3.3 — Pantallas y navegación

> Unidad **T2**, spec **S2** (`odd/tasks/tivimate-ui-spec.md:9,19`). Todo se cita relativo a `decoded/`.
> **El APK no se ejecutó.** Las transiciones son INFERIDAS salvo los intent-filters declarados, que son OBSERVADOS.

## 0. Base de evidencia y alcance

| Fuente | Qué aporta | Límite |
|---|---|---|
| `AndroidManifest.xml:46-142` | 27 activities, 11 services, 10 receivers, 2 providers; themes, flags, intent-filters | No enumera fragments ni diálogos internos |
| `smali/ar/tvplayer/tv/` | Solo 2 clases de aplicación (`LibTvPlayerApplication`, `ProtectedTvPlayerApplication`); método nativo de carga de recursos en `ProtectedTvPlayerApplication.smali:20-21` | **No hay `setContentView`, `inflate`, listeners ni fragments de la app para citar** |
| `smali_classes3/androidx/fragment/app/` | Fragments de biblioteca (15 archivos) | No son pantallas propias de TiviMate |
| `res/values-es/strings.xml` | 871 cadenas con texto visible en español | No indica en qué pantalla se muestra cada una |
| `res/layout/` (184 XML) | 92 legibles, 92 con raíz cifrada (p. ej. `APKTOOL_RENAMED_0x7f0e0044.xml:2`) | No se puede vincular un layout cifrado a una activity sin smali |
| `res/values/styles.xml:859,1440-1490` | Themes declarados en el manifiesto | Los nombres de styles están ofuscados |

**Regla aplicada:** cuando una pantalla solo existe como cadena o como nombre de activity, su existencia se marca OBSERVADA pero su contenido/acción se marca INFERIDO. Lo que no se puede determinar se escribe literalmente «No determinado por evidencia estática».

---

## 1. Índice de ventanas detectadas

### 1.1 Activities declaradas (OBSERVADO)

| ID | Clase | Tipo | Propósito (INFERIDO del nombre) | Theme (%L) | Layout vinculado por smali | Entrada declarada | Confianza |
|---|---|---|---|---|---|---|---|
| P01 | `ar.tvplayer.tv.ui.MainActivity` | Activity raíz | Pantalla principal de la app | `0x7f1403f0` (46) | No determinado | `MAIN` + `LAUNCHER` + `LEANBACK_LAUNCHER` (47-51) | OBSERVADO |
| P02 | `ar.tvplayer.tv.reminders.ui.ReminderPopupActivity` | Activity emergente | Aviso de recordatorio | `0x7f1403f1` (63) | No determinado | `ar.tvplayer.tv.action.REMINDER` (64-67) | OBSERVADO |
| P03 | `...settings.ui.general.SelectBackupActivity` | Activity de ajustes | Elegir copia/destino | `0x7f1403ec` (69) | No determinado | Implícita desde ajustes (INFERIDO) | OBSERVADO / INFERIDO |
| P04 | `...settings.ui.general.RestoreBackupActivity` | Activity de ajustes | Restaurar desde archivo | `0x7f1403f1` (70) | No determinado | `VIEW` + `file`/`content` + `text/plain`/`application/octet-stream` (71-78) | OBSERVADO |
| P05 | `...settings.ui.playlists.wizard.PlaylistWizardActivity` | Asistente | Alta de lista IPTV | `0x7f1403ec` (80) | No determinado | Implícita desde «Añadir lista» (INFERIDO) | OBSERVADO / INFERIDO |
| P06 | `...settings.ui.playlists.PlaylistNameActivity` | Activity de entrada | Nombrar lista | `0x7f1403ec` (81) | No determinado | Desde asistente (INFERIDO) | OBSERVADO / INFERIDO |
| P07 | `...settings.ui.playlists.DeletePlaylistActivity` | Confirmación | Borrar lista | `0x7f1403ec` (82) | No determinado | Desde opciones de lista (INFERIDO) | OBSERVADO / INFERIDO |
| P08 | `...settings.ui.tvguide.TvGuideUrlActivity` | Activity de entrada | URL de fuente EPG | `0x7f1403ec` (83) | No determinado | Desde «Fuentes de EPG» (INFERIDO) | OBSERVADO / INFERIDO |
| P09 | `...settings.ui.tvguide.TvGuideSourceNameActivity` | Activity de entrada | Nombre de fuente EPG | `0x7f1403ec` (84) | No determinado | Desde alta de fuente (INFERIDO) | OBSERVADO / INFERIDO |
| P10 | `...settings.ui.tvguide.DeleteTvGuideSourceActivity` | Confirmación | Borrar fuente EPG | `0x7f1403ec` (85) | No determinado | Desde fuentes EPG (INFERIDO) | OBSERVADO / INFERIDO |
| P11 | `...settings.ui.appearance.LogosFolderActivity` | Selector de carpeta | Carpeta de logos | `0x7f1403ec` (86) | No determinado | Desde Apariencia (INFERIDO) | OBSERVADO / INFERIDO |
| P12 | `...settings.ui.other.RecordingsFolderActivity` | Selector de carpeta | Carpeta de grabaciones | `0x7f1403ec` (87) | No determinado | Desde Grabaciones (INFERIDO) | OBSERVADO / INFERIDO |
| P13 | `...settings.ui.groupoptions.ResetPositionsActivity` | Confirmación | Reiniciar posiciones de canales | `0x7f1403ec` (88) | No determinado | Desde opciones de grupo (INFERIDO) | OBSERVADO / INFERIDO |
| P14 | `...settings.ui.commons.ResetWatchTimeActivity` | Confirmación | Reiniciar tiempo de visionado | `0x7f1403ec` (89) | No determinado | Desde ajustes generales (INFERIDO) | OBSERVADO / INFERIDO |
| P15 | `...tvguide.ui.CreateChannelGroupActivity` | Activity de entrada | Crear grupo de canales | `0x7f1403ec` (90) | No determinado | Desde «Gestionar grupos» (INFERIDO) | OBSERVADO / INFERIDO |
| P16 | `...tvguide.ui.CopyChannelsActivity` | Activity de selección | Copiar canales | `0x7f1403ec` (91) | No determinado | Desde opciones de canal/grupo (INFERIDO) | OBSERVADO / INFERIDO |
| P17 | `...unlock.ui.UnlockPremiumActivity` | Activity de compra | Desbloquear Premium | `0x7f1403ec` (92) | No determinado | Desde ajustes/mensaje Premium (INFERIDO) | OBSERVADO / INFERIDO |
| P18 | `com.parse.ui.login.ParseLoginActivity` | Activity de cuenta | Login y registro | `0x7f1403ee` (93-97) | Candidatos `a6.xml`, `0x7f0e0020.xml`, `0x7f0e0022.xml` (sin vínculo smali) | Implícita desde cuenta/Premium (INFERIDO) | OBSERVADO / INFERIDO |
| P19 | `...base.ui.filepicker.FilePickerActivity` | Selector de archivos | Elegir archivo o carpeta local | `0x7f1403ec` (98) | No determinado | Desde listas, logos, grabaciones, backup (INFERIDO) | OBSERVADO / INFERIDO |
| P20 | `...base.ui.filepicker.SmbActivity` | Configuración de red | Acceso SMB | `0x7f1403ec` (99) | No determinado | Desde «Configurar SMB» (INFERIDO) | OBSERVADO / INFERIDO |
| P21 | `...base.ui.UpdateAppActivity` | Activity de actualización | Descargar/instalar nueva versión | `0x7f1403f1` (100) | No determinado | Desde «Buscar actualizaciones» (INFERIDO) | OBSERVADO / INFERIDO |
| P22 | `...base.ui.WebViewActivity` | Activity web | Mostrar URL externa | `0x7f1403f1` (101) | No determinado | Desde enlaces de la app (INFERIDO) | OBSERVADO / INFERIDO |
| P23 | `...base.ui.TermsOfUseActivity` | Activity legal | Términos de uso | `0x7f1403f1` (102) | No determinado | Primer arranque / Premium (INFERIDO) | OBSERVADO / INFERIDO |
| P24 | `ar.tvplayer.core.util.RestartProcessActivity` | Activity de sistema | Reiniciar proceso | `0x7f140188` (112) | No determinado | Tras restaurar o cambiar opciones (INFERIDO) | OBSERVADO / INFERIDO |
| P25 | `com.android.billingclient.api.ProxyBillingActivity` | Diálogo del sistema | Compra (legacy) | `@android:style/Theme.Translucent.NoTitleBar` (136) | No determinado | Desde `UnlockPremiumActivity` (INFERIDO) | OBSERVADO |
| P26 | `com.android.billingclient.api.ProxyBillingActivityV2` | Diálogo del sistema | Compra | `@android:style/Theme.Translucent.NoTitleBar` (137) | No determinado | Desde `UnlockPremiumActivity` (INFERIDO) | OBSERVADO |
| P27 | `com.google.android.gms.common.api.GoogleApiActivity` | Diálogo del sistema | Resolver error GMS | `@android:style/Theme.Translucent.NoTitleBar` (141) | No determinado | Servicios Google (INFERIDO) | OBSERVADO |

### 1.2 Ventanas/diálogos inferidos por cadenas (sin activity propia declarada)

| ID | Ventana | Evidencia de existencia | Confianza |
|---|---|---|---|
| D01 | Confirmar borrado de lista | `res/values-es/strings.xml:483,879` | INFERIDO (par de cadena de confirmación y resultado) |
| D02 | Confirmar borrado de fuente EPG | `res/values-es/strings.xml:487` | INFERIDO |
| D03 | Confirmar borrado de grabación / cancelar grabación | `res/values-es/strings.xml:291,296,321,323` | INFERIDO |
| D04 | Confirmar borrar/eliminar recordatorio | `res/values-es/strings.xml:327` | INFERIDO |
| D05 | Entrada de PIN (introducir, confirmar, nuevo, actual) | `res/values-es/strings.xml:211,341,500-502,587,661` | INFERIDO |
| D06 | Aviso de bloqueo por PIN tras 5 intentos | `res/values-es/strings.xml:587` | INFERIDO |
| D07 | Confirmar restablecer datos / restaurar copia | `res/values-es/strings.xml:670-676` | INFERIDO |
| D08 | Confirmar reinicio de la app | `res/values-es/strings.xml:667-668,389` | INFERIDO |
| D09 | Confirmar restablecer posiciones | `res/values-es/strings.xml:864-866` | INFERIDO |
| D10 | Confirmar restablecer tiempo de visionado | `res/values-es/strings.xml:385-387` | INFERIDO |
| D11 | Confirmar ocultar canal / grupo | `res/values-es/strings.xml:430,433,838,840` | INFERIDO |
| D12 | Selección de listas / grupos / canales | `res/values-es/strings.xml:441,448,855,869-872` | INFERIDO |
| D13 | Selección de dispositivo Premium | `res/values-es/strings.xml:274,235-241` | INFERIDO |
| D14 | Actualizar TiviMate | `res/values-es/strings.xml:890-896` | INFERIDO |
| D15 | Permisos (alarmas, archivos, overlay, instalación desconocida) | `res/values-es/strings.xml:26-27,180,197,895-896,530` | INFERIDO |
| D16 | Selección de pistas de audio/vídeo y subtítulos | `res/values-es/strings.xml:187,227,229,115-121` | INFERIDO |
| D17 | Edición de texto (mensaje + campo) | `res/layout/APKTOOL_RENAMED_0x7f0e012c.xml:2-7` | OBSERVADO (layout), INFERIDO su uso |
| D18 | Selección desplegable (`Spinner`) | `res/layout/APKTOOL_RENAMED_0x7f0e012e.xml:2`, `res/layout/dg.xml:2` | OBSERVADO (layout), INFERIDO su uso |
| D19 | Diálogo Leanback guiado con selector de fecha | `res/layout/APKTOOL_RENAMED_0x7f0e00a8.xml:2-6`, `res/layout/c8.xml:2` | OBSERVADO (layout), INFERIDO su uso |
| D20 | Diálogo guiado con campo de texto | `res/layout/APKTOOL_RENAMED_0x7f0e00a9.xml:2-6` | OBSERVADO (layout), INFERIDO su uso |

**Total documentado: 27 activities + 20 ventanas/diálogos = 47 ventanas.**

---

## 2. Fichas de activities

Para cada activity: **entrada**, **theme**, **layout**, **estructura visual observable**, **textos visibles**, **acciones** y **transiciones**. Cuando no hay smali de la app, la estructura y las acciones se derivan de cadenas y se marcan INFERIDO.

### P01 — `ar.tvplayer.tv.ui.MainActivity`

- **Entrada (OBSERVADO):** `AndroidManifest.xml:46-52`; `exported=true`, `launchMode=singleTop`, `screenOrientation=landscape`, `supportsPictureInPicture=true`, `configChanges=keyboard|keyboardHidden|orientation|screenLayout|uiMode|screenSize|smallestScreenSize`; categorías `LAUNCHER` y `LEANBACK_LAUNCHER`.
- **Theme (OBSERVADO):** `0x7f1403f0` → hereda `0x7f1403eb`, fondo `@android:color/black`, pantalla completa (`res/values/styles.xml:1444-1451,1484-1486`).
- **Layout:** No determinado por evidencia estática.
- **Estructura visual (INFERIDO a partir de cadenas y layouts legibles):** superficie de vídeo (`res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:4-14`: `AspectRatioFrameLayout`, dos `ImageView`, `SubtitleView`, `ProgressBar`, `TextView` y dos `FrameLayout`), sobrecapa de controles (`res/layout/APKTOOL_RENAMED_0x7f0e003d.xml:5-39`: barra inferior con 7 `ImageButton`, barra horizontal desplazable de botones, bloque central de reproducción y panel superior derecho), lista de canales con `RecyclerView` (`res/layout/APKTOOL_RENAMED_0x7f0e003f.xml:2`), barra de búsqueda (`res/layout/APKTOOL_RENAMED_0x7f0e0019.xml:2-16`) y contenedor de ajustes Leanback (`res/layout/ol.xml:2-4`).
- **Textos visibles (OBSERVADO: ID → valor es):** `0x7f130414` «Todos los canales», `fo` «Todas las listas», `0x7f130411` «Guia de TV», `0x7f1301be` «Directo», `0x7f130365` «Guía», `0x7f130366` «Información», `0x7f1300cd` «Favoritos», `0x7f130012` «Buscar…», `0x7f1300eb` «Menú de navegación», `0x7f130358` «Pulsar OK para reproducir un canal», `bl` «Pulsa OK para mostrar el menu», `0x7f1300a9` «Mostrar controles del reproductor» (`res/values-es/strings.xml:17,144,156,204-205,214,245,342,358,365-366,631,805-806`).
- **Acciones (INFERIDO):** reproducir/pausa, cambiar canal, abrir guía, abrir lista de canales, favoritos, búsqueda, grabar, panel informativo, menú contextual, PiP al Home (`res/values-es/strings.xml:99-109,214,248-266,358,376,740`).
- **Transiciones (INFERIDO):** a guía y lista de canales dentro de la propia activity; a búsqueda; a diálogos D01, D11, D12, D16; a P17 (Premium), P21 (actualización), P19/P20 (archivos/SMB), P03/P04 (backup), P23 (términos); a P02 vía alarma; a P25/P26 para compra. El receptor `ReminderAlarmReceiver` y `RecordingAlarmReceiver` son OBSERVADOS (`AndroidManifest.xml:113-114`).

### P02 — `ar.tvplayer.tv.reminders.ui.ReminderPopupActivity`

- **Entrada (OBSERVADO):** acción `ar.tvplayer.tv.action.REMINDER`, categoría `DEFAULT`, `exported=false`, `excludeFromRecents=true`, `taskAffinity=ar.tvplayer.tv.reminders` (`AndroidManifest.xml:63-68`).
- **Theme:** `0x7f1403f1` → fondo transparente y `windowIsTranslucent=true` (`res/values/styles.xml:1487-1490`).
- **Layout:** No determinado por evidencia estática.
- **Estructura visual (INFERIDO):** tarjeta emergente con texto del programa, tiempo restante y acciones; `res/layout/APKTOOL_RENAMED_0x7f0e0009.xml:2` es un `AlertDialogLayout` con `NestedScrollView`, `TextView` e `ImageView` disponible como plantilla de diálogo (sin vínculo).
- **Textos:** `0x7f130225` «En %d minutos», `0x7f130226` «Despertar del modo de suspensión», `0x7f130220` «Tiempo de espera de la ventana emergente, segundos» (`res/values-es/strings.xml:225-226,331`); `0x7f130221` «Recordar», `0x7f1300a0` «Reproducir».
- **Acciones (INFERIDO):** ver canal, posponer, descartar; el valor de «Acción por defecto» (`0x7f13021a`) sugiere una acción configurable.
- **Transición (INFERIDO):** volver al reproductor (P01); disparador real: `ReminderAlarmReceiver` (`AndroidManifest.xml:113`).

### P03 — `SelectBackupActivity`

- **Entrada/flags:** `AndroidManifest.xml:69`; theme `0x7f1403ec` (transparente, fullscreen; `res/values/styles.xml:1452-1464`).
- **Layout:** No determinado por evidencia estática.
- **Estructura (INFERIDO):** lista de ubicaciones (URL/copia local) y acción de respaldo.
- **Textos:** `0x7f130283` «Copia de seguridad», `0x7f130282` «Respaldar datos», `0x7f130284` «Introduce la URL de la copia de seguridad», `0x7f130395` «Seleccionar copia de seguridad local», `0x7f130393` «Selecciona una carpeta para guardar la copia de seguridad», `0x7f130281` «Se ha creado la copia de seguridad de forma satisfactoria» (`res/values-es/strings.xml:281-284,393,395`).
- **Acciones (INFERIDO):** elegir carpeta, introducir URL, iniciar copia; hacia P19 si se selecciona archivo local.

### P04 — `RestoreBackupActivity`

- **Entrada (OBSERVADO):** `VIEW` con esquemas `file`/`content` y MIME `text/plain` / `application/octet-stream`; `exported=true`, `excludeFromRecents=true`, affinity `ar.tvplayer.tv.settings` (`AndroidManifest.xml:70-79`). Es el único activity de la app con intent-filter de apertura de archivos externo.
- **Theme:** `0x7f1403f1` (`res/values/styles.xml:1487-1490`).
- **Layout:** No determinado por evidencia estática.
- **Estructura (INFERIDO):** confirmación de reemplazo y progreso.
- **Textos:** `0x7f13038c` «Tus datos y configuración actual serán reemplazadas», `0x7f13038d` «Restablecer datos?», `0x7f130391` «Restableciendo datos…», `0x7f130140` «Finalizando restauración…», `0x7f1302b3` «Datos restablecidos de forma satisfactoria», `0x7f130519` (error) (`res/values-es/strings.xml:140,474,519,540,670-676`).
- **Transición (INFERIDO):** a P24 (`RestartProcessActivity`, `AndroidManifest.xml:112`) al terminar.

### P05 — `PlaylistWizardActivity`

- **Entrada:** `AndroidManifest.xml:80`; desde «Añadir lista» (`res/values-es/strings.xml:401`) — INFERIDO.
- **Theme:** `0x7f1403ec`. **Layout:** No determinado.
- **Estructura/acciones (INFERIDO):** selección de tipo (`0x7f130351`), URL (`0x7f130353`), pegar (`hb`), archivo local (`0x7f13031f`, `0x7f130396`), EPG opcional (`0x7f13034b`), procesado (`0x7f130350`, `0x7f13034f`) y errores (`0x7f13034c-d`).
- **Transiciones (INFERIDO):** a P06 para nombre; a P08/P09 para EPG; a P19/P20 para archivo o SMB; retorno a P01.

### P06 — `PlaylistNameActivity`

- **Entrada:** `AndroidManifest.xml:81`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f13034e` «Nombre de la lista», `0x7f130190` «Nombre», `0x7f1300b1` «Aceptar», `0x7f13003a` «Cancelar», `0x7f130077` «Habilitar lista de reproducción» (`res/values-es/strings.xml:23,33,166,498,608`).
- **Estructura (OBSERVADO como plantilla, INFERIDO su uso):** `res/layout/APKTOOL_RENAMED_0x7f0e012c.xml:2-7` (`ScrollView` con `@android:id/message` y `@android:id/edit`).

### P07 — `DeletePlaylistActivity`

- **Entrada:** `AndroidManifest.xml:82`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1302bb` «Todos los canales de la lista "%s" dejarán de estar disponibles», `q9` «¿Eliminar lista?», `a1` «Lista de reproducción eliminada», `0x7f13003a` «Cancelar» (`res/values-es/strings.xml:33,482-483,602`).
- **Acción (INFERIDO):** confirmar/cancelar borrado con retorno a P01.

### P08 — `TvGuideUrlActivity`

- **Entrada:** `AndroidManifest.xml:83`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f130510` «URL EPG», `0x7f1302d7` «Ingrese la URL de EPG. El formato XMLTV solo es compatible», `0x7f1302d1` «Ya existe una fuente EPG con la misma URL», `0x7f1302cf` «Introduce la URL» (`res/values-es/strings.xml:46-47,503,505,510-514`).
- **Transición (INFERIDO):** a P09 para nombre de la fuente.

### P09 — `TvGuideSourceNameActivity`

- **Entrada:** `AndroidManifest.xml:84`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1303c3` «Nombre de la fuente», `0x7f1303c4` «Introduce el nombre de la fuente de EPG», `0x7f1302d2` «Fuentes de EPG» (`res/values-es/strings.xml:506,727-728`).

### P10 — `DeleteTvGuideSourceActivity`

- **Entrada:** `AndroidManifest.xml:85`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1302be` «No se actualizará la EPG desde esta fuente», `0x7f1302bf` «¿Borrar fuente de EPG?», `sg` «Borrar fuente», `0x7f13008e` «Borrar» (`res/values-es/strings.xml:86,485-487`).

### P11 — `LogosFolderActivity`

- **Entrada:** `AndroidManifest.xml:86`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f130322` «Carpeta de logos», `0x7f130323` «Introduce la ruta de una carpeta con logos o selecciónala», `0x7f130324` «Selecciona una carpeta con logos», `0x7f1302f8` «Falta de coincidencia en los archivos de logos», `0x7f130296` «Limpiar la caché de los logos», `pp` «Se ha limpiado la caché de los logos» (`res/values-es/strings.xml:295,445-446,548,556-558`).
- **Transición (INFERIDO):** a P19 (`FilePickerActivity`).

### P12 — `RecordingsFolderActivity`

- **Entrada:** `AndroidManifest.xml:87`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f130200` «Carpeta de grabaciones», `0x7f130201` «Ingrese la ruta de una carpeta con grabaciones o selecciónela», `0x7f13020f` «Selecciona una carpeta para guardar las grabaciones», `0x7f1301ff` «Error al cambiar la carpeta de grabaciones» (`res/values-es/strings.xml:287,293,299,314`).
- **Transición (INFERIDO):** a P19.

### P13 — `ResetPositionsActivity`

- **Entrada:** `AndroidManifest.xml:88`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f13044c` «Restablecer posiciones», `0x7f13044d` «Perderás las posiciones personalizadas de los canales para el grupo actual», `0x7f13044e` «¿Restablecer posiciones?» (`res/values-es/strings.xml:864-866`).

### P14 — `ResetWatchTimeActivity`

- **Entrada:** `AndroidManifest.xml:89`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f130385` «Reiniciar el tiempo de visionado», `0x7f130386` «Perderás las estadísticas de tiempo de reproducción para todos los canales», `0x7f130387` «¿Desea reiniciar el tiempo de visionado?» (`res/values-es/strings.xml:385-387`).

### P15 — `CreateChannelGroupActivity`

- **Entrada:** `AndroidManifest.xml:90`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f130421` «Crear grupo», `0x7f13042b` «Nombre del grupo», `0x7f13042a` «El grupo fue creado», `0x7f1303aa` «Mostrar la categoría de "Favoritos"» como contexto (`res/values-es/strings.xml:701,821,830-832`).
- **Estructura (INFERIDO):** entrada de texto + confirmación.

### P16 — `CopyChannelsActivity`

- **Entrada:** `AndroidManifest.xml:91`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1302b0` «Copiar canales», `0x7f13028f` «Se copian los canales», `0x7f13013c` «Mover», `0x7f130420` «OK: alternar selección, Izquierda: opciones de selección, Derecha: copiar / mover», `0x7f130449` «OK: seleccionar, Up/Down: mover canal», `0x7f130448` «Debe haber dos o mas canales», `0x7f130452` «Seleccionar grupos» (`res/values-es/strings.xml:151,417-418,440,448,452,818,861`).
- **Estructura (INFERIDO):** dos listas (`RecyclerView` disponible en `res/layout/APKTOOL_RENAMED_0x7f0e003f.xml:2`) con selección múltiple.

### P17 — `UnlockPremiumActivity`

- **Entrada:** `AndroidManifest.xml:92`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos (OBSERVADO):** `0x7f130463` «Desbloquear Premium», `0x7f1301d8` «Premium», `0x7f1301df` «¡Felicidades!», `0x7f1301e0` «Todas las funciones Premium están disponibles», `0x7f1301e1` benefits (multi-listas, favoritos, VOD, intervalos EPG, transparencias, orden manual, último canal, AFR…), `0x7f1301db` «Activación», `0x7f1301d9-1da` dispositivos, `0x7f1301f0` planes, `0x7f1301ea-1ec` pago Google Play, `0x7f1301e7` cancelar suscripción, `0x7f1301e9` «Es necesario crear una cuenta de TiviMate para continuar» (`res/values-es/strings.xml:230-243,267-269,270,277,283-284,887`).
- **Acciones (INFERIDO):** activar dispositivo existente/nuevo, comprar, introducir nombre de dispositivo, seleccionar dispositivo (`c9` «Seleccionar dispositivo», `res/values-es/strings.xml:274`), continuar a P18 si no hay cuenta.
- **Transición (INFERIDO):** a P25/P26 para compra; a P18 para cuenta; a P23 para términos.

### P18 — `ParseLoginActivity`

- **Entrada/flags (OBSERVADO):** `AndroidManifest.xml:93-97`; `windowSoftInputMode=adjustResize`; metadata `PARSE_LOGIN_ENABLED=true`, `PARSE_LOGIN_EMAIL_AS_USERNAME=true`, `PARSE_SIGNUP_NAME_FIELD_ENABLED=false`.
- **Theme:** `0x7f1403ee` → translúcido, hereda `vi` (`res/values/styles.xml:1440-1443,1466-1468`).
- **Layout (INFERIDO, sin vínculo smali):** `res/layout/APKTOOL_RENAMED_0x7f0e0020.xml:2-12` (usuario `0x7f130075`, contraseña `0x7f13006e`, botones «Iniciar sesión» `0x7f13006a` y «Registro» `0x7f13006d`, «Contraseña olvidada» `0x7f130049`, `WebView` oculto); `res/layout/a6.xml:4-10` (registro con usuario, contraseña, repetir contraseña `0x7f130043`, correo `0x7f130045`, nombre `0x7f130064`, botón «Crear cuenta» `0x7f130044`); `res/layout/APKTOOL_RENAMED_0x7f0e0022.xml:4-6` (recuperación con mensaje `0x7f13004f`, correo `0x7f13004d`, botón «Enviar» `0x7f130051`).
- **Transiciones (INFERIDO):** login → P01 o P17; registro → login; olvidar contraseña → recuperación; «Volver al Login» (`0x7f130050`).

### P19 — `FilePickerActivity`

- **Entrada:** `AndroidManifest.xml:98`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1300d5` «Selector de archivos», `0x7f1300d6` «Selector de archivos no encontrado», `0x7f1300d7` «El acceso al sistema de archivos puede estar restringido. Por favor usa el selector de archivos.», `0x7f1300cf` «Sin archivos», `0x7f1300d0` «Sin carpetas», `0x7f13031f`, `0x7f130396`, `0x7f130392` (`res/values-es/strings.xml:131-139,555,681,696`).
- **Estructura (INFERIDO):** explorador jerárquico con lista de carpetas y archivos.
- **Transiciones:** hacia P03, P05, P11, P12 (INFERIDO); sistema de archivos / `OPEN_DOCUMENT` declarado en `AndroidManifest.xml:23-29` (OBSERVADO).

### P20 — `SmbActivity`

- **Entrada:** `AndroidManifest.xml:99`; theme `0x7f1403ec`; **layout:** no determinado.
- **Textos:** `0x7f1300d2` «Configurar SMB», `0x7f1300d3` «SMB», `0x7f13023e` «Numero de serie», `0x7f13023f` «Dirección del servidor», `0x7f130240` «Nombre del servidor», `0x7f13010c` «Desconectar» (`res/values-es/strings.xml:134-135,149,357-359`).
- **Evidencia de red:** `smali_classes3/com/hierynomus/smbj/session/`, `smali_classes3/com/rapid7/client/dcerpc/`.

### P21 — `UpdateAppActivity`

- **Entrada:** `AndroidManifest.xml:100`; theme `0x7f1403f1` (transparente); **layout:** no determinado.
- **Textos:** `0x7f130466` «La nueva versión %s está disponible», `0x7f130467` «¿Actualizar TiviMate?», `0x7f130468` «Descargando la nueva versión…», `0x7f130469-46a` fallos, `0x7f13046b-46c` orígenes desconocidos, `0x7f13046d` «Usar de todos modos», `0x7f1300d9` «Finalizando actualización…», `n2` «No hay una versión más reciente.» (`res/values-es/strings.xml:141,576,889-897`).
- **Evidencia de instalación:** FileProvider con `<cache-path name="apk" path="apk">` (`res/xml/file_paths.xml:4`).

### P22 — `WebViewActivity`

- **Entrada:** `AndroidManifest.xml:101`; theme `0x7f1403f1`; **layout:** no determinado (existe un `WebView` en `res/layout/APKTOOL_RENAMED_0x7f0e0020.xml:11` y `a6.xml:10`, sin vínculo).
- **Textos:** `0x7f13035b` «Política de privacidad», `0x7f1303d1` «Condiciones de uso», `0x7f130086` «Abrir en teléfono» (`res/values-es/strings.xml:86,621,741`).

### P23 — `TermsOfUseActivity`

- **Entrada:** `AndroidManifest.xml:102`; theme `0x7f1403f1`; **layout:** no determinado.
- **Texto (OBSERVADO):** `0x7f13040d` «Estos Términos de uso (Términos) constituyen un acuerdo legal entre usted y Armobsoft FZE» (texto completo en `res/values-es/strings.xml:798`), `0x7f13040e` «Términos de uso», `0x7f13040c` «Al pulsar Aceptar, usted confirma que ha leído y acepta estos Términos.»
- **Acción (INFERIDO):** aceptar → P01/P17; rechazar → salir (`0x7f13008a` «Rechazar y salir», `res/values-es/strings.xml:83`).

### P24 — `RestartProcessActivity`

- **Entrada (OBSERVADO):** `AndroidManifest.xml:112`, `process=":ar.tvplayer.phoenix"`, theme `0x7f140188` (`Theme.NoTitleBar`, `res/values/styles.xml:859`).
- **Layout:** No determinado. **Textos:** `0x7f130389` «¿Reiniciar aplicación?», `0x7f130273` «Es necesario reiniciar la aplicación para aplicar los cambios» (`res/values-es/strings.xml:273,667`). Sin UI visible deducible: **No determinado por evidencia estática**.

### P25 / P26 — `ProxyBillingActivity`, `ProxyBillingActivityV2`

- **Entrada (OBSERVADO):** `AndroidManifest.xml:136-137`; `exported=false`, `configChanges` completo, tema translúcido del sistema. No tienen layout propio en `res/layout/`; son diálogos de `BillingClient` 9.1.0 (`AndroidManifest.xml:135`). Su activación desde P17 es INFERIDA.

### P27 — `GoogleApiActivity`

- **Entrada (OBSERVADO):** `AndroidManifest.xml:141`, `exported=false`, tema translúcido. Diálogo del sistema para resolver errores de Servicios de Google Play; textos asociados `0x7f130078-085` (`res/values-es/strings.xml:67-80`).

---

## 3. Diálogos y ventanas auxiliares (detalle)

| ID | Estructura visual (OBSERVADO cuando hay layout; INFERIDO si no) | Textos visibles (ID → es) | Acciones (INFERIDO) |
|---|---|---|---|
| D01 | Plantilla `AlertDialogLayout` con `NestedScrollView` + `TextView`: `res/layout/APKTOOL_RENAMED_0x7f0e0009.xml:2` | `q9` «¿Eliminar lista?», `0x7f13008b` «Por defecto», `0x7f13003a` «Cancelar» | Confirmar / cancelar |
| D02 | Sin layout vinculado | `0x7f1302bf` «¿Borrar fuente de EPG?», `0x7f1302be` «No se actualizará la EPG desde esta fuente» | Confirmar / cancelar |
| D03 | Sin layout vinculado | `0x7f1301f9` «¿Cancelar la grabación?», `0x7f1301fd` «¿Borrar la grabación?», `0x7f130216` «¿Parar de grabar?», `0x7f130218` «¿Actualizar grabación?» | Confirmar / cancelar |
| D04 | Sin layout vinculado | `0x7f13021c` «¿Eliminar recordatorio?», `0x7f13021b` «Eliminar recordatorio», `0x7f130224` «Recordatorio eliminado» | Confirmar / cancelar |
| D05 | `res/layout/APKTOOL_RENAMED_0x7f0e012c.xml:2-7` (`ScrollView`, `TextView` mensaje, `EditText`) como plantilla | `0x7f1302cc` «Introducir PIN actual», `0x7f1302cd` «Introducir nuevo PIN», `0x7f1302ce` «Introducir PIN», `dt` «Confirmar PIN», `0x7f130211` «Pulsa OK para introducir un PIN» | Aceptar / cancelar; validación y bloqueo |
| D06 | Sin layout vinculado | `0x7f13033d` «Has introducido un PIN incorrecto cinco veces. Vuelve a probar en %d segundos.» | Esperar |
| D07 | Sin layout vinculado | `0x7f13038c-38d` texto de reemplazo, `0x7f130392` selección de archivo | Restaurar / cancelar → P24 |
| D08 | Sin layout vinculado | `0x7f130389` «¿Reiniciar aplicación?», `0x7f130388` «Reiniciar» | Reiniciar / cancelar → P24 |
| D09 | Sin layout vinculado | `0x7f13044e` «¿Restablecer posiciones?», `0x7f13044d` aviso | Confirmar → P13 |
| D10 | Sin layout vinculado | `0x7f130387` «¿Desea reiniciar el tiempo de visionado?», `0x7f130386` aviso | Confirmar → P14 |
| D11 | Sin layout vinculado | `0x7f130430` «¿Desea ocultar el canal?», `0x7f130433` «¿Desea ocultar el grupo?» | Ocultar / cancelar |
| D12 | `VerticalGridView` de Leanback (`res/layout/APKTOOL_RENAMED_0x7f0e00aa.xml:2`, `l0.xml:2`) como plantilla | `0x7f130442` «Selección de listas», `0x7f130443` texto de selección, `0x7f130452` «Seleccionar grupos», `0x7f130451` «Seleccionar canales», `0x7f13023d` «Seleccionar todo», `0x7f130464` «deseleccionar todo» | Marcar/desmarcar, guardar |
| D13 | Sin layout vinculado | `0x7f1301d9-1de` dispositivos y límite de 5, `c9` «Seleccionar dispositivo», `0x7f1301e2-1e3` errores de nombre | Seleccionar / activar → P17 |
| D14 | Sin layout vinculado | `0x7f130466-46d` | Descargar e instalar → P21 |
| D15 | Sin layout vinculado | `0x7f13001e`, `0x7f13001f`, `0x7f130197`, `0x7f13019f`, `0x7f13046b-46c`, `0x7f1302e7` | Conceder permiso / abrir ajustes |
| D16 | Sin layout vinculado | `0x7f1301ad` «Pistas de audio», `0x7f1301d5` «Pistas de video», `0x7f1300c0` «Automático», `0x7f1300c1` «Ninguna», `e4` «Subtítulos cerrados» | Seleccionar pista / desactivar |
| D17 | `res/layout/APKTOOL_RENAMED_0x7f0e012c.xml:2-7` | Contenido dinámico (`@android:id/message`, `@android:id/edit`) | Escribir / aceptar |
| D18 | `res/layout/APKTOOL_RENAMED_0x7f0e012e.xml:2` (`FrameLayout` + `Spinner`), `res/layout/dg.xml:2` (`Spinner`) | Etiquetas dinámicas | Elegir opción |
| D19 | `res/layout/APKTOOL_RENAMED_0x7f0e00a8.xml:2-6` (`GuidedActionItemContainer` + `DatePicker`), contenedor `res/layout/c8.xml:2` (`GuidedStepRootLayout`) | «Fecha de inicio» `0x7f130210`, «Hora de inicio» `0x7f130213` | Elegir fecha/hora |
| D20 | `res/layout/APKTOOL_RENAMED_0x7f0e00a9.xml:2-6` (`GuidedActionEditText`, `CheckableImageView`) | Entrada de texto dinámica | Escribir / confirmar |

---

## 4. Fragments

- **OBSERVADO:** `smali_classes3/androidx/fragment/app/` contiene 15 clases de biblioteca (`Fragment`, `FragmentContainerView`, `FragmentManager`, etc.); `smali_classes3/androidx/leanback/app/` contiene fragments de Leanback; `res/layout/APKTOOL_RENAMED_0x7f0e00a6.xml:2` usa `GuidanceStylingRelativeLayout` y `0x7f0e00a7.xml:2` usa `GuidedActionsRelativeLayout`, containers típicos de `GuidedStepFragment`.
- **No determinado por evidencia estática:** los fragments propios de TiviMate bajo `ar/tvplayer/tv/**/ui`. No aparece ninguno en `smali*/`; el dex de la app está fuera del conjunto smali (`assets/assets.dat`, `ProtectedTvPlayerApplication.smali:20-21`). Por tanto no se puede enumerar su nombre, layout inflado ni transacciones `FragmentManager`.

---

## 5. Diagrama de navegación (INFERIDO)

```mermaid
flowchart TD
    BOOT([Lanzador LEANBACK / LAUNCHER]) --> P01[MainActivity]
    ALARM[ReminderAlarmReceiver / RecordingAlarmReceiver] --> P02[ReminderPopupActivity]
    P02 --> P01
    P01 --> GUIDE[Guía de TV / EPG - dentro de P01]
    P01 --> LISTA[Lista de canales - dentro de P01]
    P01 --> SEARCH[Búsqueda - dentro de P01]
    P01 --> PLAYER[Reproductor y controles - dentro de P01]
    P01 --> D01[D01 Borrar lista]
    P01 --> D11[D11 Ocultar canal/grupo]
    P01 --> D12[D12 Selección múltiple]
    P01 --> D16[D16 Pistas y subtítulos]
    P01 --> P05[PlaylistWizard]
    P05 --> P06[PlaylistName]
    P05 --> P08[TvGuideUrl]
    P08 --> P09[TvGuideSourceName]
    P05 --> P19[FilePicker]
    P05 --> P20[Smb]
    P01 --> P17[UnlockPremium]
    P17 --> D13[D13 Seleccionar dispositivo]
    P17 --> P18[ParseLogin]
    P17 --> P25[P25/P26 Billing]
    P18 --> P23[TermsOfUse]
    P01 --> P03[SelectBackup]
    P03 --> P19
    P03 --> P04[RestoreBackup]
    P04 --> D07[D07 Restablecer datos]
    D07 --> P24[RestartProcess]
    P01 --> P21[UpdateApp]
    P21 --> D14[D14 Confirmar actualización]
    P01 --> P11[LogosFolder]
    P01 --> P12[RecordingsFolder]
    P11 --> P19
    P12 --> P19
    P01 --> P15[CreateChannelGroup]
    P01 --> P16[CopyChannels]
    P16 --> D12
    P01 --> P13[ResetPositions]
    P01 --> P14[ResetWatchTime]
    P13 --> D09
    P14 --> D10
    P01 --> P07[DeletePlaylist]
    P07 --> D01
    P01 --> P10[DeleteTvGuideSource]
    P10 --> D02
    P01 --> P22[WebView]
```

Todas las flechas salvo `BOOT → P01` y `ALARM → P02` son INFERIDAS: no hay smali de la app que las confirme.

---

## 6. Catálogo de layouts legibles con relevancia de pantalla

Los 92 restantes son plantillas de AppCompat/Leanback/Preference. Se listan los que permiten inferir estructura:

| Recurso | Raíz / vista principal | Estructura (OBSERVADO) | Textos asociados (ID → es) |
|---|---|---|---|
| `res/layout/APKTOOL_RENAMED_0x7f0e0019.xml:2-16` | `LinearLayout` | `TextView`, `ImageView` de búsqueda, `SearchView$SearchAutoComplete`, botones borrar/enviar/voz | `0x7f130015` Buscar, `0x7f130013` Borrar consulta, `md` Enviar consulta, `t1` Búsqueda por voz |
| `res/layout/lb_search_bar.xml:2` | `merge` | `SpeechOrbView`, `SearchEditText`, `requestFocus` | `lb_search_bar_hint` «Haz una búsqueda» |
| `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:4-14` | `merge` → `AspectRatioFrameLayout` | Fondo negro, 2 `ImageView`, `SubtitleView`, `ProgressBar` indeterminate, `TextView`, 2 `FrameLayout` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e003d.xml:5-39` | `merge` | Barra inferior con 7 `ImageButton`, `HorizontalScrollView` de botones, grupo central de 5 botones, panel superior | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e003f.xml:2`, `...0133.xml:2` | `RecyclerView` | Lista desplazable | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00a6.xml:2` | `FrameLayout` | `GuidanceStylingRelativeLayout`, `ImageView`, `TextView` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00a7.xml:2`, `...00aa.xml:2`, `l0.xml:2` | `RelativeLayout` / `VerticalGridView` | `GuidedActionsRelativeLayout`, `VerticalGridView` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00a8.xml:2-6` | `GuidedActionItemContainer` | `ImageView`, `TextView`, `DatePicker` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00a9.xml:2-6` | `GuidedActionItemContainer` | `CheckableImageView`, `GuidedActionEditText` | — |
| `res/layout/c8.xml:2` | `GuidedStepRootLayout` | `NonOverlappingFrameLayout`, `NonOverlappingLinearLayout` | — |
| `res/layout/ol.xml:2-4` | `LeanbackSettingsRootView` | Panel lateral `OutlineOnlyWithChildrenFrameLayout` alineado al final | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00dc.xml:2`, `...0135.xml:2`, `o4.xml:2` | `LinearLayout` | `ImageView`, `TextView`, `SeekBar` (preferencia numérica) | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e012e.xml:2`, `dg.xml:2` | `FrameLayout` / `LinearLayout` | `Spinner` + `include` (preferencia de lista) | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e00d5.xml:2`, `um.xml:2` | `LinearLayout` | `CheckBox`/`RadioButton` + `TextView` + `Space` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e0137.xml`, `...0138.xml`, `ga.xml` | `Switch` / `SwitchCompat` | Interruptor de preferencia | `on`/`off` → Activado/Desactivado |
| `res/layout/APKTOOL_RENAMED_0x7f0e012c.xml:2-7` | `ScrollView` | `TextView` mensaje + `EditText` | contenido dinámico |
| `res/layout/a6.xml:4-10` | `LinearLayout` | 5 `EditText` + `Button` + `WebView` oculto | `0x7f130075` usuario, `0x7f13006e` contraseña, `0x7f130043` repetir, `0x7f130045` correo, `0x7f130064` nombre, `0x7f130044` Crear cuenta |
| `res/layout/APKTOOL_RENAMED_0x7f0e0020.xml:4-11` | `LinearLayout` | 2 `EditText`, 2 `Button`, botón «Contraseña olvidada», `WebView` oculto | `0x7f130075`, `0x7f13006e`, `0x7f13006a`, `0x7f13006d`, `0x7f130049` |
| `res/layout/APKTOOL_RENAMED_0x7f0e0022.xml:4-6` | `LinearLayout` | `TextView`, `EditText`, `Button` | `0x7f13004f`, `0x7f13004d`, `0x7f130051` |
| `res/layout/APKTOOL_RENAMED_0x7f0e0129.xml:2` | `LinearLayout` | `FrameLayout`, `PreferenceImageView`, `RelativeLayout`, `TextView` | — |
| `res/layout/dg.xml:2` | `LinearLayout` | `Spinner`, `FrameLayout`, `PreferenceImageView`, `TextView` | — |
| `res/layout/APKTOOL_RENAMED_0x7f0e0019.xml:9` | `view` (`SearchAutoComplete`) | Autocompletado con `dropDownAnchor` y `imeOptions=actionSearch` | — |

---

## 7. Lagunas

1. **No determinado por evidencia estática:** pertenencia de cada uno de los 92 layouts cifrados a una activity o fragment concreto, y su jerarquía completa.
2. **No determinado por evidencia estática:** fragments propios de la app; ningún `ar/tvplayer/tv/**/ui/*Fragment.smali` existe en el decode.
3. **No determinado por evidencia estática:** `setContentView`/`inflate` de cada pantalla; no hay smali de la app, por lo que las columnas «Layout vinculado por smali» son todas «No determinado» salvo los candidatos de P18.
4. **No determinado por evidencia estática:** orden de menús, atajos reales por tecla y efeitos visuales en runtime.
5. **INFERIDO:** todos los propósitos deducidos del nombre de clase; las cadenas y banderas citadas son OBSERVADAS y no prueban por sí solas el comportamiento.
