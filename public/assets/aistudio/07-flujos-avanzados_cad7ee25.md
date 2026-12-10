# 07 — Flujos avanzados (TiviMate 5.3.3)

Unidad T4 de la especificación ODD (`odd/tasks/tivimate-ui-spec.md`, S2). Describe, desde **código estático**, los flujos funcionales principales declarados en el manifiesto y soportados por cadenas y smali.

## Convenciones

- **OBSERVADO**: dato literal del artefacto decodificado. Rutas relativas a `decoded/`; `AndroidManifest.xml:80` significa línea 80 de ese archivo; `values-es:603` significa línea 603 de `res/values-es/strings.xml`.
- **INFERIDO**: secuencia o resultado deducido; **el APK no se ejecutó**, por lo que ningún paso se describe como comportamiento observado en runtime.
- Las clases de UI están ofuscadas/protegidas (ver doc 06 §1), así que los pasos internos se reconstruyen de manifiesto + cadenas + referencias smali, no de decompilación de cada actividad.
- Por brevedad, `0x7f130xxx` significa el recurso `APKTOOL_RENAMED_0x7f130xxx` tal como aparece en `res/values-es/strings.xml`.

---

## F1. Asistente de listas (PlaylistWizardActivity / PlaylistNameActivity / DeletePlaylistActivity)

**Disparador (OBSERVADO)**: tres actividades declaradas en `AndroidManifest.xml:80-82`, sin `exported`, tema `@style/APKTOOL_RENAMED_0x7f1403ec`. La entrada visible es "Añadir lista" (`cr`, `values-es:401`) o "Seleccionar lista local" (`APKTOOL_RENAMED_0x7f130396`, `values-es:681`).

**Pasos (INFERIDOS)**:

1. El usuario elige tipo de lista: "Tipo de lista" (`0x7f130351`, `values-es:611`); tipos observados en cadenas: **M3U** (`0x7f13032c`, 570), **Xtream Codes** (`0x7f130402`, 790), **Portal Stalker** (`0x7f1303c5`, 729), **Flussonic** (`0x7f1302de`, 521).
2. Introduce la URL ("URL de la lista", `0x7f130353`, 613), la pega desde el portapapeles (`hb`, 584) o selecciona un archivo local `*.m3u`/`*.m3u8` (`0x7f13031f`, 555).
3. Para portales introduce parámetros: "Parámetros Xtream Codes" / "Parámetros del portal Stalker" / "Ruta de la carpeta" / dirección del servidor / nombre del servidor / número de serie (`values-es:791, 730, 522, 357-358, 356`).
4. Etapa opcional de EPG: "Ingrese la URL de EPG para la lista de reproducción … Solo XMLTV" (`0x7f13034b`, 603-604).
5. `PlaylistNameActivity` pide "Nombre de la lista" (`0x7f13034e`, 608); se muestra "Procesando…" (610) → "Actualizando lista…" (612).
6. `DeletePlaylistActivity` gestiona "Borrar lista" / "¿Eliminar lista?" / advertencia de que los canales dejarán de estar disponibles (`values-es:482-484`).

**Clases participantes (OBSERVADO)**: `ar.tvplayer.tv.settings.ui.playlists.wizard.PlaylistWizardActivity`, `.playlists.PlaylistNameActivity`, `.playlists.DeletePlaylistActivity` (`AndroidManifest.xml:80-82`). INFERIDO: el procesamiento real reside en clases ofuscadas del paquete `ar.tvplayer.core.data.network.parse` (referenciadas desde `smali_classes3/ᵛˉʾ.smali:3438`, `ˑᵸˉᵳ.smali:64`).

**Resultado esperado (INFERIDO; con texto observable)**: "La lista se ha procesado correctamente" (`0x7f13034f`, 609) o "Error procesando la lista … comprueba tu conexión a internet" (`0x7f13034d`, 606-607); "Lista de reproducción eliminada" (`a1`, 602).

---

## F2. Fuentes de guía (TvGuideUrlActivity / TvGuideSourceNameActivity / DeleteTvGuideSourceActivity)

**Disparador (OBSERVADO)**: actividades en `AndroidManifest.xml:83-85`; entrada "Añadir fuente" (`0x7f13026c`, 402) y sección "Fuentes de EPG" (`0x7f1302d2`, 506).

**Pasos (INFERIDOS)**:

