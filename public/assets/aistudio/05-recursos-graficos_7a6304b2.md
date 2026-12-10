# TiviMate 5.3.3 — Inventario de recursos gráficos

**Target**: `ar.tvplayer.tv` 5.3.3 (versionCode 5332), decodificado con apktool 3.0.1.
**Unidad**: T3 / S3 (`odd/tasks/tivimate-ui-spec.md`, línea 11). Documento complementario de `04-colores-y-estilos.md`.
**Fuente**: árbol `decoded/`; las rutas son relativas a esa carpeta. El APK **no se ejecutó**. Las imágenes PNG sí se abrieron como archivos para leer píxeles y dimensiones: eso es **OBSERVACIÓN DEL ASSET**, no apariencia en runtime.

## 1. Inventario por carpeta y densidad (OBSERVADO)

| Carpeta (`res/…`) | Archivos | Formato | Nota |
|---|---:|---|---|
| `drawable/` | 102 | `.xml` | drawables vectoriales y de estado sin calificador de densidad |
| `drawable-anydpi/` | 128 | `.xml` | drawables vectoriales para cualquier densidad |
| `drawable-watch/` | 1 | `.xml` | `s0.xml` (shape), sobrescritura para Wear |
| `drawable-xhdpi/` | 24 | `.png` | mapas de bits a 320 dpi |
| `drawable-xxhdpi/` | 1 | `.png` | `APKTOOL_RENAMED_0x7f08023f.png` (2572 bytes) |
| `drawable-xxxhdpi/` | 3 | `.png` | `0x7f080142`, `0x7f080157`, `0x7f080171` |
| `color/` | 38 | `.xml` | selectores de color state-list (detalle en `04-colores-y-estilos.md`, §2) |
| `mipmap-mdpi/` | 1 | `.png` | `ic_launcher_round.png` (2270 bytes) |
| `mipmap-hdpi/` | 1 | `.png` | `ic_launcher_round.png` (3557 bytes) |
| `mipmap-xhdpi/` | 3 | `.png` | `banner.png`, `ic_launcher.png`, `ic_launcher_round.png` |
| `mipmap-xxhdpi/` | 1 | `.png` | `ic_launcher_round.png` (7954 bytes) |
| `mipmap-xxxhdpi/` | 1 | `.png` | `ic_launcher_round.png` (11618 bytes) |
| `anim/` | 23 | `.xml` | animaciones de ventana/propiedad |
| `animator/` | 11 | `.xml` | `objectAnimator` / `set` de estado |
| `interpolator/` | 10 | `.xml` | interpoladores (incluye `pathInterpolator`) |
| `transition/` | 5 | `.xml` | transiciones de escena |
| `font/` | 1 | `.ttf` | `APKTOOL_RENAMED_0x7f090000.ttf` (3316 bytes) |
| `layout/` | 184 | `.xml` | layouts base |
| `layout-v26/`, `layout-watch/` | 1 + 2 | `.xml` | variantes |
| `xml/` | 15 | `.xml` | configuración (preferencias, provider paths, etc.) |
| `raw/` | 4 | — | recursos sin procesar |
| `assets/` | 4 | — | ver §6 |

**Total de drawables**: 102 + 128 + 1 + 24 + 1 + 3 = **259 archivos** (231 XML + 28 PNG).
**Total de mipmaps**: **7 PNG**.
**Conteo de carpetas `values-*`**: 40 variantes (locales, `land`, `port`, `large`, `xlarge`, `h720dp`, `sw360dp`, `sw600dp`, `watch`, `ldrtl`, `v24`, `v25`, `v26`, `v28`).

### 1.1 Clasificación por tipo de drawable (OBSERVADO; etiqueta raíz del XML)

| Tipo | `drawable/` | `drawable-anydpi/` | `drawable-watch/` | PNG `drawable-*dpi/` | Total |
|---|---:|---:|---:|---:|---:|
| `vector` | 24 | 79 | 0 | — | 103 |
| `shape` | 12 | 26 | 1 | — | 39 |
| `selector` | 12 | 10 | 0 | — | 22 |
| `animated-vector` | 12 | 3 | 0 | — | 15 |
| `objectAnimator` (archivo suelto) | 20 | 3 | 0 | — | 23 |
| `animated-selector` | 4 | 0 | 0 | — | 4 |
| `layer-list` | 5 | 2 | 0 | — | 7 |
| `ripple` | 5 | 0 | 0 | — | 5 |
| `inset` | 5 | 0 | 0 | — | 5 |
| `<set>` animado | 0 | 3 | 0 | — | 3 |
| `transition` | 2 | 0 | 0 | — | 2 |
| `pathInterpolator` | 0 | 2 | 0 | — | 2 |
| `rotate` | 1 | 0 | 0 | — | 1 |
| `.png` | — | — | — | 28 | 28 |
| **Total** | **102** | **128** | **1** | **28** | **259** |

