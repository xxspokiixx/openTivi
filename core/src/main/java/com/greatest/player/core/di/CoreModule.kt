package com.greatest.player.core.di

import android.content.Context
import androidx.room.Room
import com.greatest.player.core.data.db.ChannelDao
import com.greatest.player.core.data.db.ChannelHealthDao
import com.greatest.player.core.data.db.EpgDao
import com.greatest.player.core.data.db.EngineOverrideDao
import com.greatest.player.core.data.db.PlaybackStatsDao
import com.greatest.player.core.data.db.RecordingDao
import com.greatest.player.core.data.db.GreatestDatabase
import com.greatest.player.core.data.db.Migrations
import com.greatest.player.core.data.db.PlaybackDao
import com.greatest.player.core.data.db.PlaylistDao
import com.greatest.player.core.player.VideoUpscaler
import com.greatest.player.core.player.anime4k.Anime4kUpscaler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GreatestDatabase =
        Room.databaseBuilder(context, GreatestDatabase::class.java, "greatest.db")
            .addMigrations(*Migrations.ALL)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun providePlaylistDao(database: GreatestDatabase): PlaylistDao = database.playlistDao()

    @Provides
    fun provideVodDao(database: GreatestDatabase): com.greatest.player.core.data.db.VodDao =
        database.vodDao()

    @Provides
    fun provideChannelDao(database: GreatestDatabase): ChannelDao = database.channelDao()

    @Provides
    fun provideEpgDao(database: GreatestDatabase): EpgDao = database.epgDao()

    @Provides
    fun providePlaybackDao(database: GreatestDatabase): PlaybackDao = database.playbackDao()

    @Provides
    fun provideChannelHealthDao(database: GreatestDatabase): ChannelHealthDao =
        database.channelHealthDao()

    @Provides
    fun provideEngineOverrideDao(database: GreatestDatabase): EngineOverrideDao =
        database.engineOverrideDao()

    @Provides
    fun provideRecordingDao(database: GreatestDatabase): RecordingDao =
        database.recordingDao()

    @Provides
    fun providePlaybackStatsDao(database: GreatestDatabase): PlaybackStatsDao =
        database.playbackStatsDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

    @Provides
    @Singleton
    fun provideUpscaler(): VideoUpscaler = Anime4kUpscaler()

    /** App-lifetime scope for fire-and-forget writes started from lifecycle callbacks. */
    @Provides
    @Singleton
    fun provideApplicationScope(): kotlinx.coroutines.CoroutineScope =
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        )
}
