package com.greatest.player.core.player

import android.content.Context
import android.view.View

/**
 * Second-screen playback (blueprint v0.4 "Chromecast/second-screen"), engine-agnostic so
 * `PlayerActivity` stays free of any Cast SDK dependency. The mobile app binds a real
 * implementation (Google Cast); other apps bind nothing and the player skips the cast UI.
 */
interface CastController {

    /** True when cast support is usable on this device (drives the cast UI visibility). */
    fun isAvailable(): Boolean

    /** True when a receiver session is connected and remote playback can be commanded. */
    fun isConnected(): Boolean

    fun addListener(listener: Listener)
    fun removeListener(listener: Listener)

    /** Starts (or replaces) remote playback of a live HLS stream. */
    fun load(url: String, title: String)

    /** Remote position in ms while connected; null otherwise (local handoff point). */
    fun currentPositionMs(): Long?

    /**
     * A view that opens the receiver picker (the cast button), or null when the
     * implementation does not provide one. The player only hosts the view.
     */
    fun createRouteButton(context: Context): View?

    interface Listener {
        /** A receiver session just connected: stop local playback and call [load]. */
        fun onCastStarted()

        /** The session ended: [resumePositionMs] is where local playback should resume. */
        fun onCastEnded(resumePositionMs: Long)
    }
}