1. `TvGuideUrlActivity` solicita "Introduce la URL" (`0x7f1302cf`, 503) / "URL EPG" (`0x7f1302d6`, 510). El resumen exige **formato XMLTV** y advierte que debe asignarse como fuente principal o adicional (`0x7f1302d7`, 511-514).
2. Validación observada por cadena: "Ya existe una fuente EPG con la misma URL" (`0x7f1302d1`, 505).
3. `TvGuideSourceNameActivity`: "Nombre de la fuente" / "Introduce el nombre de la fuente de EPG" (`values-es:727-728`).
4. Asignación: "Asignar EPG" (`0x7f130416`, 807); "Fuentes asignadas" / "Fuentes no asignadas" (`411, 757`); si no está vinculada se muestra `bp` ("no está vinculada a ninguna lista … asignarlas como principal o adicional", 725-726).
5. Ajustes asociados: "Prioridad de fuentes EPG" (508), "Cambiar la prioridad de las fuentes" (433), "Desplazamiento de tiempo EPG, h: min" (509), "Intervalo de actualización, horas" (767), "Actualizar al abrir la app" (768), "Últimos días para mantener EPG" (582), "Limpiar EPG" (444).
6. "Escaneo completo" (`0x7f130427`, 825): el texto observado indica que **por defecto se hace un escaneo parcial** para extraer canales y que el escaneo completo es más lento (`np`, 826-829).
7. `DeleteTvGuideSourceActivity`: "Borrar fuente" (`sg`, 485) → "¿Borrar fuente de EPG?" (`0x7f1302bf`, 487) → "No se actualizará la EPG desde esta fuente" (`0x7f1302be`, 486).

**Clases (OBSERVADO)**: las tres del manifest; `ar.tvplayer.tv.tvguide.ui.CreateChannelGroupActivity` interviene en la edición de grupos derivada.

**Resultado esperado (INFERIDO)**: nueva fuente disponible y lista de canales extraída del XMLTV; mensajes observados de éxito/error: `0x7f1303e9` "Se actualizó correctamente la EPG para %d canales en %s" (766) y `0x7f1303e8` "No se pudo actualizar la EPG …" (765).

---

## F3. Copia de canales y creación de grupos

**Disparador (OBSERVADO)**: `ar.tvplayer.tv.tvguide.ui.CopyChannelsActivity` y `.CreateChannelGroupActivity` (`AndroidManifest.xml:90-91`). Entradas: "Copiar canales" (`0x7f1302b0`, 471), "Crear grupo" (`0x7f130421`, 819), "Re-ordenar canales/grupos/listas" (`values-es:659-661`).

**Pasos (INFERIDOS)**:

1. Desde "Opciones de grupo" (`0x7f13042c`, 833) o "Opciones de canal" (`0x7f13041c`, 813) se elige copiar; la UI muestra la ayuda `&lt;b>OK&lt;/b>: alternar selección, &lt;b>Izquierda&lt;/b>: opciones de selección, &lt;b>Derecha&lt;/b>: copiar / mover` (`0x7f130420`, 818).
2. `CopyChannelsActivity` presenta "Seleccionar canales" / "Seleccionar grupos" (`0x7f130451`, `0x7f130452`, 869-870); requisito observado "Debe haber dos o mas canales" (`0x7f130448`, 860).
3. Durante la operación: "Se copian los canales" (`0x7f13028f`, 438) / "Los canales se mueven" (`f4`, 440).
4. `CreateChannelGroupActivity` pide "Nombre del grupo" (`0x7f13042b`, 832); confirmación "El grupo fue creado" (`0x7f13042a`, 831).
5. Gestión posterior: "Gestionar grupos" (`0x7f13032d`, 571), "Gestionar visibilidad" (`0x7f130437`, 844), "Gestionar Bloqueo" (`0x7f130435`, 842), "Gestionar Favoritos" (`0x7f130436`, 843). La ayuda `0x7f130438` (845) describe OK = cambiar estado, Izquierda = restablecer todos, Derecha = guardar todos.
6. Reordenación/reseteo: "Re-ordenar canales" (659), "Restablecer posiciones" / "Perderás las posiciones personalizadas …" / "¿Restablecer posiciones?" (`0x7f13044c`-`0x7f13044e`, 864-866), gestionado por `ar.tvplayer.tv.settings.ui.groupoptions.ResetPositionsActivity` (`AndroidManifest.xml:88`).

**Resultado esperado (INFERIDO)**: canales duplicados/movidos al grupo destino y grupo persistido; textos de confirmación observados en 438/831/440.

---

## F4. Selección de carpetas (logos, grabaciones, backup)

**Disparador (OBSERVADO)**: `LogosFolderActivity` (`AndroidManifest.xml:86`), `RecordingsFolderActivity` (87), `SelectBackupActivity` (69).

