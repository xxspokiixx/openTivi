# 05 — Analysis Reproduction & Tooling Status

## 1. Pipeline used (Windows, this machine)

```powershell
# 1. jadx 1.5.7 (downloaded to %TEMP%\opencode\jadx)
jadx.bat -d C:\Users\xxspokiixx\AppData\Local\Temp\opencode\jadx-tivimate apkm-extracted\base.apk

# 2. REA — open/validate the artifact (MCP tool: rea.open_binary)
#    -> format=apk, sha256=5a3701ed9a1b3fad02ca96ce67c6e0bf0fdaf03d6626cbc33b3ce132074ba8cb

# 3. Extract the .apkm bundle (rename to .zip, Expand-Archive) and the arch split:
#    apkm-extracted/base.apk + split_config.arm64_v8a.apk (holds lib/*.so)
```

Outputs referenced by the other docs:
- Decompilation: `%TEMP%\opencode\jadx-tivimate\{sources,resources}`
- Extracted bundle: `apkm-extracted/` (kept in the repo)
- Native libs: `apkm-extracted/arm64/lib/arm64-v8a/`

## 2. REA capability status on this host (verified 2026-11-26)

| Provider | Status | Why |
|----------|--------|-----|
| REA `open_binary` / artifact validation | ✅ working | APK/ELF identity, digests |
| Ghidra | ❌ unusable here | Windows P0 build admits **native PE only** — cannot load the APK's ELF `.so` libs |
| Hopper | ❌ | macOS-only integration |
| IDA | ❌ not configured | REA requires `REA_IDA_MCP_CONFIG` → an IDA Pro MCP registration JSON; IDA is **not installed** (commercial license) |
| Kuna | ❌ not configured | REA requires `REA_KUNA_COMMAND` → absolute path to a kuna executable (≥ 1.833); **not installed** |
| REA jadx MCP (`search_android_classes`, etc.) | ❌ not configured | requires `REA_JADX_MCP_JAR` = jadx-headless-mcp 0.7.1 JAR |

**What deep native analysis would add:** static inspection of `libdexprotector.so`
(decryption keys/flow for `assets.dat`) and the FFmpeg JNI bridge. **Not needed** for our
goal (building our own player) — the feature map comes from the manifest and libraries.

### If you want it enabled (decision, not required)

1. **IDA route** — install IDA Pro (license required), expose its MCP endpoint, set
   `REA_IDA_MCP_CONFIG` to the registration JSON, restart the session.
2. **Kuna route** — supply the `kuna` executable (REA verifies ≥ 1.833), set
   `REA_KUNA_COMMAND` to its absolute path, restart the session.
3. **Dynamic route (most effective for the packed dex)** — Android emulator + Frida:
   hook `ProtectedTvPlayerApplication.onCreate` → dump the decrypted dex from memory →
   decompile the dump with jadx. This is runtime analysis of protection machinery;
   only worthwhile if we later need TiviMate's exact protocol details.

> REA's policy: it never downloads or installs IDA/Kuna itself — the operator supplies them.

## 3. Findings storage

- All analysis conclusions live in `docs/01..03`.
- Raw decompilation stays in `%TEMP%\opencode\jadx-tivimate` (out of the repo, reproducible with §1).
- `apkm-extracted/` is the only raw-artifact folder committed to the workspace.
