# TiviMate 5.3.3 — Colores, estilos, tipografía y dimensiones

**Target**: `ar.tvplayer.tv` 5.3.3 (versionCode 5332), bundle `.apkm` extraído y decodificado con apktool 3.0.1.
**Unidad**: T3 / S3 (`odd/tasks/tivimate-ui-spec.md`, línea 11).
**Fuente primaria**: árbol `decoded/`; todas las rutas de este documento son relativas a esa carpeta.
**Estado de ejecución**: el APK **no se ejecutó**. Todo es análisis estático de recursos. Donde se dice *INFERIDO* se explica el razonamiento; donde se dice *OBSERVADO* hay una línea o sección exacta de archivo detrás.

## Convenciones y alcance

- `APKTOOL_RENAMED_0x7fNNMMMM`: nombre de recurso ofuscado; el hexadecimal codifica `tipo/entry` (por ejemplo `0x7f060019` = color, `0x7f1403eb` = estilo). Los nombres cortos (`ra`, `hh`, `kb`, `mi`, `t2`, `divider`, …) sobrevivieron a la ofuscación.
- Formato de color XML: `#RRGGBB`, `#AARRGGBB`, `#ARGB` corto (3/4 dígitos) o `@android:color/...`, `@color/...`. Se transcribe **el valor literal del archivo**, sin normalizarlo.
- «Usos» = coincidencias literales de `@color/<id>` en `decoded/res/**/*.xml`, obtenidas con búsqueda recursiva. Un color puede además consumirse por atributo (`?attr`) y no aparecer en esa búsqueda.
- No se inventa ningún valor hexadecimal. El acento `0088d0` mencionado en `info.json` del bundle **no aparece en ningún archivo bajo `decoded/res/`** (búsqueda literal, sin distinción de mayúsculas): es dato del manifest del paquete, no un color declarado en recursos.

### Inventario cuantitativo (OBSERVADO)

| Recurso | Archivo | Entradas |
|---|---|---:|
| Colores | `res/values/colors.xml` (líneas 3–198) | 196 |
| Colores | `res/values-v28/colors.xml` (líneas 3–5) | 3 |
| Color state-list | `res/color/` (38 archivos `.xml`) | 38 |
| Estilos/temas | `res/values/styles.xml` (2374 líneas) | 451 |
| Estilos/temas | `res/values-v28/styles.xml` | 6 |
| Estilos/temas | `res/values-v26/styles.xml` | 7 |
| Estilos/temas | `res/values-v25/styles.xml` | 4 |
| Estilos/temas | `res/values-v24/styles.xml`, `res/values-watch/styles.xml` | 1 + 1 |
| Dimensiones | `res/values/dimens.xml` | 286 |
| Animaciones | `res/anim/` | 23 |
| Animadores de propiedad / interpoladores / transiciones | `res/animator/`, `res/interpolator/`, `res/transition/` | 11 / 10 / 5 |
| Fuentes | `res/font/` | 1 TTF (3316 bytes) |

---

## 1. Paleta completa — `res/values/colors.xml`

Las familias se agrupan por el valor cromático literal; la agrupación es **INFERIDA** del valor hexadecimal, el ID y el estilo que lo consume. Los valores y los usos son **OBSERVADOS**.

Abreviaturas de usos: `styles` = `res/values/styles.xml`; `styles-v28` = `res/values-v28/styles.xml`; `colors` = `res/values/colors.xml` (alias interno); `res/color/*` = selector(es) state-list; `res/drawable/*`, `res/drawable-anydpi/*`, `res/layout/*` = ruta exacta indicada.

### 1.1 Azules (Material Blue / teal frío)

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `APKTOOL_RENAMED_0x7f060019` | `#2196f3` | — | `res/values/colors.xml` (origen de `0x7f060052`, `0x7f060053`, `v8`, `0x7f060057`) |
| `APKTOOL_RENAMED_0x7f06002e` | `#90caf9` | — | `styles` (acento claro, tema azul) |
| `APKTOOL_RENAMED_0x7f06002f` | `#2196f3` | — | `styles` (acento, tema azul) |
| `APKTOOL_RENAMED_0x7f060030` | `#602196f3` | — | `styles` (mismo azul al 38 %) |
| `APKTOOL_RENAMED_0x7f060031` | `#1f415c` | — | `styles` (primario oscuro, tema azul) |
| `APKTOOL_RENAMED_0x7f060032` | `#142b3d` | — | `styles` (fondo, tema azul) |
| `APKTOOL_RENAMED_0x7f060033` | `#29577b` | — | `styles` (superficie, tema azul) |
| `APKTOOL_RENAMED_0x7f060052` | `@color/APKTOOL_RENAMED_0x7f060019` | alias de `#2196f3` | `res/drawable/APKTOOL_RENAMED_0x7f08009a.xml` |
| `APKTOOL_RENAMED_0x7f060053` | `@color/APKTOOL_RENAMED_0x7f060019` | alias de `#2196f3` | `res/drawable/APKTOOL_RENAMED_0x7f08009a.xml` |
| `v8` | `@color/APKTOOL_RENAMED_0x7f060019` | alias de `#2196f3` | `res/color/APKTOOL_RENAMED_0x7f060058.xml` |
| `APKTOOL_RENAMED_0x7f060057` | `@color/APKTOOL_RENAMED_0x7f060019` | alias de `#2196f3` | `res/color/APKTOOL_RENAMED_0x7f060058.xml` |
| `APKTOOL_RENAMED_0x7f060076` (v28) | `#ff51aaff` | — | `styles-v28` (`android:colorAccent`) |
| `APKTOOL_RENAMED_0x7f060100` | `#e0fafcfe` | — | `res/drawable-anydpi/APKTOOL_RENAMED_0x7f080092.xml`, `styles` |
| `APKTOOL_RENAMED_0x7f06001a` | `@color/APKTOOL_RENAMED_0x7f060379` | alias de `#ff80cbc4` | `styles` (acento claro del tema teal) |
| `APKTOOL_RENAMED_0x7f06001b` | `@color/APKTOOL_RENAMED_0x7f06037a` | alias de `#ff008577` | `styles` (acento del tema teal) |

### 1.2 Cian / turquesa (Material Cyan + Teal)

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `APKTOOL_RENAMED_0x7f060068` | `#80deea` | — | `styles` (acento claro, tema cian) |
| `APKTOOL_RENAMED_0x7f060069` | `#00bcd4` | — | `styles` (acento, tema cian) |
| `APKTOOL_RENAMED_0x7f06006a` | `#6000bcd4` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f06006b` | `#174247` | — | `styles` (primario oscuro, tema cian) |
| `APKTOOL_RENAMED_0x7f06006c` | `#0f2c2f` | — | `styles` (fondo, tema cian) |
| `oa` | `#1f585f` | — | `styles` (superficie, tema cian) |
| `APKTOOL_RENAMED_0x7f060379` | `#ff80cbc4` | — | `res/values/colors.xml` (vía `0x7f06001a`) |
| `APKTOOL_RENAMED_0x7f06037a` | `#ff008577` | — | `res/values/colors.xml` (vía `0x7f06001b`) |
| `APKTOOL_RENAMED_0x7f060491` | `#80cbc4` | — | `styles` (acento claro, tema teal) |
| `APKTOOL_RENAMED_0x7f060492` | `#009688` | — | `styles` (acento, tema teal) |
| `bo` | `#60009688` | — | `styles` (acento al 38 %, tema teal) |
| `APKTOOL_RENAMED_0x7f060494` | `#164440` | — | `styles` (primario oscuro, tema teal) |
| `APKTOOL_RENAMED_0x7f060495` | `#0e2d2a` | — | `styles` (fondo, tema teal) |
| `APKTOOL_RENAMED_0x7f060496` | `#1d5b55` | — | `styles` (superficie, tema teal) |

### 1.3 Verdes y lima (Material Green / Lime)

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `APKTOOL_RENAMED_0x7f0600b0` | `#a5d6a7` | — | `styles` (acento claro, tema verde) |
| `APKTOOL_RENAMED_0x7f0600b1` | `#4caf50` | — | `styles` (acento, tema verde) |
| `APKTOOL_RENAMED_0x7f0600b2` | `#604caf50` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f0600b3` | `#194c1b` | — | `styles` (primario oscuro) |
| `APKTOOL_RENAMED_0x7f0600b4` | `#103312` | — | `styles` (fondo) |
| `APKTOOL_RENAMED_0x7f0600b5` | `#216624` | — | `styles` (superficie) |
| `APKTOOL_RENAMED_0x7f060101` | `#e6ee9c` | — | `styles` (acento claro, tema lima) |
| `ls` | `#cddc39` | — | `styles` (acento, tema lima) |
| `APKTOOL_RENAMED_0x7f060103` | `#60cddc39` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f060104` | `#575c1f` | — | `styles` (primario oscuro, tema lima) |
| `uh` | `#3a3d14` | — | `styles` (fondo, tema lima) |
| `APKTOOL_RENAMED_0x7f060106` | `#747b29` | — | `styles` (superficie, tema lima) |
| `t2` | `#ff86c739` | — | `styles` (verde TiviMate, acento propio) |
| `i7` | `#fff59d` | — | `styles` (acento claro, tema amarillo) |
| `APKTOOL_RENAMED_0x7f06049b` | `#ffeb3b` | — | `styles` (acento, tema amarillo) |
| `APKTOOL_RENAMED_0x7f06049c` | `#60ffeb3b` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f06049d` | `#696223` | — | `styles` (primario oscuro, tema amarillo) |
| `ea` | `#464117` | — | `styles` (fondo, tema amarillo) |
| `bt` | `#8d822f` | — | `styles` (superficie, tema amarillo) |

