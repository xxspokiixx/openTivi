# TiviMate 5.3.3 — Inventario de funcionalidades

> Unidad **T2**, spec **S2** (`odd/tasks/tivimate-ui-spec.md:9,19`).
> Artefacto: `ar.tvplayer.tv` 5.3.3, `versionCode` 5332 (`apktool.yml:9-11`).
> Todas las rutas se citan **relativas a `decoded/`**. El APK **no se ejecutó**: no hay observación de comportamiento runtime.

## 0. Reglas de evidencia y cobertura real

| Nivel | Significado |
|---|---|
| **OBSERVADO** | Texto literal presente en `AndroidManifest.xml`, XML, smali o archivo de versión. Se cita ruta y línea/sección. |
| **INFERIDO** | Interpretación del propósito a partir de nombres de clases, cadenas o agrupación de recursos. No implica ejecución. |
| **No determinado por evidencia estática** | No existe evidencia suficiente en el bundle decodificado. |

### 0.1 Límites importantes (afectan todo el documento)

1. **El código de la aplicación no está en smali.** Bajo `smali/ar/tvplayer/tv/` solo existen `LibTvPlayerApplication.smali` y `ProtectedTvPlayerApplication.smali` (`smali/ar/tvplayer/tv/`). El segundo declara un método nativo `a(Object, String)` que devuelve `InputStream` (`smali/ar/tvplayer/tv/ProtectedTvPlayerApplication.smali:20-21`) y `assets/assets.dat` es un binario de 1.792.629 bytes sin cadenas legibles de clase (409 segmentos ASCII, todos aleatorios; inspección de bytes). **INFERIDO:** el dex de la app se carga descifrado en memoria; por eso no hay `setContentView`, fragments ni listeners de la app disponibles para citar.
2. **Recursos cifrados.** 92 de 184 archivos de `res/layout/` tienen un elemento raíz con cabecera hexadecimal (p. ej. `res/layout/APKTOOL_RENAMED_0x7f0e0044.xml:2`) en lugar de XML; 13 de 15 archivos de `res/xml/` están en el mismo formato (incluidos `settings.xml`, `settings_appearance.xml`, `settings_general.xml`, `settings_playback.xml`, `settings_other.xml`, `settings_parental_controls.xml`, `settings_remote_control.xml`, `settings_about.xml`). Los 92 restantes de `layout/` son XML legibles, en su mayoría de AndroidX/Leanback/Preference.
3. **Cadenas base ausentes.** No existe `res/values/strings.xml`; sí `res/values-es/strings.xml` con **871** entradas (conteo sobre el archivo), además de otras 30 locales. Las descripciones de texto de este documento proceden de la localización española, no del idioma por defecto.
4. El nombre de recursos está ofuscado; se usa el ID hexadecimal estable (`0x7f13....`, `0x7f0e....`, `0x7f14....`) como identificador.

---

## 1. Gestión de listas IPTV

| Funcionalidad | Descripción | Evidencia (ruta:línea) | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Añadir lista | Asistente para crear una lista nueva | `AndroidManifest.xml:80-82` (PlaylistWizard/PlaylistName/DeletePlaylist); `res/values-es/strings.xml:401,603,608,610,613-614` | Asistente, nombre, URL, tipo | OBSERVADO (declaración+cadenas); INFERIDO el flujo |
| Tipos de lista | Fuentes soportadas declaradas por cadenas | `res/values-es/strings.xml:351,355,511,529,570,603,729-731,752,789-792,880` | M3U, `*.m3u`/`*.m3u8` local, Xtream Codes, Portal Stalker, Flussonic, lista VOD (sin canales de TV), lista de TV | OBSERVADO (cadenas); INFERIDA la semántica de cada tipo |
| URL de lista | Entrada de URL con pegado desde portapapeles | `res/values-es/strings.xml:503,583-585,613` | Introducir URL, pegar, editar si conserva formato | OBSERVADO |
| Nombre y edición | Nombre de lista y edición de URL | `res/values-es/strings.xml:608,613` | Nombre de la lista, URL de la lista | OBSERVADO |
| Eliminar lista | Confirmación y aviso de consecuencias | `res/values-es/strings.xml:482-483,602,879` | `¿Eliminar lista?`; aviso «Todos los canales de la lista "%s" dejarán de estar disponibles» | OBSERVADO |
| Actualizar lista | Actualización manual y automática | `res/values-es/strings.xml:443,603,612,760-773,889` | Actualizar lista, actualizar todas, al abrir la app, cuando cambia la lista, intervalo en horas, último estado | OBSERVADO |
| Procesamiento y errores | Estados de la operación | `res/values-es/strings.xml:515,517,520,606-610,761-763,772-773` | Procesando…, actualizando…, lista procesada/actualizada correctamente, error de formato o conexión | OBSERVADO |
| Ordenación de listas | Criterio global, con override por lista | `res/values-es/strings.xml:355,534-535,661-661,718-724` | Por nombre, fecha de incorporación, última modificación, orden de lista, calificación, tiempo de visionado, Manual | OBSERVADO |
| Prioridad de fuentes | Orden de preferencia entre fuentes | `res/values-es/strings.xml:275,284,289,432,508,526-528,534-535` | Cambiar prioridad, fuente por defecto, fuentes asignadas/no asignadas | OBSERVADO |
| Parámetros de proveedor | Configuración específica por tipo | `res/values-es/strings.xml:358,411,520-521,573,729-731,756,788` | Dirección/servidor, número de serie, Flussonic, Xtream Codes, Stalker, UDP proxy (`dirección:puerto`), conexiones máximas | OBSERVADO |
| Limpieza de nombres | Editor de prefijos/sufijos | `res/values-es/strings.xml:436-437,615,636-637` | Editor de nombres de canales; prefijos y sufijos a eliminar (ej. `US:`, `| HD`) | OBSERVADO |
| Listas VOD | Catálogo bajo demanda sin canales de TV | `res/values-es/strings.xml:527,789,901-916` | Todas las películas, todas las series, agrupar por categorías | OBSERVADO |

---

