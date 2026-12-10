# 08 — Localización y textos de TiviMate 5.3.3

> **Alcance.** Unidad T5 de `odd/tasks/tivimate-ui-spec.md`: cubre S2 (funcionalidades y detalles de UI visibles) y S3 (recursos, variantes y presentación).
> **Fuente primaria.** Recursos decodificados con apktool 3.0.1 desde `base.apk` del bundle `.apkm`. Todas las rutas son relativas a `decoded/`.
> **Evidencia REA.** `ev_bcb10d58d12ccbfa5b85174796d32e1f9cda356e3be85e60d573bfca83edbcebceb`: 934 cadenas proyectadas del default y 870 del locale `es`; una entrada del default quedó fuera por markup no soportado. Este catálogo se construyó leyendo los XML decodificados, no la proyección REA, y por eso cubre las 935 etiquetas `<string>` presentes.
> **Convención.** OBSERVADO = dato leído directamente del XML. INFERIDO = agrupación o consecuencia deducida del texto. No se ejecutó la aplicación.

## 1. Resumen de locales soportados

### 1.1 Idiomas con `strings.xml` confirmado

OBSERVADO: `res/values/` sin sufijo es el default (inglés); no existe carpeta `values-en`. El contador surge de las etiquetas `<string>` de cada archivo.

| Código (sufijo) | Carpeta | `strings.xml` | Entradas `<string>` |
|---|---|---|---:|
| *default (en)* | `res/values/` | sí | 935 |
| `ar` | `res/values-ar/` | sí | 868 |
| `b+sr+Latn` | `res/values-b+sr+Latn/` | sí | 829 |
| `bg` | `res/values-bg/` | sí | 867 |
| `cs` | `res/values-cs/` | sí | 824 |
| `da` | `res/values-da/` | sí | 827 |
| `de` | `res/values-de/` | sí | 863 |
| `el` | `res/values-el/` | sí | 827 |
| `es` | `res/values-es/` | sí | 871 |
| `fi` | `res/values-fi/` | sí | 861 |
| `fr` | `res/values-fr/` | sí | 863 |
| `hr` | `res/values-hr/` | sí | 866 |
| `hu` | `res/values-hu/` | sí | 868 |
| `it` | `res/values-it/` | sí | 827 |
| `iw` | `res/values-iw/` | sí | 867 |
| `ka` | `res/values-ka/` | sí | 827 |
| `lt` | `res/values-lt/` | sí | 827 |
| `lv` | `res/values-lv/` | sí | 868 |
| `nl` | `res/values-nl/` | sí | 860 |
| `no` | `res/values-no/` | sí | 736 |
| `pl` | `res/values-pl/` | sí | 868 |
| `pt` | `res/values-pt/` | sí | 70 |
| `pt-rBR` | `res/values-pt-rBR/` | sí | 831 |
| `ro` | `res/values-ro/` | sí | 867 |
| `ru` | `res/values-ru/` | sí | 871 |
| `sk` | `res/values-sk/` | sí | 827 |
| `sl` | `res/values-sl/` | sí | 827 |
| `sr` | `res/values-sr/` | sí | 827 |
| `sv` | `res/values-sv/` | sí | 868 |
| `tr` | `res/values-tr/` | sí | 860 |
| `uk` | `res/values-uk/` | sí | 827 |
| `vi` | `res/values-vi/` | sí | 822 |
| `zh-rCN` | `res/values-zh-rCN/` | sí | 868 |

OBSERVADO: `info.json` declara 30 idiomas (`ar, bg, cs, da, de, el, es, fi, fr, hr, hu, it, iw, ka, lt, lv, nl, no, pl, pt, ro, ru, sk, sl, sr, sv, tr, uk, vi, zh`). Hay 32 carpetas de locale con `strings.xml`: el serbio tiene dos formas (`values-sr` y `values-b+sr+Latn`), el portugués tiene variante regional (`values-pt-rBR`) y el chino aparece como `values-zh-rCN` aunque `info.json` declare `zh`. INFERIDO: las carpetas adicionales corresponden a selección de guion o región, no a idiomas nuevos.

### 1.2 Variantes de configuración (sin `strings.xml`)

OBSERVADO: estos directorios `values-*` NO contienen `strings.xml`; solo recursos de configuración. Por eso no figuran en la tabla 1.1.

| Carpeta | Archivos presentes | Lectura |
|---|---|---|
| `res/values-h720dp/` | `dimens.xml` | configuración |
| `res/values-land/` | `dimens.xml` | configuración |
| `res/values-large/` | `dimens.xml` | configuración |
| `res/values-ldrtl/` | `integers.xml` | RTL: solo enteros, sin cadenas |
| `res/values-port/` | `bools.xml` | configuración |
| `res/values-sw360dp/` | `bools.xml` | configuración |
| `res/values-sw600dp/` | `dimens.xml` | configuración |
| `res/values-v24/` | `styles.xml` | configuración por API |
| `res/values-v25/` | `styles.xml` | configuración por API |
| `res/values-v26/` | `styles.xml` | configuración por API |
| `res/values-v28/` | `colors.xml, dimens.xml, styles.xml` | configuración por API |
| `res/values-watch/` | `styles.xml` | configuración para Wear |
| `res/values-xlarge/` | `dimens.xml` | configuración |

INFERIDO sobre RTL: `values-ldrtl/` no redefine texto; el soporte de derecha-a-izquierda se resuelve con enteros de configuración, atributos y drawables (ver `04-colores-y-estilos.md` y `05-recursos-graficos.md`), no con traducciones adicionales. Los locales `iw` e `ar` tienen `strings.xml` propio, pero no hay espejo de cadenas en `values-ldrtl/`.

## 2. Metodología

1. OBSERVADO: se leyeron `res/values/strings.xml` (935 etiquetas), `res/values-es/strings.xml` (871), `res/values/plurals.xml` (5), `res/values/arrays.xml` (1) y sus homólogos en `values-es/`.
2. OBSERVADO: la correlación entre default y español se hace por el atributo `name`, conservado aunque apktool ofuscara el identificador. Ejemplo: `APKTOOL_RENAMED_0x7f13001e` = `For the app to operate correctly...` en default y `Para que la aplicación funcione correctamente...` en `values-es`.
3. OBSERVADO: `res/values/public.xml` conserva el ID hexadecimal de cada nombre de tipo `string`; por eso cada fila muestra nombre, ID hex y línea del XML default.
4. OBSERVADO: los textos se copian con su contenido XML interno (`InnerXml`), de modo que entidades como `&lt;br/&gt;`, `&quot;` y marcadores `%1$s` permanecen como en el artefacto. Los saltos de línea reales dentro de una cadena se representan como `\n` para no romper la tabla.
5. INFERIDO: la agrupación por área funcional se dedujo del texto en inglés, no de una anotación del artifact. Cada cadena se asigna a una sola área; las reglas específicas se evalúan antes que las genéricas. La asignación es orientativa y no implica un menú o pantalla concreta.

| Tabla | Ruta | Entradas |
|---|---|---:|
| `strings.xml` default | `res/values/strings.xml` | 935 |
| `strings.xml` español | `res/values-es/strings.xml` | 871 |
| `plurals.xml` default / es | `res/values/plurals.xml`, `res/values-es/plurals.xml` | 5 / 5 |
| `arrays.xml` default / es | `res/values/arrays.xml`, `res/values-es/arrays.xml` | 1 / 1 |

OBSERVADO: 935 filas en el catálogo = 935 etiquetas `<string>` del default. Del total, 795 nombres son `APKTOOL_RENAMED_0x7f13....` y 140 son identificadores cortos (`h7`, `md`, `t1`, etc.) cuyo ID se recuperó de `res/values/public.xml`.

## 3. Catálogo completo de cadenas del default

Fuente de cada tabla: `res/values/strings.xml` (inglés) y `res/values-es/strings.xml` (español), emparejadas por `name`. `L` = línea en el XML default. La marca `sin traducción/es (hereda default)` significa OBSERVADO: la entrada no existe en `values-es`; la resolución al default es INFERIDA, no verificada en ejecución.

### 3.1 Navegación y acciones comunes (112 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130001 · `0x7f130001` · L3 | Navigate up | Desplazarse hacia arriba |
| APKTOOL_RENAMED_0x7f130003 · `0x7f130003` · L4 | Done | Hecho |
| h7 · `0x7f13000a` · L9 | delete | Suprimir |
| APKTOOL_RENAMED_0x7f13001b · `0x7f13001b` · L23 | Accept | Aceptar |
| APKTOOL_RENAMED_0x7f13001c · `0x7f13001c` · L24 | Account | Cuenta |
| APKTOOL_RENAMED_0x7f13001d · `0x7f13001d` · L25 | Activate | Activar |
| APKTOOL_RENAMED_0x7f130020 · `0x7f130020` · L28 | androidx.startup | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130023 · `0x7f130023` · L30 | Apply | Aplicar |
| APKTOOL_RENAMED_0x7f130024 · `0x7f130024` · L31 | Apply changes | Aplicar cambios |
| APKTOOL_RENAMED_0x7f130025 · `0x7f130025` · L32 | Apply changes? | "¿Aplicar  cambios?" |
| APKTOOL_RENAMED_0x7f130027 · `0x7f130027` · L34 | Back | Volver |
| APKTOOL_RENAMED_0x7f13003a · `0x7f13003a` · L35 | Cancel | Cancelar |
| APKTOOL_RENAMED_0x7f13003e · `0x7f13003e` · L36 | Clear | Limpiar |
| APKTOOL_RENAMED_0x7f130040 · `0x7f130040` · L37 | Close | Cerrar |
| APKTOOL_RENAMED_0x7f130044 · `0x7f130044` · L46 | Create account | Crear cuenta |
| APKTOOL_RENAMED_0x7f130050 · `0x7f130050` · L54 | Back to Login | Volver al Login |
| APKTOOL_RENAMED_0x7f13006d · `0x7f13006d` · L76 | Sign up | Registro |
| cg · `0x7f130076` · L83 | Username is already taken, please choose a different one | El nombre de usuario ya está en uso, por favor, elige uno diferente. |
| APKTOOL_RENAMED_0x7f130086 · `0x7f130086` · L99 | Open on phone | Abrir en teléfono |
| APKTOOL_RENAMED_0x7f130089 · `0x7f130089` · L100 | Copy | Copiar |
| APKTOOL_RENAMED_0x7f13008a · `0x7f13008a` · L101 | Decline and exit | Rechazar y salir |
| APKTOOL_RENAMED_0x7f13008e · `0x7f13008e` · L104 | Delete | Borrar |
| APKTOOL_RENAMED_0x7f130091 · `0x7f130091` · L107 | Done | Listo |
| APKTOOL_RENAMED_0x7f1300ba · `0x7f1300ba` · L132 | Mono | Mono |
| APKTOOL_RENAMED_0x7f1300bf · `0x7f1300bf` · L137 | Supplementary | Complementaria |
| APKTOOL_RENAMED_0x7f1300c1 · `0x7f1300c1` · L139 | None | Ninguna |
| APKTOOL_RENAMED_0x7f1300d0 · `0x7f1300d0` · L151 | No folders | Sin carpetas |
| APKTOOL_RENAMED_0x7f1300d2 · `0x7f1300d2` · L153 | Setup SMB | Configurar SMB |
| APKTOOL_RENAMED_0x7f1300d6 · `0x7f1300d6` · L157 | System picker not found | Selector de archivos no encontrado |
| APKTOOL_RENAMED_0x7f1300e4 · `0x7f1300e4` · L168 | Invert selection | Invertir seleccion |
| APKTOOL_RENAMED_0x7f130120 · `0x7f130120` · L175 | MAC address | Dirección MAC |
| APKTOOL_RENAMED_0x7f13013c · `0x7f13013c` · L176 | Move | Mover |
| APKTOOL_RENAMED_0x7f13014d · `0x7f13014d` · L188 | Not checked | Sin marcar |
| APKTOOL_RENAMED_0x7f130194 · `0x7f130194` · L201 | No | No |
| APKTOOL_RENAMED_0x7f130195 · `0x7f130195` · L202 | No information | Sin información |
| APKTOOL_RENAMED_0x7f130196 · `0x7f130196` · L203 | No Internet connection | Sin conexión a internet |
| none · `0x7f130198` · L205 | None | Ninguno |
| APKTOOL_RENAMED_0x7f130199 · `0x7f130199` · L206 | Not set | Sin establecer |
| APKTOOL_RENAMED_0x7f13019b · `0x7f13019b` · L208 | OK | Ok |
| APKTOOL_RENAMED_0x7f1301af · `0x7f1301af` · L223 | Clear history? | ¿Borrar historial? |
| e4 · `0x7f1301b0` · L224 | Closed captions | Subtítulos cerrados |
| kh · `0x7f1301b7` · L231 | Normal | Normal |
| ta · `0x7f1301bf` · L239 | mono | mono |
| APKTOOL_RENAMED_0x7f1301c0 · `0x7f1301c0` · L240 | Multiview | Multi-vista |
| k1 · `0x7f1301c2` · L242 | No history | Sin historial |
| APKTOOL_RENAMED_0x7f1301ca · `0x7f1301ca` · L250 | Remove from History | Eliminar del historial |
| hd · `0x7f1301d0` · L256 | %d min left | %d min restantes |
| APKTOOL_RENAMED_0x7f1301d9 · `0x7f1301d9` · L265 | Activate existing device (%d/5) | Activar dispositivo existente (%d/5) |
| APKTOOL_RENAMED_0x7f1301da · `0x7f1301da` · L266 | Activate new device | Activar nuevo dispositivo |
| c9 · `0x7f1301ed` · L294 | Select device | Seleccionar dispositivo |
| APKTOOL_RENAMED_0x7f1301f2 · `0x7f1301f2` · L302 | No valid order | Pedido inválido |
| ng · `0x7f13021f` · L347 | now | ahora |
| APKTOOL_RENAMED_0x7f130226 · `0x7f130226` · L354 | Wake up from sleep mode | Despertar del modo de suspensión |
| gs · `0x7f130227` · L355 | Remove | Borrar |
| APKTOOL_RENAMED_0x7f13022d · `0x7f13022d` · L360 | Save | Guardar |
| APKTOOL_RENAMED_0x7f130232 · `0x7f130232` · L364 | Nothing found | No se encontraron resultados |
| oq · `0x7f13023c` · L371 | Select | Seleccionar |
| APKTOOL_RENAMED_0x7f13023d · `0x7f13023d` · L372 | Select all | Seleccionar todo |
| s5 · `0x7f13023f` · L374 | Server address | Dirección del servidor |
| APKTOOL_RENAMED_0x7f130244 · `0x7f130244` · L379 | Account deleted | Cuenta eliminada |
| APKTOOL_RENAMED_0x7f130246 · `0x7f130246` · L381 | Exit | Salir |
| APKTOOL_RENAMED_0x7f130247 · `0x7f130247` · L382 | Go back | Ir a atrás |
| APKTOOL_RENAMED_0x7f130249 · `0x7f130249` · L384 | Ignore | Ignorar |
| APKTOOL_RENAMED_0x7f13027c · `0x7f13027c` · L435 | Auto start app on wake up from sleep mode | Abrir aplicación tras despertar del modo suspensión |
| APKTOOL_RENAMED_0x7f13027d · `0x7f13027d` · L436 | May not work on all devices | Puede que no funcione en todos los dispositivos |
| APKTOOL_RENAMED_0x7f130282 · `0x7f130282` · L441 | Back up data | Respaldar datos |
| APKTOOL_RENAMED_0x7f130285 · `0x7f130285` · L444 | Bottom left | Abajo a la izquierda |
| APKTOOL_RENAMED_0x7f130286 · `0x7f130286` · L445 | Bottom right | Abajo a la derecha |
| jr · `0x7f130288` · L447 | Catch-up | Bajo demanda |
| ql · `0x7f130289` · L448 | Change PIN | Cambiar pin |
| APKTOOL_RENAMED_0x7f130296 · `0x7f130296` · L460 | Clear logos cache | Limpiar la caché de los logos |
| APKTOOL_RENAMED_0x7f1302ae · `0x7f1302ae` · L484 | Confirm exit by second press Back | Confirmar salir de la APP con dos pulsaciónes del botón Atrás |
| dt · `0x7f1302af` · L485 | Confirm PIN | Confirmar PIN |
| APKTOOL_RENAMED_0x7f1302b5 · `0x7f1302b5` · L491 | Delete account | Eliminar cuenta |
| APKTOOL_RENAMED_0x7f1302b9 · `0x7f1302b9` · L495 | Delete account? | Eliminar cuenta? |
| APKTOOL_RENAMED_0x7f1302f4 · `0x7f1302f4` · L556 | Delay before adding to history, sec | Retraso antes de agregar al historial, seg |
| APKTOOL_RENAMED_0x7f13030b · `0x7f13030b` · L579 | Italiano | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13030e · `0x7f13030e` · L582 | Norsk | sin traducción/es (hereda default) |
| pp · `0x7f130321` · L601 | Logos cache is cleared | Se ha limpiado la caché de los logos |
| APKTOOL_RENAMED_0x7f130324 · `0x7f130324` · L604 | Select a folder with logos | Selecciona una carpeta con logos |
| APKTOOL_RENAMED_0x7f130356 · `0x7f130356` · L654 | Prefixes to remove | Prefijos a eliminar |
| APKTOOL_RENAMED_0x7f130357 · `0x7f130357` · L655 | Press again to exit | Vuelve a pulsar para salir |
| APKTOOL_RENAMED_0x7f130359 · `0x7f130359` · L657 | Preview | Previsualización |
| APKTOOL_RENAMED_0x7f13035a · `0x7f13035a` · L658 | Preview mode | Modo de previsualización |
| APKTOOL_RENAMED_0x7f13035f · `0x7f13035f` · L663 | Back | Atrás |
| APKTOOL_RENAMED_0x7f130362 · `0x7f130362` · L666 | Down | Abajo |
| APKTOOL_RENAMED_0x7f130367 · `0x7f130367` · L671 | Left | Izquierda |
| APKTOOL_RENAMED_0x7f130368 · `0x7f130368` · L672 | Long Back | Pulsación larga botón Atrás |
| APKTOOL_RENAMED_0x7f130369 · `0x7f130369` · L673 | Long Down | Pulsación larga botón Abajo |
| APKTOOL_RENAMED_0x7f13036a · `0x7f13036a` · L674 | Long Left | Pulsación larga botón Izquierda |
| APKTOOL_RENAMED_0x7f13036c · `0x7f13036c` · L676 | Long OK | Pulsación larga botón Ok |
| bb · `0x7f13036e` · L678 | Long Right | Pulsación larga botón Derecha |
| APKTOOL_RENAMED_0x7f13036f · `0x7f13036f` · L679 | Long Up | Pulsación larga botón Arriba |
| APKTOOL_RENAMED_0x7f130372 · `0x7f130372` · L682 | OK | Ok |
| APKTOOL_RENAMED_0x7f130379 · `0x7f130379` · L689 | Right | Derecha |
| APKTOOL_RENAMED_0x7f13037b · `0x7f13037b` · L691 | Up | Arriba |
| APKTOOL_RENAMED_0x7f130394 · `0x7f130394` · L716 | Select folder | Seleccionar carpeta |
| pg · `0x7f130399` · L721 | Send anonymous statistics | Enviar estadísticas anónimas |
| APKTOOL_RENAMED_0x7f1303b7 · `0x7f1303b7` · L751 | Skip step for time bar (backward) | Saltar paso para barra temporal (hacia atrás) |
| APKTOOL_RENAMED_0x7f1303bb · `0x7f1303bb` · L755 | By date added | Por fecha de incorporación |
| APKTOOL_RENAMED_0x7f1303cc · `0x7f1303cc` · L772 | Suffixes to remove | Sufijos a eliminar |
| APKTOOL_RENAMED_0x7f1303d0 · `0x7f1303d0` · L776 | Switch to picture-in-picture mode on press Home | Cambiar al modo picture-in-picture al pulsar el botón Home |
| APKTOOL_RENAMED_0x7f1303d3 · `0x7f1303d3` · L779 | Top left | Arriba a la izquierda |
| APKTOOL_RENAMED_0x7f1303d4 · `0x7f1303d4` · L780 | Top right | Arriba a la derecha |
| APKTOOL_RENAMED_0x7f1303d9 · `0x7f1303d9` · L785 | No | No |
| APKTOOL_RENAMED_0x7f1303e0 · `0x7f1303e0` · L792 | UDP proxy (address:port) | UDP proxy (dirección:puerto) |
| APKTOOL_RENAMED_0x7f13040c · `0x7f13040c` · L833 | &lt;br/>&lt;br/>By tapping Accept, you confirm that you have read and agree to these Terms. | &lt;br/>&lt;br/>Al pulsar Aceptar, usted confirma que ha leído y acepta estos Términos. |
| APKTOOL_RENAMED_0x7f13043a · `0x7f13043a` · L879 | No catch-up available | La opción bajo demanda no está disponible |
| APKTOOL_RENAMED_0x7f13043d · `0x7f13043d` · L882 | TiviMate does not provide any content | TiviMate no proporciona fuentes de canales de TV |
| APKTOOL_RENAMED_0x7f130464 · `0x7f130464` · L920 | Unselect all | deseleccionar todo |
| APKTOOL_RENAMED_0x7f130487 · `0x7f130487` · L955 | Yes | Sí |
| APKTOOL_RENAMED_0x7f130488 · `0x7f130488` · L956 | Yesterday | Ayer |

