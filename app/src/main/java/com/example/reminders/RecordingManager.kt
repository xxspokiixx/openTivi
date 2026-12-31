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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

data class RecordingOutput(val path: String, val stream: OutputStream)

class RecordingManager(
  private val context: Context,
  private val db: TvPlayerDatabase,
  private val prefs: PreferencesRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val okHttp = XtreamApiClient.defaultClient()
  private val activeJobs = ConcurrentHashMap<Long, Job>()
  private val activeCalls = ConcurrentHashMap<Long, Call>()

  /** Creates the destination file/stream for a recording (custom folder or app recordings dir). */
  fun openOutput(recording: RecordingEntity, extension: String): RecordingOutput? {
    val safeName = recording.programTitle
      .replace(Regex("[^A-Za-z0-9_.-]"), "_")
      .take(40)
      .ifBlank { "recording_${recording.id}" }
    val fileName = "${safeName}_${recording.id}.$extension"
    val mime = when (extension.lowercase()) {
      "mkv" -> "video/x-matroska"
      "mp4", "m4v" -> "video/mp4"
      "webm" -> "video/webm"
      else -> "video/mp2t"
    }
    val customFolderUri = prefs.current.recordingsFolder
    return if (customFolderUri.startsWith("content://")) {
      val dir = DocumentFile.fromTreeUri(context, Uri.parse(customFolderUri))
      val doc = dir?.createFile(mime, fileName)
      val stream = doc?.uri?.let { context.contentResolver.openOutputStream(it) }
      if (doc == null || stream == null) null
      else RecordingOutput(doc.uri.toString(), stream)
    } else {
      val folder = if (customFolderUri.isNotBlank()) {
        File(customFolderUri).apply { mkdirs() }
      } else {
        File(context.filesDir, "recordings").apply { mkdirs() }
      }
      val file = File(folder, fileName)
      runCatching { RecordingOutput(file.absolutePath, file.outputStream()) }.getOrNull()
    }
  }

  /** Picks a file extension for a VOD recording from the URL path (container sniffing is done by the player). */
  internal fun vodExtensionFor(url: String): String {
    val path = url.substringBefore('?').substringBefore('#')
    val ext = path.substringAfterLast('.', "").lowercase()
    return if (ext in setOf("mkv", "mp4", "m4v", "ts", "mov", "avi", "webm", "mpg", "mpeg")) ext else "mp4"
  }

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
    // VOD recordings use Long.MAX_VALUE as "record until EOF (or user stop)".
    val untilEof = recording.stopSeconds >= Long.MAX_VALUE / 2
    val job = scope.launch {
      var outStream: OutputStream? = null
      var outPath = ""
      val nowSec = System.currentTimeMillis() / 1000L
      try {
        val extension = if (untilEof) vodExtensionFor(recording.streamUrl) else "ts"
        val output = openOutput(recording, extension)
        if (output == null) {
          failRecording(recording.id, "Cannot create output file")
          return@launch
        }
        outStream = output.stream
        outPath = output.path

        db.userActivityDao().updateRecordingStatus(recording.id, "RECORDING", outPath)

        val ua = prefs.current.userAgent
        val req = Request.Builder().url(recording.streamUrl).apply {
          if (ua.isNotBlank()) header("User-Agent", ua)
        }.build()

        val call = okHttp.newCall(req)
        activeCalls[recording.id] = call
        call.execute().use { resp ->
          if (!resp.isSuccessful) {
            failRecording(recording.id, "HTTP ${resp.code}")
            return@launch
          }
          val input = resp.body?.byteStream() ?: run {
            failRecording(recording.id, "Empty stream response")
            return@launch
          }
          val buffer = ByteArray(16 * 1024)
          val stopMs = if (untilEof) Long.MAX_VALUE else recording.stopSeconds * 1000L
          // "Save catch-up": an archive recording started in the past ends at EOF or program length,
          // not when the wall clock passes an already elapsed stop time.
          val isCatchup = !untilEof && recording.startSeconds < nowSec - 60L
          val catchupLengthMs = (recording.stopSeconds - recording.startSeconds).coerceAtLeast(60L) * 1000L
          val startedWallMs = System.currentTimeMillis()
          while (currentCoroutineContext().isActive) {
            if (untilEof) {
              // Download until the stream ends or the user stops it.
            } else if (isCatchup) {
              if (System.currentTimeMillis() - startedWallMs >= catchupLengthMs) break
            } else if (System.currentTimeMillis() >= stopMs) break
            val read = input.read(buffer)
            if (read == -1) break
            outStream?.write(buffer, 0, read)
          }
        }
        db.userActivityDao().updateRecordingStatus(recording.id, "COMPLETED", outPath)
        if (recording.repeatDaily) scheduleNextDaily(recording)
      } catch (e: Exception) {
        // A user stop cancels the call/job; only a failure while still active is a real error.
        if (currentCoroutineContext().isActive) {
          val current = db.userActivityDao().getRecording(recording.id)
          if (current?.status == "RECORDING") {
            failRecording(recording.id, e.message ?: "Stream interrupted")
          }
        }
      } finally {
        runCatching { outStream?.close() }
        activeCalls.remove(recording.id)
        activeJobs.remove(recording.id)
      }
    }
    activeJobs[recording.id] = job
  }

  fun stopRecording(recordingId: Long) {
    activeCalls.remove(recordingId)?.cancel()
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
