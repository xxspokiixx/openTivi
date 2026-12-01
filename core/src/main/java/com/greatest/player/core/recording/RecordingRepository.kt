package com.greatest.player.core.recording

import android.content.Context
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.greatest.player.core.data.db.RecordingDao
import com.greatest.player.core.data.db.RecordingEntity
import com.greatest.player.core.data.db.RecordingStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecordingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recordingDao: RecordingDao,
    private val scheduler: RecordingScheduler,
) {
    fun observeAll(): Flow<List<RecordingEntity>> = recordingDao.observeAll()

    suspend fun byId(id: Long): RecordingEntity? = recordingDao.byId(id)

    /**
     * Schedules a recording; exact-alarm capable, with an inexact fallback. On Android
     * 13+ the caller must hold POST_NOTIFICATIONS for the progress notification to show.
     */
    suspend fun schedule(
        channelId: Long,
        name: String,
        url: String,
        startAt: Long,
        durationMs: Long,
    ): Long {
        val id = recordingDao.insert(
            RecordingEntity(
                channelId = channelId,
                name = name,
                url = url,
                startAt = startAt,
                durationMs = durationMs,
                status = RecordingStatus.SCHEDULED,
                createdAt = System.currentTimeMillis(),
            )
        )
        scheduler.schedule(id, startAt)
        return id
    }

    suspend fun cancel(id: Long) {
        scheduler.cancel(id)
        recordingDao.updateStatus(id, RecordingStatus.CANCELLED)
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(id)
        recordingDao.deleteById(id)
    }

    suspend fun markStatus(id: Long, status: String) = recordingDao.updateStatus(id, status)

    companion object {
        const val CHANNEL_ID = "recordings"

        /** Idempotent notification channel setup, also usable from the service. */
        fun ensureChannel(context: Context) {
            NotificationManagerCompat.from(context).createNotificationChannel(
                NotificationChannelCompat.Builder(
                    CHANNEL_ID,
                    NotificationManagerCompat.IMPORTANCE_LOW,
                )
                    .setName("Recordings")
                    .build()
            )
        }
    }
}

/** Builds the progress notification with a Stop action. */
object RecordingNotifications {
    fun progress(
        context: Context,
        recording: RecordingEntity,
        secondsRecorded: Int,
        contentIntent: android.app.PendingIntent?,
    ): android.app.Notification =
        NotificationCompat.Builder(context, RecordingRepository.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Recording ${recording.name}")
            .setContentText("${secondsRecorded / 60} min recorded")
            .setProgress(
                (recording.durationMs / 1000L).toInt().coerceAtLeast(1),
                secondsRecorded,
                false,
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(0, "Stop", RecordingService.cancelIntent(context))
            .build()
}