### 3.2 Búsqueda y teclado (59 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130008 · `0x7f130008` · L7 | Alt+ | Alt + |
| APKTOOL_RENAMED_0x7f130009 · `0x7f130009` · L8 | Ctrl+ | Ctrl + |
| APKTOOL_RENAMED_0x7f13000b · `0x7f13000b` · L10 | enter | Intro |
| df · `0x7f13000c` · L11 | Function+ | Función + |
| APKTOOL_RENAMED_0x7f13000d · `0x7f13000d` · L12 | Meta+ | Meta + |
| c0 · `0x7f13000e` · L13 | Shift+ | Mayús + |
| APKTOOL_RENAMED_0x7f13000f · `0x7f13000f` · L14 | space | Espacio |
| APKTOOL_RENAMED_0x7f130012 · `0x7f130012` · L17 | Search… | Buscar… |
| APKTOOL_RENAMED_0x7f130013 · `0x7f130013` · L18 | Clear query | Borrar consulta |
| APKTOOL_RENAMED_0x7f130015 · `0x7f130015` · L19 | Search | Buscar |
| md · `0x7f130016` · L20 | Submit query | Enviar consulta |
| t1 · `0x7f130017` · L21 | Voice search | Búsqueda por voz |
| APKTOOL_RENAMED_0x7f130043 · `0x7f130043` · L45 | Re-enter password | Re-introducir contraseña |
| APKTOOL_RENAMED_0x7f13004f · `0x7f13004f` · L53 | Enter your email to recover your password | Introduce tu correo electrónico para recuperar tu contraseña. |
| APKTOOL_RENAMED_0x7f130051 · `0x7f130051` · L55 | Submit | Enviar |
| fl · `0x7f130065` · L68 | Please enter your email | Introduce tu correo electrónico, por favor |
| APKTOOL_RENAMED_0x7f130066 · `0x7f130066` · L69 | Please enter your name | Por favor, introduce tu nombre de usuario. |
| APKTOOL_RENAMED_0x7f130067 · `0x7f130067` · L70 | Please enter your password | Por favor, introduce tu contraseña |
| APKTOOL_RENAMED_0x7f130068 · `0x7f130068` · L71 | Please enter your username | Por favor, introduce tu usuario |
| ke · `0x7f13006c` · L75 | "The username and password you entered don't match" | El nombre de usuario y la contraseña introducida no coinciden |
| APKTOOL_RENAMED_0x7f130070 · `0x7f130070` · L79 | Please re-enter your password | Por favor, vuelve a introducir tu contraseña |
| ii · `0x7f130099` · L111 | Enter fullscreen | Activar pantalla completa |
| hf · `0x7f1300bc` · L134 | Alternate | Alternativa |
| lb_search_bar_hint · `0x7f130108` · L170 | Search | Haz una búsqueda |
| APKTOOL_RENAMED_0x7f130109 · `0x7f130109` · L171 | Speak to search | Habla para buscar |
| APKTOOL_RENAMED_0x7f13010a · `0x7f13010a` · L172 | Search %1$s | Busca %1$s |
| APKTOOL_RENAMED_0x7f13010b · `0x7f13010b` · L173 | Speak to search %1$s | Habla para buscar %1$s |
| APKTOOL_RENAMED_0x7f13019e · `0x7f13019e` · L211 | Search Action | Buscar acción |
| APKTOOL_RENAMED_0x7f1301c5 · `0x7f1301c5` · L245 | Press OK to enter PIN | Pulsa OK para introducir un PIN |
| APKTOOL_RENAMED_0x7f1301cc · `0x7f1301cc` · L252 | Search and add | Buscar y añadir |
| APKTOOL_RENAMED_0x7f1301dd · `0x7f1301dd` · L269 | Enter the device name and press Activate. You can manage your devices on TiviMate website (tivimate.com) or in TiviMate Companion app. | "Introduce el nombre del dispositivo y pulsa Activar.\n      Puedes gestionar tus dispositivos en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion." |
| APKTOOL_RENAMED_0x7f1301de · `0x7f1301de` · L270 | Enter the device name and press Activate. Select your existing device if you want to restore the activation. You can manage your devices on TiviMate website (tivimate.com) or in TiviMate Companion app. | "Introduce el nombre del dispositivo y pulsa Activar.\n      Selecciona un dispositivo existente si quieres restaurar la activación.\n      Puedes gestionar tus dispositivos en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion." |
| APKTOOL_RENAMED_0x7f13022e · `0x7f13022e` · L361 | Search | Buscar |
| APKTOOL_RENAMED_0x7f130230 · `0x7f130230` · L363 | Search history | Historial de búsqueda |
| APKTOOL_RENAMED_0x7f130233 · `0x7f130233` · L365 | Prefer voice search | Preferir búsqueda por voz |
| APKTOOL_RENAMED_0x7f130236 · `0x7f130236` · L368 | Show search history | Mostrar historial de busqueda |
| ci · `0x7f130238` · L370 | Stay on search screen when switching channels | Mantenerse en la pantalla de búsqueda al cambiar de canal |
| APKTOOL_RENAMED_0x7f13024a · `0x7f13024a` · L385 | Turn on most recent channel | Reproducir el canal actual |
| APKTOOL_RENAMED_0x7f130284 · `0x7f130284` · L443 | Enter link to a backup file, e.g. on Dropbox or Google Drive, or select a local backup file | Introduce la URL de la copia de seguridad p. ej. en Droxbox o Google Drive o selecciona una copia de seguridad local |
| APKTOOL_RENAMED_0x7f13028d · `0x7f13028d` · L452 | Enter the comma separated lists of prefixes and suffixes to remove from channel names, for example, \"US:, UK:\" and \"\| HD, \| FHD\" | "Introduce una lista separada por comas de prefijos y sufijos a borrar de los nombres de los canales, por ejemplo,\n\"US:, UK:\" and \"\| HD, \| FHD\"" |
| APKTOOL_RENAMED_0x7f1302cc · `0x7f1302cc` · L514 | Enter current PIN | Introducir PIN actual |
| APKTOOL_RENAMED_0x7f1302cd · `0x7f1302cd` · L515 | Enter new PIN | Introducir nuevo PIN |
| APKTOOL_RENAMED_0x7f1302ce · `0x7f1302ce` · L516 | Enter PIN | Introducir PIN |
| APKTOOL_RENAMED_0x7f1302cf · `0x7f1302cf` · L517 | Enter URL | Introduce la URL |
| APKTOOL_RENAMED_0x7f1302f5 · `0x7f1302f5` · L557 | History / Recent channels | Historial / Canales recientes |
| APKTOOL_RENAMED_0x7f1302fb · `0x7f1302fb` · L563 | Keyboard | Teclado |
| APKTOOL_RENAMED_0x7f130323 · `0x7f130323` · L603 | Enter path of a folder with logos or select it | Introduce la ruta de una carpeta con logos o selecciónala |
| APKTOOL_RENAMED_0x7f13033d · `0x7f13033d` · L629 | You entered the wrong PIN 5 times. Try again in %d sec. | Has introducido un PIN incorrecto cinco veces. Vuelve a probar en %d segundos. |
| oj · `0x7f13033e` · L630 | PIN input method | Tipo de introducción de PIN |
| APKTOOL_RENAMED_0x7f13034d · `0x7f13034d` · L645 | An error has occurred while processing the playlist. Make sure you have entered the correct data and check your Internet connection. | "Se ha producido un error procesando la lista.\nAsegúrate de haber introducido datos correctos y comprueba tu conexión a internet" |
| APKTOOL_RENAMED_0x7f130351 · `0x7f130351` · L649 | Playlist type | Tipo de lista |
| APKTOOL_RENAMED_0x7f13035c · `0x7f13035c` · L660 | Recent channel count | Número de canales recientes |
| APKTOOL_RENAMED_0x7f13035d · `0x7f13035d` · L661 | Recent channels | Canales recientes |
| APKTOOL_RENAMED_0x7f13035e · `0x7f13035e` · L662 | Delay before adding to recent channels, sec | Tiempo de espera para añadir a canales recientes, segundos |
| APKTOOL_RENAMED_0x7f130360 · `0x7f130360` · L664 | Backspace | Retroceso |
| k2 · `0x7f1303df` · L791 | Type | Tipo |
| p6 · `0x7f130434` · L873 | Displaying first %d channels. Use Groups or Search to find more. | Mostrando los primeros %d canales. Usa Grupos o Buscar para encontrar más. |
| APKTOOL_RENAMED_0x7f13047c · `0x7f13047c` · L944 | Displaying first %d movies. Use Groups or Search to find more. | Mostrando las primeras %d películas. Usa Grupos o Buscar para encontrar más. |
| APKTOOL_RENAMED_0x7f13047d · `0x7f13047d` · L945 | Displaying first %d shows. Use Groups or Search to find more. | Mostrando las primeras %d series. Usa Grupos o Buscar para encontrar más. |

### 3.3 Permisos y explicaciones (10 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f13001f · `0x7f13001f` · L27 | For the app to operate correctly, please allow TiviMate to access all files | Para que la aplicación funciona correctamente, por favor permite a TiviMate acceder a todos los archivos |
| APKTOOL_RENAMED_0x7f13004e · `0x7f13004e` · L52 | Please check your email for instructions on how to access your account | Por favor, revisa las instrucciones enviadas a tu correo electrónico para acceder a tu cuenta |
| APKTOOL_RENAMED_0x7f1300ce · `0x7f1300ce` · L149 | Delete storage? | ¿Eliminar almacenamiento? |
| APKTOOL_RENAMED_0x7f1300cf · `0x7f1300cf` · L150 | No files | Sin archivos |
| APKTOOL_RENAMED_0x7f1300d4 · `0x7f1300d4` · L155 | Storage | Almacenamiento |
| APKTOOL_RENAMED_0x7f1300d7 · `0x7f1300d7` · L158 | The file system access can be restricted. Try to use the system picker. | El acceso al sistema de archivos puede estar restringido. Por favor usa el selector de archivos. |
| APKTOOL_RENAMED_0x7f1301e9 · `0x7f1301e9` · L290 | You need to have TiviMate account to proceed. | Es necesario crear una cuenta de TiviMate para continuar |
| APKTOOL_RENAMED_0x7f130273 · `0x7f130273` · L426 | The app needs to be restarted for the changes to take effect. You may need to manually start it. | Es necesario reiniciar la aplicación para aplicar los cambios |
| APKTOOL_RENAMED_0x7f1302e7 · `0x7f1302e7` · L543 | Grant Storage permission | Dar permisos de almacenamiento |
| APKTOOL_RENAMED_0x7f1302f8 · `0x7f1302f8` · L560 | Inexact matching for logos files | Falta de coincidencia en los archivos de logos |

### 3.4 Listas y playlists (201 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130092 · `0x7f130092` · L108 | "Don't show again" | No volver a mostrar |
| APKTOOL_RENAMED_0x7f13009e · `0x7f13009e` · L116 | Show additional settings | Mostrar ajustes adicionales |
| APKTOOL_RENAMED_0x7f1300a9 · `0x7f1300a9` · L125 | Show player controls | Mostrar controles del reproductor |
| APKTOOL_RENAMED_0x7f1300cd · `0x7f1300cd` · L148 | Favorites | Favoritos |
| APKTOOL_RENAMED_0x7f1300d1 · `0x7f1300d1` · L152 | You can restore a backup file by opening it in a file manager | Puedes restaurar una copia de seguridad abriéndola en un gestor de archivos |
| APKTOOL_RENAMED_0x7f1300d8 · `0x7f1300d8` · L159 | Finishing restore… | Finalizando restauración… |
| APKTOOL_RENAMED_0x7f130186 · `0x7f130186` · L189 | My list | Mi lista |
| APKTOOL_RENAMED_0x7f130187 · `0x7f130187` · L190 | Add to My list | Agregar a mi lista |
| e8 · `0x7f130188` · L191 | Added to My list | Agregado a mi lista |
| APKTOOL_RENAMED_0x7f13018b · `0x7f13018b` · L194 | My movies | Mis películas |
| APKTOOL_RENAMED_0x7f13018c · `0x7f13018c` · L195 | My shows | Mis series |
| fc · `0x7f13018e` · L197 | Remove from My list | Eliminar de mi lista |
| APKTOOL_RENAMED_0x7f13018f · `0x7f13018f` · L198 | Removed from My list | Eliminado de Mi lista |
| APKTOOL_RENAMED_0x7f1301aa · `0x7f1301aa` · L218 | Apply to all channels | Aplicar a todos los canales |
| APKTOOL_RENAMED_0x7f1301ab · `0x7f1301ab` · L219 | Apply to all movies and shows | Aplicar a todas las películas y series |
| APKTOOL_RENAMED_0x7f1301ae · `0x7f1301ae` · L222 | Change channel | Cambiar canal |
| APKTOOL_RENAMED_0x7f1301c7 · `0x7f1301c7` · L247 | Press again to switch the channel | Pulsa de nuevo para cambiar el canal |
| bl · `0x7f1301c8` · L248 | Press OK to show menu | Pulsa OK para mostrar el menu |
| APKTOOL_RENAMED_0x7f1301cd · `0x7f1301cd` · L253 | Show closed captions for all channels if available | Mostrar subtítulos cerrados para todos los canales si están disponibles. |
| APKTOOL_RENAMED_0x7f1301dc · `0x7f1301dc` · L268 | Limit of 5 devices is reached. Select your existing device if you want to restore the activation and press Activate. You can manage your devices on TiviMate website (tivimate.com) or in TiviMate Companion app. | "Se ha alcanzado el límite de 5 dispositivos.\n      Selecciona un dispositivo existente si quieres restaurar la activación y pulsa Activar.\n      Puedes gestionar tus dispositivos en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion" |
| APKTOOL_RENAMED_0x7f13022a · `0x7f13022a` · L358 | Restore | Reestablecer |
| APKTOOL_RENAMED_0x7f13022f · `0x7f13022f` · L362 | Channels | Canales |
| APKTOOL_RENAMED_0x7f130235 · `0x7f130235` · L367 | Show favorite channels first | Mostrar los canales favoritos al principio |
| APKTOOL_RENAMED_0x7f130245 · `0x7f130245` · L380 | Change Favorite status | Cambiar el estado de favorito |
| APKTOOL_RENAMED_0x7f13024b · `0x7f13024b` · L386 | Turn on next channel | Reproducir el próximo canal |
| si · `0x7f13024c` · L387 | Show info panel for next channel | Mostrar panel informativo para el próximo canal |
| APKTOOL_RENAMED_0x7f13024f · `0x7f13024f` · L390 | Turn on previous channel | Reproducir el canal anterior |
| APKTOOL_RENAMED_0x7f130250 · `0x7f130250` · L391 | Show info panel for previous channel | Mostrar panel informativo para el canal anterior |
| APKTOOL_RENAMED_0x7f130254 · `0x7f130254` · L395 | Page scroll channels down | Desplazamiento hacia abajo en la lista de canales |
| APKTOOL_RENAMED_0x7f130255 · `0x7f130255` · L396 | Page scroll channels up | Desplazamiento hacia arriba en la lista de canales |
| APKTOOL_RENAMED_0x7f130258 · `0x7f130258` · L399 | Show channels list groups in overlay mode | Mostrar grupo de lista de canales en modo solapado |
| b9 · `0x7f130259` · L400 | Show channels list groups in preview mode | Mostras grupos de listas de canales en modo preview |
| APKTOOL_RENAMED_0x7f13025a · `0x7f13025a` · L401 | Show channels list in overlay mode | Mostrar la lista de canales en modo superposición |
| APKTOOL_RENAMED_0x7f13025b · `0x7f13025b` · L402 | Show channels list in preview mode | Mostrar la lista de canales en modo previsualización |
| APKTOOL_RENAMED_0x7f13025c · `0x7f13025c` · L403 | Show control panel | Mostar panel de control |
| APKTOOL_RENAMED_0x7f13025d · `0x7f13025d` · L404 | Show groups | Mostrar grupos |
| APKTOOL_RENAMED_0x7f13025e · `0x7f13025e` · L405 | Show info panel | Mostrar panel informativo |
| APKTOOL_RENAMED_0x7f13025f · `0x7f13025f` · L406 | Show info panel and control panel | Mostrar panel de información y panel de control |
| APKTOOL_RENAMED_0x7f130260 · `0x7f130260` · L407 | Show menu | Mostrar menu |
| ji · `0x7f13026a` · L417 | Watch channel | Ver canal |
| cr · `0x7f13026b` · L418 | Add playlist | Añadir lista |
| APKTOOL_RENAMED_0x7f13026c · `0x7f13026c` · L419 | Add source | Añadir fuente |
| APKTOOL_RENAMED_0x7f130271 · `0x7f130271` · L424 | Animated channels scrolling | Utilizar animación en el scrolling de canales |
| APKTOOL_RENAMED_0x7f130275 · `0x7f130275` · L428 | Assigned sources | Fuentes asignadas |
| APKTOOL_RENAMED_0x7f13027f · `0x7f13027f` · L438 | Autoplay channels | Reproducir canales automáticamente |
| APKTOOL_RENAMED_0x7f130281 · `0x7f130281` · L440 | Backup created successfully | Se ha creado la copia de seguridad de forma satisfactoria |
| APKTOOL_RENAMED_0x7f130283 · `0x7f130283` · L442 | Backup file | Copia de seguridad |
| APKTOOL_RENAMED_0x7f13028a · `0x7f13028a` · L449 | Change sources priority | Cambiar la prioridad de las fuentes |
| APKTOOL_RENAMED_0x7f13028b · `0x7f13028b` · L450 | Channels: %d | Canales: %d |
| APKTOOL_RENAMED_0x7f13028c · `0x7f13028c` · L451 | Channel names editor | Editor de nombres de canales |
| APKTOOL_RENAMED_0x7f13028f · `0x7f13028f` · L453 | Channels are copied | Se copian los canales |
| APKTOOL_RENAMED_0x7f130290 · `0x7f130290` · L454 | Channels list | Lista de canales |
| f4 · `0x7f130291` · L455 | Channels are moved | Los canales se mueven |
| APKTOOL_RENAMED_0x7f130292 · `0x7f130292` · L456 | Channels sorting | Ordenación de canales |
| APKTOOL_RENAMED_0x7f130293 · `0x7f130293` · L457 | This setting defines the global sorting for all groups. You can override the sorting method for individual groups or manually sort channels in the group options. | Esta opción define la ordenación general para todos los grupos. Puedes sobrescribir el método de ordenación para grupos individuales o manualmente ordenar los canales en las opciones de grupo. |
| APKTOOL_RENAMED_0x7f1302b0 · `0x7f1302b0` · L486 | Copy channels | Copiar canales |
| APKTOOL_RENAMED_0x7f1302b2 · `0x7f1302b2` · L488 | Creating backup… | Creando copia de seguridad |
| APKTOOL_RENAMED_0x7f1302b3 · `0x7f1302b3` · L489 | Data restored successfully | Datos restablecidos de forma satisfactoria |
| APKTOOL_RENAMED_0x7f1302b4 · `0x7f1302b4` · L490 | Default source | Fuente por defecto |
| APKTOOL_RENAMED_0x7f1302ba · `0x7f1302ba` · L496 | Delete playlist | Borrar lista |
| APKTOOL_RENAMED_0x7f1302bb · `0x7f1302bb` · L497 | All channels from the playlist \"%s\" will no longer be available | Todos los canales de la lista \"%s\" dejarán de estar disponibles |
| q9 · `0x7f1302bc` · L498 | Delete playlist? | ¿Eliminar lista? |
| sg · `0x7f1302bd` · L499 | Delete source | Borrar fuente |
| APKTOOL_RENAMED_0x7f1302c2 · `0x7f1302c2` · L504 | "Don't require for channels only" | No pedir solo para canales |
| APKTOOL_RENAMED_0x7f1302ca · `0x7f1302ca` · L512 | Enable for VOD | Activar para VOD |
| APKTOOL_RENAMED_0x7f1302cb · `0x7f1302cb` · L513 | Enable playlist | Habilitar lista de reproducción |
| APKTOOL_RENAMED_0x7f1302da · `0x7f1302da` · L530 | Failed to add playlist | Error al añadir la lista |
| hl · `0x7f1302db` · L531 | Failed to create backup | Error creando la copia de seguridad |
| APKTOOL_RENAMED_0x7f1302dc · `0x7f1302dc` · L532 | Failed to restore data | Error restableciendo datos |
| APKTOOL_RENAMED_0x7f1302e4 · `0x7f1302e4` · L540 | For VOD only | Sólo para vídeo bajo demanda (VOD) |
| APKTOOL_RENAMED_0x7f1302e8 · `0x7f1302e8` · L544 | Group channels by playlists in \"All playlists\" category | Agrupar canales por listas |
| APKTOOL_RENAMED_0x7f1302e9 · `0x7f1302e9` · L545 | Groups | Grupos |
| APKTOOL_RENAMED_0x7f1302ea · `0x7f1302ea` · L546 | Groups sorting | Ordenación de grupos |
| APKTOOL_RENAMED_0x7f1302eb · `0x7f1302eb` · L547 | This setting defines the global sorting for all playlists. You can override the sorting method for individual playlists or manually sort groups in the playlist settings. | "Esta configuración define la clasificación global de todas las listas de reproducción. Puede anular el método de clasificación\npara listas de reproducción individuales o grupos de clasificación manual en la configuración de la lista de reproducción." |
| dc · `0x7f1302ee` · L550 | Hide all groups | Ocultar todos los grupos |
| APKTOOL_RENAMED_0x7f1302ef · `0x7f1302ef` · L551 | Highlight current channel in color | Destacar o resaltar el canal actual con color |
| APKTOOL_RENAMED_0x7f1302f6 · `0x7f1302f6` · L558 | Include TV channels | Incluír canales de TV |
| APKTOOL_RENAMED_0x7f1302f7 · `0x7f1302f7` · L559 | Include VOD | Incluir VOD |
| APKTOOL_RENAMED_0x7f13031f · `0x7f13031f` · L599 | Select a local playlist (*.m3u or *.m3u8 file) | Seleccionar una lista local (archivo de formato *.m3u o *.m3u8) |
| APKTOOL_RENAMED_0x7f130329 · `0x7f130329` · L609 | Prefer logos from playlist | Priorizar logos de la lista |
| APKTOOL_RENAMED_0x7f13032c · `0x7f13032c` · L612 | M3U playlist | Lista M3U |
| APKTOOL_RENAMED_0x7f13032d · `0x7f13032d` · L613 | Manage groups | Gestionar grupos |
| APKTOOL_RENAMED_0x7f13032e · `0x7f13032e` · L614 | Manage sources | Gestionar fuentes |
| APKTOOL_RENAMED_0x7f130330 · `0x7f130330` · L616 | Movies: %d | Películas: %d |
| APKTOOL_RENAMED_0x7f130331 · `0x7f130331` · L617 | No groups | Sin grupos |
| hb · `0x7f13033a` · L626 | Paste playlist URL | Pegar la URL de la lista |
| APKTOOL_RENAMED_0x7f13033b · `0x7f13033b` · L627 | You can edit playlist URL if it has the similar format | Puedes editar la URL de la lista si tiene el mismo formato |
| a1 · `0x7f13034a` · L642 | Playlist deleted | Lista de reproducción eliminada |
| APKTOOL_RENAMED_0x7f13034e · `0x7f13034e` · L646 | Playlist name | Nombre de la lista |
| APKTOOL_RENAMED_0x7f13034f · `0x7f13034f` · L647 | Playlist is processed | La lista se ha procesado correctamente |
| APKTOOL_RENAMED_0x7f130353 · `0x7f130353` · L651 | Playlist URL | URL de la lista |
| APKTOOL_RENAMED_0x7f130354 · `0x7f130354` · L652 | Playlists | Listas |
| APKTOOL_RENAMED_0x7f130355 · `0x7f130355` · L653 | Playlists sorting | Ordenación de listas |
| APKTOOL_RENAMED_0x7f130358 · `0x7f130358` · L656 | Press OK to turn on channel | Pulsar OK para reproducir un canal |
| APKTOOL_RENAMED_0x7f130381 · `0x7f130381` · L697 | Reorder channels | Re-ordenar canales |
| APKTOOL_RENAMED_0x7f130382 · `0x7f130382` · L698 | Reorder groups | Re-ordenar grupos |
| APKTOOL_RENAMED_0x7f130383 · `0x7f130383` · L699 | Reorder playlists | Re-ordenar listas |
| APKTOOL_RENAMED_0x7f130386 · `0x7f130386` · L702 | You will lose watch time statistics for all channels | Perderás las estadísticas de tiempo de reproducción para todos los canales. |
| APKTOOL_RENAMED_0x7f13038a · `0x7f13038a` · L706 | Restore | Restablecer |
| APKTOOL_RENAMED_0x7f13038b · `0x7f13038b` · L707 | Restore data | Restablecer datos |
| APKTOOL_RENAMED_0x7f13038c · `0x7f13038c` · L708 | Your current data and settings will be replaced with data and settings from the backup. The app will be restarted to finish the restoring process. You may need to manually start it. | "Tus datos y configuración actual serán reemplazadas con los datos y opciones de la copia de seguridad.\nLa aplicación se reiniciará para terminar el proceso de restablecimiento." |
| APKTOOL_RENAMED_0x7f13038d · `0x7f13038d` · L709 | Restore data? | Restablecer datos? |
| APKTOOL_RENAMED_0x7f13038e · `0x7f13038e` · L710 | Restore to defaults | Restablecer opciones por defecto |
| APKTOOL_RENAMED_0x7f130390 · `0x7f130390` · L712 | Restore to defaults? | ¿Restablecer opciones por defecto? |
| APKTOOL_RENAMED_0x7f130392 · `0x7f130392` · L714 | Select a backup file | Selecciona el archivo de seguridad del que cargar los datos |
| APKTOOL_RENAMED_0x7f130393 · `0x7f130393` · L715 | Select a folder to save the backup file to | Selecciona una carpeta para guardar la copia de seguridad |
| APKTOOL_RENAMED_0x7f130395 · `0x7f130395` · L717 | Select local backup | Seleccionar copia de seguridad local |
| APKTOOL_RENAMED_0x7f130396 · `0x7f130396` · L718 | Select local playlist | Seleccionar lista local |
| APKTOOL_RENAMED_0x7f13039c · `0x7f13039c` · L724 | Settings \| Playlists | Opciones \| Listas |
| APKTOOL_RENAMED_0x7f13039d · `0x7f13039d` · L725 | Show \"All channels\" category | Mostrar la categoría de \"Todos los canales\" |
| APKTOOL_RENAMED_0x7f13039e · `0x7f13039e` · L726 | Show all groups | Mostrar todos los grupos |
| APKTOOL_RENAMED_0x7f13039f · `0x7f13039f` · L727 | Show \"All playlists\" category | Mostrar la categoría de \"Todas las listas\" |
| APKTOOL_RENAMED_0x7f1303a0 · `0x7f1303a0` · L728 | Show black screen when switching channels | Mostrar la pantalla en negro al cambiar de canales |
| APKTOOL_RENAMED_0x7f1303a1 · `0x7f1303a1` · L729 | Show catch-up icon in channels list | Mostrar icono de \"Bajo demanda\" en la lista de canales |
| APKTOOL_RENAMED_0x7f1303a2 · `0x7f1303a2` · L730 | Show channel names | Mostrar nombres de canales |
| tu · `0x7f1303a3` · L731 | Show channel numbers | Mostrar número de canal |
| APKTOOL_RENAMED_0x7f1303a4 · `0x7f1303a4` · L732 | Show clock | Mostrar reloj |
| APKTOOL_RENAMED_0x7f1303a5 · `0x7f1303a5` · L733 | Shows: %d | Series: %d |
| APKTOOL_RENAMED_0x7f1303a7 · `0x7f1303a7` · L735 | Show current time indicator at full height | Mostrar indicador de tiempo actual a tamaño completo |
| APKTOOL_RENAMED_0x7f1303a8 · `0x7f1303a8` · L736 | Show date on clock | Mostrar fecha en reloj |
| APKTOOL_RENAMED_0x7f1303a9 · `0x7f1303a9` · L737 | Show description when switching channels only | Mostrar descripción solo al cambiar de canal |
| APKTOOL_RENAMED_0x7f1303aa · `0x7f1303aa` · L738 | Show \"Favorites\" category | Mostrar la categoría de \"Favoritos\" |
| APKTOOL_RENAMED_0x7f1303ab · `0x7f1303ab` · L739 | Show \"History\" button | Mostrar el botón \"Historial\" |
| APKTOOL_RENAMED_0x7f1303ac · `0x7f1303ac` · L740 | Show info panel at the bottom when switching channels | Mostrar panel de información en la parte inferior al cambiar de canales |
| APKTOOL_RENAMED_0x7f1303ad · `0x7f1303ad` · L741 | Show media properties | Mostrar propiedades de vídeo/audio |
| APKTOOL_RENAMED_0x7f1303ae · `0x7f1303ae` · L742 | Show newly added groups | Mostrar grupos añadidos recientemente |
| o2 · `0x7f1303af` · L743 | Show playlist and group name | Mostrar nombre de lista y grupo |
| APKTOOL_RENAMED_0x7f1303b3 · `0x7f1303b3` · L747 | Show video resolution instead of labels | Mostrar la resolución de vídeo en vez de etiquetas |
| APKTOOL_RENAMED_0x7f1303be · `0x7f1303be` · L758 | By order in playlist | Por el orden de la lista |
| APKTOOL_RENAMED_0x7f1303c3 · `0x7f1303c3` · L763 | Source name | Nombre de la fuente |
| APKTOOL_RENAMED_0x7f1303c8 · `0x7f1303c8` · L768 | Stay on list when switching channels | Permanecer en la lista al cambiar de canales |
| APKTOOL_RENAMED_0x7f1303db · `0x7f1303db` · L787 | Turn on last channel on app start | Abrir el último canal reproducido al abrir la app |
| APKTOOL_RENAMED_0x7f1303dc · `0x7f1303dc` · L788 | TV playlist | Lista de reproducción de tv |
| APKTOOL_RENAMED_0x7f1303dd · `0x7f1303dd` · L789 | Two-line channel names | Nombres de canales en 2 líneas |
| APKTOOL_RENAMED_0x7f1303e1 · `0x7f1303e1` · L793 | Unassigned sources | Fuentes no asignadas |
| APKTOOL_RENAMED_0x7f1303e3 · `0x7f1303e3` · L795 | Until switching to not blocked channel | Hasta cambiar a un canal no bloqueado |
| APKTOOL_RENAMED_0x7f1303f2 · `0x7f1303f2` · L810 | Use default source | Usar fuente por defecto |
| APKTOOL_RENAMED_0x7f130401 · `0x7f130401` · L825 | VOD playlist (no TV channels) | Lista VOD (sin canales de TV) |
| APKTOOL_RENAMED_0x7f130402 · `0x7f130402` · L826 | Xtream Codes | Xtream Codes |
| APKTOOL_RENAMED_0x7f130403 · `0x7f130403` · L827 | Xtream Codes parameters | Parámetros Xtream Codes |
| APKTOOL_RENAMED_0x7f130404 · `0x7f130404` · L828 | You will lose your TV channels from Favorites | Perderás tus programas de TV de la lista de Favoritos |
| APKTOOL_RENAMED_0x7f130405 · `0x7f130405` · L829 | You will lose your movies and shows from My list | Perderás todas tus películas y series de Mi lista |
| APKTOOL_RENAMED_0x7f130412 · `0x7f130412` · L839 | Add to Favorites | Añadir a Favoritos |
| APKTOOL_RENAMED_0x7f130413 · `0x7f130413` · L840 | Added to Favorites | añadido a favoritos |
| APKTOOL_RENAMED_0x7f130414 · `0x7f130414` · L841 | All channels | Todos los canales |
| fo · `0x7f130415` · L842 | All playlists | Todas las listas |
| dh · `0x7f130417` · L844 | Block channel | Bloquear canal |
| APKTOOL_RENAMED_0x7f130418 · `0x7f130418` · L845 | Block group | Bloquear grupo |
| APKTOOL_RENAMED_0x7f13041a · `0x7f13041a` · L847 | Channel is blocked | El canal está bloqueado |
| APKTOOL_RENAMED_0x7f13041b · `0x7f13041b` · L848 | Channel name | Nombre del canal |
| APKTOOL_RENAMED_0x7f13041c · `0x7f13041c` · L849 | Channel options | Opciones de canal |
| qi · `0x7f13041d` · L850 | Channel is unblocked | El canal está desbloqueado |
| e0 · `0x7f13041e` · L851 | Channels category | Opciones de categoría |
| APKTOOL_RENAMED_0x7f13041f · `0x7f13041f` · L852 | Select whether you want to see All channels or Favorites on selecting the playlist name in the list of channel groups | "Selecciona si prefieres ver Todos los canales o Favoritos.\nal seleccionar el nombre de la lista en la lista de grupos de canales." |
| APKTOOL_RENAMED_0x7f130421 · `0x7f130421` · L854 | Create group | Crear grupo |
| APKTOOL_RENAMED_0x7f130422 · `0x7f130422` · L855 | Delete group | Eliminar grupo |
| APKTOOL_RENAMED_0x7f130423 · `0x7f130423` · L856 | Delete group? | ¿Eliminar grupo? |
| APKTOOL_RENAMED_0x7f130424 · `0x7f130424` · L857 | Group \"%s\" will be deleted | El grupo \"%s\" será borrado |
| APKTOOL_RENAMED_0x7f130429 · `0x7f130429` · L862 | Group is blocked | El grupo está bloqueado |
| APKTOOL_RENAMED_0x7f13042a · `0x7f13042a` · L863 | Group is created | El grupo fue creado |
| APKTOOL_RENAMED_0x7f13042b · `0x7f13042b` · L864 | Group name | Nombre del grupo |
| APKTOOL_RENAMED_0x7f13042c · `0x7f13042c` · L865 | Group options | Opciones de grupo |
| APKTOOL_RENAMED_0x7f13042d · `0x7f13042d` · L866 | Group is unblocked | El grupo está desbloqueado |
| APKTOOL_RENAMED_0x7f13042e · `0x7f13042e` · L867 | Hide channel | Ocultar canal |
| APKTOOL_RENAMED_0x7f13042f · `0x7f13042f` · L868 | You can show the channel again in \"Manage visibility\" mode | Podrás volver a habilitar el canal en las opciones de grupo |
| APKTOOL_RENAMED_0x7f130430 · `0x7f130430` · L869 | Hide channel? | ¿Desea ocultar el canal? |
| APKTOOL_RENAMED_0x7f130431 · `0x7f130431` · L870 | Hide group | Ocultar grupo |
| APKTOOL_RENAMED_0x7f130432 · `0x7f130432` · L871 | You can show the group again in the playlist settings | Podrás volver a mostrar el grupo en la configuración de listas |
| APKTOOL_RENAMED_0x7f130433 · `0x7f130433` · L872 | Hide group? | ¿Desea ocultar el grupo? |
| APKTOOL_RENAMED_0x7f130436 · `0x7f130436` · L875 | Manage Favorites | Gestión de Favoritos |
| ob · `0x7f130439` · L878 | You will lose changes in the current group | Perderás los cambios en el grupo actual |
| APKTOOL_RENAMED_0x7f13043b · `0x7f13043b` · L880 | No channels | Sin canales |
| APKTOOL_RENAMED_0x7f13043c · `0x7f13043c` · L881 | Add your own playlist to start watching | Para ver los canales de TV, por favor contacta con el proveedor de tu servicio IPTV |
| i4 · `0x7f130440` · L884 | Parent playlist | Lista de reproducción para padres |
| APKTOOL_RENAMED_0x7f130442 · `0x7f130442` · L886 | Playlist selection | Selección de listas |
| APKTOOL_RENAMED_0x7f130443 · `0x7f130443` · L887 | Select the playlists you want to see in the current group | Selecciona las listas que quieras ver en el grupo actual |
| APKTOOL_RENAMED_0x7f130446 · `0x7f130446` · L890 | Remove from Favorites | Eliminar de Favoritos |
| APKTOOL_RENAMED_0x7f130447 · `0x7f130447` · L891 | Removed from Favorites | Removido de favoritos |
| APKTOOL_RENAMED_0x7f130448 · `0x7f130448` · L892 | There should be 2 or more channels | Debe haber dos o mas canales |
| APKTOOL_RENAMED_0x7f13044d · `0x7f13044d` · L897 | You will lose positions you have customized for channels in the current group | Perderás las posiciones personalizadas de los canales para el grupo actual |
| APKTOOL_RENAMED_0x7f13044f · `0x7f13044f` · L899 | Restore channel name | Restablecer el nombre del canal |
| APKTOOL_RENAMED_0x7f130450 · `0x7f130450` · L900 | Restore group name | Restablecer nombre del grupo |
| APKTOOL_RENAMED_0x7f130451 · `0x7f130451` · L901 | Select channels | Seleccionar canales |
| APKTOOL_RENAMED_0x7f130452 · `0x7f130452` · L902 | Select groups | Seleccionar grupos |
| APKTOOL_RENAMED_0x7f130455 · `0x7f130455` · L905 | Show all channels | Mostrar todos los canales |
| APKTOOL_RENAMED_0x7f130456 · `0x7f130456` · L906 | Show channels from hidden groups | Mostrar canales de grupos ocultos |
| APKTOOL_RENAMED_0x7f130457 · `0x7f130457` · L907 | Show Favorites only | Mostrar sólo favoritos |
| s8 · `0x7f130458` · L908 | Show unassigned channels | Mostrar los canales desasignados |
| ak · `0x7f130459` · L909 | There is no channel in the current group | No hay ningún canal en el grupo actual |
| APKTOOL_RENAMED_0x7f13045e · `0x7f13045e` · L914 | Unblock channel | Desbloquear canal |
| APKTOOL_RENAMED_0x7f13045f · `0x7f13045f` · L915 | Unblock group | Desbloquear grupo |
| ar · `0x7f130471` · L933 | VOD | VOD |
| APKTOOL_RENAMED_0x7f130472 · `0x7f130472` · L934 | All movies | Todas las películas |
| APKTOOL_RENAMED_0x7f130473 · `0x7f130473` · L935 | All shows | Todas las series |
| APKTOOL_RENAMED_0x7f130474 · `0x7f130474` · L936 | Autoplay next episode | Reproducción automática del próximo episodio |
| APKTOOL_RENAMED_0x7f13047a · `0x7f13047a` · L942 | Group \"All movies\" by categories | Agrupar \"Todas las películas\" por categorías |
| h6 · `0x7f13047b` · L943 | Group \"All shows\" by categories | Agrupar \"todas las series\" por categorías |
| APKTOOL_RENAMED_0x7f13047e · `0x7f13047e` · L946 | Movies | Películas |
| APKTOOL_RENAMED_0x7f13047f · `0x7f13047f` · L947 | No movies | Sin películas |
| APKTOOL_RENAMED_0x7f130480 · `0x7f130480` · L948 | No shows | Sin series |
| APKTOOL_RENAMED_0x7f130485 · `0x7f130485` · L953 | Shows | Series |

