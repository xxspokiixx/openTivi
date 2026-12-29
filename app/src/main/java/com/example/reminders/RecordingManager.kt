package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.RecordingEntity
import com.example.data.db.TvPlayerDatabase
import com.example.data.network.XtreamApiClient
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

class RecordingManager(
  private val context: Context,
  private val db: TvPlayerDatabase,
  private val prefs: PreferencesRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val okHttp = XtreamApiClient.defaultClient()
  private val activeJobs = ConcurrentHashMap<Long, Job>()

  fun startOrScheduleRecording(recording: RecordingEntity) {
    val nowSec = System.currentTimeMillis() / 1000L
    pruneOldRecordings(nowSec)
    if (recording.startSeconds <= nowSec + 5L) {
      startImmediateCapture(recording)
    } else {
      scheduleRecordingAlarm(recording)
    }
  }

  private suspend fun failRecording(id: Long, reason: String) {
    val rec = db.userActivityDao().getRecording(id) ?: return
    db.userActivityDao().updateRecording(rec.copy(status = "FAILED", failureReason = reason))
  }

  /** TiviMate auto-delete old recordings; 0 disables pruning. */
  private fun pruneOldRecordings(nowSec: Long) {
    val days = prefs.current.autoDeleteRecordingsDays
    if (days <= 0) return
    scope.launch {
      val cutoff = nowSec - days * 86_400L
      db.userActivityDao().observeRecordings().first()
        .filter { it.status == "COMPLETED" && it.stopSeconds < cutoff }
        .forEach { old ->
          runCatching { if (old.filePath.isNotBlank()) File(old.filePath).delete() }
          db.userActivityDao().deleteRecording(old.id)
        }
    }
  }

  fun startImmediateCapture(recording: RecordingEntity) {
    if (activeJobs.containsKey(recording.id)) return
    val job = scope.launch {
      var outStream: OutputStream? = null
      var outPath = ""
      val nowSec = System.currentTimeMillis() / 1000L
      try {
        val safeName = recording.programTitle
          .replace(Regex("[^A-Za-z0-9_.-]"), "_")
          .take(40)
          .ifBlank { "recording_${recording.id}" }
        val fileName = "${safeName}_${recording.id}.ts"
        val customFolderUri = prefs.current.recordingsFolder
        outStream = if (customFolderUri.startsWith("content://")) {
          val dir = DocumentFile.fromTreeUri(context, Uri.parse(customFolderUri))
          val doc = dir?.createFile("video/mp2t", fileName)
          outPath = doc?.uri?.toString().orEmpty()
          doc?.uri?.let { context.contentResolver.openOutputStream(it) }
        } else {
          val folder = if (customFolderUri.isNotBlank()) {
            File(customFolderUri).apply { mkdirs() }
          } else {
            File(context.filesDir, "recordings").apply { mkdirs() }
          }
          val file = File(folder, fileName)
          outPath = file.absolutePath
          file.outputStream()
        }

        if (outStream == null) {
          failRecording(recording.id, "Cannot create output file")
          return@launch
        }

        db.userActivityDao().updateRecordingStatus(recording.id, "RECORDING", outPath)

        val ua = prefs.current.userAgent
        val req = Request.Builder().url(recording.streamUrl).apply {
          if (ua.isNotBlank()) header("User-Agent", ua)
        }.build()

        okHttp.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            failRecording(recording.id, "HTTP ${resp.code}")
            return@launch
          }
          val input = resp.body?.byteStream() ?: run {
            failRecording(recording.id, "Empty stream response")
            return@launch
          }
          val buffer = ByteArray(16 * 1024)
          val stopMs = recording.stopSeconds * 1000L
          // "Save catch-up": an archive recording started in the past ends at EOF or program length,
          // not when the wall clock passes an already elapsed stop time.
          val isCatchup = recording.startSeconds < nowSec - 60L
          val catchupLengthMs = (recording.stopSeconds - recording.startSeconds).coerceAtLeast(60L) * 1000L
          val startedWallMs = System.currentTimeMillis()
          while (true) {
            if (isCatchup) {
              if (System.currentTimeMillis() - startedWallMs >= catchupLengthMs) break
            } else if (System.currentTimeMillis() >= stopMs) break
            val read = input.read(buffer)
            if (read == -1) break
            outStream.write(buffer, 0, read)
          }
        }
        db.userActivityDao().updateRecordingStatus(recording.id, "COMPLETED", outPath)
        if (recording.repeatDaily) scheduleNextDaily(recording)
      } catch (e: Exception) {
        val current = db.userActivityDao().getRecording(recording.id)
        if (current?.status == "RECORDING") {
          failRecording(recording.id, e.message ?: "Stream interrupted")
        }
      } finally {
        runCatching { outStream?.close() }
        activeJobs.remove(recording.id)
      }
    }
    activeJobs[recording.id] = job
  }

  fun stopRecording(recordingId: Long) {
    activeJobs.remove(recordingId)?.cancel()
    scope.launch {
      val rec = db.userActivityDao().getRecording(recordingId)
      if (rec != null) {
        val nextStatus = if (rec.status == "SCHEDULED") "CANCELLED" else "COMPLETED"
        db.userActivityDao().updateRecordingStatus(recordingId, nextStatus, rec.filePath)
      }
    }
  }

  /** "Record every episode": schedule the next daily occurrence after a repeating recording ends. */
  private suspend fun scheduleNextDaily(recording: RecordingEntity) {
    val next = RecordingEntity(
      channelId = recording.channelId,
      channelName = recording.channelName,
      programTitle = recording.programTitle,
      programDesc = recording.programDesc,
      streamUrl = recording.streamUrl,
      startSeconds = recording.startSeconds + 86_400L,
      stopSeconds = recording.stopSeconds + 86_400L,
      status = "SCHEDULED",
      repeatDaily = true,
    )
    val id = db.userActivityDao().insertRecording(next)
    scheduleRecordingAlarm(next.copy(id = id))
  }

  private fun scheduleRecordingAlarm(recording: RecordingEntity) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val triggerMs = recording.startSeconds * 1000L
    val intent = Intent(context, RecordingAlarmReceiver::class.java).apply {
      putExtra(EXTRA_RECORDING_ID, recording.id)
    }
    val pi = PendingIntent.getBroadcast(
      context,
      recording.id.toInt() + 50_000,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
    }
  }

  companion object {
    const val EXTRA_RECORDING_ID = "extra_recording_id"
  }
}

class RecordingAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val id = intent.getLongExtra(RecordingManager.EXTRA_RECORDING_ID, -1L)
    if (id <= 0L) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = TvPlayerDatabase.getInstance(context)
        val rec = db.userActivityDao().getRecording(id)
        if (rec != null && rec.status == "SCHEDULED") {
          RecordingManager(context, db, PreferencesRepository(context)).startImmediateCapture(rec)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
