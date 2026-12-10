# 06 — Configuración y preferencias (TiviMate 5.3.3)

Unidad T4 de la especificación ODD (`odd/tasks/tivimate-ui-spec.md`, S2). Cubre el sistema de ajustes, las opciones visibles, las claves/literales recuperables, los valores por defecto observables y los permisos con sus textos de explicación.

## Convenciones de evidencia

- **OBSERVADO**: contenido literal leído en el artefacto decodificados por apktool 3.0.1. Todas las rutas son relativas a `decoded/`.
- **INFERIDO**: conclusión derivada de ese contenido; el APK **no se ejecutó**, por lo que no hay "comportamiento observado en runtime".
- Los identificadores de recursos están ofuscados: apktool conservó muchos como `APKTOOL_RENAMED_0x7f13xxxx` y otros como nombres cortos (`h7`, `auto`, `pg`). Se citan tal cual aparecen.
- `res/values-es/strings.xml` contiene 925 líneas (923 entradas `<string>`); es la fuente principal de etiquetas, diálogos y mensajes.

---

## 1. Límite crítico de evidencia: las pantallas `PreferenceScreen` están cifradas

**OBSERVADO**: los 13 archivos de `res/xml/` que deberían contener las pantallas de preferencias no son XML legible, sino un único elemento con un bloque binario codificado en base64. Cada uno empieza con un prefijo de 32 dígitos hexadecimales (MD5 aparente), 8 bytes de longitud little-endian, 8 bytes adicionales y el payload base64. El primer campo little-endian coincide exactamente con el número de bytes decodificados del payload, lo que indica un contenedor con longitud explícita.

| Archivo (`res/xml/`) | Prefijo hexadecimal (32) | Cabecera (16 hex) | Bytes del payload | Tamaño de archivo |
|---|---|---|---:|---:|
| `settings.xml` | `AD371640CE5B9D26D5476E247D40A9C7F8` | `F8010000A0020000` | 504 | 766 |
| `settings_general.xml` | `E459C57A688E76149C29BD1EDB9542F5B` | `BA020000A4030000` | 698 | 1026 |
| `settings_appearance.xml` | `C61F8D34F9640772BE6FF5504A7F3393` | `050C000008100000` | 3077 | 4198 |
| `settings_playback.xml` | `40CDB1DC064BB7AB38BDC9B8B550834A` | `3A050000F8060000` | 1338 | 1878 |
| `settings_other.xml` | `D5F60C9825246EFFAD8674FC963F5A1E` | `78030000A0040000` | 888 | 1278 |
| `settings_about.xml` | `D4C7D59FC5ED16EAACB7ADFB76F6220B` | `E8020000E0030000` | 744 | 1086 |
| `settings_parental_controls.xml` | `7263205C1D4B13810A135838AE502760` | `95030000C8040000` | 917 | 1318 |
| `settings_remote_control.xml` | `643E88429D29C8C41C4EF0262E32FC25` | `CA04000064060000` | 1226 | 1730 |
| `ac.xml` | `5F978D26E5D9FC7F27E7F54256C2C89E` | `6F03000094040000` | 879 | 1266 |
| `dn.xml` | `475CCC36856BFB063F2CB4523670CFE7` | `2C01000090010000` | 300 | 494 |
| `APKTOOL_RENAMED_0x7f170002.xml` | `D4B60DA45CCD8387ACC675C0EFD6B766` | `9F0100002C020000` | 415 | 650 |
| `APKTOOL_RENAMED_0x7f170004.xml` | `C3442C7D4BC5C13ABB345419F8DEF5DB` | `870400000C060000` | 1159 | 1642 |
| `APKTOOL_RENAMED_0x7f170013.xml` | `E8920110532BFDF890E27974E030C919` | `8F0200006C030000` | 655 | 970 |

**Consecuencia (OBSERVADO)**: en ninguno de esos archivos existe un atributo `android:key`, `android:title`, `android:summary`, `android:defaultValue`, `android:dependency` ni una etiqueta `SwitchPreference` / `ListPreference` / `EditTextPreference` legible. **No se pueden inventar**. El catálogo de la sección 3 se reconstruye a partir de los recursos de cadena y del manifiesto, no de los XML de preferencias.

**OBSERVADO**: los únicos XML legibles de `res/xml/` son:

- `file_paths.xml`: `<paths><root-path name="root" path="."/><cache-path name="apk" path="apk"/></paths>`. Define los directorios expuestos por `FileProvider` (autoridad `ar.tvplayer.tv.fileprovider`, `AndroidManifest.xml:54-56`).
- `splits0.xml`: lista de idiomas `ar, bg, cs, da, de, el, es, ...` dentro de `<splits><module name="">`.

**OBSERVADO**: el DEX contiene las clases de soporte `androidx/preference/` — `PreferenceScreen`, `PreferenceCategory`, `Preference`, `SwitchPreference`, `SwitchPreferenceCompat`, `TwoStatePreference`, `CheckBoxPreference`, `ListPreference`, `DropDownPreference`, `EditTextPreference`, `MultiSelectListPreference`, `SeekBarPreference`, `DialogPreference`, `PreferenceGroup` (`smali_classes3/androidx/preference/*.smali`) y `androidx/leanback/preference/LeanbackSettingsRootView.smali`. **INFERIDO**: el sistema usa el stack AndroidX Preference con tema Leanback, pero no puede afirmarse qué tipo concreto corresponde a cada opción porque los XML están cifrados.

**OBSERVADO adicional**: `AndroidManifest.xml:44` declara `android:name=".ProtectedTvPlayerApplication"`, `res/xml/` cifrado y un `assets/assets.dat` de 1.792.629 bytes (`assets/assets.dat`); en el árbol smali solo hay dos clases bajo `ar/tvplayer/` (`smali/ar/tvplayer/tv/LibTvPlayerApplication.smali`, `ProtectedTvPlayerApplication.smali`), mientras que las actividades del manifiesto se referencian desde clases ofuscadas (p. ej. `smali_classes3/ˁʖ.smali:5377` referencia `Lar/tvplayer/tv/ui/MainActivity;`). **INFERIDO**: parte del código de UI se entrega protegido/cifrado y no es reconstruible con el decode estático disponible.

---

## 2. Mapa de pantallas de ajustes declaradas

**OBSERVADO** — `AndroidManifest.xml:63-102`, todas con `android:theme` y sin `android:exported` explícito salvo donde se indica:

| Actividad | Tema (`@style/...`) | Propiedades | Función (INFERIDA por nombre + cadenas) |
|---|---|---|---|
| `ar.tvplayer.tv.settings.ui.general.SelectBackupActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Seleccionar destino/origen de copia de seguridad |
| `ar.tvplayer.tv.settings.ui.general.RestoreBackupActivity` | `APKTOOL_RENAMED_0x7f1403f1` | `exported=true`, `excludeFromRecents=true`, `taskAffinity=ar.tvplayer.tv.settings` | Restaurar copia desde `file://`/`content://` |
| `ar.tvplayer.tv.settings.ui.playlists.wizard.PlaylistWizardActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Asistente de alta de lista |
| `ar.tvplayer.tv.settings.ui.playlists.PlaylistNameActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Nombrar/renombrar lista |
| `ar.tvplayer.tv.settings.ui.playlists.DeletePlaylistActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Confirmar borrado de lista |
| `ar.tvplayer.tv.settings.ui.tvguide.TvGuideUrlActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Introducir URL de fuente EPG |
| `ar.tvplayer.tv.settings.ui.tvguide.TvGuideSourceNameActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Nombrar fuente EPG |
| `ar.tvplayer.tv.settings.ui.tvguide.DeleteTvGuideSourceActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Confirmar borrado de fuente EPG |
| `ar.tvplayer.tv.settings.ui.appearance.LogosFolderActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Elegir carpeta de logos |
| `ar.tvplayer.tv.settings.ui.other.RecordingsFolderActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Elegir carpeta de grabaciones |
| `ar.tvplayer.tv.settings.ui.groupoptions.ResetPositionsActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Restablecer posiciones de canales del grupo |
| `ar.tvplayer.tv.settings.ui.commons.ResetWatchTimeActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Reiniciar tiempo de visionado |
| `ar.tvplayer.tv.tvguide.ui.CreateChannelGroupActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Crear grupo de canales |
| `ar.tvplayer.tv.tvguide.ui.CopyChannelsActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Copiar canales entre grupos |
| `ar.tvplayer.tv.unlock.ui.UnlockPremiumActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Activación/compra Premium |
| `ar.tvplayer.tv.base.ui.filepicker.FilePickerActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Selector de archivos del sistema |
| `ar.tvplayer.tv.base.ui.filepicker.SmbActivity` | `APKTOOL_RENAMED_0x7f1403ec` | — | Parámetros de conexión SMB |
| `ar.tvplayer.tv.base.ui.UpdateAppActivity` | `APKTOOL_RENAMED_0x7f1403f1` | — | Actualización in-app |
| `ar.tvplayer.tv.base.ui.WebViewActivity` | `APKTOOL_RENAMED_0x7f1403f1` | — | Contenido web incrustado |
| `ar.tvplayer.tv.base.ui.TermsOfUseActivity` | `APKTOOL_RENAMED_0x7f1403f1` | — | Términos de uso |
| `com.parse.ui.login.ParseLoginActivity` | `APKTOOL_RENAMED_0x7f1403ee` | `windowSoftInputMode=adjustResize`; meta `PARSE_LOGIN_ENABLED=true`, `PARSE_LOGIN_EMAIL_AS_USERNAME=true`, `PARSE_SIGNUP_NAME_FIELD_ENABLED=false` | Login/registro con Parse |

**OBSERVADO**: la raíz de navegación es `ar.tvplayer.tv.ui.MainActivity` (`AndroidManifest.xml:46-52`), con `MAIN`, `LAUNCHER` y `LEANBACK_LAUNCHER`, `launchMode=singleTop`, `screenOrientation=landscape` y `supportsPictureInPicture=true`.

---

## 3. Catálogo de opciones disponibles (reconstruido de cadenas)

Cada fila es **OBSERVADO** en `res/values-es/strings.xml` (ID exacto y número de línea). La agrupación por módulo es **INFERIDA** del significado del texto y de los nombres de actividad; los XML cifrados impiden confirmar la jerarquía real de `PreferenceCategory`.

### 3.1 General y sistema

| # | ID del recurso | Etiqueta / texto (español) | Línea |
|---:|---|---|---:|
| 1 | `APKTOOL_RENAMED_0x7f1302e6` | General | 529 |
| 2 | `APKTOOL_RENAMED_0x7f1302fc` | Idioma | 552 |
| 3 | `APKTOOL_RENAMED_0x7f1302fb` | Teclado | 551 |
| 4 | `APKTOOL_RENAMED_0x7f130319` | Sistema | 553 |
| 5 | `APKTOOL_RENAMED_0x7f1302b4` | Fuente por defecto | 475 |
| 6 | `APKTOOL_RENAMED_0x7f1303f2` | Usar fuente por defecto | 775 |
| 7 | `APKTOOL_RENAMED_0x7f13027b` | Abrir aplicación al encender | 418 |
| 8 | `APKTOOL_RENAMED_0x7f13027c` | Abrir aplicación tras despertar del modo suspensión | 419 |
| 9 | `APKTOOL_RENAMED_0x7f13027d` | Puede que no funcione en todos los dispositivos (resumen) | 420 |
| 10 | `APKTOOL_RENAMED_0x7f1303db` | Abrir el último canal reproducido al abrir la app | 751 |
| 11 | `APKTOOL_RENAMED_0x7f13027e` | Actualizar automáticamente la app | 421 |
| 12 | `APKTOOL_RENAMED_0x7f1302fa` | Únete a las pruebas Beta | 550 |
| 13 | `APKTOOL_RENAMED_0x7f130294` | Buscar actualizaciones | 443 |
| 14 | `APKTOOL_RENAMED_0x7f13031e` | Último estado de actualización | 554 |
| 15 | `APKTOOL_RENAMED_0x7f1302ae` | Confirmar salir de la APP con dos pulsaciones del botón Atrás | 469 |
| 16 | `APKTOOL_RENAMED_0x7f130357` | Vuelve a pulsar para salir (mensaje) | 617 |
| 17 | `APKTOOL_RENAMED_0x7f130389` | ¿Reiniciar aplicación? | 667 |
| 18 | `APKTOOL_RENAMED_0x7f130229` | Reiniciar | 340 |
| 19 | `APKTOOL_RENAMED_0x7f1302c9` | Activar para TV | 497 |
| 20 | `APKTOOL_RENAMED_0x7f1302ca` | Activar para VOD | 498 |
| 21 | `APKTOOL_RENAMED_0x7f1302cb` | Habilitar lista de reproducción | 499 |
| 22 | `APKTOOL_RENAMED_0x7f1303d0` | Cambiar al modo picture-in-picture al pulsar el botón Home | 740 |
| 23 | `APKTOOL_RENAMED_0x7f1302ed` | Botones ocultos | 537 |
| 24 | `APKTOOL_RENAMED_0x7f130400` | Botones visibles | 788 |

