package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.db.ReminderEntity
import com.example.data.db.TvPlayerDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

object ReminderBus {
  private val _triggeredReminders = MutableSharedFlow<ReminderEntity>(extraBufferCapacity = 8)
  val triggeredReminders: SharedFlow<ReminderEntity> = _triggeredReminders.asSharedFlow()

  fun emit(reminder: ReminderEntity) {
    _triggeredReminders.tryEmit(reminder)
  }
}

class ReminderScheduler(private val context: Context) {
  fun schedule(reminder: ReminderEntity, minutesBefore: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val triggerAtMs = (reminder.programStartSeconds - minutesBefore * 60L) * 1000L
    if (triggerAtMs <= System.currentTimeMillis()) {
      ReminderBus.emit(reminder)
      return
    }
    val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
      putExtra(EXTRA_REMINDER_ID, reminder.id)
    }
    val pi = PendingIntent.getBroadcast(
      context,
      reminder.id.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
    }
  }

  fun cancel(reminderId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ReminderAlarmReceiver::class.java)
    val pi = PendingIntent.getBroadcast(
      context,
      reminderId.toInt(),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pi != null) alarmManager.cancel(pi)
  }

  companion object {
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val CHANNEL_ID = "tiviplayer_reminders"
  }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
    if (id <= 0L) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = TvPlayerDatabase.getInstance(context)
        val reminder = db.userActivityDao().getReminder(id)
        if (reminder != null) {
          ReminderBus.emit(reminder)
          postReminderNotification(context, reminder)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun postReminderNotification(context: Context, reminder: ReminderEntity) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val ch = NotificationChannel(
        ReminderScheduler.CHANNEL_ID,
        context.getString(R.string.my_reminders),
        NotificationManager.IMPORTANCE_HIGH,
      )
      nm.createNotificationChannel(ch)
    }
    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
      putExtra("watch_channel_id", reminder.channelId)
    }
    val pi = PendingIntent.getActivity(
      context,
      reminder.id.toInt(),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notif = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("${reminder.channelName}: ${reminder.programTitle}")
      .setContentText(context.getString(R.string.watch))
      .setContentIntent(pi)
      .setAutoCancel(true)
      .build()
    try {
      nm.notify(reminder.id.toInt() + 10_000, notif)
    } catch (_: SecurityException) {
      // POST_NOTIFICATIONS not granted
    }
  }
}
