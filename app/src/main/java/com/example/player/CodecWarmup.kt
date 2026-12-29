package com.example.player

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaFormat
import android.util.Log

/** Mirrors TiviMate's codec warm-up: preload the AVC decoder at startup, fall back to software. */
object CodecWarmup {
  private const val TAG = "CodecWarmup"
  private const val PREFS = "ar.tvplayer.tv_preferences"
  private const val KEY_FORCE_SW = "force_sw_decoder"

  /** Creates and releases one AVC decoder so the first channel switch does not pay setup cost. */
  fun warm(context: Context) {
    val app = context.applicationContext
    try {
      val format = MediaFormat().apply {
        setString(MediaFormat.KEY_MIME, "video/avc")
        setInteger(MediaFormat.KEY_WIDTH, 1920)
        setInteger(MediaFormat.KEY_HEIGHT, 1080)
      }
      val name = MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(format)
      if (name == null) {
        Log.w(TAG, "Codec warming failed: no AVC decoder")
        markForcedSoftware(app)
        return
      }
      val codec = MediaCodec.createDecoderByType("video/avc")
      codec.release()
      Log.i(TAG, "Codec warm-up ok decoder=$name")
    } catch (t: Throwable) {
      Log.e(TAG, "Codec warming failed", t)
      markForcedSoftware(app)
    }
  }

  private fun markForcedSoftware(context: Context) {
    runCatching {
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit().putBoolean(KEY_FORCE_SW, true).apply()
    }
  }
}