## 2. EPG / Guía de TV

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Fuentes EPG | Alta, nombre y borrado de fuentes XMLTV | `AndroidManifest.xml:83-85`; `res/values-es/strings.xml:285,485-487,503-508,510-514,727,861` | Añadir fuente, nombre, URL, borrar fuente, aviso de desvinculación | OBSERVADO (cadenas y activities); INFERIDO el flujo |
| Formato | Restricción declarada del formato | `res/values-es/strings.xml:511-514,603-604` | Solo XMLTV | OBSERVADO |
| Asignación | Vinculación de fuente a lista | `res/values-es/strings.xml:275,507,513,725-726,861` | Fuente principal, fuente adicional, fuente por defecto, sin asignar | OBSERVADO |
| Prioridad de fuentes EPG | Orden de preferencia | `res/values-es/strings.xml:508,533` | Prioridad de fuentes EPG | OBSERVADO |
| Intervalo y actualización | Refresco programado y manual | `res/values-es/strings.xml:252,443,767-770,764-766,889` | Intervalo de actualización (horas), actualizar al abrir, actualizar cuando cambia la lista, Actualizar EPG | OBSERVADO |
| Escaneo de canales | Control de profundidad del escaneo | `res/values-es/strings.xml:825-829` | Escaneo parcial (por defecto) / escaneo completo (más lento) | OBSERVADO |
| Retención y limpieza | Limpieza de datos de guía | `res/values-es/strings.xml:444,338,516-519` | Limpiar EPG, últimos días para mantener EPG, error de actualización | OBSERVADO |
| Desplazamiento temporal | Ajuste horario de la guía | `res/values-es/strings.xml:509,731,742` | Desplazamiento EPG h:min, desplazamiento de tiempo h:min, inicio h:min:seg | OBSERVADO |
| Navegación temporal | Días visibles en la guía | `res/values-es/strings.xml:800-802,488,925` | Ayer, Hoy, Mañana | OBSERVADO |
| Visualización de la guía | Modos de presentación declarados por cadenas | `res/values-es/strings.xml:206,256,262-265,355,397,631,732-734,765` | Guía en modo superposición / vista previa, grupos de guía en superposición/preview, permanecer en la guía al cambiar canal, panel informativo | OBSERVADO (cadenas); INFERIDO el comportamiento visual |

---

## 3. Reproducción

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Reproducción básica | Acciones del reproductor | `res/values-es/strings.xml:99-109,212,248-253,358,397,647-655,647,901,917-919` | Reproducir, pausar, parar, anterior, siguiente, repetir todo/uno/no repetir, aleatorio, velocidad, reproducir desde el principio/inicio, reanudar | OBSERVADO |
| Capa visual del reproductor | Superficie Media3 y sobrecapa de controles | `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:4-14`; `res/layout/APKTOOL_RENAMED_0x7f0e003d.xml:4-39` | `AspectRatioFrameLayout`, `SubtitleView`, `ProgressBar`, botones `ImageButton`, `HorizontalScrollView` de botones | OBSERVADO (estructura); INFERIDO que pertenece al reproductor de TiviMate |
| Subtítulos | Activación y personalización | `res/values-es/strings.xml:91-92,115-121,190-194,219,226-229` | Habilitar/inhabilitar, CC, configuración del sistema, pistas, «todos los canales» | OBSERVADO |
| Pistas de audio y vídeo | Selección de pistas | `res/values-es/strings.xml:113-127,186-187,227,397,488` | Audio, mono, estéreo, surround 5.1/7.1, pistas de audio, pistas de vídeo, resolución | OBSERVADO |
| Pantalla y PiP | Modos de pantalla declarados | `res/values-es/strings.xml:93-94,110,195-200,202,210,738,740,750-751` | Pantalla completa, salir de pantalla completa, normal, reducido, zoom, agrandar, Picture-in-picture, PiP al pulsar Home, modo RV | OBSERVADO |
| Temporizador de sueño | Apagado programado | `res/values-es/strings.xml:218-224,493-496` | Inactivo/activo, `%d min restantes`, 10/30 min, 1/2 h | OBSERVADO |
| Timeshift y saltos | Rebobinado y avance en directo/VOD | `res/values-es/strings.xml:360,626,629,650,713-717,775-782,884-886` | RW, FF, saltos configurables, abajo/arriba para coger emisión en directo, izquierda/derecha en VOD | OBSERVADO |
| Buffer y descodificación | Ajustes de rendimiento | `res/values-es/strings.xml:275-277,278,405-406,415-417,464,593-600,750,784,786-787` | Tamaño de buffer (pequeño/mediano/grande/muy grande), descodificador de audio y vídeo software/hardware, audio passthrough, AFR, reproducción tunelizada, corrección Amlogic, tasa de refresco/resolución | OBSERVADO |
| Orígenes de reproducción | Reproductor externo y multivista | `res/values-es/strings.xml:204,206,371,425,778,646,650` | Abrir en reproductor externo (si hay), usar reproductor de vídeo externo, multivista, ver canal | OBSERVADO |
| Paneles sobre la reproducción | Información y grupos superpuestos | `res/values-es/strings.xml:224,258-265,288,289,349,386-389,391,549,703-704,766` | Mostrar panel informativo, panel de control, descripción del programa, propiedades de vídeo/audio, grupos en modo superposición/preview | OBSERVADO |
| Reproducción automática al iniciar | Preferencia de arranque | `res/values-es/strings.xml:275,418-422,751` | Reproducir canales automáticamente, abrir app al encender, abrir tras despertar, abrir último canal | OBSERVADO |

---

