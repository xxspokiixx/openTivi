# Open UI focus polish for 32-bit TV
Objetivo: adaptar patrones de `21ar/open-ui` para mejorar visibilidad de foco y navegación con control remoto en carruseles, guía, opciones y player, priorizando la TV 32-bit. Branch: main | Runner: `testDebugUnitTest assembleDebug`.

## Specs

S1. Foco de alto contraste consistente en carruseles, chips de categoría, filas de guía/grupos, riel y controles del player, sin animaciones dependientes de movimiento (reduced motion).
S2. Activación OK por DPAD en los elementos enfocados, con `onPreviewKeyEvent` antes de `focusable()` (causa raíz verificada en Shield).
S3. Verificar en TV 32-bit (`192.168.100.16:5555`, `armeabi-v7a`, 1.8 GB RAM) reproducción de: canal en vivo XuGar, película XuGar, episodio de serie XuGar, canal de guía; y navegación completa por control remoto + touch + reduced motion.

## Referencias Open UI

- Apple TV · [Shots 0073 · Video Preview Interaction](https://github.com/21ar/open-ui/blob/main/guides/shots/0073/DESIGN.md) — trigger: foco/selección de tarjeta en carrusel destacado; ancla: header superior y fila "Up Next"/dock inferior permanecen fijos mientras el contenido central hace slide + crossfade; settle: tarjeta seleccionada centrada y estable.
- Netflix · [Shots 0109 · New and Hot List View](https://github.com/21ar/open-ui/blob/main/guides/shots/0109/DESIGN.md) — trigger: activar un tab/chip; ancla: encabezado y dock inferior fijos, la fila de pills se desplaza para centrar la selección; settle: pill activo con contraste sólido (rojo/blanco) y contenido actualizado al instante, sin overshoot.

## Tasks

- T1 (S1, S2) — completado: `tvFocusRing` y `tvDpadActivate` en `ui/theme/Theme.kt`, aplicados a `VodCardXugar`, `CategoryChipXugar` (antes no enfocable), `FocusableFilterChip`, filas de canal/grupo de la guía, `NavRailItem` y `PlaybackControlButton`.
- T2 (S3) — completado: verificación en TV 32-bit con `animator_duration_scale=0` y `transition_animation_scale=0`; reproducción de GH VIP S9 HD (en vivo), película *Espíritus* y episodio E1 de *Vertex Force T1*; navegación DPAD + OK + BACK; touch en tablet.

## Log

L1. "Use 21ar/open-ui on GitHub to design and build the interaction I'm working on. Read AI.md and use guides/index.json to find two relevant examples. Study their recordings and DESIGN.md files. Identify the trigger, what stays anchored, and how the transition settles. Adapt those patterns to my existing components and design tokens. Test touch, keyboard, and reduced motion. Show me what changed and link the examples you used. prueba principalmente para la tv de 32. prueba que todo reproduzca y que nada este roto, todas las navegaciones y comandos de control remoto. tambien los focus y acentos para mejor visibilidad al navegar en los carruseles, guia, opciones, player, etc"

L2. Observación de los recordings: en 0073 el foco sobre la tarjeta del carrusel dispara el cambio de estado manteniendo anclados header y fila inferior, y la selección se asienta centrada; en 0109 el tab activo recibe relleno sólido de alto contraste y la fila se centred sin overshoot. Implementación: anillo blanco estático de 3.dp (sin animación → reduced motion nativo) + background de foco `palette.focusHighlight` con texto `palette.selectedItemText`, y activación OK por preview antes de `focusable()`. No se animó el scroll del carrusel porque la TV 32-bit ya presenta `Choreographer: Skipped 150-199 frames` durante syncs; se priorizó estabilidad y contraste.