### 1.4 Ámbar / naranja / coral

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `APKTOOL_RENAMED_0x7f06001c` | `#ffe082` | — | `styles` (acento claro, tema ámbar) |
| `APKTOOL_RENAMED_0x7f06001d` | `#ffc107` | — | `styles` (acento, tema ámbar) |
| `APKTOOL_RENAMED_0x7f06001e` | `#60ffc107` | — | `styles` (acento al 38 %) |
| `rm` | `#58491d` | — | `styles` (primario oscuro, tema ámbar) |
| `APKTOOL_RENAMED_0x7f060020` | `#3a3113` | — | `styles` (fondo, tema ámbar) |
| `APKTOOL_RENAMED_0x7f060021` | `#756226` | — | `styles` (superficie, tema ámbar) |
| `APKTOOL_RENAMED_0x7f0600a5` | `#ff7043` | — | `styles` (`0x7f04013e`, control highlight ámbar) |
| `APKTOOL_RENAMED_0x7f0600a6` | `#ff5722` | — | `styles` (`0x7f04013e`, tema claro) |
| `APKTOOL_RENAMED_0x7f060456` | `#ffcc80` | — | `styles` (acento claro, tema naranja) |
| `APKTOOL_RENAMED_0x7f060457` | `#ff9800` | — | `styles` (acento, tema naranja) |
| `APKTOOL_RENAMED_0x7f060458` | `#60ff9800` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f060459` | `#553e1c` | — | `styles` (primario oscuro, tema naranja) |
| `APKTOOL_RENAMED_0x7f06045a` | `#392912` | — | `styles` (fondo, tema naranja) |
| `APKTOOL_RENAMED_0x7f06045b` | `#725325` | — | `styles` (superficie, tema naranja) |

### 1.5 Rojos, rosas y magenta

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `rg` | `#ef9a9a` | — | `styles` (acento claro, tema rojo) |
| `jh` | `#f44336` | — | `styles` (acento, tema rojo) |
| `qr` | `#60f44336` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f060477` | `#6b2523` | — | `styles` (primario oscuro, tema rojo) |
| `APKTOOL_RENAMED_0x7f060478` | `#471817` | — | `styles` (fondo, tema rojo) |
| `tb` | `#8f312f` | — | `styles` (superficie, tema rojo) |
| `APKTOOL_RENAMED_0x7f0600fb` | `#ff4343` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f06045c` | `#f48fb1` | — | `styles` (acento claro, tema rosa) |
| `APKTOOL_RENAMED_0x7f06045d` | `#e91e63` | — | `styles` (acento, tema rosa) |
| `b` | `#60e91e63` | — | `styles` (acento al 38 %, tema rosa) |
| `APKTOOL_RENAMED_0x7f06045f` | `#642138` | — | `styles` (primario oscuro) |
| `APKTOOL_RENAMED_0x7f060460` | `#431625` | — | `styles` (fondo) |
| `APKTOOL_RENAMED_0x7f060461` | `#862d4a` | — | `styles` (superficie) |

### 1.6 Violeta / púrpura

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `m0` | `#ce93d8` | — | `styles` (acento claro, tema púrpura) |
| `APKTOOL_RENAMED_0x7f06046f` | `#9c27b0` | — | `styles` (acento, tema púrpura) |
| `APKTOOL_RENAMED_0x7f060470` | `#609c27b0` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f060471` | `#4e1d57` | — | `styles` (primario oscuro) |
| `APKTOOL_RENAMED_0x7f060472` | `#34133a` | — | `styles` (fondo) |
| `APKTOOL_RENAMED_0x7f060473` | `#692674` | — | `styles` (superficie) |
| `APKTOOL_RENAMED_0x7f0600be` | `#9fa8da` | — | `styles` (acento claro, tema índigo) |
| `APKTOOL_RENAMED_0x7f0600bf` | `#3f51b5` | — | `styles` (acento, tema índigo) |
| `APKTOOL_RENAMED_0x7f0600c0` | `#603f51b5` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f0600c1` | `#1f295f` | — | `styles` (primario oscuro, tema índigo) |
| `APKTOOL_RENAMED_0x7f0600c2` | `#151b3f` | — | `styles` (fondo, tema índigo) |
| `APKTOOL_RENAMED_0x7f0600c3` | `#2a377f` | — | `styles` (superficie, tema índigo) |

### 1.7 Marrones y tierras (Material Brown / altos neutros cálidos)

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `kb` | `#bcaaa4` | — | `styles` (acento claro, tema marrón) |
| `APKTOOL_RENAMED_0x7f060041` | `#795548` | — | `styles` (acento, tema marrón) |
| `APKTOOL_RENAMED_0x7f060042` | `#60795548` | — | `styles` (acento al 38 %) |
| `q8` | `#362923` | — | `styles` (primario oscuro) |
| `APKTOOL_RENAMED_0x7f060044` | `#201913` | — | `styles` (fondo) |
| `APKTOOL_RENAMED_0x7f060045` | `#4c3933` | — | `styles` (superficie) |
| `APKTOOL_RENAMED_0x7f06000e` | `#7fa87f` | — | `res/color/APKTOOL_RENAMED_0x7f06000d.xml` (estado por defecto) |

### 1.8 Grises, negros, blancos y transparencias