### 3.5 Guía EPG (52 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130189 · `0x7f130189` · L192 | Delete all programs? | ¿Eliminar todos los programas? |
| he · `0x7f13018a` · L193 | Delete program? | ¿Eliminar programa? |
| APKTOOL_RENAMED_0x7f13018d · `0x7f13018d` · L196 | My TV programs | Mis programas de TV |
| APKTOOL_RENAMED_0x7f130234 · `0x7f130234` · L366 | Programs | Programas |
| APKTOOL_RENAMED_0x7f130237 · `0x7f130237` · L369 | Show past programs without catch-up | Mostrar programas pasados aunque no sean bajo demanda |
| APKTOOL_RENAMED_0x7f130251 · `0x7f130251` · L392 | Restart current program | Reiniciar el programa actual |
| APKTOOL_RENAMED_0x7f130252 · `0x7f130252` · L393 | Return to current programs | Volver a los programas actuales |
| APKTOOL_RENAMED_0x7f130256 · `0x7f130256` · L397 | Scroll to next programs | Desplazarse a próximos programas |
| jc · `0x7f130257` · L398 | Scroll to previous programs | Desplazarse a programas anteriores |
| APKTOOL_RENAMED_0x7f130261 · `0x7f130261` · L408 | Show program description | Mostrar descripción del programa |
| APKTOOL_RENAMED_0x7f130262 · `0x7f130262` · L409 | Show TV guide groups in overlay mode | Mostrar grupos de guías de TV en modo superpuesto |
| APKTOOL_RENAMED_0x7f130263 · `0x7f130263` · L410 | Show TV guide groups in preview mode | Mostrar grupos de guías de TV en modo de vista previa |
| sj · `0x7f130264` · L411 | Show TV guide in overlay mode | Mostrar guía de TV en modo superpuesto |
| APKTOOL_RENAMED_0x7f130265 · `0x7f130265` · L412 | Show TV guide in preview mode | Mostrar guía de TV en modo de vista previa |
| APKTOOL_RENAMED_0x7f130295 · `0x7f130295` · L459 | Clear EPG | Limpiar EPG |
| APKTOOL_RENAMED_0x7f1302bf · `0x7f1302bf` · L501 | Delete EPG source? | ¿Borrar fuente de EPG? |
| APKTOOL_RENAMED_0x7f1302c1 · `0x7f1302c1` · L503 | Dim past programs | Atenuar programas pasados |
| qo · `0x7f1302d0` · L518 | EPG | EPG |
| APKTOOL_RENAMED_0x7f1302d1 · `0x7f1302d1` · L519 | EPG source with the same URL already exists | Ya existe una fuente EPG con la misma URL |
| APKTOOL_RENAMED_0x7f1302d2 · `0x7f1302d2` · L520 | EPG sources | Fuentes de EPG |
| APKTOOL_RENAMED_0x7f1302d3 · `0x7f1302d3` · L521 | EPG sources should be assigned in the playlist settings | Las fuentes EPG deben asignarse como fuente principal o adicional en la configuración de la lista de reproducción |
| APKTOOL_RENAMED_0x7f1302d4 · `0x7f1302d4` · L522 | EPG sources priority | Prioridad de fuentes EPG |
| APKTOOL_RENAMED_0x7f1302d5 · `0x7f1302d5` · L523 | EPG time offset, h:min | Desplazamiento de tiempo EPG, h: min |
| APKTOOL_RENAMED_0x7f1302d6 · `0x7f1302d6` · L524 | EPG URL | URL EPG |
| APKTOOL_RENAMED_0x7f1302d7 · `0x7f1302d7` · L525 | "Enter EPG URL. XMLTV format is only supported.\n\nEPG source should be assigned in the playlist settings." | "Ingrese la URL de EPG. El formato XMLTV solo es compatible.\n\nDebe asignarse la fuente EPG\ncomo fuente principal o adicional en la configuración de la lista de reproducción." |
| APKTOOL_RENAMED_0x7f1302f0 · `0x7f1302f0` · L552 | Highlight current programs | Destacar o resaltar programas actuales |
| APKTOOL_RENAMED_0x7f1302f1 · `0x7f1302f1` · L553 | Highlight current programs in color | Resaltar los programas actuales en color |
| APKTOOL_RENAMED_0x7f130326 · `0x7f130326` · L606 | Prefer logos from EPG | Preferir logotipos de EPG |
| APKTOOL_RENAMED_0x7f130328 · `0x7f130328` · L608 | Select whether you want to prefer logos specified in the playlists, logos from the local folder or logos specified in EPG. You can override logos priority for individual playlists in the playlist settings. | "Selecciona la preferencia de prioridad de los logos de\nla lista, la carpeta de logos o los logos de la Guía TV. Puedes sobrescribir \nla prioridad de los logos para listas individuales desde las opciones de la lista." |
| APKTOOL_RENAMED_0x7f130338 · `0x7f130338` · L624 | Past days to keep EPG | Últimos días para mantener EPG |
| APKTOOL_RENAMED_0x7f13034b · `0x7f13034b` · L643 | Enter EPG URL for the playlist. You can add or change it later in the settings. XMLTV format is only supported. | "Ingrese la URL de EPG para la lista de reproducción, si corresponde. Puede agregarlo o cambiarlo más tarde en la configuración.\nSólo está soportado el formato XMLTV." |
| APKTOOL_RENAMED_0x7f130365 · `0x7f130365` · L669 | Guide | Guía |
| APKTOOL_RENAMED_0x7f13039b · `0x7f13039b` · L723 | Settings \| EPG | Configuración \| EPG |
| APKTOOL_RENAMED_0x7f1303a6 · `0x7f1303a6` · L734 | Show current programs | Mostrar programas actuales |
| al · `0x7f1303b0` · L744 | Show program description | Mostrar descripción del programa |
| APKTOOL_RENAMED_0x7f1303b1 · `0x7f1303b1` · L745 | Show programs | Mostrar programas |
| APKTOOL_RENAMED_0x7f1303b2 · `0x7f1303b2` · L746 | Show \"TV guide\" button | Mostrar el botón \"Guía de TV\" |
| bp · `0x7f1303c2` · L762 | This EPG source is not assigned to any playlist. You can assign it in the playlist settings. | "Esta fuente de EPG no está vinculada a ninguna lista.\nPuedes asignarlas como principal o adicional en las opciones de la lista." |
| APKTOOL_RENAMED_0x7f1303c4 · `0x7f1303c4` · L764 | Enter EPG source name | Introduce el nombre de la fuente de EPG |
| APKTOOL_RENAMED_0x7f1303c9 · `0x7f1303c9` · L769 | Stay on TV guide when switching channels | Permanecer en la Guía TV al cambiar de canales |
| APKTOOL_RENAMED_0x7f1303ca · `0x7f1303ca` · L770 | Stay on TV guide when switching channels in overlay mode | Permanecer en la Guía TV al cambiar de canales en modo incrustado |
| APKTOOL_RENAMED_0x7f1303cb · `0x7f1303cb` · L771 | Store program descriptions | Guardar descripciones de los programas |
| pt · `0x7f1303de` · L790 | Two-line program titles | Permitir dos líneas para mostrar el titulo de los programas |
| APKTOOL_RENAMED_0x7f1303f1 · `0x7f1303f1` · L809 | Use Back to return to current programs | Utilizar el botón \"Atrás\" para volver a los programas actuales |
| APKTOOL_RENAMED_0x7f130411 · `0x7f130411` · L838 | TV guide | Guia de TV |
| APKTOOL_RENAMED_0x7f130416 · `0x7f130416` · L843 | Assign EPG | Asignar EPG |
| APKTOOL_RENAMED_0x7f130419 · `0x7f130419` · L846 | "Can't play a future program" | No se puede reproducir un programa futuro |
| APKTOOL_RENAMED_0x7f130426 · `0x7f130426` · L859 | Failed to load EPG channels | No se pudo cargar la EPG de los canales |
| np · `0x7f130428` · L861 | By default the app performs partial scanning of EPG source to get the list of channels to ensure maximum performance. For some EPG sources, this may lead to the absence of some channels. If you see that a lot of channels are missing, try a full scan. It may take longer. | "Por defecto la aplicación hace un escaneo parcial de la fuente de Guía TV para extraer el listado\nde canales para asegurar un rendimiento optimo. Para algunas fuentes de Guía TV, esto puede\nllevar a la ausencia de algunos canales. Si faltan canales, intenta a hacer un escaneo completo.\nLa búsqueda será más lenta." |
| APKTOOL_RENAMED_0x7f13043f · `0x7f13043f` · L883 | No programs | Sin programas |
| APKTOOL_RENAMED_0x7f130444 · `0x7f130444` · L888 | Program description | Descripción del programa |
| APKTOOL_RENAMED_0x7f130445 · `0x7f130445` · L889 | &lt;b>Long OK&lt;/b>: open menu&lt;br> &lt;b>Left&lt;/b>: show groups&lt;br> &lt;b>Long Left&lt;/b>: navigate to past programs | Pulsación larga botón OK: abrir menú Izquierdo: mostrar grupos Pulsación larga botón Izquierda: navegar a programas pasados |