---

## 2. Catálogo de drawables XML por tipo

Los nombres sobrevivientes (`s0`, `gp`, `go`, `n0`, `ab`, `rl`, …) se conservan tal cual; el resto son IDs ofuscados. La semántica de cada grupo es **INFERIDA** del tipo y de los estilos que lo consumen (§5).

### 2.1 `res/drawable/` — vectores (24)

`APKTOOL_RENAMED_0x7f080046`, `0x7f080048`, `0x7f08004a`, `0x7f08004b`, `0x7f08004c`, `0x7f08004e`, `0x7f08004f`, `0x7f080050`, `0x7f080051`, `0x7f080052`, `0x7f080070`, `0x7f080071`, `0x7f08007f`, `0x7f080087`, `0x7f080089`, `0x7f080115`, `0x7f080214`, `0x7f080218`, `0x7f08023a`, `c5`, `dk`, `fp`, `qb`, `qp`.

Uso observado: `styles.xml` líneas 210–215 asigna `0x7f080046` a `actionModeCloseDrawable`, `0x7f08004b` a un atributo de action bar, `0x7f08004e` a `actionModeCloseDrawable`, `0x7f08004f` a `homeAsUpIndicator`, `0x7f080050` a `actionModeShareDrawable`. Los vectores de la serie `0x7f0800xx` son iconos del sistema (Support/Leanback) reutilizados; `c5`, `dk`, `fp`, `qb`, `qp` son iconos propios.

### 2.2 `res/drawable/` — shapes (12)

`APKTOOL_RENAMED_0x7f080040`, `0x7f080041`, `0x7f080055`, `0x7f08006c`, `0x7f0801a2`, `0x7f0801a4`, `0x7f0801a6`, `0x7f080238`, `0x7f08024c`, `gp`, `n0`, `vr`.

- `gp`: fondo redondeado gris (`@color/APKTOOL_RENAMED_0x7f0600ab` = `#80808080`); usado por `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:10` y `res/layout/f2.xml:4`.
- `n0`: shape con `@color/APKTOOL_RENAMED_0x7f060497` (`#e6616161`); asignado a `0x7f0406b1` en `styles.xml:424`.
- `0x7f08024c`: shape con `@color/APKTOOL_RENAMED_0x7f060498` (`#e6ffffff`); asignado a `0x7f0406b1` en el tema claro (`styles.xml:300`).
- `0x7f0801a2`, `0x7f0801a4`, `0x7f0801a6`: fondos de "orbe" de búsqueda/voz (`lb_search_orb.xml`, `lb_speech_orb.xml`, `res/layout/0x7f0e00c1.xml`).
- `s0` en `drawable-watch/`: shape con `android:windowBackground=@drawable/s0` (`styles.xml:436`).

### 2.3 `res/drawable/` — selectors y ripples (22)

Selectors: `APKTOOL_RENAMED_0x7f080033`, `0x7f080034`, `0x7f08003a`, `0x7f080053`, `0x7f080054`, `0x7f08005f`, `0x7f080060`, `0x7f08006b`, `0x7f080072`, `0x7f080074`, `0x7f08007e`, `0x7f08009a`.
Ripples: `APKTOOL_RENAMED_0x7f080032`, `0x7f080043`, `0x7f080179`, `0x7f08017c`, `0x7f0801a5`.
`animated-selector`: `APKTOOL_RENAMED_0x7f080035`, `0x7f08003b`, `0x7f080204`, `0x7f080206`.

- `0x7f080053` y `0x7f080054`: fondo seleccionable usado por `android:selectableItemBackground` en los temas base (`styles.xml:282`, `:406`).
- `0x7f08009a`: selector de botón con `@color/0x7f060051` (`#40cccccc`) y `@color/0x7f060052/053` (`#2196f3`); `android:background` del estilo `0x7f140185` (`styles.xml:~1100`).
- `0x7f080072`: `android:thumb` del estilo switch `0x7f1400df` (`styles.xml:554`).

