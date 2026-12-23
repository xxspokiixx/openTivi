# 32-bit TV performance, VOD catalog and player OSD stability
Objetivo: estabilizar navegación y OSD del reproductor, mejorar rendimiento en TV 32-bit (1.8 GB RAM) y hacer que Movies/Series XuGar y los episodios carguen. Branch: main | Entrega: commit por unidad de trabajo | Runner: `testDebugUnitTest assembleDebug`.

## Specs

S1. "la navegacion con el control en la tv de 32 en el player es inestable, si desaparecen los botones del player no vuelven a aparecer. es muy lenta la navegacion como que se traba." — cualquier tecla DPAD/MENU/OK mientras el OSD está oculto debe restaurarlo; el timeout no debe dejar al usuario sin forma de volver a ver los controles.
S2. "ocupamos mejorar el rendimiento" — evitar parseo de `xugar_vod.json` (2.4 MB) en el hilo principal y reducir trabajo concurrente de arranque en dispositivos de baja RAM (`armeabi-v7a`, 1.8 GB).
S3. "ni carga nada de vod de xugar ni movies ni series" — Movies/Series XuGar deben abrir sin crashear y mostrar catálogo bundled + fresco.
S4. "y las series no cargan los episodios" — el diálogo de serie debe cargar episodios del portal y mostrar un error visible si falla, en vez de lista vacía silenciosa.
S5. "mejorar la compatibilidad de reproduccion" — inicializar `MihogarDirectClient` antes de consultas de catálogo/episodios para usar la identidad real del dispositivo, y mantener reproducción `titan://` en 32-bit.

## Tasks

- T1 (S3, S4, S5) — **completado**: `produceState` + IO para `xugar_vod.json`, `distinctBy { it.id }` en bundled/fresh/merge, `MihogarDirectClient.init` antes de catálogo/episodios, parámetros completos de `GetItemDataBean` con fallback de `type`, y mensaje visible "Could not load episodes". Verificado en TV 32-bit: Movies XuGar 30 categorías + 89 títulos frescos, Series XuGar 29 categorías y *Vertex Force T1* mostrando E1..E8.
- T2 (S1) — **completado**: OK cuando OSD está oculto lo restaura; cualquier DPAD arrow lo restaura; cuando OSD está visible OK pasa al botón enfocado en vez de togglear. Verificado en TV 32-bit: tras auto-hide, DPAD_LEFT y OK restauran botones y badges.
- T3 (S2) — **completado**: parseo de 2.4 MB fuera del hilo principal y sin calentado de imágenes en dispositivos < 2 GB RAM.
- T4 (S1-S5) — verificado en TV 32-bit (`192.168.100.16:5555`); commit/push de v0.1.35.

## Log

L1. (petición original) "la navegacion con el control en la tv de 32 en el player es inestable, si desaparecen los botones del player no vuelven a aparecer. es muy lenta la navegacion como que se traba. ocupamos mejorar el rendimiento y mejorar la compatibilidad de reproduccion. ni carga nada de vod de xugar ni movies ni series y las series no cargan los episodios"

L2. Evidencia en `SmartTV_4K_FFM` (`192.168.100.16:5555`, `armeabi-v7a`, MemTotal 1833480 kB / MemAvailable ~200 MB), v0.1.34: `Choreographer: Skipped 175/270 frames` y `FATAL EXCEPTION: main java.lang.IllegalArgumentException: Key "C1754B81BFC340DA9FEDB92652C7082E" was already used` inmediatamente después de `MihogarDirect: nextColumns masnew_movies assets=270`. `xugar_vod.json` tiene 4881 ítems únicos (2920 movie, 1961 teleplay) y se parsea con `org.json` en el hilo principal en `VodXugarScreen.kt:122`. El ID del crash no está en bundled → duplicado dentro de `/getNextColumns`, usado como key sin dedupe en `VodCarouselXugar` (`VodXugarScreen.kt:373`). `/v4/getItemData` devuelve `portal100006` con los parámetros actuales de `MihogarDirectClient.episodes()`.
