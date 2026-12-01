package com.greatest.player.core.recording

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.data.network.PlaylistFetcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.inject.Inject

/**
 * Foreground recorder (S1 v0.3): follows an HLS media playlist, appending .ts segments
 * into MediaStore Movies/Greatest/ until the scheduled duration elapses.
 */
@AndroidEntryPoint
class RecordingService : Service() {

    @Inject
    lateinit var repository: RecordingRepository

    @Inject
    lateinit var fetcher: PlaylistFetcher

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingId = -1L
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            scope.launch { cancelCurrent() }
            return START_NOT_STICKY
        }
        val id = intent?.getLongExtra(RecordingReceiver.EXTRA_RECORDING_ID, -1L) ?: -1L
        if (id <= 0 || (job?.isActive == true && recordingId == id)) {
            stopSelf()
            return START_NOT_STICKY
        }
        recordingId = id
        RecordingRepository.ensureChannel(this)
        startForeground()
        job = scope.launch { record(id) }
        return START_NOT_STICKY
    }

    private fun startForeground() {
        val launch = launchPendingIntent()
        val notification = RecordingNotifications.progress(
            context = this,
            recording = placeholder,
            secondsRecorded = 0,
            contentIntent = launch,
        )
        if (Build.VERSION.SDK_INT >= 29) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // Placeholder until the first progress tick; the recorder replaces it.
    private val placeholder = com.greatest.player.core.data.db.RecordingEntity(
        id = 0,
        channelId = 0,
        name = "Recording",
        url = "",
        startAt = 0,
        durationMs = 30 * 60 * 1000L,
        status = RecordingStatus.RECORDING,
        createdAt = 0,
    )

    private fun launchPendingIntent(): PendingIntent? =
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

    private suspend fun record(id: Long) {
        val recording = repository.byId(id)
        if (recording == null) {
            stopSelf()
            return
        }
        repository.markStatus(id, RecordingStatus.RECORDING)
        val startedAt = System.currentTimeMillis()
        val deadline = startedAt + recording.durationMs
        var output: OutputStream? = null
        try {
            var playlistUrl = recording.url
            var text = fetcher.fetchText(playlistUrl)
            if (HlsPlaylists.isMaster(text)) {
                playlistUrl = HlsPlaylists.firstVariant(text, playlistUrl) ?: playlistUrl
                text = fetcher.fetchText(playlistUrl)
            }
            val recorded = mutableSetOf<String>()
            val manager = NotificationManagerCompat.from(this)
            val contentIntent = launchPendingIntent()
            output = openOutput(recording.name)
            while (System.currentTimeMillis() < deadline) {
                val segments = HlsPlaylists.segments(text, playlistUrl)
                    .filter { it !in recorded }
                if (segments.isEmpty()) {
                    if (text.contains("#EXT-X-ENDLIST")) break // VOD fully recorded
                    delay(POLL_MS)
                    text = fetcher.fetchText(playlistUrl)
                    continue
                }
                for (segment in segments) {
                    if (System.currentTimeMillis() >= deadline) break
                    fetcher.fetchBytes(segment).use { input ->
                        input.copyTo(output)
                    }
                    recorded += segment
                }
                val seconds = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                manager.notify(
                    NOTIFICATION_ID,
                    RecordingNotifications.progress(this, recording, seconds, contentIntent),
                )
                if (!text.contains("#EXT-X-ENDLIST")) {
                    delay(POLL_MS)
                    text = fetcher.fetchText(playlistUrl)
                } else {
                    break
                }
            }
            repository.markStatus(id, RecordingStatus.DONE)
        } catch (e: CancellationException) {
            repository.markStatus(id, RecordingStatus.CANCELLED)
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Recording $id failed", e)
            repository.markStatus(id, RecordingStatus.FAILED)
        } finally {
            runCatching { output?.flush() }
            runCatching { output?.close() }
        }
        stopSelf()
    }

    private suspend fun cancelCurrent() {
        job?.cancelAndJoin()
        stopSelf()
    }

    /** MediaStore on 29+, legacy public Movies dir on 26-28. */
    private fun openOutput(displayName: String): OutputStream {
        val safeName = displayName.replace(Regex("[^A-Za-z0-9 _-]"), "").ifBlank { "recording" }
        return if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$safeName-${System.currentTimeMillis()}.ts")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp2t")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Greatest")
            }
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore rejected the recording entry")
            contentResolver.openOutputStream(uri) ?: error("Cannot open recording output")
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "Greatest",
            )
            dir.mkdirs()
            FileOutputStream(File(dir, "$safeName-${System.currentTimeMillis()}.ts"))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_CANCEL = "com.greatest.player.recording.CANCEL"
        private const val NOTIFICATION_ID = 42
        private const val POLL_MS = 4_000L
        private const val TAG = "RecordingService"

        fun cancelIntent(context: android.content.Context): PendingIntent =
            PendingIntent.getService(
                context,
                0,
                Intent(context, RecordingService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }
}