### 3.6 Grabaciones y recordatorios (42 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f13001e · `0x7f13001e` · L26 | For the app to operate correctly, please allow TiviMate to set alarms and reminders | Para que la aplicación funcione correctamente, por favor permite a TiviMate crear alarmas y recordatorios |
| APKTOOL_RENAMED_0x7f1301ce · `0x7f1301ce` · L254 | Sleep timer | Temporizador de función sueño |
| s7 · `0x7f1301d1` · L257 | Sleep timer is off | El temporizador para el sueño está inactivo |
| APKTOOL_RENAMED_0x7f1301d2 · `0x7f1301d2` · L258 | Sleep timer is on | El temporizador para el sueño está activo |
| APKTOOL_RENAMED_0x7f1301f5 · `0x7f1301f5` · L305 | Recording | Grabando |
| APKTOOL_RENAMED_0x7f1301f6 · `0x7f1301f6` · L306 | Recordings | Grabaciones |
| APKTOOL_RENAMED_0x7f1301f7 · `0x7f1301f7` · L307 | All recordings | Todas las grabaciones |
| APKTOOL_RENAMED_0x7f1301f8 · `0x7f1301f8` · L308 | Cancel recording | Cancelar grabación |
| APKTOOL_RENAMED_0x7f1301f9 · `0x7f1301f9` · L309 | Cancel recording? | Cancelar la grabación? |
| APKTOOL_RENAMED_0x7f1301fb · `0x7f1301fb` · L311 | Recording may not work on all channels and may require more than one server connection. You can change the folder for recording files in the settings. | "La grabación solo está soportada para streams de formato TS y puede requerir más de una conexión al server.\nPuedes cambiar la carpeta de grabaciones en la pantalla de Grabaciones." |
| APKTOOL_RENAMED_0x7f1301fc · `0x7f1301fc` · L312 | Custom recording | Grabación personalizada |
| APKTOOL_RENAMED_0x7f1301fd · `0x7f1301fd` · L313 | Delete recording? | Borrar la grabación? |
| APKTOOL_RENAMED_0x7f1301ff · `0x7f1301ff` · L315 | Failed to change the recordings folder | Error al cambiar la carpeta de grabaciones |
| APKTOOL_RENAMED_0x7f130200 · `0x7f130200` · L316 | Recordings folder | Carpeta de grabaciones |
| APKTOOL_RENAMED_0x7f130201 · `0x7f130201` · L317 | Enter path of a folder with recordings or select it | Ingrese la ruta de una carpeta con grabaciones o selecciónela |
| ej · `0x7f130202` · L318 | New recording | Nueva grabación |
| APKTOOL_RENAMED_0x7f130203 · `0x7f130203` · L319 | No recordings | Sin grabaciones |
| APKTOOL_RENAMED_0x7f130204 · `0x7f130204` · L320 | Ongoing recordings | Grabaciones en curso |
| APKTOOL_RENAMED_0x7f130205 · `0x7f130205` · L321 | Record | Grabar |
| APKTOOL_RENAMED_0x7f130206 · `0x7f130206` · L322 | Recording is canceled | Se ha cancelado la grabación |
| APKTOOL_RENAMED_0x7f130207 · `0x7f130207` · L323 | Recording is scheduled | Se ha programado la grabación |
| APKTOOL_RENAMED_0x7f130208 · `0x7f130208` · L324 | Recording is started for 1 hour | La grabación estará activa durante la siguiente hora |
| APKTOOL_RENAMED_0x7f130209 · `0x7f130209` · L325 | Recording is started till the program end | La grabación estará activa hasta que termine el programa |
| APKTOOL_RENAMED_0x7f13020a · `0x7f13020a` · L326 | Recording is stopped | La grabación se ha detenido |
| APKTOOL_RENAMED_0x7f13020d · `0x7f13020d` · L329 | Schedule recording | Programar grabación |
| APKTOOL_RENAMED_0x7f13020e · `0x7f13020e` · L330 | Scheduled recordings | Grabaciones programadas |
| APKTOOL_RENAMED_0x7f13020f · `0x7f13020f` · L331 | Select a folder to save the recordings to | Selecciona una carpeta para guardar las grabaciones |
| ij · `0x7f130211` · L333 | Start recording before program start, min | Iniciar la grabación antes del inicio del programa, min |
| APKTOOL_RENAMED_0x7f130212 · `0x7f130212` · L334 | Start/stop recording | Iniciar/detener grabación |
| kg · `0x7f130214` · L336 | Stop recording | Parar de grabar |
| APKTOOL_RENAMED_0x7f130215 · `0x7f130215` · L337 | Stop recording after program end, min | Detener la grabación después de que el programa termine, min |
| APKTOOL_RENAMED_0x7f130216 · `0x7f130216` · L338 | Stop recording? | Parar de grabar? |
| APKTOOL_RENAMED_0x7f130219 · `0x7f130219` · L341 | Reminders | Recordatorios |
| APKTOOL_RENAMED_0x7f13021b · `0x7f13021b` · L343 | Delete reminder | Eliminar recordatorio |
| APKTOOL_RENAMED_0x7f13021c · `0x7f13021c` · L344 | Delete reminder? | ¿Eliminar recordatorio? |
| APKTOOL_RENAMED_0x7f13021d · `0x7f13021d` · L345 | My reminders | Mis recordatorios |
| APKTOOL_RENAMED_0x7f13021e · `0x7f13021e` · L346 | No reminders | Sin recordatorios |
| APKTOOL_RENAMED_0x7f130221 · `0x7f130221` · L349 | Remind | Recordar |
| APKTOOL_RENAMED_0x7f130222 · `0x7f130222` · L350 | Remind before program start, min | Recordar antes de iniciar el programa, minutos |
| APKTOOL_RENAMED_0x7f130223 · `0x7f130223` · L351 | Reminder is added | Recordatorio añadido |
| APKTOOL_RENAMED_0x7f130224 · `0x7f130224` · L352 | Reminder is deleted | Recordatorio eliminado |
| APKTOOL_RENAMED_0x7f130376 · `0x7f130376` · L686 | Record | Grabar |

### 3.7 Reproducción (76 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130078 · `0x7f130078` · L85 | "%1$s won't work unless you enable Google Play services." | %1$s no funcionará hasta que no habilites Servicios de Google Play. |
| APKTOOL_RENAMED_0x7f130079 · `0x7f130079` · L86 | Enable Google Play services | Habilita Servicios de Google Play |
| APKTOOL_RENAMED_0x7f13007b · `0x7f13007b` · L88 | "%1$s won't run without Google Play services, which are missing from your device." | %1$s no se ejecutará si los Servicios de Google Play no están instalados en tu dispositivo. |
| APKTOOL_RENAMED_0x7f13007c · `0x7f13007c` · L89 | Get Google Play services | Descargar Servicios de Google Play |
| APKTOOL_RENAMED_0x7f13007d · `0x7f13007d` · L90 | Google Play services availability | Disponibilidad Servicios de Google Play |
| APKTOOL_RENAMED_0x7f13007e · `0x7f13007e` · L91 | Google Play services error | Error de Servicios de Google Play |
| APKTOOL_RENAMED_0x7f13007f · `0x7f13007f` · L92 | %1$s is having trouble with Google Play services. Please try again. | La aplicación %1$s tiene problemas con los Servicios de Google Play. Vuelve a intentarlo. |
| u0 · `0x7f130080` · L93 | "%1$s won't run without Google Play services, which are not supported by your device." | No es posible ejecutar la aplicación %1$s sin los Servicios de Google Play, que no son compatibles con tu dispositivo. |
| APKTOOL_RENAMED_0x7f130095 · `0x7f130095` · L109 | Enable subtitles | Habilitar subtítulos |
| APKTOOL_RENAMED_0x7f130096 · `0x7f130096` · L110 | Disable subtitles | Inhabilitar subtítulos |
| APKTOOL_RENAMED_0x7f13009a · `0x7f13009a` · L112 | Exit fullscreen | Salir de pantalla completa |
| vm · `0x7f13009b` · L113 | Hide player controls | Ocultar controles de jugador |
| APKTOOL_RENAMED_0x7f13009c · `0x7f13009c` · L114 | Next | Siguiente |
| APKTOOL_RENAMED_0x7f13009f · `0x7f13009f` · L117 | Pause | Pausar |
| APKTOOL_RENAMED_0x7f1300a0 · `0x7f1300a0` · L118 | Play | Reproducir |
| APKTOOL_RENAMED_0x7f1300a1 · `0x7f1300a1` · L119 | Speed | Velocidad |
| APKTOOL_RENAMED_0x7f1300a2 · `0x7f1300a2` · L120 | Previous | Anterior |
| c4 · `0x7f1300c2` · L140 | Audio | Audio |
| APKTOOL_RENAMED_0x7f1300df · `0x7f1300df` · L165 | Google Play error: %s | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130193 · `0x7f130193` · L200 | Next | Siguiente |
| APKTOOL_RENAMED_0x7f130197 · `0x7f130197` · L204 | For this option, TiviMate needs permission to display over other apps. However, your device does not have the corresponding settings to enable it. You can do it manually using adb command. | "Para esta opción, TiviMate necesita permisos para mostrarse sobre otras aplicaciones, pero tu dispositivo no tiene\n        los permisos correspondientes habilitados. Puedes realizarlo manualmente usando un comando \"adb\"" |
| APKTOOL_RENAMED_0x7f13019f · `0x7f13019f` · L212 | For the app to operate correctly, please allow TiviMate to display over other apps | Para que la aplicación funcione correctamente, por favor permite a TiviMate mostrarse sobre otras aplicaciones |
| APKTOOL_RENAMED_0x7f1301ac · `0x7f1301ac` · L220 | Audio offset | Desplazamiento de audio |
| APKTOOL_RENAMED_0x7f1301ad · `0x7f1301ad` · L221 | Audio tracks | Pistas de audio |
| APKTOOL_RENAMED_0x7f1301b5 · `0x7f1301b5` · L229 | Display mode | Modo de pantalla |
| ns · `0x7f1301b9` · L233 | Zoom | Zoom |
| APKTOOL_RENAMED_0x7f1301be · `0x7f1301be` · L238 | Live | Directo |
| APKTOOL_RENAMED_0x7f1301c3 · `0x7f1301c3` · L243 | Pause | Pausar |
| or · `0x7f1301c6` · L246 | Play | Reproducir |
| APKTOOL_RENAMED_0x7f1301d5 · `0x7f1301d5` · L261 | Video tracks | Pistas de video |
| APKTOOL_RENAMED_0x7f1301e8 · `0x7f1301e8` · L289 | Press Next to proceed with the activation. | Presione Siguiente para continuar con la activación. |
| APKTOOL_RENAMED_0x7f130248 · `0x7f130248` · L383 | Go to live stream | Ir a stream en directo |
| nh · `0x7f13024d` · L388 | Open in external player | Abrir en un reproductor externo |
| APKTOOL_RENAMED_0x7f13024e · `0x7f13024e` · L389 | Play/pause | Reproducir/Pausa |
| APKTOOL_RENAMED_0x7f130253 · `0x7f130253` · L394 | Return to player | Volver al reproductor |
| APKTOOL_RENAMED_0x7f130266 · `0x7f130266` · L413 | Stop playback | Detener la reproducción |
| l · `0x7f130267` · L414 | Volume down | Bajar volumen |
| APKTOOL_RENAMED_0x7f130268 · `0x7f130268` · L415 | Volume mute | Silenciar/Mute volumen |
| APKTOOL_RENAMED_0x7f130269 · `0x7f130269` · L416 | Volume up | Subir volumen |
| APKTOOL_RENAMED_0x7f130270 · `0x7f130270` · L423 | Some devices based on Amlogic chipset can have bad picture quality during playback (stuttering, freezing or similar). Enabling this setting can improve video playback. | Algunos dispositivos de chipset Amlogic pueden tener mala calidad de imagen durante la reproducción (cortes, congelaciones o similares). Activar esta opción puede mejorar la reproducción de vídeo. |
| h · `0x7f130276` · L429 | Audio decoder | Descodificador de audio |
| APKTOOL_RENAMED_0x7f130277 · `0x7f130277` · L430 | Try the software audio decoder if your device has issues when decoding audio using the hardware decoder | Prueba la descodificación de audio por software si tu dispositivo tiene problemas para descodificar el audio utilizando el descodificador de hardware. |
| APKTOOL_RENAMED_0x7f130278 · `0x7f130278` · L431 | Audio passthrough | Audio passthrough |
| APKTOOL_RENAMED_0x7f13027a · `0x7f13027a` · L433 | Turn on this setting to switch TV refresh rate to match the video frame rate. This can make playback more smooth. Note that not all devices support auto frame rate. | "Activa esta opción para ajustar automáticamente el refresco de la TV al del vídeo en reproducción.\nEsto puede hacer la reproducción más suave. No todos los dispositivos soportan esta opción." |
| APKTOOL_RENAMED_0x7f130341 · `0x7f130341` · L633 | Playback | Reproducción |
| APKTOOL_RENAMED_0x7f130342 · `0x7f130342` · L634 | Player | Reproductor |
| APKTOOL_RENAMED_0x7f130343 · `0x7f130343` · L635 | Buffer size | Tamaño del buffer |
| APKTOOL_RENAMED_0x7f130349 · `0x7f130349` · L641 | Seeking options | Opciones de búsqueda del reproductor |
| APKTOOL_RENAMED_0x7f130363 · `0x7f130363` · L667 | Fast forward (FF) | Avance rápido / Fast Forward (FF) |
| APKTOOL_RENAMED_0x7f13036d · `0x7f13036d` · L677 | Long Play/Pause | Pulsación larga botón Reproducir/Pausa |
| APKTOOL_RENAMED_0x7f130371 · `0x7f130371` · L681 | Mute | Silenciar/Mute |
| b1 · `0x7f130375` · L685 | Play/Pause | Reproducir/Pausa |
| APKTOOL_RENAMED_0x7f130378 · `0x7f130378` · L688 | Rewind (RW) | Rebobinado (RW) |
| APKTOOL_RENAMED_0x7f13037a · `0x7f13037a` · L690 | Stop | Parar |
| APKTOOL_RENAMED_0x7f13037c · `0x7f13037c` · L692 | Volume down | Bajar volumen |
| APKTOOL_RENAMED_0x7f13037d · `0x7f13037d` · L693 | Volume up | Subir volumen |
| APKTOOL_RENAMED_0x7f130397 · `0x7f130397` · L719 | Select surround audio track by default | Selecciona pista de audio surround por defecto |
| APKTOOL_RENAMED_0x7f1303b8 · `0x7f1303b8` · L752 | Skip step for time bar (forward) | Saltar paso para barra temporal (adelante) |
| APKTOOL_RENAMED_0x7f1303cf · `0x7f1303cf` · L775 | Switch screen resolution | Cambiar la resolución de la pantalla |
| APKTOOL_RENAMED_0x7f1303da · `0x7f1303da` · L786 | Tunneled playback | Reproducción tunelizada |
| APKTOOL_RENAMED_0x7f1303e2 · `0x7f1303e2` · L794 | Until next app start | Hasta el próximo uso de la aplicación |
| APKTOOL_RENAMED_0x7f1303f3 · `0x7f1303f3` · L811 | Use Down to rewind live stream with catch-up | Use Abajo para rebobinar la transmisión en vivo y ponerse al día |
| APKTOOL_RENAMED_0x7f1303f4 · `0x7f1303f4` · L812 | Use Down/Up for seeking while watching catch-up | Use Abajo / Arriba para buscar mientras mira ponerse al día |
| APKTOOL_RENAMED_0x7f1303f5 · `0x7f1303f5` · L813 | Use external player | Utilizar reproductor de vídeo externo |
| APKTOOL_RENAMED_0x7f1303f6 · `0x7f1303f6` · L814 | Use Left/Right for seeking while watching catch-up | Usar Izquierda/Derecha para buscar al ver un vídeo bajo demanda. |
| APKTOOL_RENAMED_0x7f1303f7 · `0x7f1303f7` · L815 | Use Left to rewind live stream with catch-up | Utilizar el botón \"Izquierda\" para rebobinar una emisión en directo bajo demanda |
| APKTOOL_RENAMED_0x7f1303f8 · `0x7f1303f8` · L816 | Use RW/FF/Pause for seeking/pause while watching catch-up | Usar RW/FF/Pausa para buscar/pausar durante una emisión en directo bajo demanda |
| APKTOOL_RENAMED_0x7f1303f9 · `0x7f1303f9` · L817 | Use RW to rewind live stream with catch-up | Usar RW para rebobinar una emisión en directo bajo demanda |
| APKTOOL_RENAMED_0x7f1303fe · `0x7f1303fe` · L822 | Video decoder | Descodificación de vídeo |
| APKTOOL_RENAMED_0x7f1303ff · `0x7f1303ff` · L823 | Try the software video decoder if your device has issues when decoding video using the hardware decoder | Prueba la descodificación de vídeo por software si tu dispositivo tiene problemas para descodificar el audio utilizando el descodificador de hardware. |
| stop · `0x7f13040a` · L831 | Stop | Parar |
| APKTOOL_RENAMED_0x7f130425 · `0x7f130425` · L858 | External players not found for this format | No se han encontrado reproductores externos para este formato |
| me · `0x7f130441` · L885 | Long press Back button to return to the player | Pulsación larga en botón Atrás para volver al reproductor |
| APKTOOL_RENAMED_0x7f130479 · `0x7f130479` · L941 | Failed to play trailer | No se pudo reproducir el trailer |
| APKTOOL_RENAMED_0x7f130481 · `0x7f130481` · L949 | Play | Reproducir |
| APKTOOL_RENAMED_0x7f130482 · `0x7f130482` · L950 | Play from beginning | Reproducir desde el inicio |

### 3.8 Ajustes y apariencia (63 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130011 · `0x7f130011` · L16 | Menu+ | Menú + |
| APKTOOL_RENAMED_0x7f130046 · `0x7f130046` · L48 | Email is already taken, please reset your password instead | El correo electrónico ya está en uso, por favor, restablece tu contraseña. |
| APKTOOL_RENAMED_0x7f130052 · `0x7f130052` · L56 | Failed to request password reset, please try again | Fallo al solicitar contraseña, por favor, vuelve a intentarlo. |
| APKTOOL_RENAMED_0x7f130055 · `0x7f130055` · L57 | Disabled username/password login and signup because of missing layout elements | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130058 · `0x7f130058` · L58 | Layout missing login button | sin traducción/es (hereda default) |
| fd · `0x7f130059` · L59 | Layout missing login help button | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13005a · `0x7f13005a` · L60 | Layout missing password field | sin traducción/es (hereda default) |
| v7 · `0x7f13005b` · L61 | Layout missing signup button | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13005c · `0x7f13005c` · L62 | Layout missing username field | sin traducción/es (hereda default) |
| kj · `0x7f13005f` · L65 | "Parse password reset failed, exception: " | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13008b · `0x7f13008b` · L102 | default | Por defecto |
| APKTOOL_RENAMED_0x7f13008c · `0x7f13008c` · L103 | Default | Por defecto |
| vk · `0x7f13009d` · L115 | Hide additional settings | Ocultar ajustes adicionales |
| APKTOOL_RENAMED_0x7f1300a3 · `0x7f1300a3` · L121 | Current mode: Repeat all. Toggle repeat mode. | Modo actual: Repetir todo. Cambiar de modo. |
| APKTOOL_RENAMED_0x7f1300a4 · `0x7f1300a4` · L122 | Current mode: Repeat none. Toggle repeat mode. | Modo actual: No repetir. Cambiar de modo. |
| APKTOOL_RENAMED_0x7f1300a5 · `0x7f1300a5` · L123 | Current mode: Repeat one. Toggle repeat mode. | Modo actual: Repetir uno. Cambiar de modo. |
| APKTOOL_RENAMED_0x7f1300a8 · `0x7f1300a8` · L124 | Settings | Ajustes |
| APKTOOL_RENAMED_0x7f1300eb · `0x7f1300eb` · L169 | Navigation menu | Menú de navegación |
| APKTOOL_RENAMED_0x7f13019d · `0x7f13019d` · L210 | optional | opcional |
| l6 · `0x7f1301a8` · L216 | TiviMate app is intended for using on TV boxes with a remote control. It is not optimized for devices with a touch screen. | No está optimizada para dispositivos con pantalla táctil. |
| APKTOOL_RENAMED_0x7f1301a9 · `0x7f1301a9` · L217 | Add screen | Añadir pantalla |
| tr · `0x7f1301b1` · L225 | Closed captions may not always be present despite the available options | Los subtítulos cerrados pueden no estar siempre disponibles a pesar de que la opción se muestre. |
| APKTOOL_RENAMED_0x7f1301b2 · `0x7f1301b2` · L226 | System settings for closed captions | Configuración del sistema para subtítulos cerrados |
| APKTOOL_RENAMED_0x7f1301b3 · `0x7f1301b3` · L227 | You can customize appearance of closed captions in \"System settings -> Accessibility -> Closed Caption\" | Puedes personalizar la apariencia de los subtítulos (CC) en \"Ajustes del sistema -> Accesibilidad -> Subtítulos\" |
| APKTOOL_RENAMED_0x7f1301ba · `0x7f1301ba` · L234 | Enlarge screen | Agrandar pantalla |
| r6 · `0x7f1301bc` · L236 | Full screen | Pantalla completa |
| APKTOOL_RENAMED_0x7f1301c9 · `0x7f1301c9` · L249 | Reduce screen | Reducir pantalla |
| APKTOOL_RENAMED_0x7f1301cb · `0x7f1301cb` · L251 | Remove screen | Eliminar pantalla |
| APKTOOL_RENAMED_0x7f1301d4 · `0x7f1301d4` · L260 | Unable to open the system settings for closed captions | No se puede abrir la configuración del sistema para subtítulos cerrados |
| APKTOOL_RENAMED_0x7f13021a · `0x7f13021a` · L342 | Default action | Acción por defecto |
| ir · `0x7f130228` · L356 | required | Necesario |
| APKTOOL_RENAMED_0x7f130229 · `0x7f130229` · L357 | Reset | Reiniciar |
| APKTOOL_RENAMED_0x7f130241 · `0x7f130241` · L376 | Settings | Opciones |
| APKTOOL_RENAMED_0x7f130243 · `0x7f130243` · L378 | Accent color | Color del realce |
| APKTOOL_RENAMED_0x7f13026e · `0x7f13026e` · L421 | Always require | Pedir siempre |
| APKTOOL_RENAMED_0x7f130274 · `0x7f130274` · L427 | Appearance | Apariencia |
| APKTOOL_RENAMED_0x7f130280 · `0x7f130280` · L439 | Background color | Color de fondo |
| APKTOOL_RENAMED_0x7f130287 · `0x7f130287` · L446 | Card style | Estilo de cartas |
| APKTOOL_RENAMED_0x7f130299 · `0x7f130299` · L463 | Size | Tamaño |
| APKTOOL_RENAMED_0x7f1302a0 · `0x7f1302a0` · L470 | Dark | Oscuro |
| e · `0x7f1302a1` · L471 | Dark grey | Gris oscuro |
| f0 · `0x7f1302ab` · L481 | Color theme | Color del tema |
| APKTOOL_RENAMED_0x7f1302e0 · `0x7f1302e0` · L536 | Font size | Tamaño de fuente |
| APKTOOL_RENAMED_0x7f1302e5 · `0x7f1302e5` · L541 | Full screen switching timeout, sec | Tiempo de espera cambio a Pantalla completa, segundos |
| APKTOOL_RENAMED_0x7f1302f2 · `0x7f1302f2` · L554 | Highlight progress only | Destacar o resaltar solo el progreso |
| APKTOOL_RENAMED_0x7f1302fc · `0x7f1302fc` · L564 | Language | Idioma |
| m3 · `0x7f13036b` · L675 | Long Menu | Pulsación larga botón Menu |
| APKTOOL_RENAMED_0x7f130370 · `0x7f130370` · L680 | Menu | Menu |
| APKTOOL_RENAMED_0x7f130384 · `0x7f130384` · L700 | Require PIN for | Pedir el PIN para |
| APKTOOL_RENAMED_0x7f130385 · `0x7f130385` · L701 | Reset watch time | Reiniciar el tiempo de visionado |
| APKTOOL_RENAMED_0x7f130387 · `0x7f130387` · L703 | Reset watch time? | ¿Desea reiniciar el tiempo de visionado? |
| APKTOOL_RENAMED_0x7f13038f · `0x7f13038f` · L711 | You will lose your remote control customizations | Perderás todas las personalizaciones de tu mando a distancia |
| APKTOOL_RENAMED_0x7f130398 · `0x7f130398` · L720 | Selection color | Color de selección |
| fh · `0x7f1303ce` · L774 | Switch screen refresh rate | Cambiar tasa de refresco de pantalla |
| APKTOOL_RENAMED_0x7f1303fb · `0x7f1303fb` · L819 | User interface transparency, % | Transparencia de la interfaz de usuario, % |
| APKTOOL_RENAMED_0x7f130408 · `0x7f130408` · L830 | Sorting | Ordenación |
| APKTOOL_RENAMED_0x7f130420 · `0x7f130420` · L853 | &lt;b>OK&lt;/b>: toggle selection&lt;br/>&lt;b>Left&lt;/b>: selection options&lt;br/>&lt;b>Right&lt;/b>: copy/move | &lt;b> OK &lt;/b>: alternar selección, &lt;b> Izquierda &lt;/b>: opciones de selección, &lt;b> Derecha &lt;/b>: copiar / mover |
| APKTOOL_RENAMED_0x7f130438 · `0x7f130438` · L877 | &lt;b>OK&lt;/b>: change status&lt;br/>&lt;b>Left&lt;/b>: reset all&lt;br/>&lt;b>Right&lt;/b>: set all | &lt;b>OK&lt;/b>: cambiar estado, &lt;b>Izquierda&lt;/b>: restablecer todos, &lt;b>Right&lt;/b>: guardar todos |
| APKTOOL_RENAMED_0x7f130449 · `0x7f130449` · L893 | &lt;b>OK&lt;/b>: toggle selection&lt;br/>&lt;b>Up/Down&lt;/b>: move&lt;br/>&lt;b>Left/Right&lt;/b>: move to top/bottom | &lt;b>OK&lt;/b>: seleccionar, &lt;b>Up/Down&lt;/b>: mover canal |
| APKTOOL_RENAMED_0x7f13044a · `0x7f13044a` · L894 | Reset | Reiniciar |
| APKTOOL_RENAMED_0x7f13044b · `0x7f13044b` · L895 | Reset all? | ¿Resetear todos? |
| APKTOOL_RENAMED_0x7f13044c · `0x7f13044c` · L896 | Reset positions | Restablecer posiciones |
| APKTOOL_RENAMED_0x7f13044e · `0x7f13044e` · L898 | Reset positions? | ¿Restablecer posiciones? |

