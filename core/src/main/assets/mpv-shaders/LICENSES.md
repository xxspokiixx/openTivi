# Bundled mpv GLSL shaders — sources and licenses

These are the original, unmodified shader files used by mpv. They are copied to app storage at
runtime and passed to mpv via the `glsl-shaders` property. All filters are off by default.

- `FSRCNNX_x2_8-0-4-1.glsl` (71,296 bytes), `FSRCNNX_x2_16-0-4-1.glsl` (246,868 bytes)
  — igv/FSRCNN-TensorFlow release 1.1, https://github.com/igv/FSRCNN-TensorFlow/releases/tag/1.1
  — GPL-3.0 (see the repository LICENSE).
- `SSimDownscaler.glsl` (5,656 bytes)
  — https://gist.github.com/igv/36508af3ffc84410fe39761d6969be10 — LGPL-3.0-or-later.
- `SSimSuperRes.glsl` (5,965 bytes), by Shiandow
  — https://gist.github.com/igv/2364ffa6e81540f29cb7ab4c9bc05b6b — LGPL-3.0-or-later.
- `adaptive-sharpen.glsl` (10,446 bytes), by bacondither / bjin
  — https://gist.github.com/igv/8a77e4eb8276753b54bb94c1c50c317e — BSD-3-Clause.
- `CAS-scaled.glsl` (13,921 bytes), AMD FidelityFX CAS © 2017-2019 AMD, port by agyild
  — pinned to gist revision `10e4ca1b6ef173b64391ce2c81b9a95fcd095931` (2022-02-21),
  raw file `90897bf9bbec2a22eb719874ea278d436c650ec1`:
  https://gist.github.com/agyild/bbb4e58298b2f86aa24da3032a0d2ee6/10e4ca1b6ef173b64391ce2c81b9a95fcd095931
  — MIT. This older revision uses `#define` variables instead of the 2026 `//!PARAM CONSTANT float`
  syntax, which the bundled mpv build rejects (`Unrecognized PARAM TYPE`).

The mpv engine itself is mpvlibAndroid (MIT wrapper) and bundles mpv/FFmpeg with their own
licenses; see https://github.com/Riteshp2001/mpvlibAndroid for the upstream terms.