**Pasos (INFERIDOS)**:

1. La opción muestra una ruta editable y un botón de selección:
   - Logos: "Carpeta de logos" / "Introduce la ruta de una carpeta con logos o selecciónala" / "Selecciona una carpeta con logos" (`values-es:558-560`).
   - Grabaciones: "Carpeta de grabaciones" / "Ingrese la ruta de una carpeta con grabaciones o selecciónela" / "Selecciona una carpeta para guardar las grabaciones" (`values-es:299-300, 314`).
   - Backup: "Selecciona una carpeta para guardar la copia de seguridad" (`0x7f130393`, 678).
2. Si el acceso directo al sistema de archivos está restringido, se muestra "El acceso al sistema de archivos puede estar restringido. Por favor usa el selector de archivos." (`0x7f1300d7`, 139) y se delega en `FilePickerActivity`; si no hay selector: "Selector de archivos no encontrado" (`0x7f1300d6`, 138).
3. Validación de estado: "Sin carpetas" (`0x7f1300d0`, 132), "Sin archivos" (`0x7f1300cf`, 131).
4. Error observado: "Error al cambiar la carpeta de grabaciones" (`0x7f1301ff`, 298).

**Clases (OBSERVADO)**: las tres actividades anteriores + `ar.tvplayer.tv.base.ui.filepicker.FilePickerActivity` (`AndroidManifest.xml:98`) + `androidx.core.content.FileProvider` con autoridad `ar.tvplayer.tv.fileprovider` y `res/xml/file_paths.xml` (`AndroidManifest.xml:54-56`), que expone `root-path name="root" path="."` y `cache-path name="apk" path="apk"`.

**Resultado esperado (INFERIDO)**: la ruta queda configurada y se usa como origen/destino del módulo correspondiente.

---

## F5. Copia de seguridad y restauración

**Disparador (OBSERVADO)**:
- `SelectBackupActivity` (`AndroidManifest.xml:69`).
- `RestoreBackupActivity` (`AndroidManifest.xml:70-79`) es `exported=true`, `excludeFromRecents=true`, `taskAffinity=ar.tvplayer.tv.settings`, con *intent-filter*: `android.intent.action.VIEW`, categoría `DEFAULT`, esquemas `file` y `content`, MIME `text/plain` y `application/octet-stream`.

**Pasos (INFERIDOS)**:

1. Desde "Copia de seguridad" (`0x7f130283`, 426) / "Respaldar datos" (`0x7f130282`, 425) se ofrece URL remota o copia local: "Introduce la URL de la copia de seguridad p. ej. en Dropbox o Google Drive o selecciona una copia de seguridad local" (`0x7f130284`, 427).
2. Selección de archivo: "Seleccionar copia de seguridad local" (`0x7f130395`, 680), "Selecciona el archivo de seguridad del que cargar los datos" (`0x7f130392`, 677). Alternativa observada: "Puedes restaurar una copia de seguridad abriéndola en un gestor de archivos" (`0x7f1300d1`, 133) — esto explica el intent-filter `VIEW` de `RestoreBackupActivity`.
3. Confirmación: "Tus datos y configuración actual serán reemplazadas con los datos y opciones de la copia de seguridad. La aplicación se reiniciará para terminar el proceso de restablecimiento." / "Restablecer datos?" (`values-es:670-672`).
4. Ejecución: "Creando copia de seguridad" / "Finalizando restauración…" / "Restableciendo datos…" (`values-es:473, 140, 676`).
5. Reinicio: `ar.tvplayer.core.util.RestartProcessActivity` con `android:process=":ar.tvplayer.phoenix"` (`AndroidManifest.xml:112`).

**Resultado esperado (INFERIDO)**: "Se ha creado la copia de seguridad de forma satisfactoria" (`0x7f130281`, 424), "Datos restablecidos de forma satisfactoria" (`0x7f1302b3`, 474), o errores `hl` / `0x7f1302dc` ("Error creando la copia" / "Error restableciendo datos", 518-519).

---

## F6. Recordatorios (ReminderPopupActivity + ReminderAlarmReceiver)

**Disparador (OBSERVADO)**:
- `ar.tvplayer.tv.reminders.ui.ReminderPopupActivity` (`AndroidManifest.xml:63-68`): `excludeFromRecents=true`, `exported=false`, `taskAffinity="ar.tvplayer.tv.reminders"`, tema `0x7f1403f1`, intent-filter con acción **`ar.tvplayer.tv.action.REMINDER`** y categoría `DEFAULT`.
- `ar.tvplayer.core.data.repositories.ReminderAlarmReceiver` (`AndroidManifest.xml:113`), `exported=false`.
- Permiso `SCHEDULE_EXACT_ALARM` (`AndroidManifest.xml:20`) y explainer `0x7f13001e` ("permite a TiviMate crear alarmas y recordatorios", `values-es:26`).

