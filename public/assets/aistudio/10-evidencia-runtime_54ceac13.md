# 10 — Evidencia runtime observada (ADB)

**Fecha:** 2026-12-03. **Dispositivo:** `R52RC08JS2E`, Samsung `SM-P610` (`characteristics=tablet`), pantalla **2000×1200**, rotación 1.
**Package instalado:** `/data/app/~~YvVQSwUiwSMRlJ4GqQc6Hg==/ar.tvplayer.tv-nhbLYUsRjVE3tpZUfA7Tdw==/base.apk`.
**Método:** `am start`, `input keyevent`/`input tap`, `uiautomator dump`, `screencap`, `dumpsys`. **No se instaló ni modificó la app**; solo se lanzó y navegó. Todo lo de este documento es **OBSERVADO en ejecución**, salvo que se diga lo contrario.

> **Advertencia de alcance:** el dispositivo es un **tablet**, no un Android TV Leanback. La UI observada es la que renderiza este dispositivo con la cuenta y la lista del usuario (canales `24 HORAS | …`, idioma inglés del sistema). No prueba cómo se ve en un TV con otra resolución/densidad, ni desbloquea las opciones Premium.

---

## 1. Inventario de capturas

Todos los archivos están en `C:\Users\xxspokiixx\AppData\Local\Temp\opencode\tvplayer_rea\runtime\`.

| Captura | Jerarquía | Pantalla observada | Nodos | Textos únicos |
|---|---|---|---:|---:|
| `wake.png` | `ui_epg.xml` | Guía EPG (estado inicial) | 105 | 26 |
| `back_channels.png` | `ui_back_channels.xml` | Riel lateral + panel de grupos | 134 | 32 |
| `menu.png` | `ui_menu.xml` | Panel de opciones "All channels" | 179 | 41 |
| `after_play.png` | `ui_after_play.xml` | Menú lateral expandido | — | — |
| `settings_open.png` | `ui_settings_open.xml` | Panel "Settings" | 176 | 48 |
| `set_general.png` | `ui_set_general.xml` | Settings → General | 196 | 49 |
| `set_playlists2.png` | `ui_set_playlists2.xml` | Settings → Playlists | — | — |
| `set_epg2.png` | `ui_set_epg2.xml` | Settings → EPG | — | — |
| `set_appearance2.png` | `ui_set_appearance2.xml` | Settings → Appearance | — | — |
| `set_playback2.png` | `ui_set_playback2.xml` | Settings → Playback | — | — |
| `set_remote2.png` | `ui_set_remote2.xml` | Settings → Remote control | — | — |
| `set_parental2.png` | `ui_set_parental2.xml` | Settings → Parental controls | — | — |
| `set_other2.png` | `ui_set_other2.xml` | Settings → Other | — | — |

`dumpsys activity activities` confirmó `topResumedActivity=ActivityRecord{... ar.tvplayer.tv/.ui.MainActivity}` y `mCurrentFocus=Window{... ar.tvplayer.tv/ar.tvplayer.tv.ui.MainActivity}` durante toda la navegación: **las pantallas son vistas dentro de una sola Activity**, no activities separadas. Esto corrige la inferencia de que cada ajuste abriera una Activity propia.

---

## 2. Guía EPG (`wake.png`, `ui_epg.xml`)

Estructura real de la jerarquía (todos los `resource-id` son `ar.tvplayer.tv:id/h`, es decir el ofuscador los redujo a `h`; no aportan semántica):

| Región | Clases observadas | Bounds |
|---|---|---|
| Contenedor raíz | `FrameLayout`, `LinearLayout` | `[0,0][2000,1200]` |
| Previsualización | `ViewGroup`, `ImageView` (favorito ☆), `TextView` | `[770,27][1973,428]` |
| Fecha/hora actual | `TextView` (`Thu, Dec 3, 7:36 PM`), `View` (línea) | `[36,455][356,520]`, `[36,518][2000,520]` |
| Lista de canales | `GridView` (scrollable, clickable, long-clickable) | `[0,524][2000,1200]` |
| Timeline | `RecyclerView` (scrollable) | `[423,455][2000,1200]` |

Textos exactos observados (con sus bounds): `No information` `[797,40][1879,100]`; `07:00 – 08:00 PM` `[797,113][1044,155]`; `24 min` `[1187,113][1281,155]`; `CANALES 24/7` `[1308,113][1946,155]`; `Thu, Dec 3, 7:36 PM` `[36,455][356,520]`; horas `07:30 PM`, `08:00 PM`, `08:30 PM`, `09:00 PM`, `09:30 PM` en columnas de 356 px.

Cada fila de canal (ej. la 1) contiene: `TextView` con el número `1` `[36,545][98,591]`, `ImageView` del logo `[116,534][216,601]`, `TextView` del nombre `24 HORAS | 31 MINUTOS` `[238,547][588,589]` con `selected="true"`, y un `RecyclerView` anidado con 3 `TextView` de programas `No information` en `[423,524]`, `[957,524]`, `[1669,524]`. El programa actual aparece con fondo gris claro y un icono de pausa superpuesto.

---

## 3. Navegación lateral y grupos (`back_channels.png`, `after_play.png`)

**Riel lateral** (iconos sin texto, 125 px de ancho): logo "tv" arriba, lupa (Search), monitor, TV, película (Movies), vídeo (Shows), DVR, marcador (My list), engranaje (Settings) abajo.

**Panel de grupos** (textos exactos, bounds `[188,488]…[632,1200]`):
`Favorites`, `All channels` (seleccionado), `CANALES 24/7`, `CANALES 24/7 TELENOVELAS`, `CANALES 24/7 USA`, `PPV ESTRENOS FHD`, `CANALES 4K`, `CINEMA | FHD`, `CINEMA | HD | HQ`.

**Menú lateral expandido** (`after_play.png`): logotipo `tivimate` y entradas `Search`, `TV` (resaltada), `Movies`, `Shows`, `Recordings`, `My list`, `Settings`.

---

## 4. Panel de opciones de canal (`menu.png`, `ui_menu.xml`)

Título: `All channels`. Textos y estado observados:

| Opción | Valor/estado observado |
|---|---|
| `All features are available in Premium version` | enlace azul |
| `Unlock Premium` | activa (icono llave) |
| `Channels sorting` | bloqueada (candado), valor `By order in playlist` |
| `Reorder channels` | activa |
| `Show channels from hidden groups` | bloqueada, toggle **off** |
| `Use external player` | bloqueada, valor `No` |
| `Manage groups` | bloqueada |

El icono de candado aparece sistemáticamente en las opciones no disponibles en la versión sin Premium.

---

## 5. Panel de Settings (`settings_open.png`, `ui_settings_open.xml`)

Orden exacto de las entradas (bounds x=1253, y=296…1200, incrementos de 100 px):

1. `Unlock Premium`
2. `General`
3. `Playlists`
4. `EPG`
5. `Appearance`
6. `Playback`
7. `Remote control`
8. `Parental controls`
9. `Other`
10. `About` — presente en el dump (`[1253,1196][1335,1200]`), parcialmente fuera de pantalla; no visible en la captura.

Cada panel hijo muestra de nuevo el enlace `All features are available in Premium version` y `Unlock Premium` como primera fila.

### 5.1 General (`set_general.png`)

| Opción | Estado/valor observado | Bloqueada |
|---|---|---|
| `Auto start app on boot` | toggle off | sí |
| `Auto start app on wake up from sleep mode` | toggle off; subtítulo `May not work on all devices` | sí |
| `Turn on last channel on app start` | toggle off | sí |
| `Switch to picture-in-picture mode on press Home` | toggle off | sí |
| `Confirm exit by second press Back` | toggle off | sí |
| `User-Agent` | `Not set` | sí |
| `UDP proxy (address:port)` | (sin valor visible en pantalla) | sí |

### 5.2 Playlists (`set_playlists2.png`)

- Lista activa: `channs` con icono de check azul.
- Subtítulo: **`Channels: 7656, movies: 22558, shows: 2658`** — conteo real de la lista cargada en este dispositivo.
- `Add playlist` (bloqueada), `Update all playlists` (bloqueada).

### 5.3 EPG (`set_epg2.png`)

- Sección `EPG sources`: `Past days to keep EPG` = **7** (bloqueada); `Store program descriptions` = off (bloqueada).
- Encabezado azul `Update options`: `Update interval, hours` = **None**; `Update on app start` = off; `Update on playlists change` = off.
- `Update EPG…` al final (parcialmente visible).

### 5.4 Appearance (`set_appearance2.png`)

- `TV guide`, `Player`, `Groups`, `Logos` (bloqueadas, subpantallas).
- `Language` = **System**; `Font size` = **Medium**; `Color theme` = **Dark • Blue**.

### 5.5 Playback (`set_playback2.png`)

- `Buffer size` = **Small**; `Audio decoder` = **Hardware**; `Video decoder` = **Hardware**; `Auto frame rate (AFR)` = **Off**.
- `Select surround audio track by default` = off; `Audio passthrough` = off; `Use external player…` al final.

### 5.6 Remote control (`set_remote2.png`)

- `TV guide`, `Player` (bloqueadas).
- Encabezado azul `Seeking options`: `Use RW/FF/Pause for seeking/pause while watching catch-up` = off; `Use RW to rewind live stream with catch-up` = off; `Use Left/Right for seeking while watching catch-up` = off; `Use Left to rewind live stream with catch-up` = off.

### 5.7 Parental controls (`set_parental2.png`)

- `Off` (toggle), `Change PIN`, `PIN input method` = **Picker**, `Don't require PIN after unlocking` = **Always require**, `Don't require for channels only` = off.
- Encabezado azul `Require PIN for`: `Settings` = off, `Settings | Playlists` = off (y más ítems fuera de pantalla).

### 5.8 Other (`set_other2.png`)

- `Search`, `Reminders`, `Recording`, `VOD` — las cuatro con candado.

---

## 6. Colores medidos en píxeles renderizados

Muestreo sobre las PNG con ImageMagick 7.1.2 (`%[pixel:p{x,y}]` e histograma de región). Estos son **colores en ejecución**, no valores del XML:

| Elemento | Color exacto | Captura / región |
|---|---|---|
| Acento de enlaces y botones | `#2196F3` (33,150,243) | histograma de `settings_open.png` en `[1250,203] 560×40` |
| Logotipo "tivimate" / "tv" | `#2180CB` (33,128,203) | histograma de `after_play.png` en `[30,30] 130×90` |
| Fondo de panels y lista | `#232629` (35,38,41) | `settings_open.png` (1200,600) |
| Cabecera del panel | `#333639` (51,54,57) | `settings_open.png` (1600,80) |
| Elemento seleccionado | `#E0E2E4` (224,226,228) | `settings_open.png` (1600,320) |
| Toggle apagado | `#5E5E5E` (94,94,94) | `set_general.png` (1875,420) |
| Texto de fecha activa en EPG | `#82B6E0` (130,182,224) | `wake.png` (60,480), antialiasing sobre `#232629` |
| Programa activo en EPG | `#747576` (116,117,118) | `wake.png` (700,570) |
| Previsualización de vídeo | `#000000` | `wake.png` (100,100) |