| ID de recurso | Valor exacto | Alias / nombre corto | Usos `@color/` encontrados |
|---|---|---|---|
| `APKTOOL_RENAMED_0x7f06000f` | `@android:color/black` | — | `res/color/APKTOOL_RENAMED_0x7f06000d.xml` (pressed) |
| `APKTOOL_RENAMED_0x7f060010` | `@android:color/black` | — | `res/color/APKTOOL_RENAMED_0x7f06000d.xml` (selected) |
| `APKTOOL_RENAMED_0x7f060025` | `@android:color/white` | — | `styles` (tema claro) |
| `APKTOOL_RENAMED_0x7f0600a3` | `#60ffffff` | — | **13 usos**: `res/color/` ×9 (`0x7f060419`, `0x7f06041a`, `0x7f06046d`, `0x7f060484`, `0x7f060486`–`0x7f06048a`, `fs`), `styles` (blanco 38 %) |
| `APKTOOL_RENAMED_0x7f060024` | `@color/APKTOOL_RENAMED_0x7f0603c9` | alias de `#ff424242` | `styles` (superficie gris oscura) |
| `APKTOOL_RENAMED_0x7f060028` | `#000000` | — | `styles` (tema negro) |
| `APKTOOL_RENAMED_0x7f060029` | `#000000` | — | `styles` (tema negro) |
| `ra` | `#60000000` | — | `styles` (negro 38 %, tema negro) |
| `APKTOOL_RENAMED_0x7f06002b` | `#131313` | — | `styles` (primario oscuro) |
| `APKTOOL_RENAMED_0x7f06002c` | `#060606` | — | `styles` (fondo) |
| `hh` | `#202020` | — | `styles` (superficie) |
| `APKTOOL_RENAMED_0x7f060034` | `#b0bec5` | — | `styles` (acento claro, tema blue-grey) |
| `APKTOOL_RENAMED_0x7f060035` | `#607d8b` | — | `styles` (acento, tema blue-grey) |
| `APKTOOL_RENAMED_0x7f060036` | `#60607d8b` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f060037` | `#2c333c` | — | `styles` (primario oscuro, tema blue-grey) |
| `APKTOOL_RENAMED_0x7f060038` | `#1c232c` | — | `styles` (fondo, tema blue-grey) |
| `APKTOOL_RENAMED_0x7f060039` | `#3c434c` | — | `styles` (superficie, tema blue-grey) |
| `APKTOOL_RENAMED_0x7f060046` | `#ff5a595b` | — | `styles` (`colorButtonNormal`, tema oscuro) |
| `APKTOOL_RENAMED_0x7f060047` | `#ffd6d7d7` | — | `styles` (`colorButtonNormal`, tema claro) |
| `APKTOOL_RENAMED_0x7f060051` | `#40cccccc` | — | `res/drawable/APKTOOL_RENAMED_0x7f08009a.xml` |
| `APKTOOL_RENAMED_0x7f060054` | `@android:color/white` | — | `res/layout/APKTOOL_RENAMED_0x7f0e0022.xml`, `styles` |
| `APKTOOL_RENAMED_0x7f060055` | `#e0e0e0` | — | `res/color/APKTOOL_RENAMED_0x7f060058.xml` (default) |
| `APKTOOL_RENAMED_0x7f06006e` | `#232629` | — | `styles` (primario oscuro, tema gris) |
| `APKTOOL_RENAMED_0x7f06006f` | `#131619` | — | `styles` (fondo, tema gris) |
| `APKTOOL_RENAMED_0x7f060070` | `#333639` | — | `styles` (superficie, tema gris) |
| `APKTOOL_RENAMED_0x7f060071` | `#262626` | — | `styles` (primario oscuro, tema gris neutro) |
| `APKTOOL_RENAMED_0x7f060072` | `#161616` | — | `styles` (fondo, tema gris neutro) |
| `APKTOOL_RENAMED_0x7f060073` | `#363636` | — | `styles` (superficie, tema gris neutro) |
| `APKTOOL_RENAMED_0x7f060075` | `#ff37474f` | — | `styles` (`android:colorPrimary` del tema `ck`) |
| `APKTOOL_RENAMED_0x7f060074` (v28) | `#ff1b1c1e` | — | `styles-v28` (`android:colorPrimary`) |
| `APKTOOL_RENAMED_0x7f060078` | `#263238` | — | `styles` (`android:windowBackground` de `ck`) |
| `divider` | `#10ffffff` | — | `res/drawable-anydpi/APKTOOL_RENAMED_0x7f08010f.xml` |
| `APKTOOL_RENAMED_0x7f0600a7` | `#98000000` | — | `res/layout/APKTOOL_RENAMED_0x7f0e003d.xml` |
| `APKTOOL_RENAMED_0x7f0600a8` | `#b3000000` | — | `res/layout/APKTOOL_RENAMED_0x7f0e003f.xml` |
| `APKTOOL_RENAMED_0x7f0600a9` | `#b0000000` | — | `res/layout/APKTOOL_RENAMED_0x7f0e003d.xml` |
| `APKTOOL_RENAMED_0x7f0600aa` | `#fff4f3f0` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600ab` | `#80808080` | — | `res/drawable/gp.xml` |
| `APKTOOL_RENAMED_0x7f0600ac` | `#ffffff` | — | `res/layout/APKTOOL_RENAMED_0x7f0e003e.xml`, `res/layout/APKTOOL_RENAMED_0x7f0e0040.xml`, `res/layout/f2.xml`, `styles` (8 referencias) |
| `APKTOOL_RENAMED_0x7f0600ad` | `#b3ffffff` | — | `res/layout/APKTOOL_RENAMED_0x7f0e0040.xml`, `styles` |
| `cl` | `@android:color/white` | — | `res/color/APKTOOL_RENAMED_0x7f060007.xml`, `styles` |
| `APKTOOL_RENAMED_0x7f0600af` | `@android:color/black` | — | `res/color/au.xml`, `styles` |
| `APKTOOL_RENAMED_0x7f0600b6` | `#eeeeee` | — | `styles` (acento claro, tema gris claro) |
| `APKTOOL_RENAMED_0x7f0600b7` | `#9e9e9e` | — | `styles` (acento, tema gris claro) |
| `APKTOOL_RENAMED_0x7f0600b8` | `#609e9e9e` | — | `styles` (acento al 38 %) |
| `APKTOOL_RENAMED_0x7f0600b9` | `#363636` | — | `styles` (primario oscuro, tema gris oscuro) |
| `APKTOOL_RENAMED_0x7f0600ba` | `#262626` | — | `styles` (fondo, tema gris oscuro) |
| `APKTOOL_RENAMED_0x7f0600bb` | `#464646` | — | `styles` (superficie, tema gris oscuro) |
| `APKTOOL_RENAMED_0x7f0600c4` | `#eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600c6` | `#ff263238` | — | `styles` (`0x7f0400c4`, borde de control) |
| `ms` | `#b3eeeeee` | — | `styles` |
| `o6` | `#ff37474f` | — | `styles` (fondo de barra, estilo `et`) |
| `APKTOOL_RENAMED_0x7f0600c9` | `#ffeeeeee` | — | `styles` |
| `ft` | `#ffffff` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600cb` | `#aaffffff` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600cc` | `#eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600ce` | `#eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600cf` | `#ff37474f` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600d0` | `#ff263238` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600d2` | `#ffffffff` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600d3` | `#b2eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600d4` | `#eeeeee` | — | `styles` (2 referencias) |
| `APKTOOL_RENAMED_0x7f0600d8` | `#80eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600da` | `#ff111111` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600db` | `#ff080808` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600dc` | `#fff1f1f1` | — | `styles` (2 referencias) |
| `APKTOOL_RENAMED_0x7f0600de` | `#ff384248` | — | `styles` (fondo de estilo `0x7f14054b`) |
| `APKTOOL_RENAMED_0x7f0600e5` | `#b2eeeeee` | — | `styles` |
| `APKTOOL_RENAMED_0x7f0600e8` | `#1affffff` | — | `styles`, `res/drawable/APKTOOL_RENAMED_0x7f080240.xml` (vía estilo) |
| `APKTOOL_RENAMED_0x7f0600e9` | `#ffeeeeee` | — | `res/drawable/APKTOOL_RENAMED_0x7f0801a2.xml` |
| `APKTOOL_RENAMED_0x7f0600ee` | `#eeeeee` | — | `res/color/APKTOOL_RENAMED_0x7f0600ed.xml`, `styles`, `styles-v28` (3 referencias) |
| `d2` | `#4deeeeee` | — | `res/color/APKTOOL_RENAMED_0x7f0600ed.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f0600f1` | `#b3eeeeee` | — | `res/color/k3.xml` |
| `APKTOOL_RENAMED_0x7f0600f2` | `#4deeeeee` | — | `res/color/k3.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f0600f3` | `#ff888888` | — | `res/layout/lb_search_bar.xml` |
| `APKTOOL_RENAMED_0x7f0600f4` | `#66222222` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600f5` | `#80eeeeee` | — | `res/layout/lb_search_bar.xml` |
| `APKTOOL_RENAMED_0x7f0600f6` | `#ff444444` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600f8` | `#cccccc` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600f9` | `#555555` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600fa` | `#eeeeee` | — | sin referencia `@color/` directa |
| `APKTOOL_RENAMED_0x7f0600ff` | `#000000` | — | `styles` |
| `APKTOOL_RENAMED_0x7f060374` | `#ffffff` | — | 8 referencias: `res/color/` ×3, `styles` |
| `APKTOOL_RENAMED_0x7f0603c5` | `#fff5f5f5` | — | `res/values/colors.xml` (vía `0x7f060468`) |
| `APKTOOL_RENAMED_0x7f0603c8` | `#ff757575` | — | `res/values/colors.xml` (vía `0x7f060466`) |
| `APKTOOL_RENAMED_0x7f0603c9` | `#ff424242` | — | `res/values/colors.xml` (vía `0x7f060024`) |
| `APKTOOL_RENAMED_0x7f0603cb` | `#ff212121` | — | `res/values/colors.xml` (vía `0x7f060467`) |
| `APKTOOL_RENAMED_0x7f060465` | `@android:color/black` | — | `styles` (`colorPrimaryDark`) |
| `APKTOOL_RENAMED_0x7f060466` | `@color/APKTOOL_RENAMED_0x7f0603c8` | alias de `#ff757575` | `styles` (`colorPrimaryDark`, tema claro) |
| `APKTOOL_RENAMED_0x7f060467` | `@color/APKTOOL_RENAMED_0x7f0603cb` | alias de `#ff212121` | `styles` (`colorPrimary`, tema oscuro) |
| `APKTOOL_RENAMED_0x7f060468` | `@color/APKTOOL_RENAMED_0x7f0603c5` | alias de `#fff5f5f5` | `styles` (`colorPrimary`, tema claro) |
| `APKTOOL_RENAMED_0x7f060469` | `#ffffffff` | — | `res/color/APKTOOL_RENAMED_0x7f06000b.xml` (default) |
| `APKTOOL_RENAMED_0x7f06046a` | `#de000000` | — | `res/color/APKTOOL_RENAMED_0x7f06000c.xml` (default) |
| `APKTOOL_RENAMED_0x7f06046b` | `#4dffffff` | — | `res/color/APKTOOL_RENAMED_0x7f06000b.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f06046c` | `#39000000` | — | `res/color/APKTOOL_RENAMED_0x7f06000c.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f06047a` | `#33ffffff` | — | `res/color/` ×4, `res/drawable-anydpi/APKTOOL_RENAMED_0x7f08023d.xml`, `styles` (6 referencias) |
| `APKTOOL_RENAMED_0x7f06047b` | `#1f000000` | — | `styles` (`colorControlHighlight`, tema claro) |
| `APKTOOL_RENAMED_0x7f06047c` | `#a0ffffff` | — | 8 referencias: `res/color/` ×4, `res/drawable-anydpi/0x7f08023d.xml`, `styles` |
| `mi` | `#c0000000` | — | `styles`, `res/color/APKTOOL_RENAMED_0x7f0604b7` (vía estilo) |
| `APKTOOL_RENAMED_0x7f06048b` | `#ff616161` | — | `res/color/APKTOOL_RENAMED_0x7f06048d.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f06048c` | `#ffbdbdbd` | — | `res/color/APKTOOL_RENAMED_0x7f06048e.xml` (disabled) |
| `APKTOOL_RENAMED_0x7f06048d` | `#ff616161` | — | `styles` (`0x7f04017c`, tema oscuro) |
| `APKTOOL_RENAMED_0x7f06048e` | `#ffbdbdbd` | — | `style ck`/`styles-v28` (`0x7f04017c`, texto secundario) |
| `APKTOOL_RENAMED_0x7f06048f` | `#ffbdbdbd` | — | `res/color/APKTOOL_RENAMED_0x7f06048d.xml` (default) |
| `APKTOOL_RENAMED_0x7f060490` | `#fff1f1f1` | — | `res/color/APKTOOL_RENAMED_0x7f06048e.xml` (default) |
| `APKTOOL_RENAMED_0x7f060497` | `#e6616161` | — | `res/drawable/n0.xml` |
| `APKTOOL_RENAMED_0x7f060498` | `#e6ffffff` | — | `res/drawable/APKTOOL_RENAMED_0x7f08024c.xml` |

