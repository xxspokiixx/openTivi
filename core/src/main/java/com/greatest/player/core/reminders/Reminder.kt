package com.greatest.player.core.reminders

data class Reminder(
    val id: String,
    val playlistId: Long,
    val tvgId: String,
    val title: String,
    val startAt: Long,
    val minutesBefore: Int,
    val channelName: String,
) {
    /** Alarm time in epoch milliseconds. */
    val fireAt: Long get() = startAt - minutesBefore * 60_000L
}