`#2196F3` coincide literalmente con un color de `res/values/colors.xml` documentado en `04-colores-y-estilos.md`, lo que valida aquella paleta. `#2180CB` (logo) y `#0288D1` (banner, medido en el análisis estático) son tokens distintos; `0088d0` de `info.json` no aparece en la UI medida.

---

## 7. Correcciones a los documentos anteriores

| Documento | Antes | Ahora (evidencia runtime) |
|---|---|---|
| `03-pantallas-y-navegacion.md` | Transiciones y fragments INFERIDOS | Confirmado: **una sola Activity** (`MainActivity`) con paneles/vistas; la navegación es interna por DPAD/tap |
| `06-configuracion-y-preferencias.md` | `defaultValue` irrecuperable porque los XML están cifrados | Los **valores por defecto visibles sí se recuperaron** por UI (§5): Medium / Dark • Blue / System / Small / Hardware / 7 / None / off |
| `06-configuracion-y-preferencias.md` | Jerarquía de categorías desconocida | Jerarquía observada: 10 entradas de Settings, subsecciones `EPG sources`, `Update options`, `Seeking options`, `Require PIN for` |
| `02-funcionalidades.md` | Premium described from strings | Confirmado el patrón visual: enlace azul + icono de candado en las opciones bloqueadas |

---

## 8. Límites

- Dispositivo **tablet**, no TV: resolución 2000×1200 y UI en inglés; no se comprobó el layout Leanback de TV ni densidad xhdpi real.
- La cuenta está sin Premium: las opciones con candado no se pudieron abrir; sus valores solo se leen, no se ejercen.
- Los datos de EPG y los 7.656 canales provienen de la lista del usuario, no del APK.
- No se descifró el dex ni se obtuvieron nombres de recursos semánticos: los IDs siguen siendo `id/h`.
- No se probaron reproducción de vídeo, Recordings, Movies, Shows, My list, Search ni el flujo de Unlock Premium.
- Las capturas y dumps son temporales; si se limpia `%TEMP%` habrá que repetir la navegación.
