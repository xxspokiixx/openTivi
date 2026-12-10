# 14 — Skills Claude-Red y debugger ptrace propio

**Fecha:** 2026-12-04.

## 1. Skills instaladas

Repositorio `https://github.com/SnailSploit/Claude-Red` (MIT, 78-79 skills en `Skills/<categoria>/<skill>/SKILL.md`).

- Clonado en `%TEMP%\opencode\claude-red`.
- **79 skills** copiadas aplanadas a `C:\Users\xxspokiixx\.agents\skills\<skill>\SKILL.md`, que es el roots que usa este runtime. El runtime las listó inmediatamente en `<available_skills>`.
- Copia adicional del repo en `C:\Users\xxspokiixx\.claude\skills\claude-red\Skills\` para uso futuro con Claude.

Skill cargada para esta tarea: **`offensive-mobile`** (metodología Android/iOS, Frida, Objection, root/pinning bypass, app tampering, tabla detector↔bypass).

### ¿Aporta algo para `assets.dat`?

| Pista de la skill | Aplicabilidad |
|---|---|
| Frida en puerto alternativo / `-H` | Ya probado con servidor renombrado: adjunta, pero la app muere al inyectar |
| `LSPosed` para evadir cheques de firma en apps comerciales | Podría cargar hooks sin modificar el APK, pero exige flashear módulo Magisk y reiniciar; no se hizo (cambio invasivo del dispositivo) |
| Anti-debug `ptrace(PT_DENY_ATTACH)` → Frida-stalker o kernel patch | No hay kernel patch disponible; Frida no puede inyectar |
| Bypass de root/pinning, Objection, storage | No ataca el descifrado de `assets.dat` |

No hay un bypass específico para DexProtector ni para recuperar el dex cifrado.

## 2. Debugger ptrace propio (técnica propuesta)

Se escribió `hideptrace.c` y se compiló para arm64 con NDK 27.1.12297006 (`clang --target=aarch64-linux-android21`, sysroot NDK, `lld`). Binario de **9.992 bytes**, subido a `/data/local/tmp/hideptrace` y ejecutado como root.

Funcionalidad implementada:

1. `PTRACE_ATTACH` + `PTRACE_SYSCALL` en bucle con `PTRACE_GETREGS` (x8 = número de syscall, x0-x5 = argumentos).
2. Detección de `openat` de `/proc/.../status` y `read`/`pread64` sobre ese fd.
3. Reescritura en la memoria del proceso hijo del campo `TracerPid:\t<PID>` → `TracerPid:\t0    `, usando `PTRACE_PEEKDATA`/`POKEDATA` (lecturas/escrituras alineadas a 8 bytes).
4. Volcado a `/data/local/tmp/asset_read_NN.bin` de lecturas grandes de `assets.dat`/`classes.dat`.

Corrección aplicada: la primera versión entregaba `SIGTRAP` como señal al reanudar y mataba al proceso; se cambió para suprimir `SIGTRAP` en los paros de attach/syscall.

### Resultado observado

| Prueba | Resultado |
|---|---|
| Bucle completo (attach + syscall stepping + parche) | `[hideptrace] adjuntado` → `[hideptrace] proceso terminado`; la app desaparece antes del primer paro de syscall, sin logs de llamadas ni dumps |
| Modo `ATTACH_ONLY=1` (solo `PTRACE_ATTACH`, esperar 5 s, detach; **sin** `PTRACE_SETOPTIONS` ni syscalls) | La app muere en cuanto se adjunta; el debugger ni siquiera entra al bucle |

Conclusión: la protección detecta `PTRACE_ATTACH` / `TracerPid` **inmediatamente**, antes de que exista una oportunidad de interceptar y falsificar la lectura de `/proc/self/status`. La técnica de ocultar `TracerPid` no puede aplicarse desde un debugger externo: haría falta un parche a nivel de kernel (modificar la salida de `proc_pid_status`) o inyectar código dentro del proceso antes de que arranque la protección (gadget/LSPosed), y ambas vías están bloqueadas por las condiciones ya documentadas.

## 3. Estado final

- Skills instaladas y disponibles para el futuro (79).
- No se descifró `assets.dat`; el dex protegido sigue sin recuperarse.
- No se modificó la app instalada. Se eliminaron `/data/local/tmp/hideptrace` y `/data/local/tmp/hide.log`; no queda `frida-server` ni forwards ADB.