### 3.2 Apariencia

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 25 | `APKTOOL_RENAMED_0x7f130274` | Apariencia | 410 |
| 26 | `f0` | Color del tema | 466 |
| 27 | `APKTOOL_RENAMED_0x7f130243` | Color del realce | 361 |
| 28 | `APKTOOL_RENAMED_0x7f130398` | Color de selección | 683 |
| 29 | `APKTOOL_RENAMED_0x7f130280` | Color de fondo | 423 |
| 30 | `APKTOOL_RENAMED_0x7f13029a` … `APKTOOL_RENAMED_0x7f1302ad` | Paleta: Ámbar, Negro, Azul, Gris azulado, Marrón, Cian, Oscuro, Gris oscuro, Verde, Gris, Indigo, Lima, Naranja, Rosado, Morada, Rojo, Verde azulado, Blanco, Amarillo | 449-468 |
| 31 | `APKTOOL_RENAMED_0x7f1302e0` | Tamaño de fuente | 523 |
| 32 | `APKTOOL_RENAMED_0x7f130345`, `APKTOOL_RENAMED_0x7f1302e2`, `APKTOOL_RENAMED_0x7f1302e3` / `APKTOOL_RENAMED_0x7f1303fd` | Grande, Mediano, Pequeño, Muy grande | 597-600, 524-526, 785 |
| 33 | `APKTOOL_RENAMED_0x7f1303fb` | Transparencia de la interfaz de usuario, % | 783 |
| 34 | `APKTOOL_RENAMED_0x7f1303d5` | Transparencia | 745 |
| 35 | `APKTOOL_RENAMED_0x7f1303d6`-`0x7f1303d8` | Alto / Bajo / Medio | 746-748 |
| 36 | `APKTOOL_RENAMED_0x7f130286` / `0x7f130285` | Abajo a la derecha / Abajo a la izquierda | 429 / 428 |
| 37 | `APKTOOL_RENAMED_0x7f1303d3` / `0x7f1303d4` | Arriba a la izquierda / Arriba a la derecha | 743 / 744 |
| 38 | `APKTOOL_RENAMED_0x7f130298` | Posición (del reloj) | 447 |
| 39 | `APKTOOL_RENAMED_0x7f130299` | Tamaño (del reloj) | 448 |
| 40 | `APKTOOL_RENAMED_0x7f1303a4` | Mostrar reloj | 695 |
| 41 | `APKTOOL_RENAMED_0x7f1303a8` | Mostrar fecha en reloj | 699 |
| 42 | `APKTOOL_RENAMED_0x7f130287` | Estilo de cartas | 430 |
| 43 | `APKTOOL_RENAMED_0x7f1303a1` | Mostrar icono de "Bajo demanda" en la lista de canales | 692 |
| 44 | `APKTOOL_RENAMED_0x7f1303a2` | Mostrar nombres de canales | 693 |
| 45 | `APKTOOL_RENAMED_0x7f1303a5` — `tu` | Mostrar número de canal | 694 |
| 46 | `APKTOOL_RENAMED_0x7f1303dd` | Nombres de canales en 2 líneas | 753 |
| 47 | `pt` | Permitir dos líneas para mostrar el título de los programas | 754 |
| 48 | `APKTOOL_RENAMED_0x7f1303b3` / `jp` | Mostrar la resolución de vídeo en vez de etiquetas / "1920x1080" en vez de "FHD" | 710-711 |
| 49 | `APKTOOL_RENAMED_0x7f1302ef` / `0x7f1302f1` / `0x7f1302f2` / `0x7f1302f3` | Destacar el canal actual con color / resaltar programas actuales / solo el progreso | 539-542 |
| 50 | `APKTOOL_RENAMED_0x7f1303a6` | Mostrar programas actuales | 697 |
| 51 | `APKTOOL_RENAMED_0x7f1303a7` | Mostrar indicador de tiempo actual a tamaño completo | 698 |
| 52 | `APKTOOL_RENAMED_0x7f1303a9` | Mostrar descripción solo al cambiar de canal | 700 |
| 53 | `al` | Mostrar descripción del programa | 707 |
| 54 | `APKTOOL_RENAMED_0x7f130261` | Mostrar descripción del programa (variante) | 391 |
| 55 | `APKTOOL_RENAMED_0x7f13025e` | Mostrar panel de información | 388 |
| 56 | `APKTOOL_RENAMED_0x7f13025f` | Mostrar panel de información y panel de control | 389 |
| 57 | `APKTOOL_RENAMED_0x7f1303ac` | Mostrar panel de información en la parte inferior al cambiar de canales | 703 |
| 58 | `APKTOOL_RENAMED_0x7f1303a0` | Mostrar la pantalla en negro al cambiar de canales | 691 |
| 59 | `APKTOOL_RENAMED_0x7f1303ad` | Mostrar propiedades de vídeo/audio | 704 |
| 60 | `APKTOOL_RENAMED_0x7f1303ae` | Mostrar grupos añadidos recientemente | 705 |
| 61 | `o2` | Mostrar nombre de lista y grupo | 706 |
| 62 | `APKTOOL_RENAMED_0x7f13039d`, `fo`, `APKTOOL_RENAMED_0x7f1303aa`, `APKTOOL_RENAMED_0x7f13039e` | Mostrar la categoría de "Todos los canales", "Todas las listas", "Favoritos", todos los grupos | 688, 806, 701, 689 |
| 63 | `APKTOOL_RENAMED_0x7f1303ab` | Mostrar el botón "Historial" | 702 |
| 64 | `APKTOOL_RENAMED_0x7f1303b2` | Mostrar el botón "Guía de TV" | 709 |
| 65 | `APKTOOL_RENAMED_0x7f13025a` / `0x7f13025b` | Mostrar la lista de canales en modo superposición / previsualización | 384-385 |
| 66 | `APKTOOL_RENAMED_0x7f130258` / `b9` | Mostrar grupo de lista de canales en modo solapado / preview | 382-383 |
| 67 | `APKTOOL_RENAMED_0x7f130262` / `0x7f130263` | Mostrar grupos de guías de TV en modo superpuesto / vista previa | 392-393 |
| 68 | `sj` / `APKTOOL_RENAMED_0x7f130265` | Mostrar guía de TV en modo superpuesto / vista previa | 394-395 |
| 69 | `APKTOOL_RENAMED_0x7f130336` | Tiempo de muestra del panel, segundos | 580 |
| 70 | `APKTOOL_RENAMED_0x7f130335` | Modo de superposición | 579 |
| 71 | `APKTOOL_RENAMED_0x7f130359` / `0x7f13035a` | Previsualización / Modo de previsualización | 619-620 |
| 72 | `APKTOOL_RENAMED_0x7f1302e5` | Tiempo de espera cambio a Pantalla completa, segundos | 528 |
| 73 | `APKTOOL_RENAMED_0x7f13027e` (contexto) | Transparencias y tiempos de muestra personalizables (beneficio Premium) | 254 |
| 74 | `APKTOOL_RENAMED_0x7f130295` | Limpiar la caché de los logos | 445 |
| 75 | `pp` | Se ha limpiado la caché de los logos | 557 |

### 3.3 Reproducción y reproductor

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 76 | `APKTOOL_RENAMED_0x7f130341` | Reproducción | 591 |
| 77 | `APKTOOL_RENAMED_0x7f130342` | Reproductor | 592 |
| 78 | `APKTOOL_RENAMED_0x7f130343` / `0x7f130344` | Tamaño del buffer + resumen (descarga previa; puede aumentar el retardo al cambiar de canal) | 593-596 |
| 79 | `APKTOOL_RENAMED_0x7f130345`-`0x7f130348` | Pequeña / Medio / Grande / Muy grande (valores de buffer) | 597-600 |
| 80 | `h` / `APKTOOL_RENAMED_0x7f130277` | Descodificador de audio + resumen (software si hay fallos con hardware) | 412-413 |
| 81 | `APKTOOL_RENAMED_0x7f1303fe` / `0x7f1303ff` | Descodificación de vídeo + resumen | 786-787 |
| 82 | `APKTOOL_RENAMED_0x7f130278` | Audio passthrough | 414 |
| 83 | `APKTOOL_RENAMED_0x7f130279` / `0x7f13027a` | Auto frame rate (AFR) + resumen | 415-417 |
| 84 | `APKTOOL_RENAMED_0x7f1303cd` | Cambiar tasa de fotogramas a 50/60 FPS | 737 |
| 85 | `fh` | Cambiar tasa de refresco de pantalla | 738 |
| 86 | `APKTOOL_RENAMED_0x7f1303cf` | Cambiar la resolución de la pantalla | 739 |
| 87 | `APKTOOL_RENAMED_0x7f1303da` | Reproducción tunelizada | 750 |
| 88 | `APKTOOL_RENAMED_0x7f13026f` / `0x7f130270` | Corrección Amlogic + resumen (calidad en chipsets Amlogic) | 405-406 |
| 89 | `APKTOOL_RENAMED_0x7f130271` / `0x7f130272` | Utilizar animación en el scrolling de canales / Transición animada | 407-408 |
| 90 | `APKTOOL_RENAMED_0x7f130273` | Es necesario reiniciar la aplicación para aplicar los cambios | 409 |
| 91 | `APKTOOL_RENAMED_0x7f1303f5` | Utilizar reproductor de vídeo externo | 778 |
| 92 | `nh` | Abrir en un reproductor externo | 371 |
| 93 | `APKTOOL_RENAMED_0x7f130425` | No se han encontrado reproductores externos para este formato | 823 |
| 94 | `APKTOOL_RENAMED_0x7f130349` | Opciones de búsqueda del reproductor | 601 |
| 95 | `APKTOOL_RENAMED_0x7f1301c0` | Multi-vista | 206 |
| 96 | `APKTOOL_RENAMED_0x7f1301c1` | Tu proveedor puede limitar tu número de conexiones simultáneas | 207 |
| 97 | `APKTOOL_RENAMED_0x7f130330` | Conexiones Máximas | 573 |
| 98 | `APKTOOL_RENAMED_0x7f1303b5`-`0x7f1303b8`, `pe` | Saltar paso en FF / RW / barra temporal atrás / adelante | 712-716 |
| 99 | `APKTOOL_RENAMED_0x7f130397` | Selecciona pista de audio surround por defecto | 682 |
| 100 | `APKTOOL_RENAMED_0x7f1301ad` | Pistas de audio | 187 |
| 101 | `APKTOOL_RENAMED_0x7f1301d5` | Pistas de vídeo | 227 |
| 102 | `APKTOOL_RENAMED_0x7f1301ac` / `0x7f1301aa` / `0x7f1301ab` | Desplazamiento de audio; Aplicar a todos los canales; Aplicar a todas las películas y series | 186, 184-185 |
| 103 | `APKTOOL_RENAMED_0x7f1301d2` / `s7` | Temporizador de función sueño: activo / inactivo | 224 / 223 |
| 104 | `APKTOOL_RENAMED_0x7f1302c4`-`0x7f1302c8` | Durante diez minutos / 1 hora / dos horas / treinta minutos | 493-496 |
| 105 | `APKTOOL_RENAMED_0x7f1303e0` | UDP proxy (dirección:puerto) | 756 |
| 106 | `APKTOOL_RENAMED_0x7f1301b5` / `uc`,`kh`,`0x7f1301b8`,`ns` | Modo de pantalla: Completo / Normal / Reducido / Zoom | 195-199 |
| 107 | `APKTOOL_RENAMED_0x7f1301cc` | Buscar y añadir | 218 |
| 108 | `APKTOOL_RENAMED_0x7f130474` | Reproducción automática del próximo episodio | 904 |