### 2.4 `res/drawable/` — animated-vector y animadores (35)

`animated-vector`: `0x7f080086`, `0x7f080088`, `0x7f08008a`, `0x7f08008c`, `0x7f080205`, `0x7f080207`, `0x7f080208`, `0x7f080209`, `0x7f08020a`, `0x7f08020b`, `0x7f08020c`, `0x7f08020d`.
`objectAnimator` sueltos: `0x7f080015`–`0x7f08001e`, `0x7f080021`, `0x7f080022`, `0x7f080024`, `0x7f080026`, `0x7f080027`, `0x7f080028`, `eu`, `f8`, `m4`, `sk`, `v2`.

Los animated-vector enlazan los `objectAnimator` anteriores con vectores de check/cierre y animan `pathData` (con `valueType=pathType`), `fillAlpha`, `scaleX/Y` y `trimPathEnd`; duraciones `350`, `50`, `150` ms desde `res/values/integers.xml` (`0x7f0c0042`, `0x7f0c0044`, `0x7f0c0046`). Son la animación de los botones de acción (play/pause, check, Marcado ✓).

`go.xml` es un `<rotate>` con `@drawable` indeterminate para `ProgressBar` (`styles.xml:2296` y `:2302`, estilos `0x7f140701`/`0x7f140702`).

### 2.5 `res/drawable/` — layer-list, inset y transition (8)

- `layer-list`: `0x7f080064`, `0x7f080065`, `0x7f0801ab`, `cj`, `sc`.
- `inset`: `0x7f080038`, `0x7f080039`, `0x7f080045`, `0x7f08006f`, `s0`.
- `transition`: `0x7f08005b`, `gv`.

`0x7f080045` se asigna a `android:editTextBackground` en los temas base (`styles.xml:109`, `:255`).

### 2.6 `res/drawable-anydpi/` — vectores (79) — catálogo completo

`APKTOOL_RENAMED_0x7f080111`, `0x7f080112`, `0x7f080113`, `0x7f080117`, `0x7f080118`, `0x7f080119`, `0x7f08011a`, `0x7f08011b`, `0x7f08011c`, `0x7f080123`, `0x7f080124`, `0x7f080125`, `0x7f080126`, `0x7f080128`, `0x7f080129`, `0x7f08012c`, `0x7f08012d`, `0x7f08012e`, `0x7f08012f`, `0x7f080130`, `0x7f080134`, `0x7f080135`, `0x7f080136`, `0x7f080137`, `0x7f080139`, `0x7f08013a`, `0x7f08013b`, `0x7f08013c`, `0x7f08013d`, `0x7f08013e`, `0x7f08013f`, `0x7f080140`, `0x7f080141`, `0x7f080143`, `0x7f080144`, `0x7f080146`, `0x7f080147`, `0x7f080148`, `0x7f080149`, `0x7f08014a`, `0x7f08014b`, `0x7f08014f`, `0x7f080150`, `0x7f080156`, `0x7f080158`, `0x7f08015a`, `0x7f08015c`, `0x7f08015d`, `0x7f08015e`, `0x7f08015f`, `0x7f080160`, `0x7f080162`, `0x7f080163`, `0x7f080164`, `0x7f080165`, `0x7f080166`, `0x7f080167`, `0x7f080169`, `0x7f08016a`, `0x7f08016b`, `0x7f08016c`, `0x7f08016d`, `0x7f08016f`, `0x7f080172`, `0x7f080173`, `0x7f080174`, `0x7f080176`, `0x7f080177`, `0x7f080178`, `b8`, `bh`, `br`, `fe`, `j6`, `ll`, `na`, `nr`, `t`, `te`.

El bloque `0x7f080111`–`0x7f080178` es un conjunto de **iconos vectoriales del sistema** de la familia Leanback/Android TV (botones de reproducción, canal, menú, flechas, volumen, info, etc.), con archivos de 318–1195 bytes. `fe.xml` (1374 bytes) y `j6.xml` (810 bytes) son vectores complejos propios.

### 2.7 `res/drawable-anydpi/` — shapes (26) y selectores (10)