## 4. Recordatorios

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Crear recordatorio | Programar aviso de programa | `res/values-es/strings.xml:324-336` | Recordar, antes del inicio (minutos), recordatorio añadido | OBSERVADO |
| Ventana emergente | Actividad dedicada con acción propia | `AndroidManifest.xml:63-68` (`ReminderPopupActivity`, `ar.tvplayer.tv.action.REMINDER`, `excludeFromRecents`, affinity `ar.tvplayer.tv.reminders`, theme `0x7f1403f1`); `res/values-es/strings.xml:331,336,226` | Tiempo de espera en segundos, «En %d minutos», despertar del modo suspensión | OBSERVADO (manifest+cadenas); INFERIDO el flujo visual |
| Gestión | Lista y borrado | `res/values-es/strings.xml:325-329,334-335` | Mis recordatorios, sin recordatorios, eliminar, confirmación, eliminado | OBSERVADO |
| Alarmas exactas | Permiso y receptor del sistema | `AndroidManifest.xml:20,113,115-119`; `res/values-es/strings.xml:26` | `SCHEDULE_EXACT_ALARM`, `ReminderAlarmReceiver`, `ScheduleExactAlarmPermissionReceiver`, mensaje para permitir alarmas | OBSERVADO |

---

## 5. Grabaciones

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Grabar / programar | Grabación manual y agendada | `res/values-es/strings.xml:287,295,301-304,309,312,319,322`; `AndroidManifest.xml:114` (`RecordingAlarmReceiver`) | Grabar, nueva grabación, grabación personalizada, programar, actualizar, cancelar, parar, repetir | OBSERVADO |
| Parámetros temporales | Margen antes/después | `res/values-es/strings.xml:297-300,315-321` | Fecha y hora de inicio, duración h:mm/días, iniciar antes (min), detener después (min) | OBSERVADO |
| Carpeta de grabaciones | Ruta o selección de carpeta | `AndroidManifest.xml:87`; `res/values-es/strings.xml:287,293-294,299-300,314` | Carpeta de grabaciones, ingresar ruta o seleccionar, error al cambiar | OBSERVADO |
| Estados y lista | Seguimiento de grabaciones | `res/values-es/strings.xml:288-292,302-313` | Grabando, todas/programadas/en curso, sin grabaciones, cancelada/programada/detenida/actualizada | OBSERVADO |
| Limitación de formato | Restricción declarada | `res/values-es/strings.xml:293-294` | Solo streams TS; puede requerir más de una conexión al servidor | OBSERVADO |
| Diálogos de confirmación | Confirmaciones destructivas | `res/values-es/strings.xml:290-292,296,321-323` | ¿Cancelar la grabación?, ¿Borrar la grabación?, ¿Parar de grabar?, ¿Actualizar grabación? | OBSERVADO |

---

## 6. Grupos, canales y favoritos

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Grupos | Alta, borrado y edición | `AndroidManifest.xml:90`; `res/values-es/strings.xml:820-824,830-834,442,444,452,532,842-845` | Crear/eliminar grupo, nombre, confirmación, opciones de grupo, gestionar grupos | OBSERVADO |
| Visibilidad | Ocultar y mostrar | `res/values-es/strings.xml:538,830,834-840,843-844,874-876` | Ocultar canal/grupo, mostrar grupos, ocultar todos, mostrar canales de grupos ocultos, gestionar visibilidad | OBSERVADO |
| Bloqueo y PIN | Bloqueo de canales y grupos | `res/values-es/strings.xml:808-809,811,830,834,642,661,842` | Bloquear/desbloquear canal o grupo, gestionar bloqueo | OBSERVADO |
| Copiar y mover canales | Reordenación y duplicado | `AndroidManifest.xml:91`; `res/values-es/strings.xml:151,288,417,440,471,659-661,848-850,861-862` | Copiar canales, mover, reordenar canales/grupos/listas, canales copiados/movidos | OBSERVADO |
| Posiciones | Reinicio de orden personalizado | `AndroidManifest.xml:88`; `res/values-es/strings.xml:447,864-866,864` | Restablecer posiciones, confirmación, aviso de pérdida | OBSERVADO |
| Favoritos | Gestión y visibilidad | `res/values-es/strings.xml:129,156-158,245,350,412-413,435,701,803-805,818,843,857-858,875` | Añadir a Mi lista/Favoritos, eliminar, gestionar, mostrar solo favoritos, mostrar favoritos al principio, categoría «Favoritos» | OBSERVADO |
| Historial y recientes | Canales vistos | `res/values-es/strings.xml:203,208,216-217,230,324,349,546,621-625,702` | Historial, sin historial, canales recientes, borrar historial, número de recientes, retraso antes de añadir, días de historial | OBSERVADO |
| Selección múltiple | Operaciones por lote | `res/values-es/strings.xml:143,355,441,448,454,855,869-872,888` | Seleccionar todo / deseleccionar todo, invertir selección, seleccionar canales/grupos/listas, fijar todos | OBSERVADO |

---

## 7. Apariencia

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Temas y colores | Personalización cromática | `res/values-es/strings.xml:410,449-468,280,280,363,398,683,783` | Color del tema, color de realce, color de selección, color de fondo, 18 colores nominales, transparencia de UI `%` | OBSERVADO |
| Fuentes y tamaños | Texto y estilo de tarjetas | `res/values-es/strings.xml:523-526,430,753,425,753` | Tamaño de fuente (pequeño/mediano/grande), estilo de cartas, nombres de canales en 2 líneas, dos líneas para títulos | OBSERVADO |
| Reloj y paneles | Elementos superimpuestos | `res/values-es/strings.xml:446,448,515,549,695,698-700,703` | Reloj, posición (4 esquinas), tamaño, mostrar fecha, panel informativo, mostrar reloj | OBSERVADO |
| Visibilidad de datos en canal | Qué se muestra en la lista | `res/values-es/strings.xml:288-289,692-694,706-708,710-711,853` | Nombre y número de canal, icons VOD, nombre de lista y grupo, resolución vs etiquetas, mostrar programas | OBSERVADO |
| Logotipos | Carpeta, prioridad y caché | `AndroidManifest.xml:86`; `res/values-es/strings.xml:445-446,548,556-568,295` | Carpeta de logos, priorizar logos de la lista/carpeta/EPG, preferir logos EPG, limpiar caché, desajuste de archivos | OBSERVADO |
| Animaciones y transiciones | Movimiento de UI | `res/values-es/strings.xml:271-273,408,335,578-579` | Animación en scrolling de canales, transición animada, reinicio requerido | OBSERVADO |
| Modos de panel | Superposición y preview | `res/values-es/strings.xml:258-265,382-389,579-580,705` | Modo superposición, tiempo de muestra del panel (s), panel inferior al cambiar canal | OBSERVADO |

