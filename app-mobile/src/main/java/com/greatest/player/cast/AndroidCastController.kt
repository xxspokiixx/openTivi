package com.greatest.player.cast

import android.content.Context
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import com.greatest.player.core.player.CastController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Google Cast implementation of [CastController] (v0.4 chromecast): commands the default
 * media receiver through the active [CastSession]. Availability depends on Google Play
 * Services being present; callers degrade to no cast UI otherwise.
 */
class AndroidCastController(private val context: Context) : CastController {

    private val listeners = mutableListOf<CastController.Listener>()
    private var session: CastSession? = null

    private val sessionManager: SessionManager? = runCatching {
        CastContext.getSharedInstance(context).sessionManager
    }.getOrNull()

    private val sessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String) {
            this@AndroidCastController.session = session
            listeners.forEach { it.onCastStarted() }
        }

        override fun onSessionEnded(session: CastSession, error: Int) {
            val resume = session.remoteMediaClient?.approximateStreamPosition ?: 0L
            if (this@AndroidCastController.session === session) {
                this@AndroidCastController.session = null
                listeners.forEach { it.onCastEnded(resume.coerceAtLeast(0L)) }
            }
        }

        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStartFailed(session: CastSession, error: Int) = Unit
        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumed(session: CastSession, wasStopped: Boolean) = Unit
        override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
        override fun onSessionSuspended(session: CastSession, reason: Int) = Unit
    }

    init {
        sessionManager?.addSessionManagerListener(sessionListener, CastSession::class.java)
    }

    override fun isAvailable(): Boolean = sessionManager != null

    override fun isConnected(): Boolean = session?.isConnected == true

    override fun addListener(listener: CastController.Listener) {
        listeners += listener
    }

    override fun removeListener(listener: CastController.Listener) {
        listeners -= listener
    }

    override fun load(url: String, title: String) {
        val client = session?.remoteMediaClient ?: return
        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE)
        metadata.putString(MediaMetadata.KEY_TITLE, title)
        val mediaInfo = MediaInfo.Builder(url)
            .setStreamType(MediaInfo.STREAM_TYPE_LIVE)
            .setContentType("application/x-mpegurl")
            .setMetadata(metadata)
            .build()
        client.load(MediaLoadRequestData.Builder().setMediaInfo(mediaInfo).build())
    }

    override fun currentPositionMs(): Long? =
        session?.remoteMediaClient?.approximateStreamPosition?.takeIf { it > 0 }

    override fun createRouteButton(context: Context): android.view.View? {
        if (sessionManager == null) return null
        // MediaRouteButton requires AppCompat theme attributes; the player's own theme
        // is not AppCompat, so the button carries its own wrapped theme and the route
        // dialog gets a solid-theme context of its own (the player's background is
        // translucent, which MediaRouterThemeHelper rejects).
        return runCatching {
            val themed = android.view.ContextThemeWrapper(
                context,
                androidx.appcompat.R.style.Theme_AppCompat_Light_NoActionBar,
            )
            val button = androidx.mediarouter.app.MediaRouteButton(themed)
            button.setDialogFactory(object : androidx.mediarouter.app.MediaRouteDialogFactory() {
                override fun onCreateChooserDialogFragment():
                    androidx.mediarouter.app.MediaRouteChooserDialogFragment = SafeChooserDialogFragment()

                override fun onCreateControllerDialogFragment():
                    androidx.mediarouter.app.MediaRouteControllerDialogFragment =
                        SafeControllerDialogFragment()
            })
            com.google.android.gms.cast.framework.CastButtonFactory
                .setUpMediaRouteButton(context, button)
            button
        }.getOrNull()
    }

    /** Chooser dialog themed independently of the hosting activity. */
    class SafeChooserDialogFragment : androidx.mediarouter.app.MediaRouteChooserDialogFragment() {
        override fun onCreateChooserDialog(
            context: Context,
            savedInstanceState: android.os.Bundle?,
        ): androidx.mediarouter.app.MediaRouteChooserDialog {
            return androidx.mediarouter.app.MediaRouteChooserDialog(solidThemed(context))
        }
    }

    /** Session controller dialog, same solid-theme treatment. */
    class SafeControllerDialogFragment :
        androidx.mediarouter.app.MediaRouteControllerDialogFragment() {
        override fun onCreateControllerDialog(
            context: Context,
            savedInstanceState: android.os.Bundle?,
        ): androidx.mediarouter.app.MediaRouteControllerDialog {
            return androidx.mediarouter.app.MediaRouteControllerDialog(solidThemed(context))
        }
    }
}

/** Solid AppCompat theme: the player theme's background is translucent, which the
 *  MediaRouter dialog theme helper rejects. */
private fun solidThemed(context: Context): android.content.Context =
    android.view.ContextThemeWrapper(
        context,
        androidx.appcompat.R.style.Theme_AppCompat_Light_NoActionBar,
    )

@Module
@InstallIn(SingletonComponent::class)
object CastModule {

    @Provides
    @Singleton
    fun provideCastController(@ApplicationContext context: Context): CastController =
        AndroidCastController(context)
}

/** Receiver options for the app: default media receiver, no custom receiver app. */
class CastOptionsProvider : com.google.android.gms.cast.framework.OptionsProvider {
    override fun getCastOptions(context: Context): com.google.android.gms.cast.framework.CastOptions =
        com.google.android.gms.cast.framework.CastOptions.Builder()
            .setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
            .setStopReceiverApplicationWhenEndingSession(true)
            .build()

    override fun getAdditionalSessionProviders(context: Context): List<com.google.android.gms.cast.framework.SessionProvider>? =
        null
}
