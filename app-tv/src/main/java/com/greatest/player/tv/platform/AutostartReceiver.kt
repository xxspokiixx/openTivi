package com.greatest.player.tv.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.greatest.player.core.autostart.AutostartPrefs
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Starts the TV home after boot only when the user enabled autostart. */
class AutostartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != ACTION_QUICKBOOT_POWERON
        ) return
        val prefs = EntryPointAccessors.fromApplication(
            context.applicationContext,
            AutostartEntryPoint::class.java,
        ).autostartPrefs()
        if (!prefs.enabled.value) return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AutostartEntryPoint {
        fun autostartPrefs(): AutostartPrefs
    }

    private companion object {
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