> **Recuento de la tabla**: 196 entradas de `res/values/colors.xml` cubiertas, más 3 de `res/values-v28/colors.xml` (`0x7f060074`, `0x7f060076`, `o`) ya incluidas en las familias gris y azul. Los 8 colores con «sin referencia `@color/` directa» (`0x7f0600aa`, `0x7f0600f4`, `0x7f0600f6`, `0x7f0600f8`, `0x7f0600f9`, `0x7f0600fa`, `0x7f0600fb`) permanecen declarados pero sin uso literal local; **INFERIDO**: son residuos de librerías empaquetadas (Leanback/support) o recursos referenciados desde código Dex.

### 1.5bis Colores literales incrustados (no declarados en `colors.xml`)

OBSERVADO en lugares donde el valor se escribió directamente:

| Ubicación | Valor literal | Contexto |
|---|---|---|
| `res/color/APKTOOL_RENAMED_0x7f060452.xml` | `#99000000`, `#33ffffff` | selector activated/focused vs. default |
| `res/color/APKTOOL_RENAMED_0x7f060463.xml` | `#606060`, `#909090`, `#000000`, `#c0c0c0` | selector disabled / focused+checked / checked / default |
| `res/color/APKTOOL_RENAMED_0x7f060464.xml` | `#20ffffff`, `#30000000`, `#50ffffff` | selector disabled / focused / default |
| `res/color/APKTOOL_RENAMED_0x7f060482.xml`, `0x7f060483.xml` | `#33ffffff` | estado disabled |
| `res/values/styles.xml:1682–1690` | `@android:color/transparent`, `@android:color/black` | tema claro de bordes `0x7f1404b7` |
| `res/values/styles.xml` (estilo `0x7f14054c`) | `#263238` | fondo de barra |
| `res/values/styles.xml` (estilo `0x7f14054e`) | `#384248` | fondo de barra padre |
| `res/drawable/gp.xml` vía `@color/APKTOOL_RENAMED_0x7f0600ab` | `#80808080` | gris neutro |

---

## 2. Color state-list — `res/color/` (38 selectores)

Cada archivo es un `<selector>` de color: los ítems se evalúan en orden. Los estados y valores son **OBSERVADOS**; la semántica de preferencia es estándar de Android (**INFERIDA**).

| Archivo (`res/color/…`) | Estados en orden (condición → color/atributo) | Lectura inferida |
|---|---|---|
| `APKTOOL_RENAMED_0x7f060004.xml` | `enabled+checked` → `?android:colorControlActivated` (`alpha=0.26`); else → `?android:colorControlHighlight` | control marcado |
| `APKTOOL_RENAMED_0x7f060007.xml` | `enabled+pressed` → `@color/cl` (`@dimen/vp`=0.7); else → `@color/cl` (`0x7f0700cc`=0.5) | blanco presionado/normal |
| `APKTOOL_RENAMED_0x7f06000b.xml` | `enabled=false` → `#4dffffff`; else → `#ffffffff` | texto claro deshabilitado |
| `APKTOOL_RENAMED_0x7f06000c.xml` | `enabled=false` → `#39000000`; else → `#de000000` | texto oscuro deshabilitado |
| `APKTOOL_RENAMED_0x7f06000d.xml` | `pressed` → `@android:color/black`; `selected` → `@android:color/black`; else → `#7fa87f` | botón con estados pressed/selected |
| `APKTOOL_RENAMED_0x7f060013.xml` | `enabled=false` → `?0x7f04013d` + `?android:disabledAlpha`; `checked` → `?0x7f04013b`; else → `?0x7f04013d` | checked vs. secondary |
| `APKTOOL_RENAMED_0x7f060014.xml` | `enabled=false`; `focused`; `pressed`; `activated`; `selected`; `checked` → `?0x7f04013b`; else → `?0x7f04013d` | todos los estados activos |
| `APKTOOL_RENAMED_0x7f060015.xml` | `enabled=false` → secondary+disabledAlpha; `!focused+!pressed` → secondary; else → activated | foco/presión |
| `APKTOOL_RENAMED_0x7f060016.xml` | `enabled=false` → activated+disabledAlpha; else → activated | activado atenuado |
| `APKTOOL_RENAMED_0x7f060017.xml` | igual a `0x7f060015.xml` | duplicado |
| `APKTOOL_RENAMED_0x7f060018.xml` | `enabled=false` → `?android:colorForeground` α=0.1; `checked` → `?0x7f04013b` α=0.3; else → foreground α=0.3 | hover suave |
| `APKTOOL_RENAMED_0x7f060058.xml` | `pressed` → `#2196f3`; `focused` → `v8` (`#2196f3`); else → `#e0e0e0` | foco azul sobre gris |
| `APKTOOL_RENAMED_0x7f0600ed.xml` | `enabled=false` → `d2` (`#4deeeeee`); else → `#eeeeee` | blanco deshabilitado |
| `APKTOOL_RENAMED_0x7f0600fc.xml` | único → `@android:color/white` + `?android:disabledAlpha` | blanco atenuado |
| `APKTOOL_RENAMED_0x7f0600fd.xml` | `enabled=false` → foreground+disabledAlpha; `checked` → `?colorControlActivated`; else → foreground | checked |
| `APKTOOL_RENAMED_0x7f060419.xml` | `enabled=false` → `#60ffffff`; `focused+!activated` → `?mg`; else → `#ffffff` | foco con color de marca |
| `APKTOOL_RENAMED_0x7f06041a.xml` | `enabled=false`; `focused+!activated` → `?0x7f040147`; else → `#a0ffffff` | foco |
| `APKTOOL_RENAMED_0x7f06041b.xml` | `enabled=true` → `?lu`; else → `?0x7f040158` α=0.12 | primary vs. apagado |
| `APKTOOL_RENAMED_0x7f06041c.xml` | `pressed` → `?0x7f04014f` α=`0x7f070536` (0.48); `focused+hovered`/`focused` → α=0.48; `hovered` → α=0.16; else → α=`0x7f070533` (0.48) | ripple de foco (v28 cambia a 0.24/0.4) |
| `APKTOOL_RENAMED_0x7f060421.xml` | `enabled=true` → `?0x7f04014f`; else → `?0x7f040158` α=0.38 | enabled/disabled |
| `APKTOOL_RENAMED_0x7f060452.xml` | `activated`, `focused` → `#99000000`; else → `#33ffffff` | superposición oscura en foco |
| `APKTOOL_RENAMED_0x7f060463.xml` | `enabled=false` → `#606060`; `focused+!checked` → `#909090`; `focused+checked` → `#000000`; `checked` → `?0x7f040132`; else → `#c0c0c0` | checkbox tri-estado |
| `APKTOOL_RENAMED_0x7f060464.xml` | `enabled=false` → `#20ffffff`; `focused` → `#30000000`; `checked` → `?0x7f040132` α=0.3; else → `#50ffffff` | botón claro |
| `APKTOOL_RENAMED_0x7f06046d.xml` | `enabled=false` → `#60ffffff`; `activated`, `focused` → `?0x7f040147`; else → `#a0ffffff` | foco |
| `APKTOOL_RENAMED_0x7f060482.xml` | `enabled=false` → `#33ffffff`; `focused` → `?0x7f040141`; else → `@android:color/white` | foco |
| `APKTOOL_RENAMED_0x7f060483.xml` | `enabled=false` → `#33ffffff`; `focused` → `?0x7f040142`; else → `?0x7f040132` | foco con acento |
| `APKTOOL_RENAMED_0x7f060484.xml` | `enabled=false` → `#60ffffff`; `activated`, `focused` → `?mg`; else → `#ffffff` | texto primario con foco |
| `APKTOOL_RENAMED_0x7f060486.xml` | `enabled=false`; `activated`, `focused` → `?0x7f040145`; else → `?0x7f040131` | claro |
| `APKTOOL_RENAMED_0x7f060487.xml` | `enabled=false`; `activated`, `focused` → `?0x7f040146`; else → `#60ffffff` | claro |
| `APKTOOL_RENAMED_0x7f060488.xml` | `enabled=false` → `#60ffffff`; `selected` → `?mg`; else → `#ffffff` | selección |
| `APKTOOL_RENAMED_0x7f060489.xml` | igual a `0x7f06046d.xml` | duplicado |
| `APKTOOL_RENAMED_0x7f06048a.xml` | `enabled=false`; `activated`, `focused` → `?0x7f040148`; else → `#a0ffffff` | variante de foco |
| `APKTOOL_RENAMED_0x7f06048d.xml` | `enabled=false` → `#ff616161`; else → `#ffbdbdbd` | texto secundario oscuro |
| `APKTOOL_RENAMED_0x7f06048e.xml` | `enabled=false` → `#ffbdbdbd`; else → `#fff1f1f1` | texto secundario claro |
| `APKTOOL_RENAMED_0x7f060499.xml` | único → `?0x7f040134` α=0.5 | fondo semitransparente |
| `au.xml` | `enabled+pressed` → `@android:color/black` α=`@dimen/s9` (0.54); else → black α=`0x7f0700cd` (0.38) | hint oscuro |
| `fs.xml` | `enabled=false` → `#60ffffff`; `activated`, `focused` → `?0x7f040144`; else → `?0x7f040131` | variante de foco |
| `k3.xml` | `enabled=false` → `#4deeeeee`; else → `#b3eeeeee` | texto secundario gris |