---

## 8. Copia de seguridad y restauración

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Crear copia | Respaldar datos | `AndroidManifest.xml:69`; `res/values-es/strings.xml:281-284,472,677-678,421` | Respaldar datos, copia satisfactoria, creando copia, seleccionar carpeta, error de creación | OBSERVADO |
| Origen de copia | Copia local o remota | `res/values-es/strings.xml:284,395,680,395` | Introducir URL (p. ej. Dropbox/Google Drive), seleccionar copia de seguridad local, abrir copia desde gestor de archivos | OBSERVADO |
| Restaurar | Activity con `VIEW` de `text/plain`/`application/octet-stream` | `AndroidManifest.xml:70-79`; `res/values-es/strings.xml:133-140,392,474,519,540,670-676,676` | Abrir archivo, seleccionar archivo de seguridad, finalizando restauración, datos restablecidos, confirmación de reemplazo, reinicio de la app | OBSERVADO |
| Compartir archivos | FileProvider con root y caché | `AndroidManifest.xml:54-56`; `res/xml/file_paths.xml:2-5` | `<root-path name="root" path=".">`, `<cache-path name="apk" path="apk">`, `grantUriPermissions=true` | OBSERVADO |

---

## 9. Premium, activación y facturación

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Pantalla de desbloqueo | Activity dedicada | `AndroidManifest.xml:92`; `res/values-es/strings.xml:230,242-243,265-268,887` | Desbloquear Premium, Premium, todas las funciones disponibles | OBSERVADO |
| Beneficios declarados | Texto literal de la app | `res/values-es/strings.xml:244-262` | Múltiples listas, favoritos, VOD, intervalos EPG personalizables, transparencias, orden manual de canales, último canal al encender, AFR y más | OBSERVADO |
| Activación de dispositivos | Límite y selección | `res/values-es/strings.xml:231-241,262-264,274` | Activar dispositivo existente (`%d/5`), activar nuevo, seleccionar dispositivo, nombre único, límite de 5 | OBSERVADO |
| Modelos de pago | Texto de precios y planes | `res/values-es/strings.xml:267-273,276,282-286,798` | Suscripción anual con 5 días de prueba, pago único, Google Play, web tivimate.com, Companion | OBSERVADO |
| BillingClient | Integración declarada 9.1.0 | `AndroidManifest.xml:22,31-35,135-137`; `smali_classes3/com/google/android/gms/internal/play_billing/` | `com.android.vending.BILLING`, `ProxyBillingActivity` y `V2`, consulta de binding | OBSERVADO |
| Cuenta | Creación, borrado y estados | `res/values-es/strings.xml:37-74,362,475-481,488,798-799` | Crear cuenta, correo, nombre, login, registro, olvidar contraseña, eliminar cuenta con aviso | OBSERVADO (cadenas); INFERIDO que pertenece a la cuenta TiviMate |

---

## 10. Actualización de la aplicación

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Búsqueda de versión | Comprobación manual y automática | `AndroidManifest.xml:100`; `res/values-es/strings.xml:63,76,421,443,576,889,890-896` | Buscar actualizaciones, actualizar automáticamente la app, nueva versión disponible, no hay versión más reciente | OBSERVADO |
| Descarga e instalación | Estados del flujo | `res/values-es/strings.xml:891-896,140-141` | ¿Actualizar TiviMate?, descargando nueva versión, fallo de descarga/install, permitir orígenes desconocidos, usar de todos modos, finalizando actualización | OBSERVADO |
| Beta | Inscripción declarada | `res/values-es/strings.xml:550` | «Únete a las pruebas Beta» | OBSERVADO |

---

## 11. Archivos, almacenamiento y SMB

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Selector de archivos | Activity dedicada | `AndroidManifest.xml:98`; `res/values-es/strings.xml:134-139,137-138,585-586,681,696,395` | Selector de archivos, no encontrado, usar selector de archivos, seleccionar lista/carpeta local, permisos de almacenamiento | OBSERVADO |
| SMB | Activity y librería cliente | `AndroidManifest.xml:99`; `smali_classes3/com/hierynomus/smbj/`, `smali_classes3/com/rapid7/client/dcerpc/`, `res/values-es/strings.xml:134-135,357-359,881` | Configurar SMB, SMB, nombre/ dirección del servidor, número de serie | OBSERVADO |
| Permisos de almacenamiento | Cadenas de solicitud | `AndroidManifest.xml:9-13`; `res/values-es/strings.xml:27,530,197` | Dar permisos de almacenamiento, acceder a todos los archivos, mensaje de restricción | OBSERVADO |

---

## 12. Control parental

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| PIN | Creación y cambio | `res/xml/settings_parental_controls.xml:2` (cifrado, nombre descriptivo); `res/values-es/strings.xml:211,270,341,352,432,470,472,500-502,662-664` | Crear PIN, cambiar PIN, introducir/confirmar/nuevo PIN, mensajes de error | OBSERVADO (recurso+cadenas); INFERIDA la agrupación |
| Solicitud de PIN | Cuándo se pide y duración | `res/values-es/strings.xml:490-492,662-664,759,761-762,587` | Pedir PIN para, no pedir solo para canales, no pedir tras desbloquear, hasta próximo uso / hasta cambiar a canal no bloqueado, bloqueo tras 5 intentos con espera | OBSERVADO |
| Lista para padres | Restricción de contenidos | `res/values-es/strings.xml:852,797` | Lista de reproducción para padres; pérdida de películas/series de Mi lista al activarla | OBSERVADO |

---