### 3.9 Premium y compra (19 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f1301d8 · `0x7f1301d8` · L264 | Premium | Premium |
| APKTOOL_RENAMED_0x7f1301e0 · `0x7f1301e0` · L272 | All Premium features available | Todas las funciones Premium están disponibles |
| APKTOOL_RENAMED_0x7f1301e5 · `0x7f1301e5` · L286 | All features are available in Premium version | Todas las funciones están disponibles en la versión Premium |
| sv · `0x7f1301e6` · L287 | You can cancel the subscription on Google Play: | Puedes cancelar la suscripción en Google Play: |
| APKTOOL_RENAMED_0x7f1301e7 · `0x7f1301e7` · L288 | If you have purchased the subscription through Google Play, you can cancel it here: | Si has comprado la suscripción a través de Google Play, la puedes cancelar desde aquí: |
| APKTOOL_RENAMED_0x7f1301ea · `0x7f1301ea` · L291 | Select your option to proceed with the purchase in Google Play. | Selecciona tu opción para continuar con el pago en Google Play |
| APKTOOL_RENAMED_0x7f1301eb · `0x7f1301eb` · L292 | Press Next after purchasing the subscription. | Pulsa Siguiente después de comprar tu suscripción. |
| APKTOOL_RENAMED_0x7f1301ec · `0x7f1301ec` · L293 | One-time payment %s | Pago único %s |
| APKTOOL_RENAMED_0x7f1301ee · `0x7f1301ee` · L295 | Subscription | Suscripción |
| kr · `0x7f1301ef` · L296 | Google Play version is not supported. Unfortunately billing is unavailable. | La versión de Google Play no es compatible. El pago no está disponible, disculpa las molestias. |
| APKTOOL_RENAMED_0x7f1301f0 · `0x7f1301f0` · L297 · `formatted="false"` | "TiviMate Premium is available with a limit of 5 devices and one of the next payment options: \n\n• Subscription %s per year and 7-day free trial \n• One-time payment %s" | "TiviMate Premium está disponible en un límite de 5 dispositivos y bajo uno de los siguientes métodos de pago:\n\n\n• Subscripción %s anuales y cinco días de prueba\n\n• Pago único %s" |
| APKTOOL_RENAMED_0x7f1301f1 · `0x7f1301f1` · L301 | TiviMate Premium is available by subscription with a limit of 5 devices. You can buy the subscription on TiviMate website (tivimate.com) or in TiviMate Companion app from Google Play. | "TiviMate Premium está disponible por suscripción con un límite de 5 dispositivos.\n      Puedes comprar una suscripción en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion desde Google Play." |
| no · `0x7f1301f3` · L303 | Subscription %s per year | Suscripción %s al año |
| APKTOOL_RENAMED_0x7f1302b7 · `0x7f1302b7` · L493 | Your account and data will be permanently deleted. If you have an active subscription, please contact support to request account deletion. | "Tu cuenta será eliminada definitivamente. Si tienes una suscripción activa,\n       por favor contacta con soporte para solicitar la eliminación de la cuenta." |
| iu · `0x7f1302b8` · L494 | You have an active subscription. Please contact support. | Tienes una suscripción activa. Por favor, ponte en contacto con soporte. |
| po · `0x7f1302c3` · L505 | "Don't require PIN after unlocking" | No pedir PIN después de desbloquear |
| APKTOOL_RENAMED_0x7f13032a · `0x7f13032a` · L610 | If you have Premium unlocked, it will be locked | Si tienes Premium desbloqueado, será bloqueado |
| APKTOOL_RENAMED_0x7f13040d · `0x7f13040d` · L834 | " These Terms of Use (Terms) are a legal agreement between you and Armobsoft FZE (Armobsoft, we, us, our), the developer of TiviMate (the app). By using the app, you agree to be bound by these Terms.&lt;br/>&lt;br/> TiviMate is a media player. It does not provide, host, or distribute any content, or grant access to any media streams. To watch anything, you must add your own playlists. Any purchase or subscription unlocks application features only; it does not include, or provide access to, any channels, streams, or media content.&lt;br/>&lt;br/> &lt;big>&lt;b>Your responsibility for content&lt;/b>&lt;/big>&lt;br/>&lt;br/> You are solely responsible for any content you add to TiviMate. By using this app, you affirm that you are the rightful owner or have obtained the necessary licenses or permissions for all content you add, you will comply with all applicable local, national, and international laws regarding media use and distribution, and you will not use TiviMate for the unauthorized streaming or downloading of copyrighted material, or to access or distribute content that otherwise infringes on the rights of others.&lt;br/>&lt;br/> &lt;big>&lt;b>No endorsement of third-party content&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate does not host, provide, or control any third-party content. Inclusion of a playlist in TiviMate does not constitute endorsement of its contents, and we have no relationship with the providers of any content you add.&lt;br/>&lt;br/> &lt;big>&lt;b>License&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate grants you a personal, non-transferable license to use the app on devices you own or control. You may not redistribute, resell, modify, reverse-engineer, or attempt to extract the source code of the app.&lt;br/>&lt;br/> &lt;big>&lt;b>Purchases and subscriptions&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate offers a one-time lifetime purchase and one or more auto-renewing subscriptions. The lifetime purchase is a single payment with no recurring charges. An auto-renewing subscription renews automatically for successive periods of the same length as its billing period (for example, monthly or yearly) at the then-current price, and your payment method is charged at the start of each renewal period, unless you cancel before the renewal date. The available plans, their billing periods, and their prices are shown at the point of purchase. You can manage or cancel a subscription at any time: for purchases made through an app store, in your account settings with that store; for purchases made directly on our website, as described at the point of purchase or by contacting support. Cancelling stops future renewals but does not shorten the period you have already paid for. If the renewal price changes, we or the app store will notify you in advance as required by applicable law.&lt;br/>&lt;br/> &lt;big>&lt;b>Refunds&lt;/b>&lt;/big>&lt;br/>&lt;br/> Purchases made through a third-party app store are subject to that store's refund policy; please contact the store of purchase to request a refund. For purchases made directly from our website, all sales are final and we do not offer refunds for partial subscription periods. We may, at our sole discretion, grant refunds case by case in response to support requests. Nothing in this section limits any statutory consumer rights, including any applicable right of withdrawal for digital content, where such rights have not been validly waived at the time of purchase.&lt;br/>&lt;br/> &lt;big>&lt;b>No warranty&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate is provided as is without warranty of any kind. We do not guarantee uninterrupted operation, compatibility with any specific content or service, or that the app will meet your requirements. Nothing in this section limits any statutory consumer rights that cannot be waived.&lt;br/>&lt;br/> &lt;big>&lt;b>Limitation of liability&lt;/b>&lt;/big>&lt;br/>&lt;br/> To the maximum extent permitted by law, we are not liable for any damages arising from your use of the app, including damages arising from content you access through the app. Nothing in these Terms excludes or limits our liability where it would be unlawful to do so, including liability for fraud or for death or personal injury caused by our negligence.&lt;br/>&lt;br/> &lt;big>&lt;b>Indemnification&lt;/b>&lt;/big>&lt;br/>&lt;br/> To the maximum extent permitted by law, you agree to reimburse us for any costs or damages arising from claims related to content you add to the app. This indemnification obligation survives termination of these Terms or your use of the app. Nothing in this section limits any statutory consumer rights that cannot be waived.&lt;br/>&lt;br/> &lt;big>&lt;b>Time limit for claims&lt;/b>&lt;/big>&lt;br/>&lt;br/> Any legal claim against TiviMate related to your use of the app must be brought within one year of the event giving rise to the claim. This time limit does not apply where a longer period is required by mandatory law in your country of residence.&lt;br/>&lt;br/> &lt;big>&lt;b>Copyright notices&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate does not host or store any media content. If you believe that content accessed through the app infringes your copyright or other intellectual property rights, please contact us at support@tivimate.com with a description of the claimed infringing material, the location where it appears, and your contact information. We will cooperate in good faith with rightsholders and act in accordance with applicable law.&lt;br/>&lt;br/> &lt;big>&lt;b>Privacy&lt;/b>&lt;/big>&lt;br/>&lt;br/> Your use of the app is also governed by our Privacy Policy, which describes how we collect, use, and protect your data.&lt;br/>&lt;br/> &lt;big>&lt;b>Termination&lt;/b>&lt;/big>&lt;br/>&lt;br/> You may stop using TiviMate at any time. We may suspend or terminate your license to use the app if you materially breach these Terms. Sections that by their nature should survive termination — including those on your responsibility for content, limitation of liability, and indemnification — continue to apply.&lt;br/>&lt;br/> &lt;big>&lt;b>Changes to these Terms&lt;/b>&lt;/big>&lt;br/>&lt;br/> We may update these Terms from time to time. If we make material changes, we will provide reasonable notice, for example within the app. Your continued use of the app after the changes take effect constitutes acceptance of the updated Terms.&lt;br/>&lt;br/> &lt;big>&lt;b>Severability&lt;/b>&lt;/big>&lt;br/>&lt;br/> If any part of these Terms is found unenforceable, the remaining parts remain in effect.&lt;br/>&lt;br/> &lt;big>&lt;b>Language&lt;/b>&lt;/big>&lt;br/>&lt;br/> These Terms are provided in multiple languages for convenience. In case of any difference between versions, the English version prevails. " | " Estos Términos de uso (Términos) constituyen un acuerdo legal entre usted y Armobsoft FZE (Armobsoft, nosotros, nuestro), el desarrollador de TiviMate (la aplicación). Al usar la aplicación, usted acepta quedar vinculado por estos Términos.&lt;br/>&lt;br/> TiviMate es un reproductor multimedia. No proporciona, aloja ni distribuye ningún contenido, ni concede acceso a ningún flujo multimedia. Para ver cualquier contenido, debe añadir sus propias listas de reproducción. Cualquier compra o suscripción desbloquea únicamente funciones de la aplicación; no incluye ningún canal, flujo ni contenido multimedia, ni concede acceso a ellos.&lt;br/>&lt;br/> &lt;big>&lt;b>Su responsabilidad por el contenido&lt;/b>&lt;/big>&lt;br/>&lt;br/> Usted es el único responsable de cualquier contenido que añada a TiviMate. Al usar esta aplicación, usted afirma que es el propietario legítimo o que ha obtenido las licencias o permisos necesarios para todo el contenido que añada, que cumplirá con todas las leyes locales, nacionales e internacionales aplicables relativas al uso y distribución de medios, y que no utilizará TiviMate para la transmisión o descarga no autorizada de material protegido por derechos de autor, ni para acceder a contenido que infrinja de cualquier otra manera los derechos de terceros, ni para distribuirlo.&lt;br/>&lt;br/> &lt;big>&lt;b>Ausencia de respaldo del contenido de terceros&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate no aloja, proporciona ni controla ningún contenido de terceros. La inclusión de una lista de reproducción en TiviMate no constituye un respaldo de su contenido, y no mantenemos ninguna relación con los proveedores del contenido que usted añada.&lt;br/>&lt;br/> &lt;big>&lt;b>Licencia&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate le concede una licencia personal e intransferible para utilizar la aplicación en los dispositivos de su propiedad o que controle. No podrá redistribuir, revender, modificar, realizar ingeniería inversa ni intentar extraer el código fuente de la aplicación.&lt;br/>&lt;br/> &lt;big>&lt;b>Compras y suscripciones&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate ofrece una compra única de por vida y una o varias suscripciones de renovación automática. La compra de por vida es un pago único sin cargos recurrentes. Una suscripción de renovación automática se renueva automáticamente por períodos sucesivos de la misma duración que su período de facturación (por ejemplo, mensual o anual) al precio vigente en ese momento, y se cobrará a su método de pago al inicio de cada período de renovación, salvo que cancele antes de la fecha de renovación. Los planes disponibles, sus períodos de facturación y sus precios se muestran en el momento de la compra. Puede gestionar o cancelar una suscripción en cualquier momento: para las compras realizadas a través de una tienda de aplicaciones, en la configuración de su cuenta en dicha tienda; para las compras realizadas directamente en nuestro sitio web, según se describe en el momento de la compra o poniéndose en contacto con el soporte. La cancelación detiene las renovaciones futuras, pero no acorta el período que ya ha pagado. Si el precio de renovación cambia, nosotros o la tienda de aplicaciones se lo notificaremos con antelación según lo exija la legislación aplicable.&lt;br/>&lt;br/> &lt;big>&lt;b>Reembolsos&lt;/b>&lt;/big>&lt;br/>&lt;br/> Las compras realizadas a través de una tienda de aplicaciones de terceros están sujetas a la política de reembolsos de dicha tienda; para solicitar un reembolso, póngase en contacto con la tienda en la que realizó la compra. Las compras realizadas directamente desde nuestro sitio web son finales y no ofrecemos reembolsos por periodos de suscripción parciales. A nuestra entera discreción, podemos conceder reembolsos caso por caso en respuesta a solicitudes de soporte. Nada en esta sección limita los derechos legales del consumidor, incluido cualquier derecho de desistimiento aplicable respecto al contenido digital, cuando tales derechos no hayan sido válidamente renunciados en el momento de la compra.&lt;br/>&lt;br/> &lt;big>&lt;b>Ausencia de garantía&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate se proporciona tal cual, sin garantía de ningún tipo. No garantizamos un funcionamiento ininterrumpido, la compatibilidad con ningún contenido o servicio específico, ni que la aplicación cumpla con sus requisitos. Nada en esta sección limita los derechos legales del consumidor que no puedan renunciarse.&lt;br/>&lt;br/> &lt;big>&lt;b>Limitación de responsabilidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> En la máxima medida permitida por la ley, no seremos responsables de ningún daño derivado del uso que haga de la aplicación, incluidos los daños derivados del contenido al que acceda a través de la aplicación. Nada en estos Términos excluye ni limita nuestra responsabilidad cuando hacerlo sería ilícito, incluida la responsabilidad por fraude o por muerte o lesiones personales causadas por nuestra negligencia.&lt;br/>&lt;br/> &lt;big>&lt;b>Indemnización&lt;/b>&lt;/big>&lt;br/>&lt;br/> En la máxima medida permitida por la ley, usted acepta reembolsarnos cualquier costo o daño derivado de reclamaciones relacionadas con el contenido que añada a la aplicación. Esta obligación de indemnización subsistirá tras la terminación de estos Términos o del uso que haga de la aplicación. Nada en esta sección limita los derechos legales del consumidor que no puedan renunciarse.&lt;br/>&lt;br/> &lt;big>&lt;b>Plazo para reclamaciones&lt;/b>&lt;/big>&lt;br/>&lt;br/> Cualquier reclamación legal contra TiviMate relacionada con el uso que haga de la aplicación deberá presentarse dentro del año siguiente al hecho que dé origen a la reclamación. Este plazo no se aplica cuando la legislación imperativa de su país de residencia exija un plazo más largo.&lt;br/>&lt;br/> &lt;big>&lt;b>Notificaciones de derechos de autor&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate no aloja ni almacena ningún contenido multimedia. Si considera que el contenido al que se accede a través de la aplicación infringe sus derechos de autor u otros derechos de propiedad intelectual, póngase en contacto con nosotros en support@tivimate.com con una descripción del material presuntamente infractor, la ubicación donde aparece y su información de contacto. Cooperaremos de buena fe con los titulares de los derechos y actuaremos conforme a la legislación aplicable.&lt;br/>&lt;br/> &lt;big>&lt;b>Privacidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> El uso que haga de la aplicación también se rige por nuestra Política de privacidad, que describe cómo recopilamos, utilizamos y protegemos sus datos.&lt;br/>&lt;br/> &lt;big>&lt;b>Terminación&lt;/b>&lt;/big>&lt;br/>&lt;br/> Puede dejar de usar TiviMate en cualquier momento. Podemos suspender o cancelar su licencia para usar la aplicación si incumple sustancialmente estos Términos. Las secciones que por su naturaleza deban subsistir tras la terminación —incluidas las relativas a su responsabilidad por el contenido, la limitación de responsabilidad y la indemnización— seguirán aplicándose.&lt;br/>&lt;br/> &lt;big>&lt;b>Cambios en estos Términos&lt;/b>&lt;/big>&lt;br/>&lt;br/> Podemos actualizar estos Términos de vez en cuando. Si realizamos cambios sustanciales, le avisaremos con una antelación razonable, por ejemplo dentro de la aplicación. El uso continuado de la aplicación después de que los cambios entren en vigor constituye la aceptación de los Términos actualizados.&lt;br/>&lt;br/> &lt;big>&lt;b>Divisibilidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> Si alguna parte de estos Términos resulta inaplicable, las partes restantes continuarán en vigor.&lt;br/>&lt;br/> &lt;big>&lt;b>Idioma&lt;/b>&lt;/big>&lt;br/>&lt;br/> Estos Términos se proporcionan en varios idiomas por conveniencia. En caso de cualquier diferencia entre versiones, prevalecerá la versión en inglés. " |
| APKTOOL_RENAMED_0x7f130463 · `0x7f130463` · L919 | Unlock Premium | Desbloquear Premium |