**Bets temáticas observadas**: los selectores `0x7f060419`, `0x7f06041a`, `0x7f06046d`, `0x7f060484`–`0x7f06048a`, `fs` comparten la tríada `disabled → #60ffffff` / `focused|activated → ?attr` / `default → #ffffff|#a0ffffff`. Es un patrón de foco para Android TV: **INFERIDO** que el estado `focused` (mando a distancia) es el equivalente visual de `pressed` en móvil. Los selectores `0x7f06041c` y `0x7f060421` usan alfas de dimens (`0.48/0.16/0.38`), con sobrecarga en `res/values-v28/dimens.xml` (`0.24/0.4`), evidencia de ajuste de contraste para API ≥ 28.

---

## 3. Temas de color (variantes de acento y fondo) — `res/values/styles.xml`

Hay tres bloques claramente diferenciados (OBSERVADO, líneas 1494–1693):

1. **Acentos** (`0x7f040131` claro, `0x7f040132` principal, `0x7f040171` translúcido 38 %): 17 estilos.
2. **Fondos** (`0x7f040133` superficie, `0x7f040134` ventana, `0x7f040136` intermedio): 17 estilos.
3. **Texto/bordes** (`0x7f1404b6` claro, `0x7f1404b7` oscuro): 2 estilos con `?mg`, `?0x7f040140`–`0x7f040148`.

| Estilo | Línea | Familia | `0x7f040131` / `0x7f040133` | `0x7f040132` / `0x7f040134` | `0x7f040171` / `0x7f040136` |
|---|---:|---|---|---|---|
| `APKTOOL_RENAMED_0x7f140493` | 1494 | ámbar | `#ffe082` | `#ffc107` | `#60ffc107` |
| `APKTOOL_RENAMED_0x7f140494` | 1499 | negro | `#000000` | `#000000` | `#60000000` |
| `APKTOOL_RENAMED_0x7f140495` | 1504 | azul | `#90caf9` | `#2196f3` | `#602196f3` |
| `APKTOOL_RENAMED_0x7f140496` | 1509 | blue-grey | `#b0bec5` | `#607d8b` | `#60607d8b` |
| `APKTOOL_RENAMED_0x7f140497` | 1514 | marrón | `kb` `#bcaaa4` | `#795548` | `#60795548` |
| `APKTOOL_RENAMED_0x7f140498` | 1519 | cian | `#80deea` | `#00bcd4` | `#6000bcd4` |
| `APKTOOL_RENAMED_0x7f140499` | 1524 | verde | `#a5d6a7` | `#4caf50` | `#604caf50` |
| `APKTOOL_RENAMED_0x7f14049a` | 1529 | gris claro | `#eeeeee` | `#9e9e9e` | `#609e9e9e` |
| `APKTOOL_RENAMED_0x7f14049b` | 1534 | índigo | `#9fa8da` | `#3f51b5` | `#603f51b5` |
| `APKTOOL_RENAMED_0x7f14049c` | 1539 | lima | `#e6ee9c` | `ls` `#cddc39` | `#60cddc39` |
| `APKTOOL_RENAMED_0x7f14049d` | 1544 | naranja | `#ffcc80` | `#ff9800` | `#60ff9800` |
| `APKTOOL_RENAMED_0x7f14049e` | 1549 | rosa | `#f48fb1` | `#e91e63` | `b` `#60e91e63` |
| `APKTOOL_RENAMED_0x7f14049f` | 1554 | púrpura | `m0` `#ce93d8` | `#9c27b0` | `#609c27b0` |
| `APKTOOL_RENAMED_0x7f1404a0` | 1559 | rojo | `rg` `#ef9a9a` | `jh` `#f44336` | `qr` `#60f44336` |
| `APKTOOL_RENAMED_0x7f1404a1` | 1564 | teal | `#80cbc4` | `#009688` | `bo` `#60009688` |
| `APKTOOL_RENAMED_0x7f1404a2` | 1569 | amarillo | `i7` `#fff59d` | `#ffeb3b` | `#60ffeb3b` |
| `APKTOOL_RENAMED_0x7f1404a3` | 1574 | ámbar (fondo) | `rm` `#58491d` | `#3a3113` | `#756226` |
| `APKTOOL_RENAMED_0x7f1404a4` | 1579 | negro (fondo) | `#131313` | `#060606` | `hh` `#202020` |
| `APKTOOL_RENAMED_0x7f1404a5` | 1584 | azul (fondo) | `#1f415c` | `#142b3d` | `#29577b` |
| `APKTOOL_RENAMED_0x7f1404a6` | 1589 | blue-grey (fondo) | `#2c333c` | `#1c232c` | `#3c434c` |
| `APKTOOL_RENAMED_0x7f1404a7` | 1594 | marrón (fondo) | `q8` `#362923` | `#201913` | `#4c3933` |
| `APKTOOL_RENAMED_0x7f1404a8` | 1599 | cian (fondo) | `#174247` | `#0f2c2f` | `oa` `#1f585f` |
| `APKTOOL_RENAMED_0x7f1404a9` | 1604 | gris (fondo) | `#232629` | `#131619` | `#333639` |
| `ik` | 1609 | gris neutro (fondo) | `#262626` | `#161616` | `#363636` |
| `jd` | 1614 | verde (fondo) | `#194c1b` | `#103312` | `#216624` |
| `APKTOOL_RENAMED_0x7f1404ac` | 1619 | gris oscuro (fondo) | `#363636` | `#262626` | `#464646` |
| `APKTOOL_RENAMED_0x7f1404ad` | 1624 | índigo (fondo) | `#1f295f` | `#151b3f` | `#2a377f` |
| `APKTOOL_RENAMED_0x7f1404ae` | 1629 | lima (fondo) | `#575c1f` | `uh` `#3a3d14` | `#747b29` |
| `APKTOOL_RENAMED_0x7f1404af` | 1634 | naranja (fondo) | `#553e1c` | `#392912` | `#725325` |
| `APKTOOL_RENAMED_0x7f1404b0` | 1639 | rosa (fondo) | `#642138` | `#431625` | `#862d4a` |
| `APKTOOL_RENAMED_0x7f1404b1` | 1644 | púrpura (fondo) | `#4e1d57` | `#34133a` | `#692674` |
| `APKTOOL_RENAMED_0x7f1404b2` | 1649 | rojo (fondo) | `#6b2523` | `#471817` | `tb` `#8f312f` |
| `APKTOOL_RENAMED_0x7f1404b3` | 1654 | teal (fondo) | `#164440` | `#0e2d2a` | `#1d5b55` |
| `nd` | 1659 | amarillo (fondo) | `#696223` | `ea` `#464117` | `bt` `#8d822f` |

> **INFERIDO**: son las «bets temáticas» — 17 esquemas de acento que TiviMate ofrece en Apariencia, cada uno con tripleta claro/principal/translúcido para acento y otra para fondo. El emparejamiento acento↔fondo por índice es inferido de la posición y de la repetición de la misma familia cromática; el código que aplica la combinación no fue descompilado en esta unidad.

### 3.1 Temas claros vs. oscuros (`res/values/styles.xml`)

| Estilo | Líneas | Propósito observado |
|---|---:|---|
| `APKTOOL_RENAMED_0x7f1404b6` | 1668–1680 | claro: `0x7f040140/141` = `@android:color/white`, `mg` = `#ffffff`, `0x7f040144/145` = `?acento claro`, `0x7f040146` = `#60ffffff`, `0x7f040147/148` = `#a0ffffff` |
| `APKTOOL_RENAMED_0x7f1404b7` | 1681–1693 | oscuro: transparente/negro, `mg` = black, `0x7f040144` = `mi` `#c0000000`, `0x7f040147` = `mi`, `0x7f040161/162` = `0x7f060463`/`0x7f060464` (selectores de casilla) |
| `ck` | ≈1270 | tema base: `textColorPrimary`=`#eeeeee`, `textColorSecondary`=`k3`, `windowBackground`=`#263238`, `colorPrimary`=`#ff37474f`, `listPreferredItemPaddingStart/End`=`@dimen/t9`/`0x7f0701ae` |
| `ck` (v28) | `res/values-v28/styles.xml` | `windowBackground`=`o` `#ff202124`, `colorPrimary`=`#ff1b1c1e`, `colorAccent`=`#ff51aaff`, añade `checkboxStyle`/`seekBarStyle`/`radioButtonStyle` y `titleTextColor` |
| `APKTOOL_RENAMED_0x7f140192` | ≈1190 | `Theme.Material.NoActionBar` con `textColorHintInverse`=`@color/au`, `textColorHint`=`@color/0x7f060007` (selectores de hint) |
| `APKTOOL_RENAMED_0x7f140193` | ≈1197 | `Theme.Material.Light.NoActionBar`, invierte los dos hints |
| `APKTOOL_RENAMED_0x7f14018f` | ≈1174 | puente de atributos: `colorControlNormal/Activated/ButtonNormal/Highlight`, `colorPrimary`, `colorPrimaryDark`, `colorAccent` |