Shapes: `0x7f08008d`, `0x7f08008e`, `0x7f08008f`, `0x7f080090`, `0x7f080091`, `0x7f080092`, `0x7f080093`, `0x7f080094`, `0x7f080095`, `0x7f0800b0`, `0x7f0800b1`, `0x7f0800b7`, `0x7f08010a`, `0x7f08010b`, `0x7f08010c`, `0x7f080200`, `0x7f080201`, `0x7f080202`, `0x7f080237`, `0x7f080239`, `0x7f08023c`, `0x7f08023d`, `0x7f080248`, `0x7f080249`, `bc`, `kc`.
Selectores: `ab`, `0x7f080110`, `0x7f08023e`, `0x7f080240`, `0x7f080243`, `0x7f080245`, `0x7f080246`, `0x7f080247`, `rl`, `ul`.
Animated-vector: `0x7f080081`, `0x7f080082`, `q0`. Layer-list: `0x7f08010f`, `vt`. `pathInterpolator`: `0x7f080009` (`L0.5,0 C 0.7,0 0.6,1 1,1`), `0x7f08000a` (`C0.2,0 0.1,1 0.5,0.96 C 0.9666…,0.96 0.9933…,1 1,1`).
`<set>`: `0x7f080005`, `0x7f080008`, `us`. `objectAnimator`: `0x7f080004`, `0x7f080006`, `cd` (rotación 0→720, 4444 ms, infinito).

- `0x7f080092`: shape de fondo con `@color/0x7f060100` (`#e0fafcfe`); `styles.xml:~2310` lo usa como fondo del estilo `0x7f140705`.
- `0x7f08023d`: shape que referencia `@color/0x7f06047c`/`0x7f0600a3` (foco blanco).
- `0x7f08010f`: layer-list con `@color/divider` (`#10ffffff`); fondo de separador del tema `0x7f1403ec` (`styles.xml:1461`).
- `0x7f080110`: selector de `listChoiceIndicatorSingle` del tema `0x7f1403ec` (`styles.xml:1455`).
- `0x7f080240`: selector de `android:selectableItemBackground`/`itemBackground` en `styles.xml:1473`, `:2296`, `:2300`.
- `ab`: selector de fondo del estilo `0x7f14070b` (`styles.xml`, cerca de 2320).

### 2.8 Mapas de bits por densidad (28 PNG, OBSERVADO tamaño de archivo)

| Carpeta | Archivo | Bytes |
|---|---|---:|
| `drawable-xhdpi/` | `a9.png` | 438 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080183.png` | 412 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080184.png` | 342 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080186.png` | 165 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080187.png` | 451 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080189.png` | 225 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08018a.png` | 301 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08018d.png` | 153 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08018e.png` | 162 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08018f.png` | 325 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080190.png` | 394 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080197.png` | 301 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f080198.png` | 324 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08019a.png` | 435 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08019b.png` | 600 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08019c.png` | 444 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f08019d.png` | 603 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f0801a7.png` | 123 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f0801a9.png` | 181 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f0801ac.png` | 369 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f0801ad.png` | 1512 |
| `drawable-xhdpi/` | `APKTOOL_RENAMED_0x7f0801ae.png` | 332 |
| `drawable-xhdpi/` | `g0.png` | 606 |
| `drawable-xhdpi/` | `gd.png` | 404 |
| `drawable-xxhdpi/` | `APKTOOL_RENAMED_0x7f08023f.png` | 2572 |
| `drawable-xxxhdpi/` | `APKTOOL_RENAMED_0x7f080142.png` | 4406 |
| `drawable-xxxhdpi/` | `APKTOOL_RENAMED_0x7f080157.png` | 4788 |
| `drawable-xxxhdpi/` | `APKTOOL_RENAMED_0x7f080171.png` | 1373 |

Los PNG `0x7f080183`–`0x7f08019d` son los iconos de la pantalla de ajustes de Apariencia (se asignan en `styles.xml:1710–1727`, estilo `0x7f140542`, a los atributos `0x7f04011f`, `0x7f040279`, `0x7f040319`, `0x7f0404d5`, `0x7f0404e0`, `lm`, `0x7f040533`, `0x7f040536`, `0x7f04053f`, `0x7f0405a1`, `0x7f0405b0`, `0x7f0405b1`, `od`, `0x7f040686`–`0x7f040688`). **INFERIDO**: son miniaturas de vista previa de los temas de color descritos en `04-colores-y-estilos.md` §3.

---