**Pasos (INFERIDOS)**:

1. El usuario elige "Recordar" (`0x7f130221`, 332) sobre un programa de la guía.
2. Se parametriza "Recordar antes de iniciar el programa, minutos" (`0x7f130222`, 333) y "Acción por defecto" (`0x7f13021a`, 325); la notificación puede incluir "Despertar del modo de suspensión" (`0x7f130226`, 337) y "En %d minutos" (`0x7f130225`, 336).
3. Se programa una alarma exacta; `ReminderAlarmReceiver` la recibe (OBSERVADO el receiver; INFERIDO el disparo de la alarma).
4. Se envía el intent `ar.tvplayer.tv.action.REMINDER`; `ReminderPopupActivity` se abre en su propia tarea (`taskAffinity` distinto) y muestra la ventana con "Tiempo de espera de la ventana emergente, segundos" (`0x7f130220`, 331).
5. "Mis recordatorios" / "Sin recordatorios" (`values-es:328-329`); borrado con "Eliminar recordatorio" → "¿Eliminar recordatorio?" (`326-327`).

**Resultado esperado (INFERIDO)**: mensajes observados "Recordatorio añadido" (`0x7f130223`, 334) y "Recordatorio eliminado" (`0x7f130224`, 335).

---

## F7. Grabaciones (RecordingAlarmReceiver)

**Disparador (OBSERVADO)**: `ar.tvplayer.core.data.repositories.RecordingAlarmReceiver` (`AndroidManifest.xml:114`, `exported=false`); entrada de usuario "Grabar" (`0x7f130205`, 304) / "Programar grabación" (`0x7f13020d`, 312).

**Pasos (INFERIDOS)**:

1. El usuario elige "Nueva grabación" (`ej`, 301) o "Grabación personalizada" (`0x7f1301fc`, 295) y ajusta "Fecha de inicio" / "Hora de inicio" / "Duración, h:mm" (`values-es:315, 318, 297`).
2. Márgenes configurables: "Iniciar la grabación antes del inicio del programa, min" (`ij`, 316) y "Detener la grabación después de que el programa termine, min" (`0x7f130215`, 320).
3. Restricción observada en el texto: "La grabación solo está soportada para streams de formato TS y puede requerir más de una conexión al server. Puedes cambiar la carpeta de grabaciones en la pantalla de Grabaciones." (`0x7f1301fb`, 293-294).
4. Se programa una alarma; `RecordingAlarmReceiver` inicia la captura a la hora prevista (INFERIDO).
5. Control en curso: "Iniciar/detener grabación" (`0x7f130212`, 317), "Parar de grabar?" (`0x7f130216`, 321), "Repetir" (`0x7f13020c`, 311), "No se puede actualizar la grabación en curso" (`0x7f1301fa`, 292).
6. Carpeta: `RecordingsFolderActivity` (`AndroidManifest.xml:87`), con "Error al cambiar la carpeta de grabaciones" (`0x7f1301ff`, 298).

**Resultado esperado (INFERIDO)**: estados observados como cadenas: "Se ha programado la grabación" (307), "Grabando" (287), "La grabación estará activa durante la siguiente hora" (308), "La grabación estará activa hasta que termine el programa" (309), "La grabación se ha detenido" (309-310), "Se ha cancelado la grabación" (306), "Grabación actualizada" (`sh`, 310).

---

## F8. Permiso de alarmas exactas y SCHEDULE_EXACT_ALARM

**Disparador (OBSERVADO)**:
- Permiso declarado `android.permission.SCHEDULE_EXACT_ALARM` (`AndroidManifest.xml:20`).
- `ar.tvplayer.core.domain2.ScheduleExactAlarmPermissionReceiver` (`AndroidManifest.xml:115-119`) con intent-filter **`android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`**, `exported=false`.

**Pasos (INFERIDOS)**:

1. El usuario activa un recordatorio o una grabación programada.
2. La app muestra el explainer `0x7f13001e`: "Para que la aplicación funcione correctamente, por favor permite a TiviMate crear alarmas y recordatorios" (`values-es:26`), con botón "Activar" (`0x7f13001d`, 25).
3. El sistema concede/deniega el permiso; el cambio de estado dispara el receiver declarado.
4. El receiver vuelve a planificar o cancela alarmas (INFERIDO: no se observó el cuerpo del receiver porque la clase está protegida).

