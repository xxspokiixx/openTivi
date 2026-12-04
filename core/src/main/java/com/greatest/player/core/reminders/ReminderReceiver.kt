package com.greatest.player.core.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Alarm entry point; the app modules declare this receiver in their manifests. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var store: ReminderStore
    @Inject lateinit var notifier: ReminderNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val reminder = store.list().firstOrNull { it.id == id } ?: return
        runCatching { notifier.show(reminder) }
            .onFailure { Log.w(TAG, "Could not show reminder notification", it) }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        private const val TAG = "ReminderReceiver"
    }
}
