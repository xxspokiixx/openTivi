# 06 — Video Upscaler: Anime4K via Media3 Effects (Decision & Plan)

## 1. User goal

"para el reproductor por default quiero agregar el upscaler
https://github.com/TianZerL/Anime4KCPP"

## 2. Evaluation of Anime4KCPP (TianZerL) — verified 2026-11-26

| Fact (from repo) | Consequence for us |
|------------------|--------------------|
| C++17 / CMake project; bindings shipped: C, Python, WASM — **no Android/JNI/Gradle integration** | We'd have to write and maintain our own NDK build + JNI bridge |
| Algorithms: CNN-based (AC), SIMD / **OpenCL / CUDA** acceleration | Real-time 1080p→4K CNN per video frame (30–60 fps) is not viable on CPU; mobile-GPU OpenCL support is unreliable; no CUDA on phones/TV boxes |
| Licensing: core MIT, **video module GPLv3** | Any build touching its video path becomes GPL-contaminated; risky for our app |
| Platforms: Windows/Linux/macOS/Termux/WASM | Android is not a supported target |

**Decision: Anime4KCPP is rejected for real-time playback in our player.**

## 3. Chosen approach: Anime4K (bloc97) GLSL shaders — verified 2026-11-26

Repo: https://github.com/bloc97/Anime4K — **MIT license**, `glsl/` folder ships the shaders.

- Designed exactly for our use case: **real-time anime upscaling (1080p→4K) on GPU**
  during video playback (used by mpv, IINA, Magpie, Unity, Metal ports…).
- v4 modular shader chains (Modes A/B/C), CNN line-art upscalers, deblur, denoise,
  downscale variants — all plain GLSL we can port.
- GPU path fits Android perfectly: Media3/ExoPlayer supports **custom GLSL effects**
  through `androidx.media3.effect` (`GlEffect` / `ShaderProgram`), executed on the GPU
  in the playback pipeline with zero native code.

## 4. Integration design (already scaffolded)

The extension point exists in `:core/player`:

```
VideoUpscaler (interface)  →  fun effects(): List<Effect>
NoopUpscaler (default)     →  emptyList
PlayerActivity             →  exo.setVideoEffects(upscaler.effects())
Hilt binding               →  CoreModule.provideUpscaler()
```

To ship the upscaler we add:

1. `core/player/anime4k/` — port the needed shader chain from bloc97/Anime4K `glsl/`
   (start with **Mode A v4**: Restore + Upscale + Downscale) as raw GLSL resources.
2. `Anime4kUpscaler : VideoUpscaler` — wraps each pass in a Media3 `GlEffect` whose
   `ShaderProgram` runs one GLSL pass (two-pass textures between programs).
3. Settings toggle (off/auto/on + mode) → bound implementation swaps via Hilt.
4. TV/phone UX: quick toggle button in the player overlay.

Attribution: MIT license text of bloc97/Anime4K included with the shader files.

## 5. Follow-up task

Port + wire shaders (T-upscale), verify real-time performance on a low-end TV box
(1080p source, 4K panel) — target ≥ 55 fps sustained, thermal check after 30 min.