**Resultado esperado (INFERIDO)**: las alarmas de recordatorios y grabaciones funcionan con precisión; si se deniega, los flujos F6/F7 no pueden garantizar el disparo exacto.

---

## F9. Desbloqueo Premium (UnlockPremiumActivity + BillingClient 9.1.0)

**Disparador (OBSERVADO)**:
- `ar.tvplayer.tv.unlock.ui.UnlockPremiumActivity` (`AndroidManifest.xml:92`).
- Meta-data `com.google.android.play.billingclient.version` = **9.1.0** (`AndroidManifest.xml:135`).
- `com.android.billingclient.api.ProxyBillingActivity` y `ProxyBillingActivityV2` (`AndroidManifest.xml:136-137`).
- Permiso `com.android.vending.BILLING` (`AndroidManifest.xml:22`) y `<queries>` para `InAppBillingService.BIND` y `BillingOverrideService.BIND` (`AndroidManifest.xml:31-35`).
- Entradas: "Desbloquear Premium" (`0x7f130463`, 887), "Premium" (`0x7f1301d8`, 230).

**Pasos (INFERIDOS)**:

1. La pantalla explica los beneficios: "Todas las funciones Premium están disponibles" con lista de múltiples listas, favoritos, VOD, intervalos EPG, paneles, orden manual, último canal y AFR (`values-es:243-262`); variante "Todas las funciones están disponibles en la versión Premium" (266).
2. Modalidades observadas: "Suscripción %s al año" (`no`, 286), "Pago único %s" (`0x7f1301ec`, 273), "Suscripción" (`0x7f1301ee`, 275), "TiviMate Premium está disponible en un límite de 5 dispositivos … suscripción anual y cinco días de prueba / pago único" (`0x7f1301f0`, 277-282).
3. Esquema de activación: "Activación" / "Activar dispositivo existente (%d/5)" / "Activar nuevo dispositivo" (`values-es:233-231`); "Introduce el nombre del dispositivo y pulsa Activar" (`0x7f1301dd`, 237-238); validaciones `0x7f1301e2`/`0x7f1301e3` ("debe ser único"/"está vacío", 263-264).
4. Si se alcanza el límite: "Se ha alcanzado el límite de 5 dispositivos … gestionar en tivimate.com o la app TiviMate Companion" (`0x7f1301dc`, 234-236).
5. Flujo Google Play: "Selecciona tu opción para continuar con el pago en Google Play" (`0x7f1301ea`, 271) → "Pulsa Siguiente después de comprar tu suscripción" (`0x7f1301eb`, 272) → compra vía BillingClient → "¡Felicidades!" (`0x7f1301df`, 242) → "Todas las funciones Premium están disponibles".
6. Cancelación: "Puedes cancelar la suscripción en Google Play:" (`sv`, 267) y `0x7f1301e7` (268).
7. Fallos observados: `kr` "La versión de Google Play no es compatible…" (276), `0x7f1301f2` "Pedido inválido" (285), `0x7f1301e4` "Se ha producido un error, mensaje = \"%s\", código %d" (265).

**Evidencia smali (OBSERVADO)**: literales `BillingClient` (`smali_classes3/ʾᵥᵔᵘ.smali:65`, `ˑᵸˉᵳ.smali:114` y sig.), `BillingClientTesting` (`smali_classes3/ᵎᵷˇ.smali:1104`, `ˎᵷˇ.smali:1104`), `productId` / `productIds` / `productIdOrigin` / `purchaseToken` / `subscriptionOfferDetails` (`smali_classes3/ᵫᐧˑᵶ.smali:119`, `ᵿᵨᵼ.smali:127,161`, `ᵎﾞ.smali:35`). Referencia explícita a la actividad: `smali_classes3/ˁˊ.smali:1191` → `const-class Lar/tvplayer/tv/unlock/ui/UnlockPremiumActivity;`.

**Resultado esperado (INFERIDO)**: Premium activado en el dispositivo (hasta 5) y desbloqueo de las funciones de la sección 3.11 del doc 06.

---

## F10. Login / cuenta (ParseLoginActivity)

**Disparador (OBSERVADO)**: `com.parse.ui.login.ParseLoginActivity` (`AndroidManifest.xml:93-97`), tema `0x7f1403ee`, `windowSoftInputMode=adjustResize`, meta-data `PARSE_LOGIN_ENABLED=true`, `PARSE_LOGIN_EMAIL_AS_USERNAME=true`, `PARSE_SIGNUP_NAME_FIELD_ENABLED=false`. Requerimiento observado: "Es necesario crear una cuenta de TiviMate para continuar" (`0x7f1301e9`, 270).