### 3.10 Actualización (43 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130074 · `0x7f130074` · L81 | Update the app | Actualiza la aplicación |
| APKTOOL_RENAMED_0x7f13007a · `0x7f13007a` · L87 | Install | Instalar |
| APKTOOL_RENAMED_0x7f130081 · `0x7f130081` · L94 | Update | Actualizar |
| APKTOOL_RENAMED_0x7f130082 · `0x7f130082` · L95 | "%1$s won't run unless you update Google Play services." | %1$s no funcionará hasta que no actualices Servicios de Google Play. |
| APKTOOL_RENAMED_0x7f130083 · `0x7f130083` · L96 | Update Google Play services | Actualiza Servicios de Google Play |
| rj · `0x7f130084` · L97 | "%1$s won't run without Google Play services, which are currently updating." | %1$s no se ejecutará hasta que finalice la actualización en curso de Servicios de Google Play. |
| APKTOOL_RENAMED_0x7f130085 · `0x7f130085` · L98 | New version of Google Play services needed. It will update itself shortly. | Se necesita una nueva versión de Servicios de Google Play. Se actualizará en breve. |
| APKTOOL_RENAMED_0x7f1300d9 · `0x7f1300d9` · L160 | Finishing update… | Finalizando actualización… |
| APKTOOL_RENAMED_0x7f1301e1 · `0x7f1301e1` · L273 | "You will get access to:\n • Support for multiple playlists\n • Favorites management\n • Catch-up\n • Customizable EPG update intervals\n • Customizable panels transparency and timeout\n • Manual channels sorting\n • Turning on last channel on app start\n • Auto frame rate (AFR)\n • and much more" | "Conseguirás acceso a:\n\n• Soporte para multiples listas\n\n• Gestion de favoritos\n\n• Compatibilidad con contenido bajo demanda\n\n• Intervalos personalizables de actualización de la Guía TV\n\n• Transparencias y tiempos de muestra en pantalla personalizables en los paneles\n\n• Ordenación manual de canales\n\n• Abrir el último canal visualizado al encender la APP\n\n• Auto frame rate (AFR)\n\n• y mucho más" |
| APKTOOL_RENAMED_0x7f1301fa · `0x7f1301fa` · L310 | Cannot update ongoing recording | No se puede actualizar la grabación en curso |
| sh · `0x7f13020b` · L327 | Recording is updated | Grabación actualizada |
| APKTOOL_RENAMED_0x7f130217 · `0x7f130217` · L339 | Update recording | Actualizar grabación |
| APKTOOL_RENAMED_0x7f130218 · `0x7f130218` · L340 | Update recording? | Actualizar grabación? |
| APKTOOL_RENAMED_0x7f13027e · `0x7f13027e` · L437 | Auto update app | Actualizar automáticamente la app |
| APKTOOL_RENAMED_0x7f130294 · `0x7f130294` · L458 | Check for updates | Buscar actualizaciones |
| APKTOOL_RENAMED_0x7f1302be · `0x7f1302be` · L500 | You will not be able to update EPG from this source anymore | No se actualizará la EPG desde esta fuente |
| APKTOOL_RENAMED_0x7f1302dd · `0x7f1302dd` · L533 | Failed to update playlist | Error al actualizar la lista |
| APKTOOL_RENAMED_0x7f13031e · `0x7f13031e` · L598 | Latest update status | Último estado de actualización |
| n2 · `0x7f130332` · L618 | No new version | No hay una versión más reciente. |
| APKTOOL_RENAMED_0x7f130344 · `0x7f130344` · L636 | The buffer size determines duration of video that must be downloaded to start playback. Try increasing this size if you frequently see buffering while watching. This can increase the channel switching time. | "El tamaño del buffer determina la duración del vídeo que debe descargarse para empezar la reproducción.\nIntenta aumentar el tamaño si ves de manera frecuente que el vídeo se para cargar durante su reproducción.\nPuede aumentar el tiempo de carga de los canales al cambiar." |
| APKTOOL_RENAMED_0x7f130352 · `0x7f130352` · L650 | Playlist updating… | Actualizando lista… |
| APKTOOL_RENAMED_0x7f1303e4 · `0x7f1303e4` · L796 | Update all playlists | Actualizar todas las listas |
| APKTOOL_RENAMED_0x7f1303e5 · `0x7f1303e5` · L797 | Failed to update the playlists. Make sure the playlists are properly formatted and check your Internet connection. | "Error al actualizar las listas. Asegúrate de que las listas están formateadas correctamente\ny comprueba tu conexión a internet." |
| APKTOOL_RENAMED_0x7f1303e6 · `0x7f1303e6` · L798 | The playlists are successfully updated | Las listas se han actualizado correctamente. |
| APKTOOL_RENAMED_0x7f1303e7 · `0x7f1303e7` · L799 | Update EPG | Actualizar EPG |
| APKTOOL_RENAMED_0x7f1303e8 · `0x7f1303e8` · L800 · `formatted="false"` | Failed to update EPG from \"%s\" at %s. Make sure EPG URL is correct and check your Internet connection. | No se pudo actualizar la EPG de \"%s\" en\"%s\" . Asegúrese de que la URL de EPG sea correcta y verifique su conexión a Internet. |
| APKTOOL_RENAMED_0x7f1303e9 · `0x7f1303e9` · L801 · `formatted="false"` | EPG is successfully updated for %d channels on %s | Se actualizó correctamente la EPG para %d canales en %s |
| APKTOOL_RENAMED_0x7f1303ea · `0x7f1303ea` · L802 | Update interval, hours | Intervalo de actualización, horas |
| APKTOOL_RENAMED_0x7f1303eb · `0x7f1303eb` · L803 | Update on app start | Actualizar al abrir la app |
| v1 · `0x7f1303ec` · L804 | Update on playlists change | Actualizar cuando haya cambios en la lista |
| APKTOOL_RENAMED_0x7f1303ed · `0x7f1303ed` · L805 | Update options | Actualizar opciones |
| APKTOOL_RENAMED_0x7f1303ee · `0x7f1303ee` · L806 | Update playlist | Actualizar lista |
| APKTOOL_RENAMED_0x7f1303ef · `0x7f1303ef` · L807 | Failed to update the playlist. Make sure the playlist is properly formatted and check your Internet connection. | Error al actualizar la lista. Asegúrate de que la lista está formateada correctamente y comprueba tu conexión a internet. |
| ei · `0x7f1303f0` · L808 | The playlist is successfully updated | La lista se ha actualizado correctamente |
| da · `0x7f1303fc` · L820 | Version | Versión |
| APKTOOL_RENAMED_0x7f130465 · `0x7f130465` · L921 | Update | Actualizar |
| APKTOOL_RENAMED_0x7f130466 · `0x7f130466` · L922 | New version %s is available | La nueva versión %s está disponible |
| APKTOOL_RENAMED_0x7f130467 · `0x7f130467` · L923 | Update TiviMate? | ¿Actualizar TiviMate? |
| APKTOOL_RENAMED_0x7f130468 · `0x7f130468` · L924 | Downloading the new version… | Descargando la nueva versión… |
| APKTOOL_RENAMED_0x7f130469 · `0x7f130469` · L925 | Failed to download apk-file | Fallo al descargar el archivo apk |
| APKTOOL_RENAMED_0x7f13046a · `0x7f13046a` · L926 | Failed to install apk-file. Try to update manually. | Fallo al instalar el archivo apk. Intenta actualizar manualmente. |
| APKTOOL_RENAMED_0x7f13046b · `0x7f13046b` · L927 | Please allow TiviMate to install apps from unknown sources | Por favor, permite que TiviMate instale aplicaciones de Orígenes Desconocidos. |
| APKTOOL_RENAMED_0x7f13046c · `0x7f13046c` · L928 | Please allow installation of apps from unknown sources | Por favor, permite la instalación de aplicaciones de Orígenes Desconocidos. |

### 3.11 Errores y estados (21 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f13004a · `0x7f13004a` · L50 | Email is invalid, please correct it and try again | El correo electrónico es inválido, por favor, rectifica el correo y vuelve a intentarlo. |
| e6 · `0x7f13005d` · L63 | "Parse username/password login failed, exception: " | sin traducción/es (hereda default) |
| a4 · `0x7f13005e` · L64 | "Parse signup failed, exception: " | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130063 · `0x7f130063` · L66 | "Passwords don't match, please try again" | Las contraseñas no coinciden, por favor, vuelve a intentarlo. |
| APKTOOL_RENAMED_0x7f13006b · `0x7f13006b` · L74 | Could not log in, please try again later | No fue posible hacer login, por favor, prueba más tarde |
| vv · `0x7f13006f` · L78 | Please wait… | Por favor, espera… |
| APKTOOL_RENAMED_0x7f130071 · `0x7f130071` · L80 | Could not sign up, please try again later | No se pudo registrar, por favor, vuelve a intentarlo más tarde. |
| APKTOOL_RENAMED_0x7f1300c7 · `0x7f1300c7` · L145 | Unknown | Desconocido |
| APKTOOL_RENAMED_0x7f1300c8 · `0x7f1300c8` · L146 | Unknown (%1$s) | Desconocido (%1$s) |
| APKTOOL_RENAMED_0x7f1301bb · `0x7f1301bb` · L235 | An error occurred | Ha ocurrido un error |
| APKTOOL_RENAMED_0x7f1301d6 · `0x7f1301d6` · L262 | Please wait… | Por favor, espera |
| APKTOOL_RENAMED_0x7f1301e3 · `0x7f1301e3` · L284 | Device name is empty | El nombre del dispositivo está vacío |
| APKTOOL_RENAMED_0x7f1301e4 · `0x7f1301e4` · L285 · `formatted="false"` | An error occurred, message = \"%s\", code %d | Se ha producido un error, mensaje = \"%s\", código %d |
| APKTOOL_RENAMED_0x7f130220 · `0x7f130220` · L348 | Popup timeout, sec | Tiempo de espera de la ventana emergente, segundos |
| APKTOOL_RENAMED_0x7f1302b6 · `0x7f1302b6` · L492 | An error occurred. Please contact support. | Ha ocurrido un error. Por favor contacta con soporte. |
| APKTOOL_RENAMED_0x7f1302d8 · `0x7f1302d8` · L528 | An error occurred, code %d | Se ha producido un error, código %d |
| APKTOOL_RENAMED_0x7f130336 · `0x7f130336` · L622 | Panels timeout, sec | Tiempo de muestra del panel, segundos |
| tg · `0x7f13033f` · L631 | "PIN doesn't match. Try again." | El PIN no coincide. Vuelve a intentarlo. |
| APKTOOL_RENAMED_0x7f130340 · `0x7f130340` · L632 | PIN is wrong. Try again. | El PIN es incorrecto. Vuelve a intentarlo. |
| APKTOOL_RENAMED_0x7f13034c · `0x7f13034c` · L644 | Error | Error |
| APKTOOL_RENAMED_0x7f130478 · `0x7f130478` · L940 | Failed to get data from server | No se pudieron obtener los datos del servidor |

### 3.12 Notificaciones (0 entradas)

OBSERVADO: ningún `<string>` del default tiene texto específicamente de notificación. La única coincidencia con `notify` está dentro de los Términos de uso (`APKTOOL_RENAMED_0x7f13040d`, L38), que por su contenido quedó en *Premium y compra*.

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|

### 3.13 Miscelánea (237 entradas)

| ID de recurso (nombre · ID hex · línea) | Texto en inglés (default) | Texto en español (`values-es`) |
|---|---|---|
| APKTOOL_RENAMED_0x7f130006 · `0x7f130006` · L5 | OFF | DESACTIVADO |
| APKTOOL_RENAMED_0x7f130007 · `0x7f130007` · L6 | ON | ACTIVADO |
| APKTOOL_RENAMED_0x7f130010 · `0x7f130010` · L15 | Sym+ | Sym + |
| APKTOOL_RENAMED_0x7f13001a · `0x7f13001a` · L22 | Collapse | Ocultar |
| f5 · `0x7f130021` · L29 | TiviMate | sin traducción/es (hereda default) |
| auto · `0x7f130026` · L33 | Auto | Auto |
| l4 · `0x7f130041` · L38 | 846b204c4442492cbdfb73b64568da32 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130042 · `0x7f130042` · L39 | "repositories {\n  system: GIT\n  local_root_path: \"$PROJECT_DIR\"\n  revision: \"5f51170e55b4563532816e2823156934c2429204\"\n}\n" | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130045 · `0x7f130045` · L47 | Email | Correo electrónico |
| APKTOOL_RENAMED_0x7f130049 · `0x7f130049` · L49 | <u>Forgot password</u> | <u>Contraseña olvidada</u> |
| APKTOOL_RENAMED_0x7f13004d · `0x7f13004d` · L51 | Email | Correo electrónico |
| APKTOOL_RENAMED_0x7f130064 · `0x7f130064` · L67 | Name | Nombre |
| APKTOOL_RENAMED_0x7f130069 · `0x7f130069` · L72 | Please check the security box below | Por favor, marque la casilla de seguridad a continuación |
| APKTOOL_RENAMED_0x7f13006a · `0x7f13006a` · L73 | Log in | Iniciar sesión |
| APKTOOL_RENAMED_0x7f13006e · `0x7f13006e` · L77 | Password | Contraseña |
| APKTOOL_RENAMED_0x7f130075 · `0x7f130075` · L82 | Username | Nombre de usuario |
| APKTOOL_RENAMED_0x7f130077 · `0x7f130077` · L84 | Enable | Habilitar |
| APKTOOL_RENAMED_0x7f13008f · `0x7f13008f` · L105 | Device ID | ID de dispositivo |
| APKTOOL_RENAMED_0x7f130090 · `0x7f130090` · L106 | Dismiss | Descartar |
| APKTOOL_RENAMED_0x7f1300aa · `0x7f1300aa` · L126 | Enable shuffle mode | Habilitar modo aleatorio |
| APKTOOL_RENAMED_0x7f1300ab · `0x7f1300ab` · L127 | Disable shuffle mode | Inhabilitar modo aleatorio |
| APKTOOL_RENAMED_0x7f1300ad · `0x7f1300ad` · L128 | 00:00:00 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1300ae · `0x7f1300ae` · L129 | VR mode | Modo RV |
| APKTOOL_RENAMED_0x7f1300b8 · `0x7f1300b8` · L130 | %1$s, %2$s | %1$s, %2$s |
| APKTOOL_RENAMED_0x7f1300b9 · `0x7f1300b9` · L131 | %1$.2f Mbps | %1$.2f Mb/s |
| APKTOOL_RENAMED_0x7f1300bb · `0x7f1300bb` · L133 | %1$d × %2$d | %1$d×%2$d |
| APKTOOL_RENAMED_0x7f1300bd · `0x7f1300bd` · L135 | CC | CC |
| tl · `0x7f1300be` · L136 | Commentary | Comentarios |
| APKTOOL_RENAMED_0x7f1300c0 · `0x7f1300c0` · L138 | Auto | Automático |
| APKTOOL_RENAMED_0x7f1300c3 · `0x7f1300c3` · L141 | Stereo | Estéreo |
| APKTOOL_RENAMED_0x7f1300c4 · `0x7f1300c4` · L142 | Surround sound | Sonido envolvente |
| APKTOOL_RENAMED_0x7f1300c5 · `0x7f1300c5` · L143 | 5.1 surround sound | Sonido envolvente 5.1 |
| APKTOOL_RENAMED_0x7f1300c6 · `0x7f1300c6` · L144 | 7.1 surround sound | Sonido envolvente 7.1 |
| APKTOOL_RENAMED_0x7f1300c9 · `0x7f1300c9` · L147 | Advanced | Ajustes avanzados |
| APKTOOL_RENAMED_0x7f1300d3 · `0x7f1300d3` · L154 | SMB | SMB |
| APKTOOL_RENAMED_0x7f1300d5 · `0x7f1300d5` · L156 | System picker | Selector de archivos |
| APKTOOL_RENAMED_0x7f1300da · `0x7f1300da` · L161 | https://tivimate-233306.firebaseio.com | sin traducción/es (hereda default) |
| rb · `0x7f1300db` · L162 | 33400529460 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1300dc · `0x7f1300dc` · L163 | AIzaSyBWOjQJcKGmr-r7N1V6dMWmzIqj5_iXoqE | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1300dd · `0x7f1300dd` · L164 | 1:33400529460:android:6c095a9bb6e56f3f | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1300e0 · `0x7f1300e0` · L166 | tivimate-233306.appspot.com | sin traducción/es (hereda default) |
| jq · `0x7f1300e3` · L167 | Instructions | Instrucciones |
| APKTOOL_RENAMED_0x7f13010c · `0x7f13010c` · L174 | Log out | Desconectar |
| APKTOOL_RENAMED_0x7f13013d · `0x7f13013d` · L177 | ms | ms |
| APKTOOL_RENAMED_0x7f130143 · `0x7f130143` · L178 | M14,18.2 11.4,15.6 10,17 14,21 22,13 20.6,11.6z | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130144 · `0x7f130144` · L179 | icon | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130145 · `0x7f130145` · L180 | M13.4,15 11,15 11,17 13.4,17 21,17 21,15z | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130146 · `0x7f130146` · L181 | icon path | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130147 · `0x7f130147` · L182 | M23,7H9C7.9,7,7,7.9,7,9v14c0,1.1,0.9,2,2,2h14c1.1,0,2-0.9,2-2V9C25,7.9,24.1,7,23,7z | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130148 · `0x7f130148` · L183 | button | sin traducción/es (hereda default) |
| u8 · `0x7f130149` · L184 | button path | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13014a · `0x7f13014a` · L185 | M23,7H9C7.9,7,7,7.9,7,9v14c0,1.1,0.9,2,2,2h14c1.1,0,2-0.9,2-2V9C25,7.9,24.1,7,23,7z M23,23H9V9h14V23z | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13014b · `0x7f13014b` · L186 | Checked | Marcada |
| APKTOOL_RENAMED_0x7f13014c · `0x7f13014c` · L187 | Partially checked | Marcada parcialmente |
| APKTOOL_RENAMED_0x7f130190 · `0x7f130190` · L199 | Name | Nombre |
| off · `0x7f13019a` · L207 | Off | Desactivado |
| on · `0x7f13019c` · L209 | On | Activado |
| APKTOOL_RENAMED_0x7f1301a0 · `0x7f1301a0` · L213 | Password | Contraseña |
| APKTOOL_RENAMED_0x7f1301a6 · `0x7f1301a6` · L214 | M4.5,4 L7.5,4 L7.5,14 L4.5,14 L4.5,4 M10.5,4 L13.5,4 L13.5,14 L10.5,14 L10.5,4 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1301a7 · `0x7f1301a7` · L215 | M9,5 L9,5 L9,13 L4,13 L9,5 M9,5 L9,5 L14,13 L9,13 L9,5 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1301b4 · `0x7f1301b4` · L228 | code %d | código %d |
| uc · `0x7f1301b6` · L230 | Full | Completo |
| APKTOOL_RENAMED_0x7f1301b8 · `0x7f1301b8` · L232 | Reduced | Reducido |
| im · `0x7f1301bd` · L237 | History | Historial |
| APKTOOL_RENAMED_0x7f1301c1 · `0x7f1301c1` · L241 | Your provider may limit the number of concurrent connections | Tu proveedor puede limitar tu numero de conexiones simultaneas |
| APKTOOL_RENAMED_0x7f1301c4 · `0x7f1301c4` · L244 | Picture-in-picture | Picture-in-picture |
| APKTOOL_RENAMED_0x7f1301cf · `0x7f1301cf` · L255 | %d min | %d min |
| jl · `0x7f1301d3` · L259 | stereo | stereo |
| APKTOOL_RENAMED_0x7f1301d7 · `0x7f1301d7` · L263 | \"%1$s\" copied to clipboard. | \"%1$s\" se ha copiado en el portapapeles. |
| APKTOOL_RENAMED_0x7f1301db · `0x7f1301db` · L267 | Activation | Activación |
| APKTOOL_RENAMED_0x7f1301df · `0x7f1301df` · L271 | Congratulations! | ¡Felicidades! |
| APKTOOL_RENAMED_0x7f1301e2 · `0x7f1301e2` · L283 | Device name should be unique | El nombre del dispositivo debe ser único |
| APKTOOL_RENAMED_0x7f1301f4 · `0x7f1301f4` · L304 | tivimate-233306 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1301fe · `0x7f1301fe` · L314 | Duration, h:min | Duración, h:mm |
| APKTOOL_RENAMED_0x7f13020c · `0x7f13020c` · L328 | Repeat | Repetir |
| APKTOOL_RENAMED_0x7f130210 · `0x7f130210` · L332 | Start date | Fecha de inicio |
| APKTOOL_RENAMED_0x7f130213 · `0x7f130213` · L335 | Start time | Hora de inicio |
| APKTOOL_RENAMED_0x7f130225 · `0x7f130225` · L353 | in %d min | En %d minutos |
| APKTOOL_RENAMED_0x7f13022c · `0x7f13022c` · L359 | Retrying | Reintentando |
| APKTOOL_RENAMED_0x7f13023e · `0x7f13023e` · L373 | Serial number | Numero de serie |
| APKTOOL_RENAMED_0x7f130240 · `0x7f130240` · L375 | Server name | Nombre del servidor |
| bn · `0x7f130242` · L377 | About | Sobre TiviMate |
| APKTOOL_RENAMED_0x7f13026d · `0x7f13026d` · L420 | Delay before switching, sec | Retraso antes de cambiar, seg |
| APKTOOL_RENAMED_0x7f13026f · `0x7f13026f` · L422 | Amlogic fix | Correción Amlogic |
| APKTOOL_RENAMED_0x7f130272 · `0x7f130272` · L425 | Animated transition | Transición animada |
| APKTOOL_RENAMED_0x7f130279 · `0x7f130279` · L432 | Auto frame rate (AFR) | Auto frame rate (AFR) |
| APKTOOL_RENAMED_0x7f13027b · `0x7f13027b` · L434 | Auto start app on boot | "Abrir aplicación al encender " |
| mu · `0x7f130297` · L461 | Clock | Reloj |
| APKTOOL_RENAMED_0x7f130298 · `0x7f130298` · L462 | Position | Posición |
| APKTOOL_RENAMED_0x7f13029a · `0x7f13029a` · L464 | Amber | Ámbar |
| e9 · `0x7f13029b` · L465 | Black | Negro |
| APKTOOL_RENAMED_0x7f13029c · `0x7f13029c` · L466 | Blue | Azul |
| APKTOOL_RENAMED_0x7f13029d · `0x7f13029d` · L467 | Blue grey | Gris azulado |
| APKTOOL_RENAMED_0x7f13029e · `0x7f13029e` · L468 | Brown | Marrón |
| APKTOOL_RENAMED_0x7f13029f · `0x7f13029f` · L469 | Cyan | Cian |
| APKTOOL_RENAMED_0x7f1302a2 · `0x7f1302a2` · L472 | Green | Verde |
| APKTOOL_RENAMED_0x7f1302a3 · `0x7f1302a3` · L473 | Grey | Gris |
| APKTOOL_RENAMED_0x7f1302a4 · `0x7f1302a4` · L474 | Indigo | Indigo |
| APKTOOL_RENAMED_0x7f1302a5 · `0x7f1302a5` · L475 | Lime | Lima |
| APKTOOL_RENAMED_0x7f1302a6 · `0x7f1302a6` · L476 | Orange | Naranja |
| APKTOOL_RENAMED_0x7f1302a7 · `0x7f1302a7` · L477 | Pink | Rosado |
| APKTOOL_RENAMED_0x7f1302a8 · `0x7f1302a8` · L478 | Purple | Morada |
| APKTOOL_RENAMED_0x7f1302a9 · `0x7f1302a9` · L479 | Red | Rojo |
| APKTOOL_RENAMED_0x7f1302aa · `0x7f1302aa` · L480 | Teal | Verde azulado |
| APKTOOL_RENAMED_0x7f1302ac · `0x7f1302ac` · L482 | White | Blanco |
| APKTOOL_RENAMED_0x7f1302ad · `0x7f1302ad` · L483 | Yellow | Amarillo |
| eb · `0x7f1302b1` · L487 | To set parental controls, create PIN | Para configurar controles parentales, crea un PIN |
| m6 · `0x7f1302c0` · L502 | Device name | Nombre del dispositivo |
| APKTOOL_RENAMED_0x7f1302c4 · `0x7f1302c4` · L506 | Duration, days | Duración, días |
| APKTOOL_RENAMED_0x7f1302c5 · `0x7f1302c5` · L507 | During 10 min | Durante diez minutos |
| APKTOOL_RENAMED_0x7f1302c6 · `0x7f1302c6` · L508 | During 1 h | Durante 1 hora |
| APKTOOL_RENAMED_0x7f1302c7 · `0x7f1302c7` · L509 | During 2 h | Durante dos horas |
| APKTOOL_RENAMED_0x7f1302c8 · `0x7f1302c8` · L510 | During 30 min | Durante treinta minutos |
| APKTOOL_RENAMED_0x7f1302c9 · `0x7f1302c9` · L511 | Enable for TV | Activar para TV |
| APKTOOL_RENAMED_0x7f1302d9 · `0x7f1302d9` · L529 | Expiration date | Fecha de expiración |
| APKTOOL_RENAMED_0x7f1302de · `0x7f1302de` · L534 | Flussonic | Flussonic |
| APKTOOL_RENAMED_0x7f1302df · `0x7f1302df` · L535 | Folder path | Ruta de la carpeta |
| APKTOOL_RENAMED_0x7f1302e1 · `0x7f1302e1` · L537 | Large | Grande |
| APKTOOL_RENAMED_0x7f1302e2 · `0x7f1302e2` · L538 | Medium | Mediano |
| APKTOOL_RENAMED_0x7f1302e3 · `0x7f1302e3` · L539 | Small | Pequeño |
| APKTOOL_RENAMED_0x7f1302e6 · `0x7f1302e6` · L542 | General | General |
| APKTOOL_RENAMED_0x7f1302ec · `0x7f1302ec` · L548 | Hardware | Hardware |
| APKTOOL_RENAMED_0x7f1302ed · `0x7f1302ed` · L549 | Hidden buttons | Botones ocultos |
| APKTOOL_RENAMED_0x7f1302f3 · `0x7f1302f3` · L555 | History day count | Recuento de días de historia |
| APKTOOL_RENAMED_0x7f1302f9 · `0x7f1302f9` · L561 | Info panel | Panel de información |
| APKTOOL_RENAMED_0x7f1302fa · `0x7f1302fa` · L562 | Join Beta testing | Unete a las pruebas Beta |
| APKTOOL_RENAMED_0x7f1302fd · `0x7f1302fd` · L565 | عربى | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1302fe · `0x7f1302fe` · L566 | Български | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1302ff · `0x7f1302ff` · L567 | 中文 | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130300 · `0x7f130300` · L568 | Hrvatski | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130301 · `0x7f130301` · L569 | Dansk | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130302 · `0x7f130302` · L570 | Nederlands | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130303 · `0x7f130303` · L571 | English | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130304 · `0x7f130304` · L572 | Suomi | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130305 · `0x7f130305` · L573 | Français | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130306 · `0x7f130306` · L574 | ქართული | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130307 · `0x7f130307` · L575 | Deutsch | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130308 · `0x7f130308` · L576 | Ελληνικά | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130309 · `0x7f130309` · L577 | עִברִית | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13030a · `0x7f13030a` · L578 | Magyar | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13030c · `0x7f13030c` · L580 | Latviešu | sin traducción/es (hereda default) |
| q1 · `0x7f13030d` · L581 | Lietuvių | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13030f · `0x7f13030f` · L583 | Polski | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130310 · `0x7f130310` · L584 | Português (Brasil) | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130311 · `0x7f130311` · L585 | Română | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130312 · `0x7f130312` · L586 | Русский | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130313 · `0x7f130313` · L587 | Српски | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130314 · `0x7f130314` · L588 | Srpski | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130315 · `0x7f130315` · L589 | Slovenský | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130316 · `0x7f130316` · L590 | Slovenščina | sin traducción/es (hereda default) |
| lh · `0x7f130317` · L591 | Español | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130318 · `0x7f130318` · L592 | Svenska | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f130319 · `0x7f130319` · L593 | System | Sistema |
| APKTOOL_RENAMED_0x7f13031a · `0x7f13031a` · L594 | Türkçe | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13031b · `0x7f13031b` · L595 | Українська | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13031c · `0x7f13031c` · L596 | Tiếng Việt | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f13031d · `0x7f13031d` · L597 | Čeština | sin traducción/es (hereda default) |
| h8 · `0x7f130320` · L600 | Logos | Logos |
| APKTOOL_RENAMED_0x7f130322 · `0x7f130322` · L602 | Logos folder | Carpeta de logos |
| vb · `0x7f130325` · L605 | Logos priority | Prioridad de logos |
| APKTOOL_RENAMED_0x7f130327 · `0x7f130327` · L607 | Prefer logos from folder | Priorizar logos de la carpeta |
| APKTOOL_RENAMED_0x7f13032b · `0x7f13032b` · L611 | Logs sent | Logs enviados |
| APKTOOL_RENAMED_0x7f13032f · `0x7f13032f` · L615 | Max connections | Conexiones Máximas |
| APKTOOL_RENAMED_0x7f130333 · `0x7f130333` · L619 | Other | Otro |
| APKTOOL_RENAMED_0x7f130334 · `0x7f130334` · L620 | Output format | Formato de salida |
| APKTOOL_RENAMED_0x7f130335 · `0x7f130335` · L621 | Overlay mode | Modo de superposición |
| APKTOOL_RENAMED_0x7f130337 · `0x7f130337` · L623 | Parental controls | Control parental |
| APKTOOL_RENAMED_0x7f130339 · `0x7f130339` · L625 | Paste from clipboard | Copiar desde el portapapeles |
| APKTOOL_RENAMED_0x7f13033c · `0x7f13033c` · L628 | Picker | Selector |
| APKTOOL_RENAMED_0x7f130345 · `0x7f130345` · L637 | Large | Grande |
| APKTOOL_RENAMED_0x7f130346 · `0x7f130346` · L638 | Medium | Medio |
| APKTOOL_RENAMED_0x7f130347 · `0x7f130347` · L639 | Small | Pequeña |
| APKTOOL_RENAMED_0x7f130348 · `0x7f130348` · L640 | Very large | Muy grande |
| APKTOOL_RENAMED_0x7f130350 · `0x7f130350` · L648 | Processing… | Procesando… |
| APKTOOL_RENAMED_0x7f13035b · `0x7f13035b` · L659 | Privacy policy | Política de privacidad |
| ts · `0x7f130361` · L665 | Blue | Azul |
| s1 · `0x7f130364` · L668 | Green | Verde |
| APKTOOL_RENAMED_0x7f130366 · `0x7f130366` · L670 | Info | Información |
| APKTOOL_RENAMED_0x7f130373 · `0x7f130373` · L683 | Pg- (Ch-) | Pg- (Canal-) |
| APKTOOL_RENAMED_0x7f130374 · `0x7f130374` · L684 | Pg+ (Ch+) | Pg+ (Canal+) |
| APKTOOL_RENAMED_0x7f130377 · `0x7f130377` · L687 | Red | Rojo |
| APKTOOL_RENAMED_0x7f13037e · `0x7f13037e` · L694 | Yellow | Amarillo |
| APKTOOL_RENAMED_0x7f13037f · `0x7f13037f` · L695 | Remote control | Mando a distancia |
| APKTOOL_RENAMED_0x7f130380 · `0x7f130380` · L696 | Reorder buttons | Reordenar botones |
| APKTOOL_RENAMED_0x7f130388 · `0x7f130388` · L704 | Restart | Reiniciar |
| APKTOOL_RENAMED_0x7f130389 · `0x7f130389` · L705 | Restart app? | ¿Reiniciar aplicación? |
| APKTOOL_RENAMED_0x7f130391 · `0x7f130391` · L713 | Restoring data… | Restableciendo datos… |
| APKTOOL_RENAMED_0x7f13039a · `0x7f13039a` · L722 | Send logs | Enviar logs |
| jp · `0x7f1303b4` · L748 | For example, \"1920x1080\" instead of \"FHD\" | Por ejemplo, \"1920x1080\" en vez de \"FHD\" |
| APKTOOL_RENAMED_0x7f1303b5 · `0x7f1303b5` · L749 | Skip step for FF button | Saltar paso en botón FF |
| APKTOOL_RENAMED_0x7f1303b6 · `0x7f1303b6` · L750 | Skip step for RW button | Saltar paso para botón RW |
| pe · `0x7f1303b9` · L753 | Skip steps | Saltar pasos |
| f · `0x7f1303ba` · L754 | Software | Software |
| APKTOOL_RENAMED_0x7f1303bc · `0x7f1303bc` · L756 | By last modified time | Por última hora de modificación |
| APKTOOL_RENAMED_0x7f1303bd · `0x7f1303bd` · L757 | By name | Por nombre |
| APKTOOL_RENAMED_0x7f1303bf · `0x7f1303bf` · L759 | By rating | Por calificación |
| APKTOOL_RENAMED_0x7f1303c0 · `0x7f1303c0` · L760 | By watch time | Por tiempo de visionado |
| APKTOOL_RENAMED_0x7f1303c1 · `0x7f1303c1` · L761 | Manual | Manual |
| APKTOOL_RENAMED_0x7f1303c5 · `0x7f1303c5` · L765 | Stalker Portal | Portal Stalker |
| APKTOOL_RENAMED_0x7f1303c6 · `0x7f1303c6` · L766 | Stalker Portal parameters | Parámetros del portal Stalker |
| APKTOOL_RENAMED_0x7f1303c7 · `0x7f1303c7` · L767 | Start time offset, h:min:sec | Desplazamiento de tiempo de inicio, h:min:seg |
| APKTOOL_RENAMED_0x7f1303cd · `0x7f1303cd` · L773 | Switch rate for 50/60 FPS only | Cambiar tasa de fotogramas a 50/60 FPS |
| APKTOOL_RENAMED_0x7f1303d1 · `0x7f1303d1` · L777 | Terms of Use | Condiciones de uso |
| APKTOOL_RENAMED_0x7f1303d2 · `0x7f1303d2` · L778 | Time offset, h:min | Desplazamiento de tiempo, h:min |
| APKTOOL_RENAMED_0x7f1303d5 · `0x7f1303d5` · L781 | Transparency | Transparencia |
| APKTOOL_RENAMED_0x7f1303d6 · `0x7f1303d6` · L782 | High | Alto |
| APKTOOL_RENAMED_0x7f1303d7 · `0x7f1303d7` · L783 | Low | Bajo |
| APKTOOL_RENAMED_0x7f1303d8 · `0x7f1303d8` · L784 | Medium | Medio |
| i1 · `0x7f1303fa` · L818 | User-Agent | sin traducción/es (hereda default) |
| APKTOOL_RENAMED_0x7f1303fd · `0x7f1303fd` · L821 | Very large | Muy grande |
| APKTOOL_RENAMED_0x7f130400 · `0x7f130400` · L824 | Visible buttons | Botones visibles |
| APKTOOL_RENAMED_0x7f13040b · `0x7f13040b` · L832 | %1$s, %2$s | %1$s, %2$s |
| APKTOOL_RENAMED_0x7f13040e · `0x7f13040e` · L835 | Terms of Use | Términos de uso |
| APKTOOL_RENAMED_0x7f13040f · `0x7f13040f` · L836 | Today | Hoy |
| APKTOOL_RENAMED_0x7f130410 · `0x7f130410` · L837 | Tomorrow | Mañana |
| APKTOOL_RENAMED_0x7f130427 · `0x7f130427` · L860 | Full scan | Escaneo completo |
| APKTOOL_RENAMED_0x7f130435 · `0x7f130435` · L874 | Manage blocking | Gestionar Bloqueo |
| APKTOOL_RENAMED_0x7f130437 · `0x7f130437` · L876 | Manage visibility | Gestionar visibilidad |
| APKTOOL_RENAMED_0x7f130453 · `0x7f130453` · L903 | Set | Fijar |
| APKTOOL_RENAMED_0x7f130454 · `0x7f130454` · L904 | Set all? | ¿Fijar todos? |
| APKTOOL_RENAMED_0x7f13045a · `0x7f13045a` · L910 | %d min | %d min |
| APKTOOL_RENAMED_0x7f13045b · `0x7f13045b` · L911 | %d sec | %d seg |
| APKTOOL_RENAMED_0x7f13045c · `0x7f13045c` · L912 | TV | TV |
| APKTOOL_RENAMED_0x7f13045d · `0x7f13045d` · L913 | Unassign | Desasignar |
| n8 · `0x7f130460` · L916 | Watch | Ver |
| nq · `0x7f130461` · L917 | Watch from start | Reproducir desde el principio |
| APKTOOL_RENAMED_0x7f130462 · `0x7f130462` · L918 | Watch later | Ver luego |
| APKTOOL_RENAMED_0x7f13046d · `0x7f13046d` · L929 | Use anyway | Usar de todos modos |
| APKTOOL_RENAMED_0x7f13046e · `0x7f13046e` · L930 | Username | Nombre de usuario |
| q · `0x7f13046f` · L931 | OFF | DESACTIVADA |
| el · `0x7f130470` · L932 | ON | ACTIVADO |
| APKTOOL_RENAMED_0x7f130475 · `0x7f130475` · L937 | Cast: | Reparto: |
| APKTOOL_RENAMED_0x7f130476 · `0x7f130476` · L938 | Director: | Director |
| pq · `0x7f130477` · L939 · `formatted="false"` | %dh %dm | %dh %dm |
| APKTOOL_RENAMED_0x7f130483 · `0x7f130483` · L951 | Resume | Reanudar |
| APKTOOL_RENAMED_0x7f130484 · `0x7f130484` · L952 | Season | Temporada |
| APKTOOL_RENAMED_0x7f130486 · `0x7f130486` · L954 | Trailer | Trailer |

