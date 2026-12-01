package com.greatest.player.core.parental

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ParentalState(
    val hasPin: Boolean = false,
    val lockedGroups: Set<String> = emptySet(),
)

/**
 * Parental control store (S4 v0.3): a salted-hash PIN and locked channel groups.
 * The session unlock lives in memory only and resets with the process.
 */
@Singleton
class ParentalPrefs @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<ParentalState> = _state

    private val _sessionUnlocked = MutableStateFlow(false)
    val sessionUnlocked: StateFlow<Boolean> = _sessionUnlocked

    fun setPin(pin: String?) {
        if (pin == null) {
            prefs.edit().remove(KEY_PIN).apply()
        } else {
            prefs.edit().putString(KEY_PIN, PinHash.hash(pin)).apply()
        }
        if (pin == null) {
            prefs.edit().putStringSet(KEY_LOCKED, emptySet()).apply()
            _sessionUnlocked.value = false
        }
        _state.value = read()
    }

    fun toggleLockedGroup(group: String) {
        val current = _state.value.lockedGroups.toMutableSet()
        if (!current.add(group)) {
            current.remove(group)
        }
        prefs.edit().putStringSet(KEY_LOCKED, current).apply()
        _state.value = read()
    }

    fun verify(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN, null) ?: return false
        val ok = PinHash.verify(pin, stored)
        if (ok) _sessionUnlocked.value = true
        return ok
    }

    fun lockSession() {
        _sessionUnlocked.value = false
    }

    /** True when a channel's group is visible right now. */
    fun allows(groupName: String?): Boolean {
        val locked = _state.value.lockedGroups
        if (locked.isEmpty() || _sessionUnlocked.value) return true
        return groupName == null || groupName !in locked
    }

    private fun read() = ParentalState(
        hasPin = prefs.getString(KEY_PIN, null) != null,
        lockedGroups = prefs.getStringSet(KEY_LOCKED, emptySet()).orEmpty().toSet(),
    )

    private companion object {
        const val KEY_PIN = "parental_pin_hash"
        const val KEY_LOCKED = "parental_locked_groups"
    }
}
