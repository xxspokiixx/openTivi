package com.greatest.player.core.reminders

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Reminders live in SharedPreferences (Fase 3): no Room table, no migration. */
@Singleton
class ReminderStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val reminderListType = object : TypeToken<List<Reminder>>() {}.type

    private val _reminders = MutableStateFlow(read())
    val reminders: StateFlow<List<Reminder>> = _reminders

    fun add(reminder: Reminder) {
        require(reminder.id.isNotBlank()) { "Reminder id must not be blank" }
        persist(sorted(_reminders.value.filterNot { it.id == reminder.id } + reminder))
    }

    fun remove(id: String) {
        persist(_reminders.value.filterNot { it.id == id })
    }

    fun list(): List<Reminder> = _reminders.value

    private fun read(): List<Reminder> {
        val json = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson<List<Reminder>>(json, reminderListType) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<Reminder>) {
        prefs.edit().putString(KEY, gson.toJson(list)).apply()
        _reminders.value = sorted(list)
    }

    companion object {
        const val KEY = "reminders"

        fun sorted(list: List<Reminder>): List<Reminder> = list.sortedBy { it.fireAt }
    }
}