## 13. Mando a distancia

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Asignación de acciones | Cada botón del mando tiene una acción configurable | `res/xml/settings_remote_control.xml:2` (cifrado); `res/values-es/strings.xml:243-266,361-380,642,657-658,853` | Atrás, Abajo, Izquierda, Derecha, Arriba, OK, Menú, Reproducir/Pausa, Pg+/Pg-, RW, FF, Parar, Grabar, Info, Guía, volumen, mute, colores rojo/verde/azul/amarillo; pulsación larga de cada botón | OBSERVADO (cadenas); INFERIDA la estructura de ajustes |
| Personalización | Reordenar y restaurar | `res/values-es/strings.xml:551,657-658,673-675,179,288` | Reordenar botones, botones visibles/ocultos, restablecer opciones por defecto, buscar acción | OBSERVADO |
| Requisito de dispositivo | Aviso de optimización | `res/values-es/strings.xml:182` | «No está optimizada para dispositivos con pantalla táctil.» | OBSERVADO |

---

## 14. Búsqueda

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Barra de búsqueda | Layout legible con campo y acciones | `res/layout/APKTOOL_RENAMED_0x7f0e0019.xml:2-16`; `res/layout/lb_search_bar.xml:2` | `SearchView$SearchAutoComplete`, borrar consulta (`0x7f0b034c`), enviar consulta (`0x7f0b034e`), búsqueda por voz (`0x7f0b0353`), sugerencias | OBSERVADO |
| Resultados y filtros | Cadenas de resultados | `res/values-es/strings.xml:17-21,344,346-353,184,835,841` | Canales, programas, sin resultados, historial de búsqueda, mostrar historial, preferir voz, mantener en pantalla al cambiar canal, «Mostrando los primeros %d…» | OBSERVADO |
| Búsqueda por voz | Declarada en el manifiesto y en recursos | `AndroidManifest.xml:5`; `res/layout/lb_search_bar.xml:2`; `res/values-es/strings.xml:21,145-148,146` | Micrófono no obligatorio, «Habla para buscar», «Busca %1$s» | OBSERVADO |

---

## 15. VOD (películas y series)

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Catálogo | Películas y series | `res/values-es/strings.xml:161-165,531,574,696,902-916` | Mis películas, mis series, todos los grupos, todas las películas/series, sin películas/series, agrupar por categorías | OBSERVADO |
| Reproducción VOD | Acciones específicas | `res/values-es/strings.xml:482,519,778-779,904,917-923` | Reproducir desde el inicio, reanudar, tráiler, reproducción automática del próximo episodio, temporada | OBSERVADO |
| Metadatos | Datos mostrados | `res/values-es/strings.xml:475-476,444,907` | Reparto, director, duración `%dh %dm`, descripción del programa | OBSERVADO |
| Mi lista | Guardado de contenido VOD | `res/values-es/strings.xml:157-158,164-165,272,417,793-794,886` | Añadir a Mi lista, eliminado de Mi lista, ver luego, avisos de pérdida | OBSERVADO |

---

## 16. Permisos y servicios del sistema