---

## 4. Jerarquía de estilos y temas del manifiesto

`AndroidManifest.xml` asigna estos temas (OBSERVADO):

| Componente | Tema asignado | Definición y items relevantes |
|---|---|---|
| `<application>` | `@style/APKTOOL_RENAMED_0x7f1403eb` | `styles.xml:1444–1451`. Padre `0x7f140324` → `0x7f14032e`. `windowBackground=?0x7f040134`, `windowFullscreen=true`, `0x7f040130=?0x7f040132` (acento), `lu=?0x7f040133` (primario), `0x7f040505=@style/0x7f140700` (popup), `0x7f040512=@style/0x7f1403ef` (lista) |
| `ar.tvplayer.tv.ui.MainActivity` | `@style/APKTOOL_RENAMED_0x7f1403f0` | `styles.xml:1484–1486`. Hijo de `0x7f1403eb`; **fuerza `android:windowBackground=@android:color/black`**. Actividad `landscape`, `singleTop`, PiP |
| `ReminderPopupActivity`, `RestoreBackupActivity`, `UpdateAppActivity`, `WebViewActivity`, `TermsOfUseActivity` | `@style/APKTOOL_RENAMED_0x7f1403f1` | `styles.xml:1487–1490`. Hijo de `0x7f1403eb`; `windowBackground=@android:color/transparent`, `windowIsTranslucent=true` |
| 16 activities de ajustes/wizard/filepicker (`SelectBackupActivity`, `PlaylistWizardActivity`, `PlaylistNameActivity`, `DeletePlaylistActivity`, `TvGuideUrlActivity`, `TvGuideSourceNameActivity`, `DeleteTvGuideSourceActivity`, `LogosFolderActivity`, `RecordingsFolderActivity`, `ResetPositionsActivity`, `ResetWatchTimeActivity`, `CreateChannelGroupActivity`, `CopyChannelsActivity`, `UnlockPremiumActivity`, `FilePickerActivity`, `SmbActivity`) | `@style/APKTOOL_RENAMED_0x7f1403ec` | `styles.xml:1452–1464`. Padre `0x7f140328` → `0x7f14032b`; `windowIsTranslucent=true`, `windowFullscreen=true`, `listChoiceIndicatorSingle=@drawable/0x7f080110`, `0x7f0402ee=@drawable/0x7f08010f` (divisor), `0x7f0402ed=?0x7f040134`, `0x7f0402fa=?0x7f040133` |
| `ParseLoginActivity` | `@style/APKTOOL_RENAMED_0x7f1403ee` | `styles.xml:1466–1468`. Padre `vi` → `0x7f140316` → `0x7f14004c` → `0x7f1400b7` → `v9` → `0x7f1400aa`; `windowIsTranslucent=true`, `windowSoftInputMode=adjustResize` |
| `RestartProcessActivity` | `@style/APKTOOL_RENAMED_0x7f140188` | `styles.xml:~1170`. `Theme.NoTitleBar`, `windowBackground=@android:color/black`, `windowAnimationStyle=@android:style/Animation`, `windowFullscreen=true` |
| Billing/Google API | `@android:style/Theme.Translucent.NoTitleBar` | tema del sistema |

### 4.1 Animaciones de ventana

| Estilo | Línea | Padre | `windowEnterAnimation` | `windowExitAnimation` |
|---|---:|---|---|---|
| `rc` | 8–11 | `@android:style/Animation` | `@anim/APKTOOL_RENAMED_0x7f01001c` (alpha 0→1, duration `0x7f0c0004`=150 ms) | `@anim/APKTOOL_RENAMED_0x7f01001d` (alpha 1→0, 150 ms) |
| `APKTOOL_RENAMED_0x7f14000c` | 12–15 | `@android:style/Animation` | `@anim/sl` (alpha+scale 0.95→1) | `@anim/APKTOOL_RENAMED_0x7f010031` (alpha+scale 1→0.95) |
| `APKTOOL_RENAMED_0x7f14000f` | 25–28 | `@android:style/Animation` | `@anim/APKTOOL_RENAMED_0x7f010003` (alpha 0→1, 150 ms) | `@anim/APKTOOL_RENAMED_0x7f010004` (alpha 1→0, 150 ms) |
| `APKTOOL_RENAMED_0x7f140010` | 29–32 | `@android:style/Animation` | `@anim/APKTOOL_RENAMED_0x7f010002` (scale 0.9→1 + alpha, 220/150 ms) | `@anim/du` (scale 1→0.9 + alpha) |
| `u4` | 7 | `@style/APKTOOL_RENAMED_0x7f140011` | (hereda) | (hereda) |
| `APKTOOL_RENAMED_0x7f140011` | 33–36 | `@android:style/Animation` | `@anim/APKTOOL_RENAMED_0x7f01000a` (alpha 0→1, 150 ms) | `@anim/APKTOOL_RENAMED_0x7f01000b` (alpha 1→0, 150 ms) |
| `APKTOOL_RENAMED_0x7f1400c6` (diálogos flotantes) | 434–458 | `0x7f140081` → `0x7f14018f` | `windowAnimationStyle=@style/0x7f140002` → `@anim/0x7f010003` | `@anim/0x7f010004` |

Otros estilos de ventana OBSERVADOS: `windowElevation=@dimen/0x7f07002f` (16 dp) en `0x7f1400b2`; `windowMinWidthMajor=65 %`, `Minor=95 %` (`0x7f140086`); `windowCloseOnTouchOutside=true`, `backgroundDimEnabled=true`, `windowSoftInputMode=adjustPan` (`0x7f1400c6`); `dialogCornerRadius` en `values-v28/styles.xml` para `l2` y `0x7f1400c1`.

### 4.2 Diálogos y preferencias

| Estilo | Línea | Define |
|---|---:|---|
| `APKTOOL_RENAMED_0x7f140151` | ≈980 | base de `Preference`: `android:layout=@layout/0x7f0e00d7` |
| `APKTOOL_RENAMED_0x7f140154` / `0x7f140155` | ≈995–1000 | `positiveButtonText=@android:string/ok`, `negativeButtonText=@android:string/cancel`; `dialogLayout=@layout/0x7f0e012c` |
| `m`, `APKTOOL_RENAMED_0x7f14019c`–`0x7f1401ad` | ≈1010–1080 | segunda familia de preferencias con `widgetLayout` para Switch/CheckBox/@layout/ga, `textAppearance=?o7`, `textColor=?0x7f04050b` |
| `APKTOOL_RENAMED_0x7f140188` | ≈1170 | tema de reinicio fullscreen negro |
| `APKTOOL_RENAMED_0x7f140700` | ≈2290 | popup estilo TiviMate: `textColor=@color/0x7f060488`, `itemBackground=@drawable/0x7f080240`, `popupBackground=@drawable/0x7f080091`, `popupAnimationStyle=@style/0x7f14000c`, `popupElevation=8 dp` |
| `APKTOOL_RENAMED_0x7f1403ef` | 1469–1483 | tema de lista usado por `0x7f040512`: `textColorPrimary=#a0ffffff`, `textColorSecondary=#a0ffffff`, `windowBackground=?0x7f040133`, `selectableItemBackground=@drawable/0x7f080240`, `colorPrimary=?0x7f040133`, `colorAccent=?0x7f040132` |

### 4.3 Herencia de tema recomendada (INFERIDA)

```
@android:style/Theme.Material.NoActionBar (0x7f140192 / Light: 0x7f140193)
        └─ 0x7f140189 / 0x7f14018a
             └─ ... 0x7f14004c → 0x7f140316 → vi → 0x7f1403ee (ParseLogin)
@android:style/Widget (0x7f14000d)
        └─ 0x7f14000e → 0x7f140001 (estilo de widget)
0x7f140324 → 0x7f1403eb (application)
        ├─ 0x7f1403ed
        ├─ 0x7f1403f0 (MainActivity: fondo negro)
        └─ 0x7f1403f1 (popups translúcidos)
0x7f140328 → 0x7f1403ec (activities de ajustes, translúcidas)
0x7f1400aa / 0x7f1400ac (temas puente AppCompat)
        ├─ v9 / hi → 0x7f1400b7 / 0x7f1400b8
        └─ 0x7f140081 → 0x7f1400c6 (diálogo flotante) → 0x7f1400b2
0x7f14018f (puente de colores)
        └─ 0x7f140081 → ... → 0x7f1400c2 / 0x7f1400c4 (temas de lista base)
```

---

## 5. Tipografía

### 5.1 Fuente empaquetada

- `res/font/APKTOOL_RENAMED_0x7f090000.ttf` — **único** archivo TTF (3316 bytes). Es una fuente de iconos/vectorial empaquetada; **INFERIDO** por su tamaño extremadamente pequeño en comparación con una fuente de texto completa. No se decodificó su tabla de glifos en T3.