### 3.4 Guía de TV / EPG

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 109 | `qo` | EPG | 504 |
| 110 | `APKTOOL_RENAMED_0x7f1302d2` | Fuentes de EPG | 506 |
| 111 | `APKTOOL_RENAMED_0x7f1302d6` | URL EPG | 510 |
| 112 | `APKTOOL_RENAMED_0x7f1302d7` | Ingrese la URL de EPG. Solo formato XMLTV; debe asignarse como principal o adicional en la configuración de la lista | 511-514 |
| 113 | `APKTOOL_RENAMED_0x7f13034b` | URL de EPG para la lista de reproducción (solo XMLTV; editable después) | 603-604 |
| 114 | `APKTOOL_RENAMED_0x7f1303c3` / `0x7f1303c4` | Nombre de la fuente / Introduce el nombre de la fuente de EPG | 727-728 |
| 115 | `APKTOOL_RENAMED_0x7f1302d5` | Desplazamiento de tiempo EPG, h: min | 509 |
| 116 | `APKTOOL_RENAMED_0x7f1303d2` | Desplazamiento de tiempo, h:min | 742 |
| 117 | `APKTOOL_RENAMED_0x7f1303c7` | Desplazamiento de tiempo de inicio, h:min:seg | 731 |
| 118 | `APKTOOL_RENAMED_0x7f1302d8` | Prioridad de fuentes EPG | 508 |
| 119 | `APKTOOL_RENAMED_0x7f13028a` | Cambiar la prioridad de las fuentes | 433 |
| 120 | `APKTOOL_RENAMED_0x7f1302d1` | Ya existe una fuente EPG con la misma URL | 505 |
| 121 | `bp` | Esta fuente de EPG no está vinculada a ninguna lista; asignarla como principal o adicional | 725-726 |
| 122 | `APKTOOL_RENAMED_0x7f1302d3` | Las fuentes EPG deben asignarse como fuente principal o adicional | 507 |
| 123 | `APKTOOL_RENAMED_0x7f130416` | Asignar EPG | 807 |
| 124 | `APKTOOL_RENAMED_0x7f1303e7` | Actualizar EPG | 764 |
| 125 | `APKTOOL_RENAMED_0x7f1303ea` | Intervalo de actualización, horas | 767 |
| 126 | `APKTOOL_RENAMED_0x7f1303eb` | Actualizar al abrir la app | 768 |
| 127 | `v1` | Actualizar cuando haya cambios en la lista | 769 |
| 128 | `APKTOOL_RENAMED_0x7f130338` | Últimos días para mantener EPG | 582 |
| 129 | `APKTOOL_RENAMED_0x7f1302c4` | Duración, días | 492 |
| 130 | `APKTOOL_RENAMED_0x7f130295` | Limpiar EPG | 444 |
| 131 | `APKTOOL_RENAMED_0x7f130237` | Mostrar programas pasados aunque no sean bajo demanda | 352 |
| 132 | `APKTOOL_RENAMED_0x7f1303cb` | Guardar descripciones de los programas | 735 |
| 133 | `APKTOOL_RENAMED_0x7f1302c1` | Atenuar programas pasados | 489 |
| 134 | `APKTOOL_RENAMED_0x7f130427` / `np` | Escaneo completo + resumen (por defecto escaneo parcial) | 825-829 |
| 135 | `APKTOOL_RENAMED_0x7f1303f1` | Utilizar el botón "Atrás" para volver a los programas actuales | 774 |
| 136 | `APKTOOL_RENAMED_0x7f130252` | Volver a los programas actuales | 376 |
| 137 | `APKTOOL_RENAMED_0x7f1303c9` / `0x7f1303ca` | Permanecer en la Guía TV al cambiar de canales / en modo incrustado | 733-734 |
| 138 | `ci` | Mantenerse en la pantalla de búsqueda al cambiar de canal | 353 |
| 139 | `APKTOOL_RENAMED_0x7f130235` | Mostrar los canales favoritos al principio | 350 |
| 140 | `APKTOOL_RENAMED_0x7f1303e5`-`0x7f1303e9` | Mensajes de resultado de actualización de listas/EPG | 761-766 |

