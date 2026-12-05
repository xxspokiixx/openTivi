package com.greatest.player.core.recording

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** A scheduled recording with pre/post-roll margins (Fase 4, no Room migration). */
data class RecordingPlan(
    val channelId: Long,
    val name: String,
    val url: String,
    val startAt: Long,
    val durationMs: Long,
    val beforeMin: Int,
    val afterMin: Int,
)

/** Scheduled plans live in SharedPreferences("greatest") alongside the other Fase 3/4 state. */
@Singleton
class RecordingPlanPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val listType = object : TypeToken<List<RecordingPlan>>() {}.type
    private val _plans = MutableStateFlow(read())
    val plans: StateFlow<List<RecordingPlan>> = _plans

    fun add(plan: RecordingPlan) {
        persist(_plans.value.filterNot { it.sameSlot(plan) } + plan)
    }

    fun remove(plan: RecordingPlan) {
        persist(_plans.value.filterNot { it.sameSlot(plan) })
    }

    private fun read(): List<RecordingPlan> {
        val json = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson<List<RecordingPlan>>(json, listType) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<RecordingPlan>) {
        prefs.edit().putString(KEY, gson.toJson(list)).apply()
        _plans.value = list.sortedBy { fireAt(it) }
    }

    private fun RecordingPlan.sameSlot(other: RecordingPlan): Boolean =
        channelId == other.channelId && startAt == other.startAt

    companion object {
        const val KEY = "recording_plans"

        /** Alarm time: the pre-roll margin starts recording before the programme. */
        fun fireAt(plan: RecordingPlan): Long = plan.startAt - plan.beforeMin * 60_000L

        /** Recording end: programme duration plus the post-roll margin. */
        fun endAt(plan: RecordingPlan): Long =
            plan.startAt + plan.durationMs + plan.afterMin * 60_000L
    }
}