## 3. Color state-list — `res/color/`

38 archivos, todos `<selector>`; inventario completo y estados en `04-colores-y-estilos.md`, §2. Papel gráfico: se consumen como `android:textColor`, `app:tint` y atributos `?0x7f0401xx` en estilos de foco. Los doce selectores con `#60ffffff` → `?attr` → `#ffffff` son la firma visual del foco de mando a distancia (**INFERIDO**).

| Grupo | Archivos | Patrón |
|---|---|---|
| Foco TV con blanco | `0x7f060419`, `0x7f06041a`, `0x7f06046d`, `0x7f060482`, `0x7f060483`, `0x7f060484`, `0x7f060486`, `0x7f060487`, `0x7f060488`, `0x7f060489`, `0x7f06048a`, `fs` | `disabled → #60ffffff`; `focused|activated|selected → ?attr`; `default → #ffffff` / `#a0ffffff` |
| Hints y texto del sistema | `0x7f060004`, `0x7f060007`, `0x7f06000b`, `0x7f06000c`, `0x7f06000d`, `0x7f060013`–`0x7f060018`, `0x7f060058`, `0x7f0600ed`, `0x7f0600fc`, `0x7f0600fd`, `au`, `k3` | triples disabled/pressed/default con `?android:disabledAlpha` |
| Botones y casillas | `0x7f06041b`, `0x7f06041c`, `0x7f060421`, `0x7f060452`, `0x7f060463`, `0x7f060464`, `0x7f06048d`, `0x7f06048e`, `0x7f060499` | enabled/checked/focused con alfas de dimens |
| Sin estado (color único con alfa) | `0x7f0600fc`, `0x7f060499` | un solo `<item>` |

---

## 4. Mipmaps, launcher y banner de TV

### 4.1 Archivos (OBSERVADO)

| Ruta | Dimensiones de píxel | Bytes | Referencia |
|---|---:|---:|---|
| `res/mipmap-mdpi/ic_launcher_round.png` | — (no medida) | 2270 | `android:roundIcon` del manifiesto (resolución por densidad) |
| `res/mipmap-hdpi/ic_launcher_round.png` | — | 3557 | ícono redondo |
| `res/mipmap-xhdpi/ic_launcher_round.png` | 96 × 96 | 5019 | ícono redondo |
| `res/mipmap-xxhdpi/ic_launcher_round.png` | — | 7954 | ícono redondo |
| `res/mipmap-xxxhdpi/ic_launcher_round.png` | — | 11618 | ícono redondo |
| `res/mipmap-xhdpi/ic_launcher.png` | 160 × 160 | 1941 | `android:icon="@mipmap/ic_launcher"` |
| `res/mipmap-xhdpi/banner.png` | 320 × 180 | 4329 | `android:banner="@mipmap/banner"` (Android TV) |

El manifiesto declara además `android:supportsRtl="false"`, `android:label="@string/f5"` y `android:theme="@style/APKTOOL_RENAMED_0x7f1403eb"` en `<application>`.

### 4.2 Identidad visual (OBSERVACIÓN DEL ASSET)

Imágenes abiertas directamente y muestreadas píxel a píxel (`A > 200`), colores dominantes:

| Asset | Color | Píxeles | Lectura |
|---|---|---:|---|
| `res/mipmap-xhdpi/banner.png` | `#FFFFFF` | 52 313 | fondo blanco |
| `res/mipmap-xhdpi/banner.png` | `#0288D1` | 1 909 | azul claro del logotipo |
| `res/mipmap-xhdpi/banner.png` | `#0D3F5A` | 1 789 | azul oscuro del logotipo |
| `res/mipmap-xhdpi/banner.png` | `#7894A3`, `#70BCE5`, `#2297D7` | 39, 38, 37 | antialiasing |
| `res/mipmap-xhdpi/ic_launcher.png` | `#FFFFFF` | 21 755 | fondo blanco |
| `res/mipmap-xhdpi/ic_launcher.png` | `#0288D1` | 3 160 | glifo «tv» azul |
| `res/mipmap-xhdpi/ic_launcher_round.png` | `#FDFDFD` / `#0287CF` | 4 260 / 792 | versión redonda, azul ligeramente distinto por compresión |