| Funcionalidad | Descripción | Evidencia | Confianza |
|---|---|---|---|
| Red e Internet | Permisos y tráfico sin cifrar | `AndroidManifest.xml:7-8,44` (`usesCleartextTraffic=true`) | OBSERVADO |
| Almacenamiento | Lectura/escritura externa y media | `AndroidManifest.xml:9-13` | OBSERVADO |
| Servicios en primer plano | `dataSync`, `mediaPlayback`, `specialUse` | `AndroidManifest.xml:14-17,53,103-105` | OBSERVADO |
| Micrófono y grabación de audio | `RECORD_AUDIO` (no obligatorio en `uses-feature`) | `AndroidManifest.xml:5,18` | OBSERVADO |
| Arranque y alarmas | `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, receivers | `AndroidManifest.xml:19-20,106-119` | OBSERVADO |
| Ventana sobre otras apps | `SYSTEM_ALERT_WINDOW`, subtipo de servicio especial | `AndroidManifest.xml:21,103-105`; `res/values-es/strings.xml:180,197` | OBSERVADO |
| Facturación e instalación referrer | `com.android.vending.BILLING`, `BIND_GET_INSTALL_REFERRER_SERVICE` | `AndroidManifest.xml:22,38` | OBSERVADO |
| Identidad/publicidad | `AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION/AD_ID`, `android.ext.adservices` | `AndroidManifest.xml:39-41,156` | OBSERVADO |
| Bloqueo de notificaciones | Permiso dinámico de receptor no exportado | `AndroidManifest.xml:42-43` | OBSERVADO |
| Pantalla Leanback | `leanback` obligatorio, `dpad`, táctil opcional | `AndroidManifest.xml:3-5` | OBSERVADO |

---

## 17. Telemetría, diagnóstico y privacidad

| Funcionalidad | Descripción | Evidencia | Opciones detectadas | Confianza |
|---|---|---|---|---|
| Estadísticas anónimas | Opción de envío | `res/values-es/strings.xml:684` | «Enviar estadísticas anónimas» | OBSERVADO |
| Logs | Envío manual | `res/values-es/strings.xml:569,685` | «Enviar logs», «Logs enviados» | OBSERVADO |
| Crashlytics | Activado en manifiesto | `AndroidManifest.xml:45,120-133` | `firebase_crashlytics_collection_enabled=true`, registras de Crashlytics, Remote Config, Sessions, Analytics Connector, Installations | OBSERVADO |
| Medición GMS | Servicios de medición declarados | `AndroidManifest.xml:138-141` | `AppMeasurementReceiver`, `AppMeasurementService`, `AppMeasurementJobService` | OBSERVADO |
| Transporte de datos | Programación de envío | `AndroidManifest.xml:132,175-179` | `TransportRegistrar`, `TransportBackendDiscovery`, `JobInfoSchedulerService` | OBSERVADO |
| Privacidad y términos | Textos legales | `res/values-es/strings.xml:621,741,797-799`; `AndroidManifest.xml:101-102` | Política de privacidad, condiciones de uso, TermsOfUseActivity, WebViewActivity | OBSERVADO |

---

## 18. Tabla de componentes del manifiesto

Leyenda: **propósito INFERIDO del nombre**; las banderas y filtros son **OBSERVADOS**. Fuente única: `AndroidManifest.xml` (líneas indicadas). `theme` se resuelve en `res/values/styles.xml`.

### 18.1 Activities (27)

| # | Clase | Propósito deducido | Bandera / filtro relevante | Theme | Línea |
|---|---|---|---|---|---|
| 1 | `ar.tvplayer.tv.ui.MainActivity` | Pantalla principal / lanzador | `exported=true`, `singleTop`, `landscape`, `configChanges` amplio, `supportsPictureInPicture=true`; `MAIN`+`LAUNCHER`+`LEANBACK_LAUNCHER` | `0x7f1403f0` (fondo negro, pantalla completa) | 46-52 |
| 2 | `ar.tvplayer.tv.reminders.ui.ReminderPopupActivity` | Ventana emergente de recordatorio | `excludeFromRecents`, affinity `ar.tvplayer.tv.reminders`, action `ar.tvplayer.tv.action.REMINDER` | `0x7f1403f1` (transparente) | 63-68 |
| 3 | `...settings.ui.general.SelectBackupActivity` | Elegir destino/origen de copia | `exported` no declarado | `0x7f1403ec` | 69 |
| 4 | `...settings.ui.general.RestoreBackupActivity` | Restaurar copia abriendo archivo | `exported=true`, affinity `ar.tvplayer.tv.settings`; `VIEW` con `file`/`content`, `text/plain`/`application/octet-stream` | `0x7f1403f1` | 70-79 |
| 5 | `...settings.ui.playlists.wizard.PlaylistWizardActivity` | Asistente de alta de lista | — | `0x7f1403ec` | 80 |
| 6 | `...settings.ui.playlists.PlaylistNameActivity` | Nombrar lista | — | `0x7f1403ec` | 81 |
| 7 | `...settings.ui.playlists.DeletePlaylistActivity` | Confirmar borrado de lista | — | `0x7f1403ec` | 82 |
| 8 | `...settings.ui.tvguide.TvGuideUrlActivity` | URL de fuente EPG | — | `0x7f1403ec` | 83 |
| 9 | `...settings.ui.tvguide.TvGuideSourceNameActivity` | Nombre de fuente EPG | — | `0x7f1403ec` | 84 |
| 10 | `...settings.ui.tvguide.DeleteTvGuideSourceActivity` | Confirmar borrado de fuente EPG | — | `0x7f1403ec` | 85 |
| 11 | `...settings.ui.appearance.LogosFolderActivity` | Seleccionar carpeta de logos | — | `0x7f1403ec` | 86 |
| 12 | `...settings.ui.other.RecordingsFolderActivity` | Seleccionar carpeta de grabaciones | — | `0x7f1403ec` | 87 |
| 13 | `...settings.ui.groupoptions.ResetPositionsActivity` | Confirmar reinicio de posiciones | — | `0x7f1403ec` | 88 |
| 14 | `...settings.ui.commons.ResetWatchTimeActivity` | Confirmar reinicio de tiempo de visionado | — | `0x7f1403ec` | 89 |
| 15 | `...tvguide.ui.CreateChannelGroupActivity` | Crear grupo de canales | — | `0x7f1403ec` | 90 |
| 16 | `...tvguide.ui.CopyChannelsActivity` | Copiar canales entre grupos | — | `0x7f1403ec` | 91 |
| 17 | `...unlock.ui.UnlockPremiumActivity` | Activación Premium | — | `0x7f1403ec` | 92 |
| 18 | `com.parse.ui.login.ParseLoginActivity` | Login/registro de cuenta | `windowSoftInputMode=adjustResize`; meta `PARSE_LOGIN_ENABLED=true`, email como usuario, sin campo nombre | `0x7f1403ee` | 93-97 |
| 19 | `...base.ui.filepicker.FilePickerActivity` | Selector de archivos interno | — | `0x7f1403ec` | 98 |
| 20 | `...base.ui.filepicker.SmbActivity` | Configuración/acceso SMB | — | `0x7f1403ec` | 99 |
| 21 | `...base.ui.UpdateAppActivity` | Actualización in-app | — | `0x7f1403f1` | 100 |
| 22 | `...base.ui.WebViewActivity` | Contenido web incrustado | — | `0x7f1403f1` | 101 |
| 23 | `...base.ui.TermsOfUseActivity` | Términos de uso | — | `0x7f1403f1` | 102 |
| 24 | `ar.tvplayer.core.util.RestartProcessActivity` | Reinicio del proceso | `process=":ar.tvplayer.phoenix"` | `0x7f140188` (Theme.NoTitleBar) | 112 |
| 25 | `com.android.billingclient.api.ProxyBillingActivity` | Diálogo de compra legacy | `exported=false`, `configChanges` | `@android:style/Theme.Translucent.NoTitleBar` | 136 |
| 26 | `com.android.billingclient.api.ProxyBillingActivityV2` | Diálogo de compra actual | `exported=false`, `configChanges` | `@android:style/Theme.Translucent.NoTitleBar` | 137 |
| 27 | `com.google.android.gms.common.api.GoogleApiActivity` | Resolución de errores GMS | `exported=false` | `@android:style/Theme.Translucent.NoTitleBar` | 141 |

**Resolución de themes observada** (`res/values/styles.xml`): `0x7f1403eb` hereda `0x7f140324`, `windowBackground` tematizado y `windowFullscreen=true` (1444-1451); `0x7f1403ec` es translúcido y `windowFullscreen=true` (1452-1464); `0x7f1403ee` translúcido, hereda `vi` (1466-1468); `0x7f1403f0` fondo negro (1484-1486); `0x7f1403f1` fondo transparente y translúcido (1487-1490); `0x7f140188` hereda `Theme.NoTitleBar` (859).

### 18.2 Services (11)

| Clase | Propósito deducido | Banderas | Línea |
|---|---|---|---|
| `androidx.work.impl.foreground.SystemForegroundService` | Ejecución en primer plano de WorkManager | `exported=false`, `foregroundServiceType=dataSync\|mediaPlayback`, `enabled=@bool/0x7f050004` | 53 |
| `ar.tvplayer.tv.base.ScreenOnService` | Mantener/arrancar pantalla al despertar | `exported=false`, `foregroundServiceType=specialUse`, subtipo «Enables app auto-start on device wake-up for quick access» | 103-105 |
| `com.google.firebase.components.ComponentDiscoveryService` | Registro de componentes Firebase | `directBootAware=true`, 12 `ComponentRegistrar` | 120-133 |
| `com.google.android.gms.measurement.AppMeasurementService` | Analítica GMS | `exported=false` | 139 |
| `com.google.android.gms.measurement.AppMeasurementJobService` | Analítica GMS diferida | `permission=BIND_JOB_SERVICE` | 140 |
| `com.google.firebase.sessions.SessionLifecycleService` | Sesiones Firebase (deshabilitado) | `enabled=false` | 142 |
| `androidx.work.impl.background.systemjob.SystemJobService` | Working de WorkManager vía JobScheduler | `exported=true`, `BIND_JOB_SERVICE` | 143 |
| `androidx.room3.MultiInstanceInvalidationService` | Sincronización Room 3 multi-proceso | `directBootAware=true` | 155 |
| `androidx.room.MultiInstanceInvalidationService` | Sincronización Room multi-proceso | `directBootAware=true` | 159 |
| `com.google.android.datatransport.runtime.backends.TransportBackendDiscovery` | Descubrimiento de backend de telemetría | `backend:...CctBackendFactory=cct` | 175-177 |
| `com.google.android.datatransport.runtime.scheduling.jobscheduling.JobInfoSchedulerService` | Envío diferido de telemetría | `BIND_JOB_SERVICE` | 178 |

### 18.3 Receivers (10)

| Clase | Propósito deducido | Banderas / filtros | Línea |
|---|---|---|---|
| `ar.tvplayer.tv.base.BootReceiver` | Arranque tras boot | `enabled=false`, prioridad 999, `BOOT_COMPLETED`+`QUICKBOOT_POWERON` | 106-111 |
| `ar.tvplayer.core.data.repositories.ReminderAlarmReceiver` | Disparo de recordatorios | `exported=false` | 113 |
| `ar.tvplayer.core.data.repositories.RecordingAlarmReceiver` | Disparo de grabaciones | `exported=false` | 114 |
| `ar.tvplayer.core.domain2.ScheduleExactAlarmPermissionReceiver` | Cambio de permiso de alarmas exactas | `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` | 115-119 |
| `com.google.android.gms.measurement.AppMeasurementReceiver` | Analítica GMS | `enabled=true`, `exported=false` | 138 |
| `androidx.work.impl.utils.ForceStopRunnable$BroadcastReceiver` | Rearranque de WorkManager | `enabled=true` | 144 |
| `androidx.work.impl.background.systemalarm.RescheduleReceiver` | Reprogramación (deshabilitado) | `enabled=false`, `BOOT_COMPLETED` | 145-149 |
| `androidx.work.impl.diagnostics.DiagnosticsReceiver` | Diagnóstico WorkManager | `exported=true`, `permission=DUMP` | 150-154 |
| `androidx.profileinstaller.ProfileInstallReceiver` | Instalación de perfiles | `exported=true`, `permission=DUMP`, 4 acciones | 161-174 |
| `com.google.android.datatransport...AlarmManagerSchedulerBroadcastReceiver` | Envío de telemetría por alarma | `exported=false` | 179 |

### 18.4 Providers (2)

| Clase | Propósito | Banderas | Línea |
|---|---|---|---|
| `androidx.core.content.FileProvider` | Compartir archivos (authority `ar.tvplayer.tv.fileprovider`) | `exported=false`, `grantUriPermissions=true`, `@xml/file_paths` | 54-56 |
| `androidx.startup.InitializationProvider` | Inicialización automática de EmojiCompat, ProcessLifecycle, ProfileInstaller y OkHttp Platform | `exported=false`, authority `ar.tvplayer.tv.androidx-startup` | 57-62 |

---

## 19. Mapa de dependencias principales

**OBSERVADO:** paquetes presentes en `smali_classes3/` (o declarados en `AndroidManifest.xml`). **Versión:** archivos `META-INF/*.version` en `unknown/META-INF/` (o valor literal del manifiesto). **Rol:** INFERIDO.

| Paquete / biblioteca | Versión observada | Evidencia | Rol inferido |
|---|---|---|---|
| AndroidX AppCompat | 1.8.0-alpha01 | `smali_classes3/androidx/appcompat/`, `unknown/META-INF/androidx/appcompat_appcompat.version` | UI base, `SearchView`, `SwitchCompat`, menús |
| AndroidX Fragment | 1.9.0-alpha01 | `smali_classes3/androidx/fragment/app/`, `...fragment.version` | Fragments (los de la app no están en smali) |
| AndroidX Leanback | 1.3.0-alpha02 (+ grid 1.1.0-alpha02, preference 1.2.0) | `smali_classes3/androidx/leanback/`, `res/layout/APKTOOL_RENAMED_0x7f0e00a6-0x7f0e00aa.xml`, `ol.xml` | UI de TV: `VerticalGridView`, GuidedStep, búsqueda, ajustes |
| AndroidX Preference | 1.2.1 | `smali_classes3/androidx/preference/`, `res/layout/APKTOOL_RENAMED_0x7f0e00dc.xml`, `dg.xml` | Pantallas de ajustes con `SeekBar`, `Spinner`, `Switch` |
| AndroidX RecyclerView | 1.4.0 | `smali_classes3/androidx/recyclerview/widget/`, `res/layout/APKTOOL_RENAMED_0x7f0e003f.xml` | Listas de canales, programas y elementos |
| AndroidX Media3 / ExoPlayer | — | `smali_classes3/androidx/media3/exoplayer/` (incl. `hls`, `dash`, `rtsp`, `smoothstreaming`, `drm`, `offline`, `image`, `audio`, `video`, `ffmpeg`); `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:4` | Reproductor, `SubtitleView`, `AspectRatioFrameLayout` |
| AndroidX Media (legacy) | 1.0.0 | `smali_classes3/androidx/media/`, `...media.version` | Compatibilidad de sesiones multimedia |
| AndroidX WorkManager | 2.11.2 | `smali_classes3/androidx/work/`, `AndroidManifest.xml:53,143-154` | Actualizaciones y tareas en segundo plano |
| AndroidX Room / Room3 | 2.7.0 / 3.0.0-rc01 | `unknown/META-INF/androidx/room/room-runtime.version`, `...room3/room3-runtime.version`, `AndroidManifest.xml:155,159` | Persistencia local (ambas generaciones declaradas) |
| AndroidX SQLite (bundled/async/framework) | 2.7.0-rc01 | `smali_classes3/androidx/sqlite/`, `unknown/META-INF/androidx/sqlite/*.version` | Motor SQLite subyacente |
| AndroidX DataStore Preferences | 1.1.7 | `smali_classes3/androidx/datastore/preferences/`, `...datastore-preferences.version` | Preferencias de usuario |
| AndroidX Lifecycle | 2.11.0 | `smali_classes3/androidx/lifecycle/`, `AndroidManifest.xml:59` | Ciclo de vida de activities/fragments |
| AndroidX Core / Activity | 1.19.0 / 1.8.1 | `smali_classes3/androidx/core/`, `AndroidManifest.xml:54-56`, `unknown/META-INF/androidx/activity_activity.version` | `FileProvider`, permisos, startup |
| AndroidX ConstraintLayout | 2.2.1 | `smali_classes3/androidx/constraintlayout/`, `...version` | Layouts complejos |
| AndroidX Startup | 1.2.0 | `AndroidManifest.xml:57-62`, `smali_classes3/androidx/startup/` | Inicialización de OkHttp, Firebase/EmojiCompat |
| AndroidX Window | 1.0.0 | `smali_classes3/androidx/window/`, `AndroidManifest.xml:157-158` | Integración con ventanas/plegables |
| AndroidX ProfileInstaller | 1.4.1 | `smali_classes3/androidx/profileinstaller/`, `assets/dexopt/baseline.prof`, `AndroidManifest.xml:60,161-174` | Perfiles de compilación |
| OkHttp | — | `smali_classes3/okhttp3/`, `AndroidManifest.xml:61` (`PlatformInitializer`), `res/values/styles.xml` sin impacto | Cliente HTTP |
| Retrofit | — | `smali_classes3/retrofit2/` | Cliente API tipado |
| Glide (+ integración OkHttp) | — | `smali_classes3/com/bumptech/glide/`, `com/bumptech/glide/integration/okhttp3/`, `AndroidManifest.xml:134` | Carga de imágenes/logos |
| Firebase Crashlytics | — | `smali_classes3/com/google/firebase/crashlytics/`, `AndroidManifest.xml:45,120-122` | Informes de fallos |
| Firebase Remote Config | — | `smali_classes3/com/google/firebase/remoteconfig/`, `AndroidManifest.xml:123-124` | Configuración remota |
| Firebase Installations / Sessions / ABT | — | `smali_classes3/com/google/firebase/installations/`, `sessions/`, `abt/`, `AndroidManifest.xml:125-131` | Identidad de instalación y experimentos |
| Google Play Billing | 9.1.0 | `AndroidManifest.xml:135-137` (`com.google.android.play.billingclient.version`), `smali_classes3/com/google/android/gms/internal/play_billing/` | Compras y suscripciones |
| Google Mobile Services (measurement, auth, tasks) | — | `smali_classes3/com/google/android/gms/`, `AndroidManifest.xml:138-142` | Analítica y resolución de errores de servicios |
| Google DataTransport | — | `smali_classes3/com/google/android/datatransport/`, `AndroidManifest.xml:175-179` | Cola de eventos |
| Material Components | 1.14.0 | `smali_classes3/com/google/android/material/`, `...material.version` | Componentes visuales complementarios |
| Parse | — | `AndroidManifest.xml:93-97` (`com.parse.ui.login.ParseLoginActivity`) | Login/registro (clase no presente en smali) |
| SMBJ / Rapid7 DCE-RPC | — | `smali_classes3/com/hierynomus/smbj/`, `smali_classes3/com/rapid7/client/dcerpc/` | Acceso a recursos SMB |
| Gson / Moshi | — | `smali_classes3/com/google/gson/`, `smali_classes3/com/squareup/moshi/` | Serialización JSON |
| Kotlin / Coroutines / Serialization | Coroutines 1.11.0 | `smali_classes3/kotlin/`, `kotlinx/coroutines/`, `kotlinx/serialization/`, `unknown/META-INF/kotlinx_coroutines_core.version` | Concurrencia y serialización |
| Zip4j | — | `smali_classes3/net/lingala/zip4j/` | Lectura de archivos comprimidos (INFERIDO: backups) |
| Bouncy Castle / Tink | — | `smali_classes3/org/bouncycastle/`, `com/google/crypto/tink/` | Criptografía y firma de datos |
| EventBus (MBassador) | — | `smali_classes3/net/engio/mbassy/bus/` | Comunicación entre componentes |

---

## 20. Lagunas y no determinados

- **No determinado por evidencia estática:** fragments propios de `ar.tvplayer.tv.ui.*`, sus layouts, listeners y transiciones internas. No hay ni una sola clase `Fragment` de la app en `smali*/`; solo las de AndroidX (`smali_classes3/androidx/fragment/app/`).
- **No determinado por evidencia estática:** el contenido de los 92 layouts cifrados y de los 13 `res/xml/*` cifrados; por tanto, la jerarquía visual real de EPG, lista de canales, ajustes y diálogos de la app.
- **No determinado por evidencia estática:** valores por defecto de preferencias, claves de `DataStore`, URLs de servicios y comportamiento de red.
- **No determinado por evidencia estática:** orden exacto de los ítems en cada menú y las acciones enlazadas a cada botón del mando; solo se conocen las etiquetas disponibles.
- El APK no fue ejecutado: ninguna afirmación de este documento describe comportamiento observado en runtime.
