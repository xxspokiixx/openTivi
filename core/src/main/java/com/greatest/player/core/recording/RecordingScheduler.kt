package com.greatest.player.core.recording

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Sets/cancels the exact alarm that starts a recording (S1 v0.3). */
class RecordingScheduler @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
) {
    fun schedule(recordingId: Long, startAt: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(recordingId)
        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startAt, pi)
        } else {
            // Inexact fallback: recording may start up to a few minutes late.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startAt, pi)
        }
    }

    fun cancel(recordingId: Long) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(recordingId))
    }

    private fun pendingIntent(recordingId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            recordingId.toInt(),
            Intent(context, RecordingReceiver::class.java)
                .putExtra(RecordingReceiver.EXTRA_RECORDING_ID, recordingId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

/** Alarm entry point: hands the recording id to the foreground service. */
@AndroidEntryPoint
class RecordingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_RECORDING_ID, -1L)
        if (id <= 0) return
        val service = Intent(context, RecordingService::class.java)
            .putExtra(EXTRA_RECORDING_ID, id)
        runCatching { context.startForegroundService(service) }
            .onFailure { Log.w(TAG, "Could not start recording service", it) }
    }

    companion object {
        const val EXTRA_RECORDING_ID = "recording_id"
        private const val TAG = "RecordingScheduler"
    }
}