**OBSERVADO**: el banner contiene la palabra «tivimate» en dos tonos — `tivi` en azul claro y `mate` en azul oscuro — sobre fondo blanco; el launcher es el monograma «tv» en azul sobre blanco.
**INFERIDO**: `#0288D1` es el color de marca real (azul Material Light Blue 700), y `#0D3F5A` su contraparte oscura para el logotipo horizontal. El valor `0088d0` informado en `info.json` del bundle difiere en un canal (`88` vs `88`, `d0` vs `d1`) del píxel dominante `#0288D1`; no aparece como literal en ningún XML de `res/` (búsqueda sin resultados), por lo que **el color de marca solo existe dentro de los PNG**, no como recurso `@color`.
**Nota**: `res/values/colors.xml` contiene `#2196f3` (Material Blue 500) y `#90caf9`, que son los colores de acento del tema azul, distintos del azul de marca del logo.

---

## 5. Vinculación desde layouts, estilos y manifiesto (OBSERVADO)

### 5.1 Conteo de referencias `@drawable/`

| Archivo | Referencias `@drawable/` |
|---|---:|
| `res/values/styles.xml` | 89 |
| `res/drawable/APKTOOL_RENAMED_0x7f080206.xml` | 8 |
| `res/drawable/APKTOOL_RENAMED_0x7f080204.xml` | 7 |
| `res/drawable/APKTOOL_RENAMED_0x7f08020d.xml`, `0x7f08020c.xml`, `0x7f08020b.xml`, `0x7f080035.xml`, `0x7f08003b.xml`, `0x7f08020a.xml`, `0x7f080205.xml`, `0x7f080208.xml` | 4 c/u |
| `res/drawable-anydpi/APKTOOL_RENAMED_0x7f080081.xml` | 3 |

> **INFERIDO**: los estilos centralizan casi toda la asignación gráfica (89 referencias), mientras que los animated-selector/animated-vector enlazan sus hijos entre sí; los layouts solo hacen referencias puntuales.

### 5.2 Ejemplos literales en layouts

| Ruta:línea | Vinculación |
|---|---|
| `res/layout/APKTOOL_RENAMED_0x7f0e000b.xml:4` y `res/layout/lb.xml:4` | `ImageView` con `android:background="@drawable/APKTOOL_RENAMED_0x7f080055"` (shape separador de 1 dp) |
| `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml:10` | `TextView` con `android:background="@drawable/gp"`, `textColor=@color/0x7f0600ac`, `textSize=@dimen/0x7f0700a7` |
| `res/layout/f2.xml:4` | `ImageView` con `android:src="@drawable/APKTOOL_RENAMED_0x7f0800f2"` |
| `res/layout/APKTOOL_RENAMED_0x7f0e00b6.xml:5` | `ImageView` con `src=@drawable/0x7f080190`, `scaleType=fitStart` |
| `res/layout/APKTOOL_RENAMED_0x7f0e00c1.xml:4–6` | tres `ImageView` con `src=@drawable/0x7f0801a2` (shape) |
| `res/layout/lb_search_orb.xml:4` | `View` con `background=@drawable/0x7f0801a4` |
| `res/layout/lb_speech_orb.xml:4` | `View` con `background=@drawable/0x7f0801a6` |

### 5.3 Ejemplos literales en estilos

| `res/values/styles.xml` | Atributo → drawable |
|---|---|
| línea 436 | `android:windowBackground=@drawable/s0` |
| líneas 109, 255, 379 | `0x7f040221=@drawable/0x7f080045` (fondo EditText) |
| líneas 172, 258 | `0x7f0401b1=@drawable/0x7f080043` (ripple) |
| línea 207 | `0x7f040012=@drawable/0x7f080041` (fondo de action mode) |
| línea 210–215, 217 | `@drawable/0x7f080046`, `0x7f08004b`, `0x7f08004c`, `0x7f08004e`, `0x7f08004f`, `0x7f080050` (iconos de.ActionBar/ActionMode) |
| líneas 282, 406 | `0x7f04056d=@drawable/0x7f080053` / `0x7f080054` (fondo seleccionable) |
| línea 300, 424 | `0x7f0406b1=@drawable/0x7f08024c` / `@drawable/n0` |
| línea 596 | `0x7f0405e2=@drawable/dk` (vector) |
| líneas 611–620 | serie `@drawable/0x7f080048`, `0x7f08004a`, `0x7f08007e`, `0x7f080051`, `0x7f080052` (estilo `0x7f1400fa`) |
| línea 673 | `android:src=@drawable/0x7f080106` (estilo `0x7f14013d`) |
| línea 677 | `android:src=@drawable/hq` (estilo `0x7f14013e`) |
| línea 681 | `android:src=@drawable/0x7f0800f7` (estilo `0x7f14013f`) |
| líneas 1455, 1461 | `listChoiceIndicatorSingle=@drawable/0x7f080110`; `0x7f0402ee=@drawable/0x7f08010f` |
| líneas 1473, 2296, 2300 | `selectableItemBackground`/`itemBackground=@drawable/0x7f080240` |
| líneas 1710–1727 | estilo `0x7f140542` enlaza 16 drawables de la serie `0x7f080183`–`0x7f08019d` |
| líneas 2296, 2302 | `indeterminateDrawable=@drawable/go` |