### 3.5 Listas, canales y grupos

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 141 | `APKTOOL_RENAMED_0x7f130354` | Listas | 614 |
| 142 | `APKTOOL_RENAMED_0x7f130353` | URL de la lista | 613 |
| 143 | `APKTOOL_RENAMED_0x7f13034e` | Nombre de la lista | 608 |
| 144 | `APKTOOL_RENAMED_0x7f130351` | Tipo de lista | 611 |
| 145 | `APKTOOL_RENAMED_0x7f13031f` | Seleccionar una lista local (archivo *.m3u / *.m3u8) | 555 |
| 146 | `APKTOOL_RENAMED_0x7f130396` | Seleccionar lista local | 681 |
| 147 | `hb` / `APKTOOL_RENAMED_0x7f130339` | Pegar la URL de la lista / Copiar desde el portapapeles | 584 / 583 |
| 148 | `APKTOOL_RENAMED_0x7f13033b` | Puedes editar la URL de la lista si tiene el mismo formato | 585 |
| 149 | `APKTOOL_RENAMED_0x7f1302de` / `0x7f1303c5` / `0x7f130402` | Tipos: Flussonic / Portal Stalker / Xtream Codes | 521, 729, 790 |
| 150 | `APKTOOL_RENAMED_0x7f1302df` / `0x7f1303c6` / `0x7f130403` | Parámetros: Ruta de la carpeta / Parámetros del portal Stalker / Parámetros Xtream Codes | 522, 730, 791 |
| 151 | `APKTOOL_RENAMED_0x7f1302c5`, `0x7f130240`, `s5` | Dirección del servidor / Nombre del servidor / Número de serie | 357-358, 356 |
| 152 | `APKTOOL_RENAMED_0x7f1302e4` / `APKTOOL_RENAMED_0x7f130401` | Solo para vídeo bajo demanda (VOD) / Lista VOD (sin canales de TV) | 527 / 789 |
| 153 | `APKTOOL_RENAMED_0x7f13032c` | Lista M3U | 570 |
| 154 | `APKTOOL_RENAMED_0x7f130355` | Ordenación de listas | 615 |
| 155 | `APKTOOL_RENAMED_0x7f1302eb` | Ordenación de grupos + resumen (clasificación global, anulable por lista) | 533-535 |
| 156 | `APKTOOL_RENAMED_0x7f130292` / `0x7f130293` | Ordenación de canales + resumen (general, anulable por grupo) | 441-442 |
| 157 | `APKTOOL_RENAMED_0x7f1303bb`-`0x7f1303c1` | Criterios: por fecha de incorporación / última modificación / nombre / orden de lista / calificación / tiempo de visionado / Manual | 718-724 |
| 158 | `APKTOOL_RENAMED_0x7f130356` / `0x7f1303cc` | Prefijos a eliminar / Sufijos a eliminar | 616 / 736 |
| 159 | `APKTOOL_RENAMED_0x7f13028c` / `0x7f13028d` | Editor de nombres de canales + formato (lista separada por comas, p. ej. `US:, UK:` y `| HD, | FHD`) | 435-437 |
| 160 | `APKTOOL_RENAMED_0x7f1302e8` | Agrupar canales por listas | 531 |
| 161 | `APKTOOL_RENAMED_0x7f13039b` | Configuración | EPG | 686 |
| 162 | `APKTOOL_RENAMED_0x7f13039c` | Opciones | Listas | 687 |
| 163 | `APKTOOL_RENAMED_0x7f1302e9` / `APKTOOL_RENAMED_0x7f130331` | Grupos / Sin grupos | 532 / 575 |
| 164 | `APKTOOL_RENAMED_0x7f130421` / `0x7f130422` / `0x7f13042b` | Crear grupo / Eliminar grupo / Nombre del grupo | 819-832 |
| 165 | `APKTOOL_RENAMED_0x7f13042c` | Opciones de grupo | 833 |
| 166 | `APKTOOL_RENAMED_0x7f1302b0` / `APKTOOL_RENAMED_0x7f130451` / `0x7f130452` | Copiar canales / Seleccionar canales / Seleccionar grupos | 471, 869-870 |
| 167 | `APKTOOL_RENAMED_0x7f13044c` / `0x7f13044d` / `0x7f13044e` | Restablecer posiciones + advertencia + confirmación | 864-866 |
| 168 | `APKTOOL_RENAMED_0x7f13044f` / `0x7f130450` | Restablecer el nombre del canal / del grupo | 867-868 |
| 169 | `APKTOOL_RENAMED_0x7f1302ba` / `q9` / `0x7f1302bb` | Borrar lista / ¿Eliminar lista? / advertencia de canales no disponibles | 482-484 |
| 170 | `APKTOOL_RENAMED_0x7f1302be` / `0x7f1302bf` / `sg` | No se actualizará la EPG desde esta fuente / ¿Borrar fuente de EPG? / Borrar fuente | 485-487 |
| 171 | `APKTOOL_RENAMED_0x7f130275` / `0x7f1303e1` | Fuentes asignadas / Fuentes no asignadas | 411 / 757 |
| 172 | `APKTOOL_RENAMED_0x7f13038b`, `0x7f13038d`, `0x7f13038e` | Restablecer datos / Restablecer opciones por defecto | 669-674 |
| 173 | `APKTOOL_RENAMED_0x7f130442` / `0x7f130443` | Selección de listas / Selecciona las listas que quieras ver en el grupo actual | 854-855 |
| 174 | `APKTOOL_RENAMED_0x7f13041d` / `0x7f13041f` | Categoría de "Todos los canales" vs "Favoritos" al seleccionar el nombre de la lista | 816-817 |
| 175 | `APKTOOL_RENAMED_0x7f1302f8` / `0x7f130326`-`0x7f130329` | Prioridad de logos: EPG / carpeta / lista + resumen | 548, 561-567 |
| 176 | `APKTOOL_RENAMED_0x7f130322` / `0x7f130323` / `0x7f130324` | Carpeta de logos + introducir ruta / seleccionar carpeta | 558-560 |

### 3.6 Grabaciones

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 177 | `APKTOOL_RENAMED_0x7f1301f6` | Grabaciones | 288 |
| 178 | `APKTOOL_RENAMED_0x7f1301f7` / `0x7f130203` / `0x7f130204` | Todas las grabaciones / Sin grabaciones / Grabaciones en curso | 289, 302-303 |
| 179 | `APKTOOL_RENAMED_0x7f13020e` | Grabaciones programadas | 313 |
| 180 | `APKTOOL_RENAMED_0x7f13020b` | Repetir | 311 |
| 181 | `APKTOOL_RENAMED_0x7f13020d` / `ej` | Programar grabación / Nueva grabación | 312 / 301 |
| 182 | `APKTOOL_RENAMED_0x7f1301fc` | Grabación personalizada | 295 |
| 183 | `APKTOOL_RENAMED_0x7f130210` / `0x7f130213` / `APKTOOL_RENAMED_0x7f130216` | Fecha de inicio / Hora de inicio / Duración, h:mm | 315, 318, 297 |
| 184 | `ij` | Iniciar la grabación antes del inicio del programa, min | 316 |
| 185 | `APKTOOL_RENAMED_0x7f130215` | Detener la grabación después de que el programa termine, min | 320 |
| 186 | `APKTOOL_RENAMED_0x7f130200` / `0x7f130201` / `0x7f13020f` / `0x7f1302df` | Carpeta de grabaciones + introducir ruta / seleccionar carpeta / Ruta de la carpeta | 299-300, 314, 522 |
| 187 | `APKTOOL_RENAMED_0x7f1301fb` | La grabación solo se soporta para streams TS y puede requerir más de una conexión al servidor | 293-294 |
| 188 | `APKTOOL_RENAMED_0x7f1301fa` / `0x7f130217` / `0x7f130218` | No se puede actualizar la grabación en curso / Actualizar grabación? | 292, 322-323 |
| 189 | `APKTOOL_RENAMED_0x7f130212` / `0x7f130205` / `kg` / `stop` | Iniciar/detener grabación / Grabar / Parar de grabar / Parar | 317, 304, 319, 795 |
| 190 | `APKTOOL_RENAMED_0x7f1301f8` / `0x7f1301f9` / `0x7f1301fd` / `0x7f130216` | Cancelar grabación / Borrar la grabación? / Parar de grabar? | 290-291, 296, 321 |
| 191 | `APKTOOL_RENAMED_0x7f1301f5` / `sh` | Grabando / Grabación actualizada | 287 / 310 |
| 192 | `APKTOOL_RENAMED_0x7f130206`-`0x7f13020a` | Mensajes de resultado: cancelada / programada / activa una hora / hasta fin de programa / detenida | 305-309 |

### 3.7 Recordatorios

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 193 | `APKTOOL_RENAMED_0x7f130219` | Recordatorios | 324 |
| 194 | `APKTOOL_RENAMED_0x7f13021d` / `0x7f13021e` | Mis recordatorios / Sin recordatorios | 328-329 |
| 195 | `APKTOOL_RENAMED_0x7f130221` | Recordar | 332 |
| 196 | `APKTOOL_RENAMED_0x7f130222` | Recordar antes de iniciar el programa, minutos | 333 |
| 197 | `APKTOOL_RENAMED_0x7f130220` | Tiempo de espera de la ventana emergente, segundos | 331 |
| 198 | `APKTOOL_RENAMED_0x7f130225` | En %d minutos | 336 |
| 199 | `APKTOOL_RENAMED_0x7f130226` | Despertar del modo de suspensión | 337 |
| 200 | `APKTOOL_RENAMED_0x7f13021a` | Acción por defecto | 325 |
| 201 | `APKTOOL_RENAMED_0x7f13021b` / `0x7f13021c` / `0x7f130223` / `0x7f130224` | Eliminar recordatorio / ¿Eliminar recordatorio? / añadido / eliminado | 326-327, 334-335 |

