package com.example.auto

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.TvPlayerDatabase
import com.example.data.prefs.PreferencesRepository
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pure browse-tree builder for Android Auto & MediaLibraryService (also unit-testable).
 */
object TvAutoBrowseTree {
  const val ROOT_ID = "tiviplayer_root"
  const val CAT_FAVORITES = "cat_favorites"
  const val CAT_ALL_CHANNELS = "cat_all_channels"
  const val CAT_GROUPS = "cat_groups"
  const val GROUP_PREFIX = "group_"
  const val CHANNEL_PREFIX = "channel_"

  fun buildRootItem(title: String): MediaItem =
    MediaItem.Builder()
      .setMediaId(ROOT_ID)
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(title)
          .setIsBrowsable(true)
          .setIsPlayable(false)
          .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
          .build(),
      )
      .build()

  fun buildTopCategories(
    favoritesTitle: String,
    allChannelsTitle: String,
    groupsTitle: String,
  ): List<MediaItem> = listOf(
    browsableFolder(CAT_FAVORITES, favoritesTitle),
    browsableFolder(CAT_ALL_CHANNELS, allChannelsTitle),
    browsableFolder(CAT_GROUPS, groupsTitle),
  )

  fun buildChildrenForParent(
    parentId: String,
    channels: List<ChannelEntity>,
    groups: List<ChannelGroupEntity>,
  ): List<MediaItem> {
    val visibleGroups = groups.filter { it.isVisible && !it.isBlocked }
    val blockedGroupIds = groups.filter { it.isBlocked || !it.isVisible }.map { it.id }.toSet()
    val allowedChannels = channels.filter { it.isVisible && !it.isBlocked && it.groupId !in blockedGroupIds }
    val groupNames = groups.associateBy({ it.id }, { it.customName ?: it.name })

    return when {
      parentId == ROOT_ID -> buildTopCategories("Favorites", "All channels", "Groups")
      parentId == CAT_FAVORITES -> allowedChannels.filter { it.isFavorite }.map { channelMediaItem(it, groupNames[it.groupId]) }
      parentId == CAT_ALL_CHANNELS -> allowedChannels.map { channelMediaItem(it, groupNames[it.groupId]) }
      parentId == CAT_GROUPS -> visibleGroups.map { grp ->
        browsableFolder("$GROUP_PREFIX${grp.id}", grp.customName ?: grp.name)
      }
      parentId.startsWith(GROUP_PREFIX) -> {
        val groupId = parentId.removePrefix(GROUP_PREFIX).toLongOrNull() ?: return emptyList()
        allowedChannels.filter { it.groupId == groupId }.map { channelMediaItem(it, groupNames[it.groupId]) }
      }
      else -> emptyList()
    }
  }

  fun channelMediaItem(channel: ChannelEntity, groupName: String?, resolvedUrl: String? = null): MediaItem {
    val metaBuilder = MediaMetadata.Builder()
      .setTitle(channel.displayName)
      .setSubtitle(groupName ?: "Live TV")
      .setArtist(groupName ?: "Live TV")
      .setIsBrowsable(false)
      .setIsPlayable(true)
      .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
    if (!channel.logo.isNullOrBlank() && channel.logo.startsWith("http", ignoreCase = true)) {
      metaBuilder.setArtworkUri(Uri.parse(channel.logo))
    }
    return MediaItem.Builder()
      .setMediaId("$CHANNEL_PREFIX${channel.id}")
      .setMediaMetadata(metaBuilder.build())
      .apply { if (!resolvedUrl.isNullOrBlank()) setUri(resolvedUrl) }
      .build()
  }

  private fun browsableFolder(id: String, title: String): MediaItem =
    MediaItem.Builder()
      .setMediaId(id)
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(title)
          .setIsBrowsable(true)
          .setIsPlayable(false)
          .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
          .build(),
      )
      .build()
}