### 5.2 `android:fontFamily` declarado en `res/values/styles.xml` (OBSERVADO)

| Valor | Apariciones | Uso inferido |
|---|---:|---|
| `sans-serif` | 14 | cuerpo por defecto |
| `sans-serif-condensed` | 8 | etiquetas compactas / columnas estrechas de EPG |
| `sans-serif-medium` | 3 | énfasis, encabezados de lista |
| `sans-serif-light` | 3 | textos secundarios |
| `sans-serif-regular` | 4 | cuerpo alterno (equivalente a `sans-serif`) |

Ejemplo exacto (`styles.xml:61–65`, estilo `0x7f140040`): `android:textSize=@dimen/mc` (14 sp), `android:textColor=?android:textColorSecondary`, `android:fontFamily=sans-serif-medium`.

### 5.3 `android:textSize` (OBSERVADO; frecuencias en `res/values/styles.xml`)

| Valor | Veces | Valor resuelto (`res/values/dimens.xml`) |
|---|---:|---|
| `18.0sp` | 6 | literal |
| `14.0sp` | 4 | literal |
| `@dimen/k` | 3 | `14.0sp` |
| `@dimen/0x7f0701ab` | 2 | `20.0sp` |
| `@dimen/0x7f070051` | 2 | `14.0sp` |
| `@dimen/0x7f0700ac` | 2 | `9.0dp` |
| `@dimen/mc` | 1 | `14.0sp` |
| `@dimen/s` | 1 | `16.0sp` |
| `@dimen/l5`, `@dimen/m8`, `@dimen/0x7f0700e6`, `@dimen/0x7f0700f9`, `@dimen/0x7f0700ff`, `@dimen/0x7f0700db`, `@dimen/0x7f07010e`, `@dimen/0x7f07010f`, `@dimen/0x7f070109`, `@dimen/0x7f070115`, `@dimen/0x7f070139`, `@dimen/0x7f070140`, `@dimen/0x7f07014c`, `@dimen/0x7f07017a`, `@dimen/0x7f0701a6`, `@dimen/0x7f0701c9`, `@dimen/0x7f070104` | 1 c/u | `12`, `14`, `14`, `14`, `16`, `12`, `14`, `16`, `22`, `34`, `16`, `12`, `14`, `12`, `12`, `12`, `18`, `44` sp respectivamente |
| `9.0sp`, `16.0sp`, `20.0sp`, `24.0sp`, `36.0sp` | 1 c/u | literales |

> **INFERIDO**: escala tipográfica efectiva de 9–44 sp; los valores de 22–44 sp corresponden a títulos de EPG/carteles en pantalla de TV, mientras que 9–16 sp se usan en metadatos y botones. `textAppearance` se resuelve casi siempre contra estilos `@style/0x7f1402xx` que heredan `TextAppearance.Material.*` (líneas 48–70 de `styles.xml`).

### 5.4 `android:textColor` (OBSERVADO, muestra representativa)

| Estilo | Valor | Resolución |
|---|---|---|
| `0x7f140040` (línea 63) | `?android:textColorSecondary` | tema |
| `0x7f140147` / `ht` (≈710) | `@color/0x7f0600ac` | `#ffffff` |
| `0x7f14014e` / `0x7f140150` (≈745–755) | `@color/0x7f0600ad` | `#b3ffffff` |
| `0x7f14014f` (≈750) | `@color/0x7f0600ac` | `#ffffff` |
| `0x7f140185` (≈1100) | `@color/0x7f060054` | `@android:color/white` |
| `0x7f140187` (≈1107) | `@color/0x7f060058` | selector `#2196f3`/`#e0e0e0` |
| `0x7f14054d` (≈1820) | `?0x7f04050b` | atributo de lista |
| `0x7f140695` (≈2220) | `@color/0x7f060421` | selector enabled/disabled |
| `0x7f140700` (≈2290) | `@color/0x7f060488` | selector blanco con `selected` |
| `0x7f140705` | `@android:color/black` | negro sobre fondo `@drawable/0x7f080092` |
| `0x7f140706` | `?0x7f040133` | atributo de acento |
| `0x7f140707` | `@color/0x7f06048a` | selector de foco |
| `0x7f14070a`, `0x7f14070b`, `0x7f14070d` | `@color/0x7f060484` | selector de foco |

---

## 6. Dimensiones

### 6.1 Base `res/values/dimens.xml` (286 entradas)

Se listan las de mayor impacto visual; todas las demás están en el archivo citado.

| ID | Valor | Rol inferido |
|---|---|---|
| `ni` | `16.0dp` | espaciado base (sw600dp → 24 dp) |
| `0x7f070001` | `72.0dp` | altura mínima de fila/lista (sw600dp → 80 dp) |
| `0x7f070002` | `56.0dp` | altura de barra de acciones (land → 48, sw600dp → 64) |
| `0x7f070003` / `0x7f070004` | `0.0dp` | padding lateral base (sw600dp → 8 dp) |
| `0x7f070005` | `4.0dp` | separador mínimo |
| `0x7f070010` / `0x7f070011` | `48.0dp` | altura de botón (h720dp → 54 dp) |
| `0x7f070016` | `720.0dp` | ancho de referencia de TV (large → 440, sw600dp → 580) |
| `0x7f070017` | `320.0dp` | ancho de panel lateral (large → 440, sw600dp → 580) |
| `0x7f070022` | `65.0%` |ancho de diálogo (large 55 %, xlarge 45 %) |
| `0x7f070023` | `95.00001%` | altura de diálogo (large 79.99 %, xlarge 72 %) |
| `0x7f070024` | `24.0dp` | padding horizontal de diálogo |
| `0x7f070029`, `0x7f07002f`, `js`, `kf`, `at`, `t9` | `32/16/48/24/24/24 dp` | elevación y márgenes |
| `0x7f070031` | `64.0dp` | altura de lista preferida |
| `0x7f070034` | `296.0dp` | ancho de columna de preferencias |
| `mc`, `0x7f070051`, `0x7f0700a7`, `g9`, `k`, `m8`, `s`, `0x7f0700ff`, `0x7f0701a6`, `0x7f0701c9` | `14.0sp` | tamaño de texto estándar |
| `0x7f0700c9`, `0x7f0700cc`, `0x7f0700cd`, `vp`, `s9`, `0x7f070533`–`0x7f070536`, `0x7f070141`–`0x7f07014f`, `0x7f070158`–`0x7f07015b`, `0x7f070472` | `0.26`, `0.5`, `0.38`, `0.7`, `0.54`, `0.48/0.16`, `0.5/0.25/1.0`, `0.714/1.192/0.45/2`, `0.9` | **alfas y factores**, no distancias: declarados como `<dimen>` sin unidad |
| `0x7f070104` | `44.0sp` | título grande |
| `0x7f070114` / `0x7f070115` | `28/34.0sp` | encabezados |
| `0x7f0701c4` | `600.0dp` | ancho máximo de tarjeta |
| `0x7f0701d4` | `360.0dp` | ancho de panel |
| `0x7f0704db` | `320.0dp` | `maxWidth` de texto multilínea |
| `0x7f0705a1` | `560.0dp` | ancho de diálogo grande |
| `lo` | `-1.0dp` | margen negativo |
| `0x7f07015e` | `-100.0dp` | desplazamiento horizontal |
| `0x7f070473` | `1400.0` | factor/adimensional |

### 6.2 Variantes por configuración (OBSERVADO)

| Archivo | Entradas | Cambios |
|---|---|---|
| `res/values-sw600dp/dimens.xml` | 6 | `ni` 16→24 dp; `0x7f070001` 72→80; `0x7f070002` 56→64; `0x7f070003/4` 0→8; `0x7f070017` 320→580 |
| `res/values-large/dimens.xml` | 3 | `0x7f070017` →440 dp; `0x7f070022` →55 %; `0x7f070023` →79.99 % |
| `res/values-xlarge/dimens.xml` | 2 | `0x7f070022` →45 %, `0x7f070023` →72 % |
| `res/values-land/dimens.xml` | 1 | `0x7f070002` 56→48 dp |
| `res/values-h720dp/dimens.xml` | 1 | `0x7f070010` 48→54 dp |
| `res/values-v28/dimens.xml` | 4 | alfas de foco `0x7f070533` 0.48→0.24; `0x7f070534` 0.48→0.4; `0x7f070535` 0.48→0.4; `0x7f070536` 0.48→0.24 |

**INFERIDO**: la escala responde a pantallas de TV (sw600dp / large / xlarge / land) y la variante v28 corrige contraste de estados de foco. No hay `values-sw360dp/dimens.xml` con valores nuevos (el directorio solo contiene `styles.xml`).

---

## 7. Animaciones

### 7.1 `res/anim/` — 23 archivos