### 3.8 Control parental

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 202 | `APKTOOL_RENAMED_0x7f130337` / `eb` | Control parental / Para configurar controles parentales, crea un PIN | 581 / 472 |
| 203 | `ql` / `dt` | Cambiar pin / Confirmar PIN | 432 / 470 |
| 204 | `APKTOOL_RENAMED_0x7f1302cc` / `0x7f1302cd` / `0x7f1302ce` | Introducir PIN actual / nuevo PIN / Introducir PIN | 500-502 |
| 205 | `oj` | Tipo de introducción de PIN | 588 |
| 206 | `APKTOOL_RENAMED_0x7f130384` | Pedir el PIN para | 662 |
| 207 | `APKTOOL_RENAMED_0x7f1302c2` / `po` | No pedir solo para canales / No pedir PIN después de desbloquear | 490-491 |
| 208 | `APKTOOL_RENAMED_0x7f1303e2` / `0x7f1303e3` | Hasta el próximo uso de la aplicación / Hasta cambiar a un canal no bloqueado | 758-759 |
| 209 | `APKTOOL_RENAMED_0x7f13033d` | Has introducido un PIN incorrecto cinco veces. Vuelve a probar en %d segundos | 587 |
| 210 | `tg` / `APKTOOL_RENAMED_0x7f130340` | El PIN no coincide / El PIN es incorrecto | 589-590 |
| 211 | `i4` / `APKTOOL_RENAMED_0x7f130435` | Lista de reproducción para padres / Gestionar Bloqueo | 852 / 842 |
| 212 | `APKTOOL_RENAMED_0x7f130418` / `0x7f13042b` / `0x7f13041a` | Bloquear grupo / canal; El canal está bloqueado | 809, 808, 811 |
| 213 | `APKTOOL_RENAMED_0x7f13042e` / `0x7f130431` | Ocultar canal / Ocultar grupo | 835 / 838 |
| 214 | `APKTOOL_RENAMED_0x7f13045e` / `0x7f13045f` / `qi` | Desbloquear canal / grupo; El canal está desbloqueado | 882-883, 814 |

### 3.9 Mando a distancia

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 215 | `APKTOOL_RENAMED_0x7f13037f` | Mando a distancia | 657 |
| 216 | `APKTOOL_RENAMED_0x7f130380` | Reordenar botones | 658 |
| 217 | `APKTOOL_RENAMED_0x7f130388` / `0x7f13038a` / `0x7f13038f` / `0x7f130390` | Restablecer / Restablecer opciones por defecto + advertencia + confirmación | 666, 668, 674-675 |
| 218 | `APKTOOL_RENAMED_0x7f130362`-`0x7f13037e` | Asignaciones: Abajo, Arriba, Izquierda, Derecha, Ok, Menu, Atrás, Reproducir/Pausa, Pg+/Pg-, Grabar, Suspensión (OK), Volumen, colores, FF/RW, Info, Guía, Silenciar | 628-656 |
| 219 | `APKTOOL_RENAMED_0x7f130368`-`0x7f13036f` | Pulsación larga de Atrás/Abajo/Izquierda/Menu/Ok/Reproducir-Pausa/Derecha/Arriba | 634-641 |
| 220 | `APKTOOL_RENAMED_0x7f1303b6` | Saltar paso para botón FF | 712 |
| 221 | `APKTOOL_RENAMED_0x7f130426` | No se pudo cargar la EPG de los canales | 824 |

### 3.10 Copia de seguridad, restauración y "Otro"

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 222 | `APKTOOL_RENAMED_0x7f130283` / `0x7f130282` / `0x7f130333` | Copia de seguridad / Respaldar datos / Otro | 426, 425, 577 |
| 223 | `APKTOOL_RENAMED_0x7f130284` | Introduce la URL de la copia (p. ej. Dropbox o Google Drive) o selecciona una copia local | 427 |
| 224 | `APKTOOL_RENAMED_0x7f130395` / `0x7f130393` / `0x7f130392` | Seleccionar copia de seguridad local / Selecciona una carpeta para guardar la copia / Selecciona el archivo de seguridad | 680, 678, 677 |
| 225 | `APKTOOL_RENAMED_0x7f13038c` / `0x7f13038d` | Tus datos y configuración serán reemplazados; la app se reiniciará / Restablecer datos? | 670-672 |
| 226 | `APKTOOL_RENAMED_0x7f130281` / `0x7f1302b3` / `0x7f1302b2` | Copia creada satisfactoriamente / Datos restablecidos satisfactoriamente / Creando copia | 424, 474, 473 |
| 227 | `hl` / `APKTOOL_RENAMED_0x7f1302dc` | Error creando la copia / Error restableciendo datos | 518-519 |
| 228 | `APKTOOL_RENAMED_0x7f130385` / `0x7f130386` / `0x7f130387` | Reiniciar el tiempo de visionado + advertencia + confirmación | 663-665 |
| 229 | `pg` | Enviar estadísticas anónimas | 684 |
| 230 | `APKTOOL_RENAMED_0x7f13039a` | Enviar logs | 685 |
| 231 | `APKTOOL_RENAMED_0x7f13032b` | Logs enviados | 569 |
| 232 | `APKTOOL_RENAMED_0x7f13035b` / `0x7f13040e` / `bn` | Política de privacidad / Términos de uso / Sobre TiviMate | 621, 799, 360 |
| 233 | `da` / `APKTOOL_RENAMED_0x7f1302a9` | Versión / (sin versión más reciente: `n2`, 576) | 784 / 576 |

### 3.11 Premium, cuenta y activación

| # | ID del recurso | Etiqueta / texto | Línea |
|---:|---|---|---:|
| 234 | `APKTOOL_RENAMED_0x7f1301d8` / `0x7f130463` | Premium / Desbloquear Premium | 230 / 887 |
| 235 | `APKTOOL_RENAMED_0x7f1301e0` / `0x7f1301e1` | Todas las funciones Premium están disponibles / lista de beneficios (multi-listas, favoritos, VOD, intervalos EPG, paneles, orden manual, último canal, AFR) | 243-262 |
| 236 | `APKTOOL_RENAMED_0x7f1301e5` | Todas las funciones están disponibles en la versión Premium | 266 |
| 237 | `APKTOOL_RENAMED_0x7f1301db` / `0x7f1301d9` / `0x7f1301da` | Activación / Activar dispositivo existente (%d/5) / Activar nuevo dispositivo | 233-231 |
| 238 | `APKTOOL_RENAMED_0x7f1301dc` | Límite de 5 dispositivos; gestionar en tivimate.com o TiviMate Companion | 234-236 |
| 239 | `m6` / `0x7f1301e2` / `0x7f1301e3` | Nombre del dispositivo / debe ser único / está vacío | 488, 263-264 |
| 240 | `APKTOOL_RENAMED_0x7f1301ec` / `no` / `APKTOOL_RENAMED_0x7f1301ee` | Pago único / Suscripción %s al año / Suscripción | 273, 286, 275 |
| 241 | `APKTOOL_RENAMED_0x7f1301f0` | Premium: suscripción anual con 5 días de prueba o pago único; límite de 5 dispositivos | 277-282 |
| 242 | `APKTOOL_RENAMED_0x7f1301ea` / `0x7f1301eb` / `c9` | Selecciona opción de pago en Google Play / Pulsa Siguiente tras comprar / Seleccionar dispositivo | 271-274 |
| 243 | `APKTOOL_RENAMED_0x7f1301e9` | Es necesario crear una cuenta de TiviMate para continuar | 270 |
| 244 | `APKTOOL_RENAMED_0x7f1302b5` / `0x7f1302b9` / `0x7f1302b7` | Eliminar cuenta + confirmación + advertencia | 476, 481, 478-479 |
| 245 | `APKTOOL_RENAMED_0x7f1301c5` / `0x7f1301cc` | Pulsa OK para introducir un PIN / Buscar y añadir | 211 / 218 |
| 246 | `APKTOOL_RENAMED_0x7f13008f` | ID de dispositivo | 87 |