**Pasos (INFERIDOS)**:

1. Formulario con "Correo electrónico" (`0x7f130045`/`0x7f13004d`, 37/44), "Contraseña" (`0x7f13006e`, 59), "Nombre de usuario" (`0x7f130074`, 64) y "Nombre" (`0x7f130064`, 49).
2. Acciones: "Iniciar sesión" (`0x7f13006a`, 55), "Registro" (`0x7f13006d`, 58), "Crear cuenta" (`0x7f130044`, 37), "<u>Contraseña olvidada</u>" (`0x7f130049`, 40).
3. Validaciones observadas: correo inválido (`0x7f13004a`, 41), correo en uso (`0x7f130046`, 39), usuario en uso (`cg`, 65), contraseñas no coinciden (`0x7f130063`, 48), casilla de seguridad (`0x7f130068`, 54), credenciales incorrectas (`ke`, 57), "Por favor, espera…" (`vv`, 60).
4. Recuperación: "Introduce tu correo electrónico para recuperar tu contraseña." (`0x7f13004f`, 44) → "Por favor, revisa las instrucciones enviadas a tu correo electrónico …" (`0x7f13004e`, 43) → "Volver al Login" (`0x7f130050`, 45).
5. Cuenta: "Eliminar cuenta" / "Eliminar cuenta?" / "Tu cuenta será eliminada definitivamente …" (`values-es:476, 481, 478-479`), con aviso "Tienes una suscripción activa. Por favor, ponte en contacto con soporte." (`iu`, 480).

**Resultado esperado (INFERIDO)**: sesión iniciada para activar Premium / sincronizar dispositivos; "Cuenta eliminada" (`0x7f130244`, 362).

---

## F11. Actualización de la app (UpdateAppActivity)

**Disparador (OBSERVADO)**: `ar.tvplayer.tv.base.ui.UpdateAppActivity` (`AndroidManifest.xml:100`, tema `0x7f1403f1`); entradas "Actualizar" (`0x7f130081`, 76), "Actualiza la aplicación" (`0x7f130074`, 63), "Buscar actualizaciones" (`0x7f130294`, 443), "Actualizar automáticamente la app" (`0x7f13027e`, 421), "Último estado de actualización" (`0x7f13031e`, 554).

**Pasos (INFERIDOS)**:

1. Comprobación de versión: "La nueva versión %s está disponible" (`0x7f130466`, 890) / "No hay una versión más reciente." (`n2`, 576).
2. Confirmación: "¿Actualizar TiviMate?" (`0x7f130467`, 891).
3. Descarga e instalación: "Descargando la nueva versión…" (`0x7f130468`, 892); errores "Fallo al descargar el archivo apk" (`0x7f130469`, 893) y "Fallo al instalar el archivo apk. Intenta actualizar manualmente." (`0x7f13046a`, 894).
4. Permiso de instalación: "Por favor, permite que TiviMate instale aplicaciones de Orígenes Desconocidos." / "Por favor, permite la instalación de aplicaciones de Orígenes Desconocidos." (`values-es:895-896`), con acciones "Habilitar" / "Instalar" / "Usar de todos modos" (`values-es:66, 69, 897`).
5. Reinicio vía `ar.tvplayer.core.util.RestartProcessActivity` (`AndroidManifest.xml:112`).
6. Servicios de Google Play: mensajes de dependencia "Actualiza Servicios de Google Play" / "Descargar Servicios de Google Play" / "Habilita Servicios de Google Play" (`values-es:68, 71, 78`) y "Finalizando actualización…" (`0x7f1300d9`, 141).

**Resultado esperado (INFERIDO)**: APK reemplazado y aplicación reiniciada.

---

## F12. WebView y términos de uso

**Disparador (OBSERVADO)**: `ar.tvplayer.tv.base.ui.WebViewActivity` y `ar.tvplayer.tv.base.ui.TermsOfUseActivity` (`AndroidManifest.xml:101-102`, ambos tema `0x7f1403f1`); entradas "Política de privacidad" (`0x7f13035b`, 621), "Términos de uso" (`0x7f13040e`, 799), "Instrucciones" (`jq`, 142), "Sobre TiviMate" (`bn`, 360).

**Pasos (INFERIDOS)**:

1. Se abre una URL en `WebViewActivity`; el manifiesto permite tráfico claro (`android:usesCleartextTraffic="true"`, línea 44), por lo que son posibles tanto `http` como `https` (INFERIDO).
2. `TermsOfUseActivity` muestra el texto legal completo (`0x7f13040d`, 798): acuerdo con **Armobsoft FZE**, responsabilidad del usuario sobre el contenido añadido, licencia personal e intransferible (prohíbe ingeniería inversa), compras y suscripciones, reembolsos, garantía, limitación de responsabilidad, indemnización, plazo de reclamación de un año, copyright (support@tivimate.com), privacidad, terminación, cambios, divisibilidad e idioma (prevalece la versión en inglés).
3. Aceptación: "&lt;br/>&lt;br/>Al pulsar Aceptar, usted confirma que ha leído y acepta estos Términos." (`0x7f13040c`, 797), con botones "Aceptar" (`0x7f13001b`, 22) y "Rechazar y salir" (`0x7f13008a`, 83).

**Resultado esperado (INFERIDO)**: confirmación registrada y acceso a la aplicación; rechazo implica salida.

---

## F13. FilePicker y SMB

**Disparador (OBSERVADO)**: `ar.tvplayer.tv.base.ui.filepicker.FilePickerActivity` y `.SmbActivity` (`AndroidManifest.xml:98-99`); entradas "Selector de archivos" (`0x7f1300d5`, 137), "Configurar SMB" (`0x7f1300d2`, 134), "Almacenamiento" (`0x7f1300d4`, 136).

**Pasos (INFERIDOS)**:

1. `FilePickerActivity` usa el SAF del sistema; el manifiesto declara `<queries>` con `OPEN_DOCUMENT` y `OPEN_DOCUMENT_TREE` (`AndroidManifest.xml:24-29`) y `FileProvider` con `res/xml/file_paths.xml` para compartir el APK en la carpeta `cache/apk`.
2. Si no hay selector: "Selector de archivos no encontrado" (`0x7f1300d6`, 138); si el acceso está restringido: `0x7f1300d7` (139).
3. `SmbActivity` solicita "Dirección del servidor" (`s5`, 357), "Nombre del servidor" (`0x7f130240`, 358), "Nombre de usuario" (`0x7f13046e`/`0x7f130075`, 898/64), "Contraseña" (`0x7f1301a0`, 181), "Dirección MAC" (`0x7f130120`, 150) y "Numero de serie" (`0x7f13023e`, 356).
4. Uso: listas locales (`*.m3u`, `*.m3u8`, línea 555), logos, grabaciones y copias de seguridad (flujos F4/F5).

**Resultado esperado (INFERIDO)**: el archivo o recurso remoto queda disponible para el módulo solicitante; en caso de fallo se muestran los mensajes de error observados en 138-139.

---

## F14. ScreenOnService y arranque

**Disparador (OBSERVADO)**:
- `ar.tvplayer.tv.base.ScreenOnService` (`AndroidManifest.xml:103-105`): `exported=false`, `foregroundServiceType="specialUse"`, con `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Enables app auto-start on device wake-up for quick access"/>`.
- `ar.tvplayer.tv.base.BootReceiver` (`AndroidManifest.xml:106-111`): `android:enabled="false"`, `exported=false`, prioridad 999, filtros `BOOT_COMPLETED` y `QUICKBOOT_POWERON`.
- Permisos `RECEIVE_BOOT_COMPLETED` (línea 19), `SYSTEM_ALERT_WINDOW` (21), `WAKE_LOCK` (37), `FOREGROUND_SERVICE_SPECIAL_USE` (17).
- Opciones: "Abrir aplicación al encender" (`0x7f13027b`, 418), "Abrir aplicación tras despertar del modo suspensión" (`0x7f13027c`, 419), "Puede que no funcione en todos los dispositivos" (`0x7f13027d`, 420).
- Referencias smali: `smali_classes3/ˌᵩᵪ.smali:135,1218` contiene métodos estáticos con firma `(Lar/tvplayer/tv/base/ScreenOnService;Landroid/app/Notification;)V` (OBSERVADO).

**Pasos (INFERIDOS)**:

1. Al despertar el dispositivo o completar el arranque, el servicio se inicia en primer plano con notificación (las firmas smali confirman manejo de `Notification`).
2. Si el usuario activó "Abrir aplicación al encender"/"tras despertar", se lanza `MainActivity` (INFERIDO; la opción está desactivada por defecto en el manifiesto para `BootReceiver`).
3. Para "mostrarse sobre otras aplicaciones" se requiere `SYSTEM_ALERT_WINDOW`; el explainer y la alternativa `adb` están en `values-es:171-172, 180`.
4. El reinicio de procesos usa `RestartProcessActivity` en `:ar.tvplayer.phoenix` (`AndroidManifest.xml:112`).

