package com.example.player

import android.content.Context
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.MpvDebandMode
import com.example.data.prefs.MpvShaderPreset
import java.io.File

/**
 * Generates and installs lightweight libmpv-compatible GLSL hooks (Contrast Adaptive Sharpening,
 * Anime4K-style edge/line enhancement, and perceptual debanding/tone shaping) into app storage.
 */
object MpvRxShaders {
  private const val SHADER_DIR = "mpvrx_shaders"
  private const val FILE_CAS = "cas_sharpen.glsl"
  private const val FILE_ANIME_FAST = "anime_edge_fast.glsl"
  private const val FILE_ANIME_HIGH = "anime_detail_high.glsl"
  private const val FILE_DEBAND_GRAIN = "deband_dither.glsl"

  fun ensureInstalled(context: Context): File {
    val dir = File(context.filesDir, SHADER_DIR).apply { if (!exists()) mkdirs() }
    writeIfChanged(File(dir, FILE_CAS), casShaderSource(0.45f))
    writeIfChanged(File(dir, FILE_ANIME_FAST), animeFastShaderSource())
    writeIfChanged(File(dir, FILE_ANIME_HIGH), animeHighShaderSource())
    writeIfChanged(File(dir, FILE_DEBAND_GRAIN), debandDitherShaderSource())
    return dir
  }

  fun resolveShaderPaths(context: Context, prefs: AppPreferences): List<String> {
    val dir = ensureInstalled(context)
    val paths = mutableListOf<String>()

    when (prefs.mpvShaderPreset) {
      MpvShaderPreset.OFF -> Unit
      MpvShaderPreset.FAST -> paths.add(File(dir, FILE_ANIME_FAST).absolutePath)
      MpvShaderPreset.BALANCED -> {
        paths.add(File(dir, FILE_ANIME_FAST).absolutePath)
        paths.add(File(dir, FILE_CAS).absolutePath)
      }
      MpvShaderPreset.HIGH -> {
        paths.add(File(dir, FILE_ANIME_HIGH).absolutePath)
        paths.add(File(dir, FILE_CAS).absolutePath)
      }
    }

    if (prefs.mpvSharpness > 0.05f) {
      val casFile = File(dir, FILE_CAS)
      writeIfChanged(casFile, casShaderSource(prefs.mpvSharpness.coerceIn(0f, 2f)))
      if (casFile.absolutePath !in paths) {
        paths.add(casFile.absolutePath)
      }
    }

    if (prefs.mpvDebandMode == MpvDebandMode.GPU) {
      paths.add(File(dir, FILE_DEBAND_GRAIN).absolutePath)
    }

    return paths
  }

  fun computeVfChain(prefs: AppPreferences): String {
    val filters = mutableListOf<String>()
    if (prefs.mpvDebandMode == MpvDebandMode.CPU) {
      val strength = (prefs.mpvDebandThreshold / 16f).coerceIn(1.2f, 8.0f)
      val radius = prefs.mpvDebandRange.coerceIn(4, 24)
      filters.add("gradfun=strength=%.2f:radius=%d".format(java.util.Locale.US, strength, radius))
    }
    return filters.joinToString(",")
  }

  private fun writeIfChanged(file: File, content: String) {
    if (!file.exists() || file.readText() != content) {
      file.writeText(content)
    }
  }

  internal fun casShaderSource(sharpness: Float): String {
    val s = (sharpness.coerceIn(0f, 2f) * 0.5f)
    return """
      //!HOOK MAIN
      //!BIND HOOKED
      //!DESC mpvRx Contrast Adaptive Sharpening
      vec4 hook() {
          vec2 pt = HOOKED_pt;
          vec3 c = HOOKED_texOff(vec2(0.0, 0.0)).rgb;
          vec3 n = HOOKED_texOff(vec2(0.0, -1.0)).rgb;
          vec3 s = HOOKED_texOff(vec2(0.0, 1.0)).rgb;
          vec3 e = HOOKED_texOff(vec2(1.0, 0.0)).rgb;
          vec3 w = HOOKED_texOff(vec2(-1.0, 0.0)).rgb;
          vec3 mn = min(c, min(min(n, s), min(e, w)));
          vec3 mx = max(c, max(max(n, s), max(e, w)));
          vec3 blur = (n + s + e + w) * 0.25;
          vec3 outCol = clamp(c + (c - blur) * ${"%.3f".format(java.util.Locale.US, s)}, mn, mx);
          return vec4(outCol, 1.0);
      }
    """.trimIndent()
  }

  private fun animeFastShaderSource(): String = """
    //!HOOK LUMA
    //!BIND HOOKED
    //!DESC mpvRx Crisp Edge Enhancement (Fast)
    vec4 hook() {
        float c = HOOKED_texOff(vec2(0.0, 0.0)).r;
        float n = HOOKED_texOff(vec2(0.0, -1.0)).r;
        float s = HOOKED_texOff(vec2(0.0, 1.0)).r;
        float e = HOOKED_texOff(vec2(1.0, 0.0)).r;
        float w = HOOKED_texOff(vec2(-1.0, 0.0)).r;
        float lap = (4.0 * c - n - s - e - w);
        return vec4(clamp(c + lap * 0.18, 0.0, 1.0), 0.0, 0.0, 1.0);
    }
  """.trimIndent()

  private fun animeHighShaderSource(): String = """
    //!HOOK LUMA
    //!BIND HOOKED
    //!DESC mpvRx Thin Line & Detail Restore (High)
    vec4 hook() {
        float c  = HOOKED_texOff(vec2(0.0, 0.0)).r;
        float n  = HOOKED_texOff(vec2(0.0, -1.0)).r;
        float s  = HOOKED_texOff(vec2(0.0, 1.0)).r;
        float e  = HOOKED_texOff(vec2(1.0, 0.0)).r;
        float w  = HOOKED_texOff(vec2(-1.0, 0.0)).r;
        float nw = HOOKED_texOff(vec2(-1.0, -1.0)).r;
        float ne = HOOKED_texOff(vec2(1.0, -1.0)).r;
        float sw = HOOKED_texOff(vec2(-1.0, 1.0)).r;
        float se = HOOKED_texOff(vec2(1.0, 1.0)).r;
        float darkMin = min(c, min(min(n, s), min(e, w)));
        float brightMax = max(c, max(max(n, s), max(e, w)));
        float avg = (n + s + e + w + nw + ne + sw + se) * 0.125;
        float refined = clamp(c + (c - avg) * 0.28, darkMin, brightMax);
        return vec4(refined, 0.0, 0.0, 1.0);
    }
  """.trimIndent()

  private fun debandDitherShaderSource(): String = """
    //!HOOK MAIN
    //!BIND HOOKED
    //!DESC mpvRx Subtle Film Dither
    vec4 hook() {
        vec4 col = HOOKED_texOff(vec2(0.0, 0.0));
        float noise = fract(sin(dot(HOOKED_pos * 1024.0, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
        col.rgb = clamp(col.rgb + noise * 0.004, 0.0, 1.0);
        return col;
    }
  """.trimIndent()
}