### 3.12 Formatos de entrada observados en las etiquetas

| Formato | Evidencia (`res/values-es/strings.xml`) | Uso (INFERIDO) |
|---|---|---|
| `h: min` / `h:min` | líneas 509, 742 | Desplazamiento de tiempo EPG |
| `h:min:seg` | línea 731 | Desplazamiento de inicio |
| `h:mm` | línea 297 | Duración de grabación |
| `días` | línea 492 | Retención de EPG |
| `min` | líneas 316, 320, 333 | Margen de grabación / recordatorio |
| `segundos` | líneas 331, 403, 528, 580, 624 | Popup, retardo de cambio, panel, historial |
| `%` | línea 783 | Transparencia de UI |
| `dirección:puerto` | línea 756 | UDP proxy |
| `*.m3u` / `*.m3u8` | línea 555 | Lista local |
| URL (XMLTV) | líneas 511-514, 603-604, 427 | EPG y copia de seguridad |
| Lista separada por comas | líneas 436-437 | Prefijos/sufijos de nombres de canales |

---

## 4. Dependencias y condiciones declaradas en los textos

**OBSERVADO** (texto literal); **INFERIDO** (efecto funcional):

1. Las fuentes EPG **deben asignarse** como fuente principal o adicional en la configuración de la lista; si no, se muestra `bp` (líneas 507, 725-726, 511-514). INFERIDO: una fuente sin asignar no aporta datos de guía.
2. "Es necesario reiniciar la aplicación para aplicar los cambios" (línea 409). INFERIDO: ciertas opciones de reproducción requieren recrear el proceso; existe `ar.tvplayer.core.util.RestartProcessActivity` con `android:process=":ar.tvplayer.phoenix"` (`AndroidManifest.xml:112`).
3. Beneficios bloqueados por Premium: múltiples listas, favoritos, VOD, intervalos EPG personalizables, paneles, orden manual de canales, último canal al arrancar y AFR (líneas 244-262, 266). INFERIDO: esas opciones están subject to activación.
4. El PIN se pide según "Pedir el PIN para" y puede desactivarse "hasta el próximo uso" o "hasta cambiar a un canal no bloqueado" (líneas 662, 758-759). INFERIDO: dependencia entre control parental y navegación.
5. Prioridad de logos: lista / carpeta / EPG, anulable por lista (líneas 561-567). INFERIDO: resolución de conflictos entre tres orígenes.
6. La grabación requiere streams TS y puede abrir más de una conexión (líneas 293-294). INFERIDO: restricción técnica del módulo de grabación.

---

## 5. Claves y literales recuperables desde smali

**OBSERVADO**: literals que aparecen como `const-string` en el DEX. **No son claves `android:key` ni se ha confirmado que sean claves de SharedPreferences**; se listan con su contexto exacto para evitar atribuciones erróneas. La mayoría de las clases de la app están ofuscadas con nombres Unicode.

| Literal | Archivo : línea | Contexto observado | Interpretación |
|---|---|---|---|
| `settings_version` | `smali_classes3/ᵤˏʽ.smali:65`; `smali_classes3/ᵨʽ.smali:1496` | `JSONObject.getInt("settings_version")` junto a `"FirebaseCrashlytics"` (línea 54) | INFERIDO: clave de un payload JSON de Crashlytics/remote config, **no** una preferencia de usuario |
| `group_by` | `smali_classes3/ᵞᵨᵵ.smali:82` | Registro de un campo con `const-class Ljava/lang/Object;` y flags `1,1` | INFERIDO: columna/campo de entidad o esquema, no clave de preferencia |
| `ratelimit_period`, `skipped`, `forced` | `smali_classes3/ᵞᵨᵵ.smali:62,72,96` | Mismo patrón de definición de campo | INFERIDO: campos de esquema |
| `password` | `smali_classes3/ᵸˌ.smali:734` | `const-string v0, "password"` | INFERIDO: literal de credencial |
| `password not set` | `smali_classes3/ˑˏᵦ.smali:1380` | Mensaje de error | INFERIDO: validación de credencial |
| `SHARED_PREFS` | `smali_classes3/ˀˀʽʾ.smali:49` | Nombre simbólico | INFERIDO: etiqueta de un archivo de preferencias compartidas |
| `__androidx_security_crypto_encrypted_prefs_key_keyset__` / `..._value_keyset__` | `smali_classes3/ᵪʩ.smali:70,129,223,231` | Claves internas de AndroidX Security Crypto | OBSERVADO: el almacenamiento usa *EncryptedSharedPreferences* |
| `preferences_pb` / `.preferences_pb` | `smali_classes3/ᵳᵭˏʽ.smali:62,79`; `smali_classes3/ᵹᵭˌ.smali:63` | Extensión de archivo de DataStore | OBSERVADO: también se usa AndroidX DataStore (`androidx/datastore/preferences/`) |
| `productId`, `productIds`, `productIdOrigin`, `purchaseToken`, `subscriptionOfferDetails`, `oneTimePurchaseOfferDetails` | `smali_classes3/ᵫᐧˑᵶ.smali:119`; `smali_classes3/ᵿᵨᵼ.smali:127,161`; `smali_classes3/ᵎﾞ.smali:35`; literals de BillingClient | Objetos de Google Play Billing | INFERIDO: flujo de compra; ver doc 07 |
| `Default prefs file`, `preferences_`, `consent_settings`, `google_analytics_automatic_screen_reporting_enabled` | literals en smali de AndroidX/Firebase | Bibliotecas de soporte | No atribuibles a ajustes de TiviMate |

**Conclusión (INFERIDA)**: las preferencias del usuario no residen en los XML cifrados en claro, sino en un almacenamiento protegido (EncryptedSharedPreferences / DataStore) y, probablemente, en una base de datos Room interna; por eso los nombres de clave de usuario no son recuperables del decode. No se inventan claves adicionales.

---

## 6. Configuración por defecto observable

**OBSERVADO**: no hay `android:defaultValue` legible en ningún `PreferenceScreen`. Únicos valores por defecto consultables en recursos y manifiesto:

| Elemento | Valor | Evidencia |
|---|---|---|
| `FirebaseCrashlytics collection enabled` | `true` | `AndroidManifest.xml:45` |
| `android:allowBackup` | `false` | `AndroidManifest.xml:44` |
| `android:usesCleartextTraffic` | `true` | `AndroidManifest.xml:44` |
| `android:requestLegacyExternalStorage` / `preserveLegacyExternalStorage` | `true` | `AndroidManifest.xml:44` |
| `android:supportsRtl` | `false` | `AndroidManifest.xml:44` |
| `BootReceiver` | `android:enabled="false"` | `AndroidManifest.xml:106` |
| `ScheduleExactAlarmPermissionReceiver` | `exported=false`, filter `android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` | `AndroidManifest.xml:115-119` |
| Servicio en primer plano (`SystemForegroundService`) | `enabled=@bool/APKTOOL_RENAMED_0x7f050004` → `true` | `AndroidManifest.xml:53`; `res/values/bools.xml:5` |
| `SystemJobService` | `enabled=@bool/APKTOOL_RENAMED_0x7f050005` → `true` | `AndroidManifest.xml:143`; `res/values/bools.xml:6` |
| Etiquetas "Por defecto" en la UI | dos recursos distintos | `APKTOOL_RENAMED_0x7f13008b`, `0x7f13008c` (líneas 84-85) |
| Escaneo de fuente de guía | "por defecto hace un escaneo parcial" | `np`, líneas 826-829 |

**INFERIDO**: los valores por defecto de las opciones de usuario (buffer, colores, intervalos, etc.) residen en el código protegido/cifrado y **no son observables** en este artefacto.

---

## 7. Permisos y explicación al usuario

### 7.1 Permisos declarados