**Resultado esperado (INFERIDO)**: acceso rápido a la app tras el despertar del dispositivo, sin depender de que el usuario la abra manualmente.

---

## F15. Restablecimientos puntuales (ResetPositionsActivity / ResetWatchTimeActivity)

**Disparador (OBSERVADO)**: `ar.tvplayer.tv.settings.ui.groupoptions.ResetPositionsActivity` y `.commons.ResetWatchTimeActivity` (`AndroidManifest.xml:88-89`).

**Pasos (INFERIDOS)**:

1. `ResetPositionsActivity`: desde "Opciones de grupo" → "Restablecer posiciones" → advertencia "Perderás las posiciones personalizadas de los canales para el grupo actual" → "¿Restablecer posiciones?" (`values-es:864-866`). También "Restablecer el nombre del canal" / "Restablecer nombre del grupo" (867-868).
2. `ResetWatchTimeActivity`: desde "Reiniciar el tiempo de visionado" → "Perderás las estadísticas de tiempo de reproducción para todos los canales." → "¿Desea reiniciar el tiempo de visionado?" (`values-es:663-665`).
3. Opciones relacionadas: "Recuento de días de historia" (`0x7f1302f3`, 543), "Retraso antes de agregar al historial, seg" (`0x7f1302f4`, 544), "Número de canales recientes" (`0x7f13035c`, 622), "Tiempo de espera para añadir a canales recientes, segundos" (`0x7f13035e`, 624), "Historial / Canales recientes" (`0x7f1302f5`, 545).

**Resultado esperado (INFERIDO)**: posiciones, nombres o estadísticas vueltas a valores iniciales tras confirmación.

---

## Índice de evidencia por archivo

| Archivo (`decoded/`) | Uso principal en estos flujos |
|---|---|
| `AndroidManifest.xml:2-185` | Identidad, permisos, `<queries>`, todas las actividades/receivers/servicios, intent filters, meta-data de BillingClient |
| `res/values-es/strings.xml:1-925` | 923 cadenas: etiquetas, diálogos, mensajes de éxito/error y textos legales |
| `res/xml/file_paths.xml` | Rutas expuestas por `FileProvider` (flujos F4, F5, F13, F11) |
| `res/xml/splits0.xml` | Idiomas del paquete |
| `smali_classes3/ˁʖ.smali:5377-5428` | Referencias a `MainActivity` (actividad raíz) |
| `smali_classes3/ˁˊ.smali:1191` | `const-class UnlockPremiumActivity` |
| `smali_classes3/ˌᵩᵪ.smali:135,1218` | Métodos con `ScreenOnService` y `Notification` |
| `smali_classes3/ˑˏᵦ.smali:1380` | Literal `password not set` |
| `smali_classes3/ᵪʩ.smali:70,129` | `EncryptedSharedPreferences` (doc 06) |
| `smali_classes3/ʾᵥᵔᵘ.smali:65`; `smali_classes3/ˑᵸˉᵳ.smali:114` | Literal `BillingClient` |
| `smali_classes3/ᵎﾞ.smali:35`; `ᵿᵨᵼ.smali:127,161` | `productId` / `productIds` / `productIdOrigin` |
| `smali/ar/tvplayer/tv/ProtectedTvPlayerApplication.smali` | Aplicación protegida |

---

## Lagunas

1. Los cuerpos de `ReminderAlarmReceiver`, `RecordingAlarmReceiver` y `ScheduleExactAlarmPermissionReceiver` no son legibles: solo se observa su declaración; la programación concreta de alarmas es INFERIDA.
2. No se puede confirmar qué actividad abre cada pantalla de ajustes (la jerarquía `PreferenceScreen` está cifrada; ver doc 06 §1).
3. Los parámetros de conexión SMB/Stalker/Xtream no tienen claves ni esquemas recuperables; solo las etiquetas.
4. El contenido real mostrado por `WebViewActivity` (URL concreta) no está en el decode; solo se infiere de los botones "Política de privacidad", "Términos de uso" e "Instrucciones".
5. El código de `UnlockPremiumActivity` está ofuscado: se confirma BillingClient 9.1.0 y los SkUs como conceptos, pero no los identificadores de producto reales.
6. `BootReceiver` está declarado con `enabled="false"`: no se observa qué mecanismo lo habilita en tiempo de ejecución.
7. No se ejecutó el APK; todos los "resultados esperados" son inferencias a partir de texto y declaraciones estáticas.