@OptIn(UnstableApi::class)
class TvAutoMediaService : MediaLibraryService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var db: TvPlayerDatabase
  private lateinit var prefsRepo: PreferencesRepository
  private lateinit var player: ExoPlayer
  private var mediaLibrarySession: MediaLibrarySession? = null

  private var cachedOrderedChannels: List<ChannelEntity> = emptyList()
  private var currentChannelId: Long = -1L

  private fun <T> futureResult(block: suspend () -> T): ListenableFuture<T> =
    CallbackToFutureAdapter.getFuture { completer ->
      serviceScope.launch {
        try {
          completer.set(block())
        } catch (t: Throwable) {
          completer.setException(t)
        }
      }
      "TvAutoMediaServiceFuture"
    }

  override fun onCreate() {
    super.onCreate()
    db = TvPlayerDatabase.getInstance(applicationContext)
    prefsRepo = PreferencesRepository(applicationContext)
    DrivingGuard.start(applicationContext)
    serviceScope.launch {
      DrivingGuard.speedMetersPerSecond.collect {
        val prefs = prefsRepo.current
        if (
          VideoMotionGuard.isGuarded(
            DrivingGuard.currentSpeedMetersPerSecond(),
            prefs.videoInMotion,
            prefs.videoMotionThresholdKmh,
          ) && ::player.isInitialized && player.isPlaying
        ) {
          player.pause()
        }
      }
    }

    val ua = prefsRepo.current.userAgent.ifBlank { "TiviPlayer/1.0 (Android Auto)" }
    val httpFactory = DefaultHttpDataSource.Factory()
      .setUserAgent(ua)
      .setAllowCrossProtocolRedirects(true)

    player = ExoPlayer.Builder(this)
      .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(httpFactory))
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(C.USAGE_MEDIA)
          .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
          .build(),
        true,
      )
      .setHandleAudioBecomingNoisy(true)
      .build()
    player.addListener(object : Player.Listener {
      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        mediaItem?.localConfiguration?.uri?.toString()?.let { CarPlaybackSource.set(it) }
      }
    })

    val launchIntent = Intent(this, MainActivity::class.java)
    val sessionActivity = PendingIntent.getActivity(
      this,
      0,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val prevBtn = CommandButton.Builder(CommandButton.ICON_PREVIOUS)
      .setDisplayName(getString(R.string.previous_channel))
      .setSessionCommand(SessionCommand(CMD_PREV_CHANNEL, Bundle.EMPTY))
      .build()
    val nextBtn = CommandButton.Builder(CommandButton.ICON_NEXT)
      .setDisplayName(getString(R.string.next_channel))
      .setSessionCommand(SessionCommand(CMD_NEXT_CHANNEL, Bundle.EMPTY))
      .build()

    mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
      .setSessionActivity(sessionActivity)
      .setCustomLayout(ImmutableList.of(prevBtn, nextBtn))
      .build()
  }

  private val libraryCallback = object : MediaLibrarySession.Callback {
    override fun onConnect(
      session: MediaSession,
      controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult {
      val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
        .add(SessionCommand(CMD_PREV_CHANNEL, Bundle.EMPTY))
        .add(SessionCommand(CMD_NEXT_CHANNEL, Bundle.EMPTY))
        .build()
      return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
        .setAvailableSessionCommands(sessionCommands)
        .setAvailablePlayerCommands(Player.Commands.Builder().addAllCommands().build())
        .build()
    }

    override fun onCustomCommand(
      session: MediaSession,
      controller: MediaSession.ControllerInfo,
      customCommand: SessionCommand,
      args: Bundle,
    ): ListenableFuture<SessionResult> = futureResult {
      when (customCommand.customAction) {
        CMD_PREV_CHANNEL -> zapAutoChannel(-1)
        CMD_NEXT_CHANNEL -> zapAutoChannel(1)
      }
      SessionResult(SessionResult.RESULT_SUCCESS)
    }

    override fun onGetLibraryRoot(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> = futureResult {
      LibraryResult.ofItem(TvAutoBrowseTree.buildRootItem(getString(R.string.auto_root_title)), params)
    }

    override fun onGetChildren(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      parentId: String,
      page: Int,
      pageSize: Int,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = futureResult {
      val items = withContext(Dispatchers.IO) {
        if (parentId == TvAutoBrowseTree.ROOT_ID) {
          TvAutoBrowseTree.buildTopCategories(
            favoritesTitle = getString(R.string.favorites),
            allChannelsTitle = getString(R.string.all_channels),
            groupsTitle = getString(R.string.auto_groups_title),
          )
        } else {
          val channels = db.channelDao().observeAllLight().first()
          val groups = db.channelGroupDao().observeAll().first()
          cachedOrderedChannels = channels.filter { it.isVisible && !it.isBlocked }
          TvAutoBrowseTree.buildChildrenForParent(parentId, channels, groups)
        }
      }
      val start = (page * pageSize).coerceAtMost(items.size)
      val end = (start + pageSize).coerceAtMost(items.size)
      LibraryResult.ofItemList(ImmutableList.copyOf(items.subList(start, end)), params)
    }

    override fun onGetItem(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> = futureResult {
      if (!mediaId.startsWith(TvAutoBrowseTree.CHANNEL_PREFIX)) {
        return@futureResult LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
      }
      val chId = mediaId.removePrefix(TvAutoBrowseTree.CHANNEL_PREFIX).toLongOrNull()
        ?: return@futureResult LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
      val ch = withContext(Dispatchers.IO) { db.channelDao().getById(chId) }
        ?: return@futureResult LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
      LibraryResult.ofItem(TvAutoBrowseTree.channelMediaItem(ch, null, ch.url), null)
    }

    override fun onAddMediaItems(
      mediaSession: MediaSession,
      controller: MediaSession.ControllerInfo,
      mediaItems: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> = futureResult {
      if (DrivingGuard.isGuarded(prefsRepo.current)) return@futureResult mutableListOf()
      val resolved = withContext(Dispatchers.IO) {
        val channels = db.channelDao().observeAllLight().first()
        cachedOrderedChannels = channels.filter { it.isVisible && !it.isBlocked }
        val groups = db.channelGroupDao().observeAll().first().associateBy({ it.id }, { it.customName ?: it.name })
        val udpProxy = prefsRepo.current.udpProxy
        mediaItems.mapNotNull { item ->
          val chId = item.mediaId.removePrefix(TvAutoBrowseTree.CHANNEL_PREFIX).toLongOrNull()
          val ch = chId?.let { id -> channels.find { it.id == id } } ?: return@mapNotNull null
          currentChannelId = ch.id
          prefsRepo.setLong("lastPlayedChannelId", ch.id)
          val fullUrl = db.channelDao().getUrlById(ch.id) ?: ch.url
          val url = rewriteProxy(fullUrl, udpProxy)
          TvAutoBrowseTree.channelMediaItem(ch, groups[ch.groupId], url)
        }.toMutableList()
      }
      resolved
    }

    override fun onSearch(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      query: String,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> = futureResult {
      val matches = withContext(Dispatchers.IO) {
        db.channelDao().observeAllLight().first()
          .filter { it.isVisible && !it.isBlocked && it.displayName.contains(query, ignoreCase = true) }
      }
      session.notifySearchResultChanged(browser, query, matches.size, params)
      LibraryResult.ofVoid()
    }

    override fun onGetSearchResult(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      query: String,
      page: Int,
      pageSize: Int,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = futureResult {
      val matches = withContext(Dispatchers.IO) {
        val groups = db.channelGroupDao().observeAll().first().associateBy({ it.id }, { it.customName ?: it.name })
        db.channelDao().observeAllLight().first()
          .filter { it.isVisible && !it.isBlocked && it.displayName.contains(query, ignoreCase = true) }
          .map { TvAutoBrowseTree.channelMediaItem(it, groups[it.groupId]) }
      }
      val start = (page * pageSize).coerceAtMost(matches.size)
      val end = (start + pageSize).coerceAtMost(matches.size)
      LibraryResult.ofItemList(ImmutableList.copyOf(matches.subList(start, end)), params)
    }
  }

  private suspend fun zapAutoChannel(delta: Int) {
    val channels = withContext(Dispatchers.IO) {
      cachedOrderedChannels.ifEmpty {
        db.channelDao().observeAllLight().first().filter { it.isVisible && !it.isBlocked }
      }
    }
    if (channels.isEmpty()) return
    if (DrivingGuard.isGuarded(prefsRepo.current)) {
      player.pause()
      return
    }
    val curIdx = channels.indexOfFirst { it.id == currentChannelId }
    val nextIdx = if (curIdx == -1) 0 else ((curIdx + delta) % channels.size + channels.size) % channels.size
    val nextChannel = channels[nextIdx]
    currentChannelId = nextChannel.id
    val fullUrl = db.channelDao().getUrlById(nextChannel.id) ?: nextChannel.url
    val url = rewriteProxy(fullUrl, prefsRepo.current.udpProxy)
    player.setMediaItem(TvAutoBrowseTree.channelMediaItem(nextChannel, null, url))
    player.prepare()
    player.play()
  }

  private fun rewriteProxy(url: String, udpProxy: String): String {
    if (udpProxy.isBlank()) return url
    val trimmed = udpProxy.trim().removePrefix("http://").removePrefix("https://")
    if (url.startsWith("udp://@", ignoreCase = true)) {
      return "http://$trimmed/udp/${url.removePrefix("udp://@")}"
    }
    if (url.startsWith("rtp://@", ignoreCase = true)) {
      return "http://$trimmed/rtp/${url.removePrefix("rtp://@")}"
    }
    return url
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
    mediaLibrarySession

  override fun onTaskRemoved(rootIntent: Intent?) {
    if (!player.playWhenReady) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    CarPlaybackSource.clear()
    mediaLibrarySession?.release()
    mediaLibrarySession = null
    player.release()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val CMD_PREV_CHANNEL = "com.example.auto.PREV_CHANNEL"
    const val CMD_NEXT_CHANNEL = "com.example.auto.NEXT_CHANNEL"
  }
}
