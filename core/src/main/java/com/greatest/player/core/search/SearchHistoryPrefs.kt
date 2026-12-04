package com.greatest.player.core.search

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Recent search queries, newest first, persisted as JSON in SharedPreferences. */
@Singleton
class SearchHistoryPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val queryListType = object : TypeToken<List<String>>() {}.type

    private val _queries = MutableStateFlow(read())
    val queries: StateFlow<List<String>> = _queries

    fun add(query: String) {
        val updated = merge(_queries.value, query)
        if (updated == _queries.value) return
        persist(updated)
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
        _queries.value = emptyList()
    }

    private fun read(): List<String> {
        val json = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson<List<String>>(json, queryListType)
                ?.map { normalize(it) }
                ?.filter { it.isNotEmpty() }
                ?.take(MAX)
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<String>) {
        prefs.edit().putString(KEY, gson.toJson(list)).apply()
        _queries.value = list
    }

    companion object {
        const val KEY = "search_history"
        const val MAX = 10

        fun normalize(query: String): String = query.trim()

        /** Pure rule shared by the store and its tests: dedupe ignoring case, cap at MAX. */
        fun merge(current: List<String>, query: String, max: Int = MAX): List<String> {
            val clean = normalize(query)
            if (clean.isEmpty()) return current
            return (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
                .take(max)
        }
    }
}