### 5.4 Vinculación desde el manifiesto

```
<application android:banner="@mipmap/banner"
             android:icon="@mipmap/ic_launcher"
             android:roundIcon="@mipmap/ic_launcher_round"
             android:theme="@style/APKTOOL_RENAMED_0x7f1403eb" ...>
```
La activity principal usa un estilo con `windowBackground=@android:color/black`; los diálogos/popups heredan fondos transparentes. No hay `@mipmap` referenciado desde layouts ni estilos: solo desde el manifiesto.

---

## 6. Assets y otros contenedores

| Ruta | Tamaño | Contenido inferido |
|---|---:|---|
| `assets/assets.dat` | 1 792 629 bytes | blob de datos de la aplicación (posible música/imágenes de la UI de marca, **no inspeccionado**) |
| `assets/PublicSuffixDatabase.list` | 132 737 bytes | base de datos de sufijos públicos (OkHttp) |
| `assets/dexopt/baseline.prof` | 10 219 bytes | perfil de optimización ART |
| `assets/dexopt/baseline.profm` | 1 123 bytes | metadata del perfil |

| Carpeta | Archivos | Papel gráfico |
|---|---:|---|
| `res/anim/` | 23 | animaciones de ventana y de propiedades (detalle en `04-colores-y-estilos.md` §7) |
| `res/animator/` | 11 | animadores de estado para vectores |
| `res/interpolator/` | 10 | curvas, incl. los `pathInterpolator` embebidos en `anim/` |
| `res/transition/` | 5 | transiciones de escena |
| `res/xml/` | 15 | configuración, no gráficos |
| `res/raw/` | 4 | datos sin procesar, no inspeccionados |

---

## Límites y lagunas

1. **Sin ejecución**: no se capturó la pantalla real; la apariencia de los vectores, ripples y animated-vector en funcionamiento es inferida. Las únicas imágenes observadas directamente son los PNG citados en §4.2.
2. **Ofuscación**: 183 de 196 colores, la mayoría de estilos y casi todos los drawables conservan solo `APKTOOL_RENAMED_0x7f08xxxx`. La semántica de los iconos se infiere del tipo de XML, su tamaño y el atributo que lo consume; no se recuperaron nombres originales.
3. **Sin preview visual de los 231 XML**: no se renderizó ningún vector ni shape; las descripciones «check», «play», «foco» son inferidas de `pathData`, `objectAnimator` y contexto de estilo.
4. **PNG sin inspeccionar individualmente**: de los 28 mapas de bits y 7 mipmaps solo se abrieron `banner.png`, `ic_launcher.png` e `ic_launcher_round.png` (xhdpi); el resto solo se registró por ruta y tamaño de archivo.
5. **`assets/assets.dat` sin analizar**: 1.79 MB sin formato identificado; puede contener recursos gráficos adicionales.
6. **Colores de marca**: `#0288D1` y `#0D3F5A` se obtuvieron por muestreo de píxeles, no de un XML; el `0088d0` del `info.json` del bundle no aparece en `decoded/res/`. La pequeña diferencia de canal no se explica con la evidencia disponible.
7. **Densidades**: no existen carpetas `drawable-mdpi/`, `-hdpi/` ni `-xxhdpi/` con las mismas PNG; los productos escalan los vectoriales `anydpi` y las PNG `xhdpi`. No se verificó el comportamiento de escalado real.
8. **Recuentos**: los totales por tipo se derivan de la etiqueta raíz del XML; tres archivos de `drawable-anydpi/` son `<set>` sin tipo de dibujo propio y se contabilizan aparte.
