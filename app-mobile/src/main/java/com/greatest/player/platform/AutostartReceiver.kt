package com.greatest.player.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.greatest.player.MainActivity
import com.greatest.player.core.autostart.AutostartPrefs
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Opens the app on boot only when the user enabled it in Settings. */
@AndroidEntryPoint
class AutostartReceiver : BroadcastReceiver() {

    @Inject
    lateinit var autostartPrefs: AutostartPrefs

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON"
        ) return
        if (!autostartPrefs.enabled.value) return
        runCatching {
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
