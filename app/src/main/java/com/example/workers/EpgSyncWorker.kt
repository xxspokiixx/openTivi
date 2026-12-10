package com.example.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.db.TvPlayerDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.data.repo.PlaylistRepository
import java.util.concurrent.TimeUnit

class EpgSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val db = TvPlayerDatabase.getInstance(applicationContext)
    val prefs = PreferencesRepository(applicationContext)
    val repo = PlaylistRepository(applicationContext, db, prefs)
    return if (repo.updateAllEpg().isSuccess) Result.success() else Result.retry()
  }

  companion object {
    private const val WORK_NAME = "tiviplayer_epg_periodic_sync"

    fun schedule(context: Context, intervalHours: Int) {
      val wm = WorkManager.getInstance(context)
      if (intervalHours <= 0) {
        wm.cancelUniqueWork(WORK_NAME)
        return
      }
      val req = PeriodicWorkRequestBuilder<EpgSyncWorker>(
        intervalHours.toLong().coerceAtLeast(1L),
        TimeUnit.HOURS,
      ).build()
      wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
  }
}