## 4. Catálogo de plurals y arrays

### 4.1 Plurals

Fuente: `res/values/plurals.xml` y `res/values-es/plurals.xml`. OBSERVADO: las cinco formas `one`/`other` se conservan en ambos locales; los marcadores `%d` se copian literalmente.

| ID de recurso | Cantidad | Texto en inglés | Texto en español |
|---|---|---|---|
| APKTOOL_RENAMED_0x7f110000 · `—` | `one` | Password must be at least %d character long | La contraseña debe tener al menos %d caracteres de longitud |
| APKTOOL_RENAMED_0x7f110000 · `—` | `other` | Password must be at least %d characters long | La contraseña debe tener al menos %d caracteres de longitud |
| APKTOOL_RENAMED_0x7f110001 · `—` | `one` | Fast forward %d second | Avanzar %d segundo |
| APKTOOL_RENAMED_0x7f110001 · `—` | `other` | Fast forward %d seconds | Avanzar %d segundos |
| APKTOOL_RENAMED_0x7f110002 · `—` | `one` | Rewind %d second | Retroceder %d segundo |
| APKTOOL_RENAMED_0x7f110002 · `—` | `other` | Rewind %d seconds | Retroceder %d segundos |
| APKTOOL_RENAMED_0x7f110004 · `—` | `one` | %d source | %d fuente |
| APKTOOL_RENAMED_0x7f110004 · `—` | `other` | %d sources | %d fuente |
| on · `0x7f13019c` | `one` | %d season | %d Temporada |
| on · `0x7f13019c` | `other` | %d seasons | %d Temporadas |

### 4.2 Arrays de cadenas

Fuente: `res/values/arrays.xml` y `res/values-es/arrays.xml`. OBSERVADO: un único `string-array` de velocidades de reproducción con siete elementos; en español se usa coma decimal (`0,25x`).

| ID de recurso | Índice | Texto en inglés | Texto en español |
|---|---:|---|---|
| APKTOOL_RENAMED_0x7f030000 · `—` | 0 | 0.25x | 0,25x |
| APKTOOL_RENAMED_0x7f030000 · `—` | 1 | 0.5x | 0,5x |
| APKTOOL_RENAMED_0x7f030000 · `—` | 2 | 0.75x | 0,75x |
| APKTOOL_RENAMED_0x7f030000 · `—` | 3 | Normal | Normal |
| APKTOOL_RENAMED_0x7f030000 · `—` | 4 | 1.25x | 1,25x |
| APKTOOL_RENAMED_0x7f030000 · `—` | 5 | 1.5x | 1,5x |
| APKTOOL_RENAMED_0x7f030000 · `—` | 6 | 2x | 2x |

## 5. Textos de mayor peso de UX

Selección OBSERVADA: las cadenas más largas del default y los mensajes de permisos, términos legales, premium y actualización con más de 80 caracteres. Se citan literalmente: el contenido XML se conserva sin traducir ni resumir. Cuando no hay homólogo en `values-es` se indica la ausencia.

### APKTOOL_RENAMED_0x7f13040d · `0x7f13040d` · `res/values/strings.xml`:L834 · Premium y compra

**Inglés (default):**
```text
" These Terms of Use (Terms) are a legal agreement between you and Armobsoft FZE (Armobsoft, we, us, our), the developer of TiviMate (the app). By using the app, you agree to be bound by these Terms.&lt;br/>&lt;br/> TiviMate is a media player. It does not provide, host, or distribute any content, or grant access to any media streams. To watch anything, you must add your own playlists. Any purchase or subscription unlocks application features only; it does not include, or provide access to, any channels, streams, or media content.&lt;br/>&lt;br/> &lt;big>&lt;b>Your responsibility for content&lt;/b>&lt;/big>&lt;br/>&lt;br/> You are solely responsible for any content you add to TiviMate. By using this app, you affirm that you are the rightful owner or have obtained the necessary licenses or permissions for all content you add, you will comply with all applicable local, national, and international laws regarding media use and distribution, and you will not use TiviMate for the unauthorized streaming or downloading of copyrighted material, or to access or distribute content that otherwise infringes on the rights of others.&lt;br/>&lt;br/> &lt;big>&lt;b>No endorsement of third-party content&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate does not host, provide, or control any third-party content. Inclusion of a playlist in TiviMate does not constitute endorsement of its contents, and we have no relationship with the providers of any content you add.&lt;br/>&lt;br/> &lt;big>&lt;b>License&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate grants you a personal, non-transferable license to use the app on devices you own or control. You may not redistribute, resell, modify, reverse-engineer, or attempt to extract the source code of the app.&lt;br/>&lt;br/> &lt;big>&lt;b>Purchases and subscriptions&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate offers a one-time lifetime purchase and one or more auto-renewing subscriptions. The lifetime purchase is a single payment with no recurring charges. An auto-renewing subscription renews automatically for successive periods of the same length as its billing period (for example, monthly or yearly) at the then-current price, and your payment method is charged at the start of each renewal period, unless you cancel before the renewal date. The available plans, their billing periods, and their prices are shown at the point of purchase. You can manage or cancel a subscription at any time: for purchases made through an app store, in your account settings with that store; for purchases made directly on our website, as described at the point of purchase or by contacting support. Cancelling stops future renewals but does not shorten the period you have already paid for. If the renewal price changes, we or the app store will notify you in advance as required by applicable law.&lt;br/>&lt;br/> &lt;big>&lt;b>Refunds&lt;/b>&lt;/big>&lt;br/>&lt;br/> Purchases made through a third-party app store are subject to that store's refund policy; please contact the store of purchase to request a refund. For purchases made directly from our website, all sales are final and we do not offer refunds for partial subscription periods. We may, at our sole discretion, grant refunds case by case in response to support requests. Nothing in this section limits any statutory consumer rights, including any applicable right of withdrawal for digital content, where such rights have not been validly waived at the time of purchase.&lt;br/>&lt;br/> &lt;big>&lt;b>No warranty&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate is provided as is without warranty of any kind. We do not guarantee uninterrupted operation, compatibility with any specific content or service, or that the app will meet your requirements. Nothing in this section limits any statutory consumer rights that cannot be waived.&lt;br/>&lt;br/> &lt;big>&lt;b>Limitation of liability&lt;/b>&lt;/big>&lt;br/>&lt;br/> To the maximum extent permitted by law, we are not liable for any damages arising from your use of the app, including damages arising from content you access through the app. Nothing in these Terms excludes or limits our liability where it would be unlawful to do so, including liability for fraud or for death or personal injury caused by our negligence.&lt;br/>&lt;br/> &lt;big>&lt;b>Indemnification&lt;/b>&lt;/big>&lt;br/>&lt;br/> To the maximum extent permitted by law, you agree to reimburse us for any costs or damages arising from claims related to content you add to the app. This indemnification obligation survives termination of these Terms or your use of the app. Nothing in this section limits any statutory consumer rights that cannot be waived.&lt;br/>&lt;br/> &lt;big>&lt;b>Time limit for claims&lt;/b>&lt;/big>&lt;br/>&lt;br/> Any legal claim against TiviMate related to your use of the app must be brought within one year of the event giving rise to the claim. This time limit does not apply where a longer period is required by mandatory law in your country of residence.&lt;br/>&lt;br/> &lt;big>&lt;b>Copyright notices&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate does not host or store any media content. If you believe that content accessed through the app infringes your copyright or other intellectual property rights, please contact us at support@tivimate.com with a description of the claimed infringing material, the location where it appears, and your contact information. We will cooperate in good faith with rightsholders and act in accordance with applicable law.&lt;br/>&lt;br/> &lt;big>&lt;b>Privacy&lt;/b>&lt;/big>&lt;br/>&lt;br/> Your use of the app is also governed by our Privacy Policy, which describes how we collect, use, and protect your data.&lt;br/>&lt;br/> &lt;big>&lt;b>Termination&lt;/b>&lt;/big>&lt;br/>&lt;br/> You may stop using TiviMate at any time. We may suspend or terminate your license to use the app if you materially breach these Terms. Sections that by their nature should survive termination — including those on your responsibility for content, limitation of liability, and indemnification — continue to apply.&lt;br/>&lt;br/> &lt;big>&lt;b>Changes to these Terms&lt;/b>&lt;/big>&lt;br/>&lt;br/> We may update these Terms from time to time. If we make material changes, we will provide reasonable notice, for example within the app. Your continued use of the app after the changes take effect constitutes acceptance of the updated Terms.&lt;br/>&lt;br/> &lt;big>&lt;b>Severability&lt;/b>&lt;/big>&lt;br/>&lt;br/> If any part of these Terms is found unenforceable, the remaining parts remain in effect.&lt;br/>&lt;br/> &lt;big>&lt;b>Language&lt;/b>&lt;/big>&lt;br/>&lt;br/> These Terms are provided in multiple languages for convenience. In case of any difference between versions, the English version prevails. "
```