| Archivo | Tipo | Parámetros observados |
|---|---|---|
| `APKTOOL_RENAMED_0x7f010002.xml` | `<set>` scale+alpha | escala 0.9→1, pivot 50 %/100 %, α 0→1, interpolador `decelerate`, 220/150 ms |
| `APKTOOL_RENAMED_0x7f010003.xml` | `<set>` alpha | α 0→1, 150 ms |
| `APKTOOL_RENAMED_0x7f010004.xml` | `<set>` alpha | α 1→0, 150 ms |
| `APKTOOL_RENAMED_0x7f01000a.xml` | `<alpha>` | α 0→1, `decelerate_quad`, 150 ms |
| `APKTOOL_RENAMED_0x7f01000b.xml` | `<alpha>` | α 1→0, `accelerate_quad`, 150 ms |
| `APKTOOL_RENAMED_0x7f01000c.xml` | `<set>` objectAnimator | `pathData` de checkbox, 166/33 ms, `pathType` |
| `APKTOOL_RENAMED_0x7f01000d.xml` | `<set>` objectAnimator | `pathData` check→dash, 200/300/33 ms |
| `APKTOOL_RENAMED_0x7f01000e.xml` | `<set>` objectAnimator | `scaleX/scaleY` 0.2→0.18→0.2, 200/300 ms |
| `APKTOOL_RENAMED_0x7f01000f.xml` | `<set>` objectAnimator | `pathData` círculo→cuadrado, 166/333/133/33 ms |
| `APKTOOL_RENAMED_0x7f010010.xml` | `<set>` objectAnimator | `pathData` check→círculo, 166/133/33 ms |
| `APKTOOL_RENAMED_0x7f010011.xml` | `<set>` objectAnimator | `scaleX/scaleY` 0.2→0.18→0.2, 166/333 ms |
| `APKTOOL_RENAMED_0x7f010012.xml` | `<set>` objectAnimator | `scaleX/scaleY` 1→1.4→0→0, 183/16/300 ms |
| `APKTOOL_RENAMED_0x7f010014.xml` | `<set>` objectAnimator | `strokeWidth` 2→18→2, 183/16/300 ms |
| `APKTOOL_RENAMED_0x7f010015.xml` | `<set>` objectAnimator | `scaleX/Y` 0→1.5→1, 166/16/316 ms |
| `APKTOOL_RENAMED_0x7f010016.xml` | `<set>` objectAnimator | `scaleX/Y` 1→0.5→0.9→1, 166/16/316 ms |
| `APKTOOL_RENAMED_0x7f010017.xml` | `<set>` objectAnimator | `strokeWidth` 2→18→2, 166/16/316 ms |
| `APKTOOL_RENAMED_0x7f01001c.xml` | `<alpha>` | α 0→1, `?interpolator/0x7f0d0015`, 150 ms |
| `APKTOOL_RENAMED_0x7f01001d.xml` | `<alpha>` | α 1→0, mismo interpolador, 150 ms |
| `APKTOOL_RENAMED_0x7f01001e.xml` | `<pathInterpolator>` | `M 0,0 C 0.05,0 0.133333,0.06 0.166666,0.4 C 0.208333,0.82 0.25,1 1,1` |
| `APKTOOL_RENAMED_0x7f010031.xml` | `<set>` alpha+scale | α 1→0, escala 1→0.95, pivot 50 %/50 %, 150 ms |
| `du.xml` | `<set>` scale+alpha | escala 1→0.9, α 1→0, `decelerate`, 220/150 ms |
| `qa.xml` | `<set>` objectAnimator | `scaleX/Y` 1→0.9→0.5→1, 183/16/300 ms |
| `sl.xml` | `<set>` alpha+scale | α 0→1, escala 0.95→1, 150/250 ms |

### 7.2 Duraciones y otros recursos de movimiento

- `res/values/integers.xml`: `0x7f0c0000`=220, `0x7f0c0001`=150, `0x7f0c0003`=250, `0x7f0c0004`=150, `0x7f0c0008`=150, `0x7f0c000b`=33, `0x7f0c000c`=100, `0x7f0c0020`=350, `0x7f0c0027`=3000, `0x7f0c0030`=1000, `0x7f0c0042`=350, `0x7f0c0044`=50, `0x7f0c0046`=150 (ms, **INFERIDO** por su uso como `android:duration`).
- `res/animator/` (11), `res/interpolator/` (10), `res/transition/` (5): inventario cuantificado; el detalle de cada objeto está en `05-recursos-graficos.md`.
- `res/drawable/` contiene 20 archivos `.xml` que son **objectAnimator sueltos** (`0x7f080015`–`0x7f080028`, `eu`, `f8`, `m4`, `sk`, `v2`) con `scaleX/scaleY`, `fillAlpha`, `pathData` y `trimPathEnd`, duraciones `0x7f0c0042` (350), `0x7f0c0044` (50), `0x7f0c0046` (150) ms; y `drawable-anydpi/cd.xml` con `rotation` 0→720, 4444 ms, `repeatCount=infinite`.

---

## 8. Tokens de diseño (roles inferidos)

Ordenado por número de referencias literales `@color/` en `decoded/res/**/*.xml` (OBSERVADO) + rol inferido del contexto.

| # | ID | Valor | Referencias | Rol inferido |
|---:|---|---|---:|---|
| 1 | `APKTOOL_RENAMED_0x7f0600a3` | `#60ffffff` | 13 | blanco 38 % para estado `enabled=false` en selectores de foco |
| 2 | `APKTOOL_RENAMED_0x7f0600ac` | `#ffffff` | 8 | texto/blanco principal sobre fondos oscuros |
| 3 | `APKTOOL_RENAMED_0x7f060374` | `#ffffff` | 8 | blanco de texto en temas claros y selectores |
| 4 | `APKTOOL_RENAMED_0x7f06047c` | `#a0ffffff` | 8 | blanco 63 % para estado normal de botones con foco |
| 5 | `APKTOOL_RENAMED_0x7f060019` | `#2196f3` | 4 | azul Material 500: foco/pressed del tema azul |
| 6 | `APKTOOL_RENAMED_0x7f060484` | selector | 4 | texto de lista con foco, tema claro |
| 7 | `APKTOOL_RENAMED_0x7f0600af` | `@android:color/black` | 3 | pressed oscuro en `au.xml` |
| 8 | `APKTOOL_RENAMED_0x7f0600ad` | `#b3ffffff` | 3 | texto secundario/blanco 70 % |
| 9 | `cl` | `@android:color/white` | 3 | blanco de hint/pressed |
| 10 | `APKTOOL_RENAMED_0x7f0600ee` | `#eeeeee` | 3 | gris claro de `colorControlNormal` |
| 11 | `APKTOOL_RENAMED_0x7f060100` | `#e0fafcfe` | 2 | fondo de tooltip/popup |
| 12 | `APKTOOL_RENAMED_0x7f060054` | `@android:color/white` | 2 | texto de botón |
| 13 | `k3` | selector | 2 | texto secundario gris (`#b3eeeeee`/`#4deeeeee`) |
| 14 | `APKTOOL_RENAMED_0x7f060421` | selector | 2 | enabled/disabled de botón TV |
| 15 | `APKTOOL_RENAMED_0x7f060488` | selector | 2 | texto seleccionado de popup |
| 16 | `APKTOOL_RENAMED_0x7f0600ed`, `0x7f060007`, `mi`, `0x7f0600d4`, `0x7f06000d`, `au`, `0x7f0600dc` | — | 2 c/u | pares de estado disabled/default y fondos |

**Jerarquía de superficie INFERIDA**: fondo de ventana `?0x7f040134` (tema de fondo) → superficie `?0x7f040133` → primario `?lu` → acento `?0x7f040130 = ?0x7f040132` → highlighting `?0x7f04013c`. MainActivity fija el fondo a negro puro (`@android:color/black`) sin importar el tema elegido.

---

## Límites y lagunas

1. **Sin ejecución**: no se observó apariencia runtime, contraste real, animación en movimiento ni resultado de aplicar cada tema. Todas las apariencias son inferidas de XML.
2. **Ofuscación**: 183 de los 196 colores y la mayoría de estilos conservan solo `APKTOOL_RENAMED_0x…`. La semántica (por ejemplo «tema ámbar») se infiere del valor hexadecimal y del vecindario de estilos, no de un nombre original recuperado.
3. **Sin descompilación Dex en T3**: no se rastreó qué código aplica cada estilo `0x7f140493`–`0x7f1404b3`, ni qué preferencia del usuario selecciona cada uno. La correspondencia tema↔opción de UI es inferida.
4. **`0088d0` ausente**: el acento declarado en `info.json` del bundle no aparece en `decoded/res/`; solo se conoce por el contexto del empaquetado, no por recursos.
5. **Colores sin uso literal**: 7 cambios declarados no tienen `@color/` en el árbol decodificado; pueden usarse desde Dex o ser residuos.
6. **Fuente TTF**: `res/font/APKTOOL_RENAMED_0x7f090000.ttf` no se abrió con un editor de fuentes; se desconoce su nombre familiar y cobertura de glifos. Los `fontFamily` usados son familias del sistema (`sans-serif*`).
7. **Variantes de configuración**: solo `values-v28/colors.xml`, `values-v28/dimens.xml`, `values-v24/v25/v26/v28/watch/styles.xml` y 6 archivos `values-<config>/dimens.xml` aportan valores nuevos. El resto de `values-<locale>/` contiene cadenas (T5/T8).
8. **Sin frecuencias de uso en layouts medidos**: los conteos de `@color/` son sobre archivos, no sobre instancias de vista en runtime.
