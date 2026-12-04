package com.greatest.player.core.parental

import android.content.Context
import com.greatest.player.core.guide.GuidePrefs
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
    private val guidePrefs: GuidePrefs,
) {
    private val prefs =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<ParentalState> = _state

    private val _sessionUnlocked = MutableStateFlow(false)
    val sessionUnlocked: StateFlow<Boolean> = _sessionUnlocked

    private val _failedAttempts = MutableStateFlow(prefs.getInt(KEY_FAILED, 0))
    val failedAttempts: StateFlow<Int> = _failedAttempts

    private val _lockedUntil = MutableStateFlow(prefs.getLong(KEY_LOCKED_UNTIL, 0L))
    val lockedUntil: StateFlow<Long> = _lockedUntil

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
        if (ok) {
            resetFailures()
            _sessionUnlocked.value = true
        } else {
            recordFailure()
        }
        return ok
    }

    /** True on the attempt that reaches the five-failure lockout. */
    fun recordFailure(): Boolean {
        if (isLockedOut()) return false
        if (_lockedUntil.value != 0L) resetFailures() // an expired lockout starts a fresh count
        val attempts = _failedAttempts.value + 1
        _failedAttempts.value = attempts
        val until = if (attempts >= MAX_ATTEMPTS) {
            System.currentTimeMillis() + LOCKOUT_MS
        } else {
            0L
        }
        prefs.edit()
            .putInt(KEY_FAILED, attempts)
            .putLong(KEY_LOCKED_UNTIL, until)
            .apply()
        _lockedUntil.value = until
        return until != 0L
    }

    fun resetFailures() {
        prefs.edit().putInt(KEY_FAILED, 0).putLong(KEY_LOCKED_UNTIL, 0L).apply()
        _failedAttempts.value = 0
        _lockedUntil.value = 0L
    }

    fun isLockedOut(): Boolean = System.currentTimeMillis() < _lockedUntil.value

    fun requiresPin(action: String): Boolean = guidePrefs.requiresPin(action)

    /** ODD API contract alias. */
    fun requirePinFor(action: String): Boolean = requiresPin(action)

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
        const val KEY_FAILED = "parental_failed_attempts"
        const val KEY_LOCKED_UNTIL = "parental_locked_until"
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_MS = 30_000L
    }
}