**Español (`res/values-es/strings.xml`):**
```text
" Estos Términos de uso (Términos) constituyen un acuerdo legal entre usted y Armobsoft FZE (Armobsoft, nosotros, nuestro), el desarrollador de TiviMate (la aplicación). Al usar la aplicación, usted acepta quedar vinculado por estos Términos.&lt;br/>&lt;br/> TiviMate es un reproductor multimedia. No proporciona, aloja ni distribuye ningún contenido, ni concede acceso a ningún flujo multimedia. Para ver cualquier contenido, debe añadir sus propias listas de reproducción. Cualquier compra o suscripción desbloquea únicamente funciones de la aplicación; no incluye ningún canal, flujo ni contenido multimedia, ni concede acceso a ellos.&lt;br/>&lt;br/> &lt;big>&lt;b>Su responsabilidad por el contenido&lt;/b>&lt;/big>&lt;br/>&lt;br/> Usted es el único responsable de cualquier contenido que añada a TiviMate. Al usar esta aplicación, usted afirma que es el propietario legítimo o que ha obtenido las licencias o permisos necesarios para todo el contenido que añada, que cumplirá con todas las leyes locales, nacionales e internacionales aplicables relativas al uso y distribución de medios, y que no utilizará TiviMate para la transmisión o descarga no autorizada de material protegido por derechos de autor, ni para acceder a contenido que infrinja de cualquier otra manera los derechos de terceros, ni para distribuirlo.&lt;br/>&lt;br/> &lt;big>&lt;b>Ausencia de respaldo del contenido de terceros&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate no aloja, proporciona ni controla ningún contenido de terceros. La inclusión de una lista de reproducción en TiviMate no constituye un respaldo de su contenido, y no mantenemos ninguna relación con los proveedores del contenido que usted añada.&lt;br/>&lt;br/> &lt;big>&lt;b>Licencia&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate le concede una licencia personal e intransferible para utilizar la aplicación en los dispositivos de su propiedad o que controle. No podrá redistribuir, revender, modificar, realizar ingeniería inversa ni intentar extraer el código fuente de la aplicación.&lt;br/>&lt;br/> &lt;big>&lt;b>Compras y suscripciones&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate ofrece una compra única de por vida y una o varias suscripciones de renovación automática. La compra de por vida es un pago único sin cargos recurrentes. Una suscripción de renovación automática se renueva automáticamente por períodos sucesivos de la misma duración que su período de facturación (por ejemplo, mensual o anual) al precio vigente en ese momento, y se cobrará a su método de pago al inicio de cada período de renovación, salvo que cancele antes de la fecha de renovación. Los planes disponibles, sus períodos de facturación y sus precios se muestran en el momento de la compra. Puede gestionar o cancelar una suscripción en cualquier momento: para las compras realizadas a través de una tienda de aplicaciones, en la configuración de su cuenta en dicha tienda; para las compras realizadas directamente en nuestro sitio web, según se describe en el momento de la compra o poniéndose en contacto con el soporte. La cancelación detiene las renovaciones futuras, pero no acorta el período que ya ha pagado. Si el precio de renovación cambia, nosotros o la tienda de aplicaciones se lo notificaremos con antelación según lo exija la legislación aplicable.&lt;br/>&lt;br/> &lt;big>&lt;b>Reembolsos&lt;/b>&lt;/big>&lt;br/>&lt;br/> Las compras realizadas a través de una tienda de aplicaciones de terceros están sujetas a la política de reembolsos de dicha tienda; para solicitar un reembolso, póngase en contacto con la tienda en la que realizó la compra. Las compras realizadas directamente desde nuestro sitio web son finales y no ofrecemos reembolsos por periodos de suscripción parciales. A nuestra entera discreción, podemos conceder reembolsos caso por caso en respuesta a solicitudes de soporte. Nada en esta sección limita los derechos legales del consumidor, incluido cualquier derecho de desistimiento aplicable respecto al contenido digital, cuando tales derechos no hayan sido válidamente renunciados en el momento de la compra.&lt;br/>&lt;br/> &lt;big>&lt;b>Ausencia de garantía&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate se proporciona tal cual, sin garantía de ningún tipo. No garantizamos un funcionamiento ininterrumpido, la compatibilidad con ningún contenido o servicio específico, ni que la aplicación cumpla con sus requisitos. Nada en esta sección limita los derechos legales del consumidor que no puedan renunciarse.&lt;br/>&lt;br/> &lt;big>&lt;b>Limitación de responsabilidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> En la máxima medida permitida por la ley, no seremos responsables de ningún daño derivado del uso que haga de la aplicación, incluidos los daños derivados del contenido al que acceda a través de la aplicación. Nada en estos Términos excluye ni limita nuestra responsabilidad cuando hacerlo sería ilícito, incluida la responsabilidad por fraude o por muerte o lesiones personales causadas por nuestra negligencia.&lt;br/>&lt;br/> &lt;big>&lt;b>Indemnización&lt;/b>&lt;/big>&lt;br/>&lt;br/> En la máxima medida permitida por la ley, usted acepta reembolsarnos cualquier costo o daño derivado de reclamaciones relacionadas con el contenido que añada a la aplicación. Esta obligación de indemnización subsistirá tras la terminación de estos Términos o del uso que haga de la aplicación. Nada en esta sección limita los derechos legales del consumidor que no puedan renunciarse.&lt;br/>&lt;br/> &lt;big>&lt;b>Plazo para reclamaciones&lt;/b>&lt;/big>&lt;br/>&lt;br/> Cualquier reclamación legal contra TiviMate relacionada con el uso que haga de la aplicación deberá presentarse dentro del año siguiente al hecho que dé origen a la reclamación. Este plazo no se aplica cuando la legislación imperativa de su país de residencia exija un plazo más largo.&lt;br/>&lt;br/> &lt;big>&lt;b>Notificaciones de derechos de autor&lt;/b>&lt;/big>&lt;br/>&lt;br/> TiviMate no aloja ni almacena ningún contenido multimedia. Si considera que el contenido al que se accede a través de la aplicación infringe sus derechos de autor u otros derechos de propiedad intelectual, póngase en contacto con nosotros en support@tivimate.com con una descripción del material presuntamente infractor, la ubicación donde aparece y su información de contacto. Cooperaremos de buena fe con los titulares de los derechos y actuaremos conforme a la legislación aplicable.&lt;br/>&lt;br/> &lt;big>&lt;b>Privacidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> El uso que haga de la aplicación también se rige por nuestra Política de privacidad, que describe cómo recopilamos, utilizamos y protegemos sus datos.&lt;br/>&lt;br/> &lt;big>&lt;b>Terminación&lt;/b>&lt;/big>&lt;br/>&lt;br/> Puede dejar de usar TiviMate en cualquier momento. Podemos suspender o cancelar su licencia para usar la aplicación si incumple sustancialmente estos Términos. Las secciones que por su naturaleza deban subsistir tras la terminación —incluidas las relativas a su responsabilidad por el contenido, la limitación de responsabilidad y la indemnización— seguirán aplicándose.&lt;br/>&lt;br/> &lt;big>&lt;b>Cambios en estos Términos&lt;/b>&lt;/big>&lt;br/>&lt;br/> Podemos actualizar estos Términos de vez en cuando. Si realizamos cambios sustanciales, le avisaremos con una antelación razonable, por ejemplo dentro de la aplicación. El uso continuado de la aplicación después de que los cambios entren en vigor constituye la aceptación de los Términos actualizados.&lt;br/>&lt;br/> &lt;big>&lt;b>Divisibilidad&lt;/b>&lt;/big>&lt;br/>&lt;br/> Si alguna parte de estos Términos resulta inaplicable, las partes restantes continuarán en vigor.&lt;br/>&lt;br/> &lt;big>&lt;b>Idioma&lt;/b>&lt;/big>&lt;br/>&lt;br/> Estos Términos se proporcionan en varios idiomas por conveniencia. En caso de cualquier diferencia entre versiones, prevalecerá la versión en inglés. "
```

### APKTOOL_RENAMED_0x7f1301e1 · `0x7f1301e1` · `res/values/strings.xml`:L273 · Actualización

**Inglés (default):**
```text
"You will get access to:
 • Support for multiple playlists
 • Favorites management
 • Catch-up
 • Customizable EPG update intervals
 • Customizable panels transparency and timeout
 • Manual channels sorting
 • Turning on last channel on app start
 • Auto frame rate (AFR)
 • and much more"
```

**Español (`res/values-es/strings.xml`):**
```text
"Conseguirás acceso a:

• Soporte para multiples listas

• Gestion de favoritos

• Compatibilidad con contenido bajo demanda

• Intervalos personalizables de actualización de la Guía TV

• Transparencias y tiempos de muestra en pantalla personalizables en los paneles

• Ordenación manual de canales

• Abrir el último canal visualizado al encender la APP

• Auto frame rate (AFR)

• y mucho más"
```

### np · `0x7f130428` · `res/values/strings.xml`:L861 · Guía EPG

**Inglés (default):**
```text
By default the app performs partial scanning of EPG source to get the list of channels to ensure maximum performance. For some EPG sources, this may lead to the absence of some channels. If you see that a lot of channels are missing, try a full scan. It may take longer.
```

**Español (`res/values-es/strings.xml`):**
```text
"Por defecto la aplicación hace un escaneo parcial de la fuente de Guía TV para extraer el listado
de canales para asegurar un rendimiento optimo. Para algunas fuentes de Guía TV, esto puede
llevar a la ausencia de algunos canales. Si faltan canales, intenta a hacer un escaneo completo.
La búsqueda será más lenta."
```

### APKTOOL_RENAMED_0x7f1301dc · `0x7f1301dc` · `res/values/strings.xml`:L268 · Listas y playlists

**Inglés (default):**
```text
Limit of 5 devices is reached. Select your existing device if you want to restore the activation and press Activate. You can manage your devices on TiviMate website (tivimate.com) or in TiviMate Companion app.
```

**Español (`res/values-es/strings.xml`):**
```text
"Se ha alcanzado el límite de 5 dispositivos.
      Selecciona un dispositivo existente si quieres restaurar la activación y pulsa Activar.
      Puedes gestionar tus dispositivos en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion"
```

### APKTOOL_RENAMED_0x7f130344 · `0x7f130344` · `res/values/strings.xml`:L636 · Actualización

**Inglés (default):**
```text
The buffer size determines duration of video that must be downloaded to start playback. Try increasing this size if you frequently see buffering while watching. This can increase the channel switching time.
```

**Español (`res/values-es/strings.xml`):**
```text
"El tamaño del buffer determina la duración del vídeo que debe descargarse para empezar la reproducción.
Intenta aumentar el tamaño si ves de manera frecuente que el vídeo se para cargar durante su reproducción.
Puede aumentar el tiempo de carga de los canales al cambiar."
```

### APKTOOL_RENAMED_0x7f130328 · `0x7f130328` · `res/values/strings.xml`:L608 · Guía EPG

**Inglés (default):**
```text
Select whether you want to prefer logos specified in the playlists, logos from the local folder or logos specified in EPG. You can override logos priority for individual playlists in the playlist settings.
```

**Español (`res/values-es/strings.xml`):**
```text
"Selecciona la preferencia de prioridad de los logos de
la lista, la carpeta de logos o los logos de la Guía TV. Puedes sobrescribir 
la prioridad de los logos para listas individuales desde las opciones de la lista."
```

### APKTOOL_RENAMED_0x7f1301de · `0x7f1301de` · `res/values/strings.xml`:L270 · Búsqueda y teclado

**Inglés (default):**
```text
Enter the device name and press Activate. Select your existing device if you want to restore the activation. You can manage your devices on TiviMate website (tivimate.com) or in TiviMate Companion app.
```

**Español (`res/values-es/strings.xml`):**
```text
"Introduce el nombre del dispositivo y pulsa Activar.
      Selecciona un dispositivo existente si quieres restaurar la activación.
      Puedes gestionar tus dispositivos en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion."
```

### APKTOOL_RENAMED_0x7f130197 · `0x7f130197` · `res/values/strings.xml`:L204 · Reproducción

**Inglés (default):**
```text
For this option, TiviMate needs permission to display over other apps. However, your device does not have the corresponding settings to enable it. You can do it manually using adb command.
```

**Español (`res/values-es/strings.xml`):**
```text
"Para esta opción, TiviMate necesita permisos para mostrarse sobre otras aplicaciones, pero tu dispositivo no tiene
        los permisos correspondientes habilitados. Puedes realizarlo manualmente usando un comando \"adb\""
```

### APKTOOL_RENAMED_0x7f1301f1 · `0x7f1301f1` · `res/values/strings.xml`:L301 · Premium y compra

**Inglés (default):**
```text
TiviMate Premium is available by subscription with a limit of 5 devices. You can buy the subscription on TiviMate website (tivimate.com) or in TiviMate Companion app from Google Play.
```

**Español (`res/values-es/strings.xml`):**
```text
"TiviMate Premium está disponible por suscripción con un límite de 5 dispositivos.
      Puedes comprar una suscripción en la web de TiviMate (tivimate.com) o en la APP TiviMate Companion desde Google Play."
```

### APKTOOL_RENAMED_0x7f13038c · `0x7f13038c` · `res/values/strings.xml`:L708 · Listas y playlists

**Inglés (default):**
```text
Your current data and settings will be replaced with data and settings from the backup. The app will be restarted to finish the restoring process. You may need to manually start it.
```

**Español (`res/values-es/strings.xml`):**
```text
"Tus datos y configuración actual serán reemplazadas con los datos y opciones de la copia de seguridad.
La aplicación se reiniciará para terminar el proceso de restablecimiento."
```

### APKTOOL_RENAMED_0x7f1301f0 · `0x7f1301f0` · `res/values/strings.xml`:L297 · Premium y compra

**Inglés (default):**
```text
"TiviMate Premium is available with a limit of 5 devices and one of the next payment options: 

• Subscription %s per year and 7-day free trial 
• One-time payment %s"
```

**Español (`res/values-es/strings.xml`):**
```text
"TiviMate Premium está disponible en un límite de 5 dispositivos y bajo uno de los siguientes métodos de pago:


• Subscripción %s anuales y cinco días de prueba

• Pago único %s"
```

### APKTOOL_RENAMED_0x7f1302b7 · `0x7f1302b7` · `res/values/strings.xml`:L493 · Premium y compra

**Inglés (default):**
```text
Your account and data will be permanently deleted. If you have an active subscription, please contact support to request account deletion.
```

**Español (`res/values-es/strings.xml`):**
```text
"Tu cuenta será eliminada definitivamente. Si tienes una suscripción activa,
       por favor contacta con soporte para solicitar la eliminación de la cuenta."
```

### APKTOOL_RENAMED_0x7f1303e5 · `0x7f1303e5` · `res/values/strings.xml`:L797 · Actualización

**Inglés (default):**
```text
Failed to update the playlists. Make sure the playlists are properly formatted and check your Internet connection.
```

**Español (`res/values-es/strings.xml`):**
```text
"Error al actualizar las listas. Asegúrate de que las listas están formateadas correctamente
y comprueba tu conexión a internet."
```

### APKTOOL_RENAMED_0x7f1303ef · `0x7f1303ef` · `res/values/strings.xml`:L807 · Actualización

**Inglés (default):**
```text
Failed to update the playlist. Make sure the playlist is properly formatted and check your Internet connection.
```

**Español (`res/values-es/strings.xml`):**
```text
Error al actualizar la lista. Asegúrate de que la lista está formateada correctamente y comprueba tu conexión a internet.
```

### APKTOOL_RENAMED_0x7f1303e8 · `0x7f1303e8` · `res/values/strings.xml`:L800 · Actualización

**Inglés (default):**
```text
Failed to update EPG from \"%s\" at %s. Make sure EPG URL is correct and check your Internet connection.
```

**Español (`res/values-es/strings.xml`):**
```text
No se pudo actualizar la EPG de \"%s\" en\"%s\" . Asegúrese de que la URL de EPG sea correcta y verifique su conexión a Internet.
```

### APKTOOL_RENAMED_0x7f130273 · `0x7f130273` · `res/values/strings.xml`:L426 · Permisos y explicaciones

**Inglés (default):**
```text
The app needs to be restarted for the changes to take effect. You may need to manually start it.
```

**Español (`res/values-es/strings.xml`):**
```text
Es necesario reiniciar la aplicación para aplicar los cambios
```

### APKTOOL_RENAMED_0x7f1301e7 · `0x7f1301e7` · `res/values/strings.xml`:L288 · Premium y compra

**Inglés (default):**
```text
If you have purchased the subscription through Google Play, you can cancel it here:
```

**Español (`res/values-es/strings.xml`):**
```text
Si has comprado la suscripción a través de Google Play, la puedes cancelar desde aquí:
```

## 6. Límites y lagunas

1. **Cobertura REA incompleta.** OBSERVADO: la proyección REA entregó 934 de 935 cadenas del default (evidencia `ev_bcb10d58d12ccbfa5b85174796d32e1f9cda356e3be85e60d573bfca83edbcebceb`); una entrada quedó fuera por markup no soportado. Este catálogo cubre las 935 leyendo el XML directamente.
2. **Traducciones ausentes.** OBSERVADO: 64 entradas del default no tienen `name` equivalente en `values-es`. 0 nombres aparecen solo en español y no en el default. Tabla siguiente.
3. **Locales parciales.** OBSERVADO: `values-pt/strings.xml` tiene 70 entradas y `values-no/strings.xml` 736, frente a 935 del default. El resto de locales oscila entre 822 y 871. INFERIDO: Android completaría con el default las claves ausentes; no se verificó en ejecución.
4. **Nombres ofuscados.** OBSERVADO: 795 de 935 nombres son `APKTOOL_RENAMED_0x7f13....`; el resto son identificadores cortos. `public.xml` conserva el ID hex, pero no el nombre semántico original del recurso; la agrupación por área es una inferencia del texto.
5. **Markup y formato.** OBSERVADO: hay cadenas con entidades HTML (`&lt;br/&gt;`, `&lt;b&gt;`, `&lt;big&gt;`), comillas escapadas (`&quot;`) y marcadores posicionales (`%1$s`, `%2$d`). Se conservaron literalmente; una cadena contiene un bloque multilínea (`APKTOOL_RENAMED_0x7f130042`, L39) con sintaxis de repositorios Git, incompatible con una celda de tabla simple, por lo que sus saltos se muestran como `\n`. Cinco entradas llevan `formatted="false"` en el XML y están marcadas como tal en su ID: `APKTOOL_RENAMED_0x7f1301e4` (L285), `APKTOOL_RENAMED_0x7f1301f0` (L297), `APKTOOL_RENAMED_0x7f1303e8` (L800), `APKTOOL_RENAMED_0x7f1303e9` (L801) y `pq` (L939).
6. **RTL sin cadenas propias.** OBSERVADO: `values-ldrtl/` contiene solo `integers.xml`; no hay `strings.xml` espejo. INFERIDO: el comportamiento RTL depende de recursos de configuración y atributos, no de este catálogo.
7. **Sin ejecución.** OBSERVADO: todo lo anterior es análisis estático del artifact decodificado. No se inició la app ni se verificó qué cadena se muestra en cada pantalla.

### 6.1 Entradas del default sin homólogo en `values-es`

| ID de recurso (nombre · ID hex · línea) | Texto en inglés |
|---|---|
| APKTOOL_RENAMED_0x7f130020 · `0x7f130020` · L28 | androidx.startup |
| f5 · `0x7f130021` · L29 | TiviMate |
| l4 · `0x7f130041` · L38 | 846b204c4442492cbdfb73b64568da32 |
| APKTOOL_RENAMED_0x7f130042 · `0x7f130042` · L39 | "repositories {\n  system: GIT\n  local_root_path: \"$PROJECT_DIR\"\n  revision: \"5f51170e55b4563532816e2823156934c2429204\"\n}\n" |
| APKTOOL_RENAMED_0x7f130055 · `0x7f130055` · L57 | Disabled username/password login and signup because of missing layout elements |
| APKTOOL_RENAMED_0x7f130058 · `0x7f130058` · L58 | Layout missing login button |
| fd · `0x7f130059` · L59 | Layout missing login help button |
| APKTOOL_RENAMED_0x7f13005a · `0x7f13005a` · L60 | Layout missing password field |
| v7 · `0x7f13005b` · L61 | Layout missing signup button |
| APKTOOL_RENAMED_0x7f13005c · `0x7f13005c` · L62 | Layout missing username field |
| e6 · `0x7f13005d` · L63 | "Parse username/password login failed, exception: " |
| a4 · `0x7f13005e` · L64 | "Parse signup failed, exception: " |
| kj · `0x7f13005f` · L65 | "Parse password reset failed, exception: " |
| APKTOOL_RENAMED_0x7f1300ad · `0x7f1300ad` · L128 | 00:00:00 |
| APKTOOL_RENAMED_0x7f1300da · `0x7f1300da` · L161 | https://tivimate-233306.firebaseio.com |
| rb · `0x7f1300db` · L162 | 33400529460 |
| APKTOOL_RENAMED_0x7f1300dc · `0x7f1300dc` · L163 | AIzaSyBWOjQJcKGmr-r7N1V6dMWmzIqj5_iXoqE |
| APKTOOL_RENAMED_0x7f1300dd · `0x7f1300dd` · L164 | 1:33400529460:android:6c095a9bb6e56f3f |
| APKTOOL_RENAMED_0x7f1300df · `0x7f1300df` · L165 | Google Play error: %s |
| APKTOOL_RENAMED_0x7f1300e0 · `0x7f1300e0` · L166 | tivimate-233306.appspot.com |
| APKTOOL_RENAMED_0x7f130143 · `0x7f130143` · L178 | M14,18.2 11.4,15.6 10,17 14,21 22,13 20.6,11.6z |
| APKTOOL_RENAMED_0x7f130144 · `0x7f130144` · L179 | icon |
| APKTOOL_RENAMED_0x7f130145 · `0x7f130145` · L180 | M13.4,15 11,15 11,17 13.4,17 21,17 21,15z |
| APKTOOL_RENAMED_0x7f130146 · `0x7f130146` · L181 | icon path |
| APKTOOL_RENAMED_0x7f130147 · `0x7f130147` · L182 | M23,7H9C7.9,7,7,7.9,7,9v14c0,1.1,0.9,2,2,2h14c1.1,0,2-0.9,2-2V9C25,7.9,24.1,7,23,7z |
| APKTOOL_RENAMED_0x7f130148 · `0x7f130148` · L183 | button |
| u8 · `0x7f130149` · L184 | button path |
| APKTOOL_RENAMED_0x7f13014a · `0x7f13014a` · L185 | M23,7H9C7.9,7,7,7.9,7,9v14c0,1.1,0.9,2,2,2h14c1.1,0,2-0.9,2-2V9C25,7.9,24.1,7,23,7z M23,23H9V9h14V23z |
| APKTOOL_RENAMED_0x7f1301a6 · `0x7f1301a6` · L214 | M4.5,4 L7.5,4 L7.5,14 L4.5,14 L4.5,4 M10.5,4 L13.5,4 L13.5,14 L10.5,14 L10.5,4 |
| APKTOOL_RENAMED_0x7f1301a7 · `0x7f1301a7` · L215 | M9,5 L9,5 L9,13 L4,13 L9,5 M9,5 L9,5 L14,13 L9,13 L9,5 |
| APKTOOL_RENAMED_0x7f1301f4 · `0x7f1301f4` · L304 | tivimate-233306 |
| APKTOOL_RENAMED_0x7f1302fd · `0x7f1302fd` · L565 | عربى |
| APKTOOL_RENAMED_0x7f1302fe · `0x7f1302fe` · L566 | Български |
| APKTOOL_RENAMED_0x7f1302ff · `0x7f1302ff` · L567 | 中文 |
| APKTOOL_RENAMED_0x7f130300 · `0x7f130300` · L568 | Hrvatski |
| APKTOOL_RENAMED_0x7f130301 · `0x7f130301` · L569 | Dansk |
| APKTOOL_RENAMED_0x7f130302 · `0x7f130302` · L570 | Nederlands |
| APKTOOL_RENAMED_0x7f130303 · `0x7f130303` · L571 | English |
| APKTOOL_RENAMED_0x7f130304 · `0x7f130304` · L572 | Suomi |
| APKTOOL_RENAMED_0x7f130305 · `0x7f130305` · L573 | Français |
| APKTOOL_RENAMED_0x7f130306 · `0x7f130306` · L574 | ქართული |
| APKTOOL_RENAMED_0x7f130307 · `0x7f130307` · L575 | Deutsch |
| APKTOOL_RENAMED_0x7f130308 · `0x7f130308` · L576 | Ελληνικά |
| APKTOOL_RENAMED_0x7f130309 · `0x7f130309` · L577 | עִברִית |
| APKTOOL_RENAMED_0x7f13030a · `0x7f13030a` · L578 | Magyar |
| APKTOOL_RENAMED_0x7f13030b · `0x7f13030b` · L579 | Italiano |
| APKTOOL_RENAMED_0x7f13030c · `0x7f13030c` · L580 | Latviešu |
| q1 · `0x7f13030d` · L581 | Lietuvių |
| APKTOOL_RENAMED_0x7f13030e · `0x7f13030e` · L582 | Norsk |
| APKTOOL_RENAMED_0x7f13030f · `0x7f13030f` · L583 | Polski |
| APKTOOL_RENAMED_0x7f130310 · `0x7f130310` · L584 | Português (Brasil) |
| APKTOOL_RENAMED_0x7f130311 · `0x7f130311` · L585 | Română |
| APKTOOL_RENAMED_0x7f130312 · `0x7f130312` · L586 | Русский |
| APKTOOL_RENAMED_0x7f130313 · `0x7f130313` · L587 | Српски |
| APKTOOL_RENAMED_0x7f130314 · `0x7f130314` · L588 | Srpski |
| APKTOOL_RENAMED_0x7f130315 · `0x7f130315` · L589 | Slovenský |
| APKTOOL_RENAMED_0x7f130316 · `0x7f130316` · L590 | Slovenščina |
| lh · `0x7f130317` · L591 | Español |
| APKTOOL_RENAMED_0x7f130318 · `0x7f130318` · L592 | Svenska |
| APKTOOL_RENAMED_0x7f13031a · `0x7f13031a` · L594 | Türkçe |
| APKTOOL_RENAMED_0x7f13031b · `0x7f13031b` · L595 | Українська |
| APKTOOL_RENAMED_0x7f13031c · `0x7f13031c` · L596 | Tiếng Việt |
| APKTOOL_RENAMED_0x7f13031d · `0x7f13031d` · L597 | Čeština |
| i1 · `0x7f1303fa` · L818 | User-Agent |

