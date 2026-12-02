package com.greatest.player.core.sync

import com.google.gson.Gson
import com.greatest.player.core.data.db.ChannelDao
import com.greatest.player.core.data.db.PlaybackDao
import com.greatest.player.core.data.db.PlaybackPositionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Multi-device sync client (v0.4 sync, S1): pushes the device's full local state to the
 * configured server, receives the merged state and applies it. One round trip per sync.
 *
 * Favorites apply as a set union (see sync-server README); positions apply
 * last-write-wins by updatedAt. Channels are matched across devices by URL.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val prefs: SyncPrefs,
    private val channelDao: ChannelDao,
    private val playbackDao: PlaybackDao,
    private val client: OkHttpClient,
) {

    private val gson = Gson()
    private val mutex = Mutex()
    private val json = "application/json".toMediaType()

    private val _status = MutableStateFlow("")
    /** Human-readable last sync outcome for the Settings screens. */
    val status: StateFlow<String> = _status

    /** Debounced entry point for change events (favorite toggle, position save). */
    fun requestSync(scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch { syncNow(force = false) }
    }

    suspend fun syncNow(force: Boolean = true) {
        val config = prefs.config.value
        if (!config.enabled) {
            if (force) _status.value = "Sync not configured"
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - config.lastSyncAt < DEBOUNCE_MS) return
        mutex.withLock {
            runCatching { performSync(config) }
                .onSuccess { message ->
                    prefs.markSynced(System.currentTimeMillis(), message)
                    _status.value = message ?: "Synced"
                }
                .onFailure { failure ->
                    _status.value = "Sync failed: ${failure.message}"
                }
        }
    }

    private suspend fun performSync(config: SyncConfig): String? {
        val local = gatherLocalState()
        val payload = gson.toJson(
            mapOf(
                "deviceId" to config.deviceId,
                "favorites" to local.favorites,
                "positions" to local.positions,
            ),
        )
        val body = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("${config.url}/sync/${config.token}/merge")
                .post(payload.toRequestBody(json))
                .build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                response.body?.string() ?: error("empty response")
            }
        }
        val merged = gson.fromJson(body, MergedResponse::class.java)
        applyMerged(merged)
        return "Synced (${merged.favorites.size} fav, ${merged.positions.size} pos)"
    }

    private suspend fun gatherLocalState(): SyncState {
        val now = System.currentTimeMillis()
        val channels = channelDao.all()
        val byId = channels.associateBy { it.id }
        val urlOf = { channelId: Long -> byId[channelId]?.url }
        return SyncState(
            favorites = channels.filter { it.isFavorite }
                .map { SyncFavorite(it.url, now) },
            positions = playbackDao.all()
                .mapNotNull { position ->
                    urlOf(position.channelId)?.let {
                        SyncPosition(it, position.positionMs, position.durationMs, position.updatedAt)
                    }
                },
        )
    }

    private suspend fun applyMerged(merged: MergedResponse) {
        val channels = channelDao.all()
        val byUrl = channels.associateBy { it.url }

        val favoriteUrls = merged.favorites.map { it.url }.toSet()
        channels.forEach { channel ->
            val shouldBeFavorite = channel.url in favoriteUrls
            if (channel.isFavorite != shouldBeFavorite) {
                channelDao.setFavorite(channel.id, shouldBeFavorite)
            }
        }
        merged.positions.forEach { position ->
            byUrl[position.url]?.let { channel ->
                playbackDao.upsert(
                    PlaybackPositionEntity(
                        channelId = channel.id,
                        positionMs = position.positionMs,
                        durationMs = position.durationMs,
                        updatedAt = position.updatedAt,
                    ),
                )
            }
        }
    }

    /** Server response shape; field names match the sync-server contract. */
    private data class MergedResponse(
        val favorites: List<SyncFavorite> = emptyList(),
        val positions: List<SyncPosition> = emptyList(),
    )

    private companion object {
        const val DEBOUNCE_MS = 60_000L
    }
}