**OBSERVADO** — `AndroidManifest.xml:7-43`:

| Permiso | Línea | Finalidad (INFERIDA) |
|---|---:|---|
| `INTERNET` | 7 | Acceso a listas, EPG y actualizaciones |
| `ACCESS_NETWORK_STATE` | 8 | Estado de red |
| `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | 9-10 | Logos, grabaciones, backup (legacy) |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` | 11-13 | Acceso a medios en Android 13+ |
| `FOREGROUND_SERVICE` y variantes `DATA_SYNC`, `MEDIA_PLAYBACK`, `SPECIAL_USE` | 14-17 | Servicios de reproducción y `ScreenOnService` |
| `RECORD_AUDIO` | 18 | Búsqueda por voz |
| `RECEIVE_BOOT_COMPLETED` | 19 | Arranque automático (`BootReceiver`, línea 106) |
| `SCHEDULE_EXACT_ALARM` | 20 | Alarmas exactas de recordatorios y grabaciones |
| `SYSTEM_ALERT_WINDOW` | 21 | Mostrase sobre otras apps (overlay) |
| `com.android.vending.BILLING` | 22 | Compras Premium |
| `WAKE_LOCK` | 37 | Mantener despierto durante reproducción/grabación |
| `com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE` | 38 | Install referrer |
| `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_AD_ID` | 39-41 | Identidad/análisis de anuncios |
| `ar.tvplayer.tv.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`signature`) | 42-43 | Receivers dinámicos no exportados |

`<queries>` (`AndroidManifest.xml:23-36`) declara visibilidad para `OPEN_DOCUMENT`, `OPEN_DOCUMENT_TREE`, `InAppBillingService.BIND` y `BillingOverrideService.BIND`.

### 7.2 Textos de explicación y diálogos de permisos (OBSERVADO)

| Situación | Texto | ID / línea |
|---|---|---|
| Alarmas y recordatorios | "Para que la aplicación funcione correctamente, por favor permite a TiviMate crear alarmas y recordatorios" | `APKTOOL_RENAMED_0x7f13001e`, línea 26 |
| Acceso a archivos | "Para que la aplicación funciona correctamente, por favor permite a TiviMate acceder a todos los archivos" | `APKTOOL_RENAMED_0x7f13001f`, línea 27 |
| Overlay | "Para esta opción, TiviMate necesita permisos para mostrarse sobre otras aplicaciones, pero tu dispositivo no tiene los permisos correspondientes habilitados. Puedes realizarlo manualmente usando un comando \"adb\"" | `APKTOOL_RENAMED_0x7f130197`, líneas 171-172 |
| Overlay (solicitud) | "Para que la aplicación funcione correctamente, por favor permite a TiviMate mostrarse sobre otras aplicaciones" | `APKTOOL_RENAMED_0x7f13019f`, línea 180 |
| Almacenamiento | "Dar permisos de almacenamiento" | `APKTOOL_RENAMED_0x7f1302e7`, línea 530 |
| File picker restringido | "El acceso al sistema de archivos puede estar restringido. Por favor usa el selector de archivos." | `APKTOOL_RENAMED_0x7f1300d7`, línea 139 |
| Selector no encontrado | "Selector de archivos no encontrado" | `APKTOOL_RENAMED_0x7f1300d6`, línea 138 |
| Instalación de APK | "Por favor, permite que TiviMate instale aplicaciones de Orígenes Desconocidos." / "Por favor, permite la instalación de aplicaciones de Orígenes Desconocidos." | `APKTOOL_RENAMED_0x7f13046b`, `0x7f13046c`, líneas 895-896 |
| Grabación de voz | `"android.permission.RECORD_AUDIO required for search"` (literal en smali) | `smali_classes3/*` (const-string) |
| Acciones de diálogo | Activar / Habilitar / Instalar / Actualizar / Aceptar / Cancelar / No volver a mostrar / Usar de todos modos | líneas 25, 66, 69, 76, 22, 59, 90, 897 |

**INFERIDO**: la app implementa explainers antes de solicitar `SCHEDULE_EXACT_ALARM`, acceso a almacenamiento y `SYSTEM_ALERT_WINDOW`, con alternativa manual vía `adb` para el overlay. El receiver `ScheduleExactAlarmPermissionReceiver` reacciona al cambio de estado del permiso (`AndroidManifest.xml:115-119`). No se observó el código de solicitud porque las clases correspondientes están ofuscadas/protegidas.

---

## 7.1 Addendum: valores observados en ejecución (2026-12-03)

La sección anterior se construyó solo con evidencia estática. La navegación ADB documentada en `10-evidencia-runtime.md` **sí permitió leer valores y jerarquía reales** en un dispositivo (tablet, UI en inglés, cuenta sin Premium):

- **Settings** contiene 10 entradas: `Unlock Premium`, `General`, `Playlists`, `EPG`, `Appearance`, `Playback`, `Remote control`, `Parental controls`, `Other`, `About`.
- **General:** `Auto start app on boot`, `Auto start app on wake up from sleep mode` (+ `May not work on all devices`), `Turn on last channel on app start`, `Switch to picture-in-picture mode on press Home`, `Confirm exit by second press Back`, `User-Agent = Not set`, `UDP proxy (address:port)`. Todos con candado y toggle off.
- **Playlists:** playlist activa `channs`; `Channels: 7656, movies: 22558, shows: 2658`; `Add playlist` y `Update all playlists` bloqueadas.
- **EPG:** secciones `EPG sources` (`Past days to keep EPG = 7`, `Store program descriptions = off`) y `Update options` (`Update interval, hours = None`, `Update on app start = off`, `Update on playlists change = off`).
- **Appearance:** subpantallas `TV guide`, `Player`, `Groups`, `Logos`; `Language = System`, `Font size = Medium`, `Color theme = Dark • Blue`.
- **Playback:** `Buffer size = Small`, `Audio decoder = Hardware`, `Video decoder = Hardware`, `Auto frame rate (AFR) = Off`, `Select surround audio track by default = off`, `Audio passthrough = off`.
- **Remote control:** `Seeking options` con cuatro toggles off (RW/FF/Pause, RW en directo, Left/Right, Left en directo).
- **Parental controls:** `Off`, `Change PIN`, `PIN input method = Picker`, `Don't require PIN after unlocking = Always require`, `Don't require for channels only = off`, sección `Require PIN for` con `Settings` y `Settings | Playlists` en off.
- **Other:** `Search`, `Reminders`, `Recording`, `VOD`, todas bloqueadas.
- Todas las pantallas pertenecen a `MainActivity` (una sola Activity): los paneles son vistas internas, no activities independientes.

Por tanto los puntos 2 y 3 de `## 8. Lagunas` quedan **parcialmente resueltos en lo visible**: se conocen la jerarquía y los defaults de lo que aparece en pantalla, aunque no las claves `android:key` ni los tipos de widget subyacentes.

## 8. Lagunas

1. **Jerarquía real desconocida**: no hay `PreferenceScreen`/`PreferenceCategory` legibles; la agrupación de la sección 3 es inferida de cadenas y nombres de actividad.
2. **Claves `android:key` y tipos de widget por opción**: irrecuperables; los XML están cifrados.
3. **Valores por defecto de usuario**: irrecuperables; solo se documentan defaults de manifiesto/recurso.
4. **Dependencias `android:dependency`**: no hay atributos legibles; las dependencias de la sección 4 se deducen de textos.
5. **Código de actividades protegido**: las clases de UI no están en smali legible; no se puede trazar cada preferencia hasta su writer/reader.
6. **Idiomas**: solo se decodificó `values-es/strings.xml` de forma legible; el resto de `values-*` no se analizó en esta unidad.
7. **Formato del contenedor cifrado**: se describe la estructura OBSERVADA (hash + longitud + payload base64), pero no se intentó descifrar; el algoritmo es desconocido.
