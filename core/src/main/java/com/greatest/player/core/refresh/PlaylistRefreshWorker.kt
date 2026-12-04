package com.greatest.player.core.refresh

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.greatest.player.core.guide.GuidePrefs
import com.greatest.player.core.playlists.PlaylistRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Periodic playlist + EPG refresh (S4 v0.2). Runs every 12 hours when a network is
 * available; a failing playlist never blocks the others.
 */
@HiltWorker
class PlaylistRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: PlaylistRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        repository.refreshAll()
        // Playlists that failed are retried on the next periodic run.
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "playlist_refresh_periodic"

        fun schedule(context: Context, repeatIntervalHours: Long? = null) {
            val hours = repeatIntervalHours
                ?: GuidePrefs(context).settings.value.updateIntervalHours.toLong()
            val request = PeriodicWorkRequestBuilder<PlaylistRefreshWorker>(
                hours,
                TimeUnit.HOURS,
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
