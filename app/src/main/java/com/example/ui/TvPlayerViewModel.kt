package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.EpisodeEntity
import com.example.data.db.HistoryProgramEntity
import com.example.data.db.MovieCategoryEntity
import com.example.data.db.MovieEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.RecordingEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SearchQueryEntity
import com.example.data.db.SeriesCategoryEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.TvPlayerDatabase
import com.example.data.db.TvgChannelEntity
import com.example.data.db.TvgProgramEntity
import com.example.data.db.TvgSourceEntity
import com.example.data.network.AppUpdate
import com.example.data.network.AppVersion
import com.example.data.network.UpdateChecker
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.BufferSizeOption
import com.example.data.prefs.ChannelSortOrder
import com.example.data.prefs.DecoderMode
import com.example.data.prefs.DisplayMode
import com.example.data.prefs.MultiViewScreen
import com.example.data.prefs.MultiViewScreenSet
import com.example.data.prefs.MultiViewSpec
import com.example.data.prefs.RemoteAction
import com.example.data.prefs.RemoteBindings
import com.example.data.prefs.RemoteContext
import com.example.data.prefs.RemoteKey
import com.example.data.prefs.MpvPreset
import com.example.data.prefs.PinInputMethod
import com.example.data.prefs.PinUnlockDuration
import com.example.data.prefs.PinVerifyResult
import com.example.data.prefs.PlayerEngine
import com.example.data.repo.isMihogarPlaylist
import com.example.data.prefs.PreferencesRepository
import com.example.data.repo.PlaylistRepository
import com.example.data.repo.SearchResults
import com.example.player.PlaybackUiState
import com.example.player.PlayerController
import com.example.player.TrackOption
import com.example.reminders.RecordingManager
import com.example.reminders.ReminderBus
import com.example.reminders.ReminderScheduler
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioEpisode
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import com.example.strorrent.TorrentStreamBridge
import com.example.titan.RangerVodBridge
import com.example.titan.VodEpisode
import com.example.workers.EpgSyncWorker
import android.app.ActivityManager
import android.util.Log
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Index of the episode following [currentIndex], or null when the current one is the last. */
internal fun <T> nextEpisodeIndex(items: List<T>, currentIndex: Int): Int? =
  (currentIndex + 1).takeIf { it in items.indices }

/** Keeps the same release source across episodes when available. */
internal fun selectNextStream(
  streams: List<StremioStream>,
  preferredAddon: StremioAddon?,
  preferredBingeGroup: String,
): StremioStream? =
  streams.firstOrNull {
    it.addon == preferredAddon && it.bingeGroup.isNotBlank() && it.bingeGroup == preferredBingeGroup
  } ?: streams.firstOrNull { it.addon == preferredAddon }
    ?: streams.firstOrNull()

/** Dialog state lives here because MainActivity disposes section content during fullscreen playback. */
data class StrorrentDialogState(
  val meta: StremioMeta? = null,
  val episodesMode: Boolean = true,
  val season: Int = 1,
  val episode: Int = 1,
  val selectedEpisode: StremioEpisode? = null,
  val seriesEpisodes: List<StremioEpisode> = emptyList(),
  val streams: List<StremioStream> = emptyList(),
  val activeTab: StremioAddon = StremioAddon.TORRENTIO,
  val status: String = "",
  val playbackOpen: Boolean = false,
)

private data class StrorrentQueue(
  val meta: StremioMeta,
  val episodes: List<StremioEpisode>,
  val index: Int,
  val debridKey: String,
  val addon: StremioAddon,
  val bingeGroup: String,
)

/** Explicit "All" selection; null means "not chosen yet" and resolves to the first category. */
const val ALL_CATEGORIES_ID = -1L

enum class MainSection {
  TV,
  MIHOGAR,
  VODXUGAR,
  SERIESXUGAR,
  STRORRENT,
  MOVIES,
  SHOWS,
  RECORDINGS,
  MY_LIST,
  SEARCH,
}

enum class SettingsCategory {
  ROOT,
  GENERAL,
  PLAYLISTS,
  EPG,
  APPEARANCE,
  PLAYBACK,
  REMOTE_CONTROL,
  PARENTAL_CONTROLS,
  OTHER,
  ABOUT,
}

sealed class GroupSelection {
  data object AllChannels : GroupSelection()
  data object Favorites : GroupSelection()
  data object History : GroupSelection()
  data class CustomOrPlaylistGroup(val groupId: Long) : GroupSelection()
}

sealed class ActiveOverlay {
  data object None : ActiveOverlay()
  data class ChannelOptions(val channelId: Long) : ActiveOverlay()
  data class GroupOptions(val groupId: Long) : ActiveOverlay()
  data class ProgramDetails(val channel: ChannelEntity, val program: TvgProgramEntity?) : ActiveOverlay()
  data object Settings : ActiveOverlay()
  data object AddPlaylistWizard : ActiveOverlay()
  data object AddEpgSource : ActiveOverlay()
  data object ManageGroups : ActiveOverlay()
  data class CopyMoveChannels(val sourceGroupId: Long) : ActiveOverlay()
  data class CustomRecording(val channel: ChannelEntity?) : ActiveOverlay()
  data class PinPrompt(val title: String, val mode: PinDialogMode, val onVerifiedAction: PendingPinAction) : ActiveOverlay()
}

enum class PinDialogMode {
  VERIFY,
  CREATE_NEW,
  CHANGE_EXISTING,
}

enum class PendingPinAction {
  OPEN_SETTINGS,
  OPEN_PLAYLISTS,
  OPEN_TV_GUIDE,
  OPEN_CHANNEL_OPTIONS,
  OPEN_GROUP_OPTIONS,
  PLAY_BLOCKED_CHANNEL,
  SETUP_PIN,
  CHANGE_PIN,
  UNLOCK_START,
}

data class TvUiSessionState(
  val section: MainSection = MainSection.TV,
  val isNavExpanded: Boolean? = null,
  val isGroupsPanelOpen: Boolean = false,
  val groupSelection: GroupSelection = GroupSelection.AllChannels,
  val selectedChannelId: Long = -1L,
  val playingChannelId: Long = -1L,
  val previousChannelId: Long = -1L,
  val multiviewChannelIds: List<Long> = emptyList(),
  val activeMultiviewSlot: Int = 0,
  val enlargedMultiviewSlot: Int? = null,
  val isCornerLayout: Boolean = false,
  val multiViewCorner: Int = 0,
  val isKeepingSound: Boolean = false,
  val activeAudioSlot: Int = 0,
  val isMultiview: Boolean = false,
  val isFullscreen: Boolean = false,
  val isVodFullscreen: Boolean = false,
  val currentVodTitle: String = "",
  val currentVodUrl: String = "",
  val currentMovieId: Long = -1L,
  val currentEpisodeId: Long = -1L,
  val currentSeriesId: Long = -1L,
  val currentRecordingId: Long = -1L,
  val hasNextEpisode: Boolean = false,
  val introEndMs: Long = 0L,
  val introSkipped: Boolean = false,
  val activeOverlay: ActiveOverlay = ActiveOverlay.None,
  val settingsCategory: SettingsCategory = SettingsCategory.ROOT,
  val pendingBlockedChannel: ChannelEntity? = null,
  val isSessionPinUnlocked: Boolean = false,
  val pinErrorMessage: String? = null,
  val pinLockoutRemainingSec: Int = 0,
  val epgDayOffset: Int = 0, // -1 yesterday, 0 today, +1 tomorrow
  val isLoading: Boolean = false,
  val playlistsLoaded: Boolean = false,
  val isPlayerOsdVisible: Boolean = true,
  val pendingMultiviewMenuAction: Int? = null,
  val statusBanner: String? = null,
  val reorderModeGroupId: Long? = null,
  val searchQuery: String = "",
  val searchResults: SearchResults = SearchResults(),
  val isSearching: Boolean = false,
  val activeReminderPopup: ReminderEntity? = null,
  val selectedMovieCategoryId: Long? = null,
  val selectedSeriesCategoryId: Long? = null,
  val inspectedMovie: MovieEntity? = null,
  val inspectedSeries: SeriesEntity? = null,
  val inspectedSeriesEpisodes: List<EpisodeEntity> = emptyList(),
  val allTvgChannels: List<TvgChannelEntity> = emptyList(),
  val availableUpdate: AppUpdate? = null,
  val updateProgress: Float? = null,
  val downloadedUpdatePath: String? = null,
  val pendingInstallPath: String? = null,
)

data class TvPlayerScreenState(
  val prefs: AppPreferences = AppPreferences(),
  val playlists: List<PlaylistEntity> = emptyList(),
  val groups: List<ChannelGroupEntity> = emptyList(),
  val channels: List<ChannelEntity> = emptyList(),
  val epgSources: List<TvgSourceEntity> = emptyList(),
  val programsByChannelXmlId: Map<String, List<TvgProgramEntity>> = emptyMap(),
  val movieCategories: List<MovieCategoryEntity> = emptyList(),
  val movies: List<MovieEntity> = emptyList(),
  val seriesCategories: List<SeriesCategoryEntity> = emptyList(),
  val series: List<SeriesEntity> = emptyList(),
  val recordings: List<RecordingEntity> = emptyList(),
  val reminders: List<ReminderEntity> = emptyList(),
  val history: List<HistoryProgramEntity> = emptyList(),
  val searchQueries: List<SearchQueryEntity> = emptyList(),
  val playback: PlaybackUiState = PlaybackUiState(),
  val session: TvUiSessionState = TvUiSessionState(),
)

class TvPlayerViewModel(application: Application) : AndroidViewModel(application) {
  private suspend fun fullUrlFor(channel: ChannelEntity): String =
    withContext(Dispatchers.IO) { db.channelDao().getUrlById(channel.id) ?: channel.url }

  private val db = TvPlayerDatabase.getInstance(application)
  val prefsRepo = PreferencesRepository(application)
  val playlistRepo = PlaylistRepository(application, db, prefsRepo)
  val playerController = PlayerController(application)
  private val reminderScheduler = ReminderScheduler(application)
  private val recordingManager = RecordingManager(application, db, prefsRepo)
  private val updateChecker = UpdateChecker()

  private val sessionState = MutableStateFlow(TvUiSessionState())
  val clockSeconds = MutableStateFlow(System.currentTimeMillis() / 1000L)
  private val _strorrentDialog = MutableStateFlow(StrorrentDialogState())
  val strorrentDialog: StateFlow<StrorrentDialogState> = _strorrentDialog.asStateFlow()

  fun updateStrorrentDialog(transform: (StrorrentDialogState) -> StrorrentDialogState) {
    _strorrentDialog.update(transform)
  }
  private var xugarSeriesId = ""
  private var xugarEpisodes: List<VodEpisode> = emptyList()
  private var xugarEpisodeIndex = -1
  private var strorrentQueue: StrorrentQueue? = null
  private var activeXtreamSeries: SeriesEntity? = null
  private var autoStartedLastChannel = false
  private var cachedProgramsRef: List<TvgProgramEntity>? = null
  private var cachedProgramMap: Map<String, List<TvgProgramEntity>> = emptyMap()

  private val lowRamDevice: Boolean by lazy {
    val app = getApplication<Application>()
    val manager = app.getSystemService(ActivityManager::class.java)
    val memInfo = ActivityManager.MemoryInfo().also { manager?.getMemoryInfo(it) }
    manager?.isLowRamDevice == true || memInfo.totalMem < 2L * 1024 * 1024 * 1024
  }

  private val nowSec = System.currentTimeMillis() / 1000L
  // Weak 32-bit TVs cannot hold a 3-day EPG (129k rows) plus 16k channels without GC storms.
  private val epgProgramsFlow = playlistRepo.observeEpgProgramsWindow(
    nowSec - if (lowRamDevice) 6 * 3600L else 86400L,
    nowSec + if (lowRamDevice) 18 * 3600L else 2 * 86400L,
  )

  private val coreDataFlow = combine(
    prefsRepo.state,
    playlistRepo.playlists,
    playlistRepo.groups,
    playlistRepo.channels,
    playlistRepo.epgSources,
  ) { prefs, playlists, groups, channels, sources ->
    CoreBundle(prefs, playlists, groups, channels, sources)
  }

  private val vodDataFlow = combine(
    playlistRepo.movieCategories,
    playlistRepo.movies,
    playlistRepo.seriesCategories,
    playlistRepo.series,
    epgProgramsFlow,
  ) { mCats, movies, sCats, series, progs ->
    VodEpgBundle(mCats, movies, sCats, series, progs)
  }

  private val activityDataFlow = combine(
    playlistRepo.recordings,
    playlistRepo.reminders,
    playlistRepo.history,
    playlistRepo.searchQueries,
  ) { recs, rems, hist, queries ->
    ActivityBundle(recs, rems, hist, queries)
  }

  val uiState: StateFlow<TvPlayerScreenState> = combine(
    coreDataFlow,
    vodDataFlow,
    activityDataFlow,
    playerController.uiState,
    sessionState,
  ) { core, vodEpg, act, playback, session ->
    // Playback ticks and session state emit frequently; avoid re-grouping 100k+ EPG rows each time.
    val progMap = if (vodEpg.programs === cachedProgramsRef) {
      cachedProgramMap
    } else {
      cachedProgramsRef = vodEpg.programs
      cachedProgramMap = vodEpg.programs.groupBy { it.xmltvChannelId }
      cachedProgramMap
    }
    TvPlayerScreenState(
      prefs = core.prefs,
      playlists = core.playlists,
      groups = core.groups,
      channels = core.channels,
      epgSources = core.sources,
      programsByChannelXmlId = progMap,
      movieCategories = vodEpg.movieCategories,
      movies = vodEpg.movies,
      seriesCategories = vodEpg.seriesCategories,
      series = vodEpg.series,
      recordings = act.recordings,
      reminders = act.reminders,
      history = if (core.prefs.isIncognitoEnabled) emptyList() else act.history,
      searchQueries = if (core.prefs.isIncognitoEnabled) emptyList() else act.queries,
      playback = playback,
      session = session,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TvPlayerScreenState(),
  )

  init {
    viewModelScope.launch {
      // The bundled catalog uses direct HLS URLs, so no token refresh is needed at startup.
      playlistRepo.ensureMiHogarPlaylist()
    }
    viewModelScope.launch {
      while (isActive) {
        delay(15_000L)
        clockSeconds.value = System.currentTimeMillis() / 1000L
      }
    }
    viewModelScope.launch {
      ReminderBus.triggeredReminders.collect { rem ->
        sessionState.update { it.copy(activeReminderPopup = rem) }
      }
    }
    viewModelScope.launch {
      playerController.playbackEnded.collect { onPlaybackEnded() }
    }
    viewModelScope.launch {
      // One-time terms gate, including installs made before termsAcceptedOnce existed.
      if (prefsRepo.current.acceptedTermsOfUseVersion >= 1 && !prefsRepo.current.termsAcceptedOnce) {
        prefsRepo.setBoolean("termsAcceptedOnce", true)
      }
      // Do not flash the add-playlist screen while Room is still loading.
      playlistRepo.playlists.first()
      sessionState.update { it.copy(playlistsLoaded = true) }
    }
    viewModelScope.launch {
      // TiviMate "PIN on app start": gate the session before any content is shown.
      delay(120L)
      val p = prefsRepo.current
      if (p.parentalEnabled && p.requirePinOnStart && p.pinHash.isNotBlank() &&
        !sessionState.value.isSessionPinUnlocked
      ) {
        requestPinFor(PendingPinAction.UNLOCK_START, "Enter PIN", PinDialogMode.VERIFY)
      }
    }
    viewModelScope.launch {
      // Warm a bounded set of images so the first section render is instant.
      delay(300L)
      if (lowRamDevice) return@launch
      val state = uiState.value
      val app = getApplication<Application>()
      val maxImages = 16
      val images = (state.channels.mapNotNull { it.logo } +
        state.movies.mapNotNull { it.image } +
        state.series.mapNotNull { it.image })
        .filter { it.isNotBlank() }
        .distinct()
        .take(maxImages)
      withContext(Dispatchers.IO) {
        images.forEach { url ->
          runCatching {
            app.imageLoader.enqueue(ImageRequest.Builder(app).data(url).size(256).build())
          }
        }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      // On weak TVs avoid wiping/reinserting the whole catalog on every launch; manual
      // refresh and the 12h timer keep it current. Mi Hogar live licenses still refresh
      // on every launch because they are reissued per run.
      val nowMs = System.currentTimeMillis()
      val minIntervalMs = if (lowRamDevice) 12 * 60 * 60 * 1000L else 0L
      if (nowMs - prefsRepo.lastPlaylistSyncMs() < minIntervalMs) {
        runCatching { playlistRepo.syncMihogarLivePlaylists(force = false) }
        return@launch
      }
      runCatching { playlistRepo.updateAllPlaylists(mihogarForce = false) }
        .onSuccess { prefsRepo.setLastPlaylistSyncMs(nowMs) }
        .onFailure { Log.e("TvPlayerViewModel", "startup playlist refresh failed", it) }
    }
    viewModelScope.launch(Dispatchers.IO) {
      // Mi Hogar live lineup refreshes automatically while the app stays open.
      while (isActive) {
        delay(30 * 60 * 1000L)
        runCatching { playlistRepo.syncMihogarLivePlaylists(force = false) }
      }
    }
    viewModelScope.launch {
      playlistRepo.ensureXtreamEpgSources()
      if (prefsRepo.current.shouldUpdateTvGuideOnAppStart) {
        playlistRepo.updateAllEpg()
      }
      if (prefsRepo.current.turnOnLastChannel && !autoStartedLastChannel) {
        autoStartedLastChannel = true
        val targetId = prefsRepo.current.lastPlayedChannelId
        if (targetId > 0L) {
          val ch = db.channelDao().getById(targetId)
          if (ch != null) {
            playChannel(ch, goFullscreen = true)
          }
        }
      }
    }
  }

  fun acceptTerms() {
    prefsRepo.commitTermsAccepted()
  }

  /** The terms dialog is a clean-install-only event: persist immediately on decline too. */
  fun markTermsDialogShown() {
    prefsRepo.commitTermsAccepted()
  }

  fun selectSection(section: MainSection) {
    if (section == MainSection.TV && prefsRepo.current.parentalEnabled &&
      prefsRepo.current.requirePinForTvGuide && !sessionState.value.isSessionPinUnlocked
    ) {
      requestPinFor(PendingPinAction.OPEN_TV_GUIDE, "Enter PIN for TV guide")
      return
    }
    sessionState.update {
      it.copy(
        section = section,
        activeOverlay = ActiveOverlay.None,
        isGroupsPanelOpen = false,
      )
    }
  }

  fun toggleNavExpanded(defaultExpanded: Boolean = false) {
    sessionState.update { it.copy(isNavExpanded = !(it.isNavExpanded ?: defaultExpanded)) }
  }

  fun setNavExpanded(expanded: Boolean) {
    sessionState.update { it.copy(isNavExpanded = expanded) }
  }

  fun toggleGroupsPanel() {
    sessionState.update { it.copy(isGroupsPanelOpen = !it.isGroupsPanelOpen) }
  }

  fun setGroupsPanelOpen(open: Boolean) {
    sessionState.update { it.copy(isGroupsPanelOpen = open) }
  }

  fun selectGroup(selection: GroupSelection) {
    sessionState.update {
      it.copy(
        groupSelection = selection,
        isGroupsPanelOpen = false,
        reorderModeGroupId = null,
      )
    }
  }

  fun shiftEpgDay(offset: Int) {
    sessionState.update { it.copy(epgDayOffset = offset.coerceIn(-1, 1)) }
  }

  fun focusChannel(channel: ChannelEntity) {
    sessionState.update { it.copy(selectedChannelId = channel.id) }
  }

  fun playChannel(channel: ChannelEntity, goFullscreen: Boolean = false) {
    val prefs = prefsRepo.current
    if (channel.isBlocked && prefs.parentalEnabled && !sessionState.value.isSessionPinUnlocked) {
      sessionState.update { it.copy(pendingBlockedChannel = channel) }
      requestPinFor(PendingPinAction.PLAY_BLOCKED_CHANNEL, "Enter PIN for blocked channel")
      return
    }
    if (!channel.isBlocked && prefs.pinUnlockDuration == PinUnlockDuration.UNTIL_UNBLOCKED_CHANNEL) {
      sessionState.update { it.copy(isSessionPinUnlocked = false) }
    }

    viewModelScope.launch {
    // The list query truncates long URL strings to stay under the 2 MB CursorWindow limit.
    val fullUrl = fullUrlFor(channel)

    if (channel.useExternalPlayer || prefs.useExternalPlayer) {
      val ok = playerController.openInExternalPlayer(fullUrl, channel.displayName)
      if (!ok) {
        showStatus("No external players found for this format")
      }
      return@launch
    }

    val prevState = sessionState.value
    if (prevState.currentRecordingId > 0L) {
      runCatching { db.userActivityDao().updateRecordingProgress(prevState.currentRecordingId, playerController.uiState.value.positionMs) }
    }
    val prev = prevState.playingChannelId.takeIf { it > 0L && it != channel.id }
      ?: prevState.previousChannelId
    sessionState.update {
      it.copy(
        selectedChannelId = channel.id,
        playingChannelId = channel.id,
        previousChannelId = prev,
        isFullscreen = goFullscreen || it.isFullscreen,
        isVodFullscreen = false,
        currentRecordingId = -1L,
      )
    }

    // Titan portal streams (MPEG-TS with MPEG-2 audio) need the mpvRx engine; direct extra
    // streams (TVMas/MiHogarTV HLS) keep the user's engine and prefs so ExoPlayer handles them.
    val isTitanChannel = fullUrl.startsWith("titan://")
    val playbackPrefs = if (isTitanChannel) {
      prefs.copy(
        userAgent = "Mozilla/5.0",
        // Mi Hogar streams include MPEG-2 audio that ExoPlayer's MediaCodec renderer cannot decode.
        playerEngine = if (playerController.mpvController.isSupportedOnDevice()) PlayerEngine.MPVRX else prefs.playerEngine,
      )
    } else prefs
    if (isTitanChannel) {
      viewModelScope.launch {
        try {
          var liveUrl = com.example.titan.RangerVodBridge.playLive(getApplication(), fullUrl)
          if (liveUrl == null) {
            // Portal licenses can expire between syncs: refresh XuGar TV and retry once with the fresh license.
            showStatus("Refreshing channel license...")
            val freshUrl = refreshMihogarChannelUrl(channel)
            if (freshUrl != null && freshUrl != fullUrl) {
              liveUrl = com.example.titan.RangerVodBridge.playLive(getApplication(), freshUrl)
            }
          }
          if (liveUrl != null) {
            playerController.playMedia(liveUrl, channel.displayName, playbackPrefs)
            prefsRepo.setLong("lastPlayedChannelId", channel.id)
          } else {
            showStatus("Could not start this channel")
          }
        } catch (t: Throwable) {
          Log.e("TvPlayerViewModel", "live playback failed", t)
          showStatus("Could not start this channel")
        }
      }
      return@launch
    }
    val resolvedUrl = playlistRepo.rewriteUdpProxy(fullUrl, prefs.udpProxy)
    playerController.playMedia(resolvedUrl, channel.displayName, playbackPrefs)
    prefsRepo.setLong("lastPlayedChannelId", channel.id)

    viewModelScope.launch {
      // A long playlist sync can hold the only writer connection; losing watch history must not crash playback.
      runCatching {
        val now = System.currentTimeMillis()
        db.channelDao().recordWatch(channel.id, now, 10L)
        if (prefsRepo.current.isIncognitoEnabled) return@runCatching
        val currentProg = currentProgramFor(channel)
        db.userActivityDao().insertHistory(
          HistoryProgramEntity(
            channelId = channel.id,
            channelName = channel.displayName,
            channelLogo = channel.logo,
            programTitle = currentProg?.title ?: channel.displayName,
            programDesc = currentProg?.description.orEmpty(),
            programStartSeconds = currentProg?.startEpochSeconds ?: 0L,
            programStopSeconds = currentProg?.stopEpochSeconds ?: 0L,
            lastTurnOnTime = now,
          ),
        )
      }.onFailure { Log.w("TvPlayerViewModel", "playback bookkeeping skipped: ${it.message}") }
    }
    }
  }

  /** Re-syncs XuGar TV licenses after a failed titan start and returns the channel's fresh URL. */
  private suspend fun refreshMihogarChannelUrl(channel: ChannelEntity): String? {
    val playlist = uiState.value.playlists.firstOrNull { isMihogarPlaylist(it) } ?: return null
    playlistRepo.syncMihogarLive(playlist, force = true)
    return runCatching { db.channelDao().getUrlById(channel.id) }.getOrNull()
  }

  fun zapChannel(delta: Int, visibleChannels: List<ChannelEntity>) {
    if (visibleChannels.isEmpty()) return
    val currentId = sessionState.value.playingChannelId
    val idx = visibleChannels.indexOfFirst { it.id == currentId }
    val nextIdx = if (idx == -1) 0 else ((idx + delta) % visibleChannels.size + visibleChannels.size) % visibleChannels.size
    playChannel(visibleChannels[nextIdx], goFullscreen = sessionState.value.isFullscreen)
  }

  fun switchToPreviousChannel(allChannels: List<ChannelEntity>) {
    val prevId = sessionState.value.previousChannelId
    val prevCh = allChannels.find { it.id == prevId } ?: return
    playChannel(prevCh, goFullscreen = sessionState.value.isFullscreen)
  }

  fun setFullscreen(fullscreen: Boolean) {
    sessionState.update {
      it.copy(
        isFullscreen = fullscreen,
        isVodFullscreen = if (!fullscreen) false else it.isVodFullscreen,
      )
    }
  }

  fun playMovie(movie: MovieEntity, resume: Boolean) {
    viewModelScope.launch {
    val prefs = prefsRepo.current
    val fullUrl = withContext(Dispatchers.IO) { db.vodDao().getMovieUrlById(movie.id) } ?: movie.url
    if (prefs.useExternalPlayer) {
      if (!playerController.openInExternalPlayer(fullUrl, movie.name)) {
        showStatus("No external players found for this format")
      }
      return@launch
    }
    val startMs = if (resume && movie.lastPlayedPositionMs > 0L) movie.lastPlayedPositionMs else 0L
    clearSeriesQueues()
    sessionState.update {
      it.copy(
        inspectedMovie = null,
        isVodFullscreen = true,
        isFullscreen = true,
        currentVodTitle = movie.name,
        currentVodUrl = fullUrl,
        currentMovieId = movie.id,
        currentEpisodeId = -1L,
      )
    }
    playerController.playMedia(fullUrl, movie.name, prefs, startMs)
    }
  }

  /** Plays a loopback HLS URL produced by the Titan Ranger SDK for VOD xugar. */
  fun playVodUrl(
    url: String,
    title: String,
    seriesId: String = "",
    episodes: List<VodEpisode> = emptyList(),
    episodeIndex: Int = -1,
  ) {
    activeXtreamSeries = null
    xugarSeriesId = seriesId
    xugarEpisodes = episodes
    xugarEpisodeIndex = episodeIndex
    val prefs = prefsRepo.current
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        currentVodTitle = title,
        currentVodUrl = url,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        hasNextEpisode = hasNextQueuedEpisode(),
        // shortcut: 90s intro window when the provider exposes no intro markers.
        introEndMs = if (episodes.isNotEmpty()) 90_000L else 0L,
        introSkipped = false,
      )
    }
    // Torrent files are sparse while libtorrent fills them; ExoPlayer's Matroska extractor
    // chokes on the zero-filled holes, mpv reads them as they arrive.
    val enginePrefs = if (url.startsWith("file://")) prefs.copy(playerEngine = PlayerEngine.MPVRX) else prefs
    playerController.playMedia(url, title, enginePrefs)
  }

  /** Plays a resolved Stremio stream and remembers the series episode order for auto-advance. */
  fun playStrorrentStream(
    url: String,
    meta: StremioMeta,
    episodes: List<StremioEpisode>,
    episodeIndex: Int,
    debridKey: String,
    stream: StremioStream,
  ) {
    strorrentQueue = StrorrentQueue(meta, episodes, episodeIndex, debridKey, stream.addon, stream.bingeGroup)
    val ep = episodes.getOrNull(episodeIndex)
    val title = if (ep != null) "${meta.name} S${ep.season}E${ep.number}" else meta.name
    playVodUrl(url, title)
    if (ep != null) {
      viewModelScope.launch(Dispatchers.IO) {
        val segment = runCatching { StremioClient.introSegment(meta.imdbId, ep.season, ep.number) }
          .getOrDefault(null)
        val endMs = when {
          segment == null -> 90_000L
          segment.endMs < 0L -> 0L // IntroDB verified this episode has no intro
          else -> segment.endMs
        }
        withContext(Dispatchers.Main.immediate) {
          val state = sessionState.value
          if (state.isVodFullscreen && state.currentVodTitle == title) {
            sessionState.update { it.copy(introEndMs = endMs, introSkipped = false) }
          }
        }
      }
    }
  }

  /** Netflix-style one-click skip from the intro window to its end boundary. */
  fun skipIntro() {
    val endMs = sessionState.value.introEndMs
    if (endMs > 0L) {
      sessionState.update { it.copy(introSkipped = true) }
      playerController.seekTo(endMs)
    }
  }

  private fun hasNextQueuedEpisode(): Boolean {
    if (xugarEpisodes.isNotEmpty()) {
      return nextEpisodeIndex(xugarEpisodes, xugarEpisodeIndex) != null
    }
    val queue = strorrentQueue
    return queue != null && nextEpisodeIndex(queue.episodes, queue.index) != null
  }

  fun playEpisode(series: SeriesEntity, episode: EpisodeEntity, resume: Boolean) {
    viewModelScope.launch {
    val prefs = prefsRepo.current
    clearSeriesQueues()
    activeXtreamSeries = series
    val (fullUrl, hasNext) = withContext(Dispatchers.IO) {
      val eps = db.vodDao().getEpisodesForSeriesLight(series.id)
      val idx = eps.indexOfFirst { it.id == episode.id }
      val url = db.vodDao().getEpisodeUrlById(episode.id) ?: episode.url
      url to (idx >= 0 && nextEpisodeIndex(eps, idx) != null)
    }
    val startMs = if (resume && episode.lastPlayedPositionMs > 0L) episode.lastPlayedPositionMs else 0L
    val title = "${series.name} • S${episode.seasonNumber}E${episode.episodeNumber} ${episode.title}"
    sessionState.update {
      it.copy(
        inspectedSeries = null,
        isVodFullscreen = true,
        isFullscreen = true,
        currentVodTitle = title,
        currentVodUrl = fullUrl,
        currentMovieId = -1L,
        currentSeriesId = series.id,
        currentEpisodeId = episode.id,
        hasNextEpisode = hasNext,
        introEndMs = 90_000L,
        introSkipped = false,
      )
    }
    playerController.playMedia(fullUrl, title, prefs, startMs)
    withContext(Dispatchers.IO) {
      db.vodDao().updateSeriesLastEpisode(series.id, episode.id, System.currentTimeMillis())
    }
    }
  }

  private fun clearSeriesQueues() {
    xugarSeriesId = ""
    xugarEpisodes = emptyList()
    xugarEpisodeIndex = -1
    strorrentQueue = null
    activeXtreamSeries = null
  }

  /** Manual "next episode" action from the credits button, independent of the autoplay setting. */
  fun skipToNextEpisode() {
    onPlaybackEnded(force = true)
  }

  private fun onPlaybackEnded(force: Boolean = false) {
    val state = sessionState.value
    if (!state.isVodFullscreen || (!force && !prefsRepo.current.autoPlayNextEpisode)) return
    if (state.currentEpisodeId > 0L && state.currentSeriesId > 0L) {
      advanceXtreamEpisode(state.currentSeriesId, state.currentEpisodeId)
    } else if (xugarEpisodes.isNotEmpty()) {
      advanceXugarEpisode()
    } else if (strorrentQueue != null) {
      advanceStrorrentEpisode()
    }
  }

  private fun advanceXtreamEpisode(seriesId: Long, episodeId: Long) {
    viewModelScope.launch {
      val episodes = db.vodDao().getEpisodesForSeriesLight(seriesId)
      val index = episodes.indexOfFirst { it.id == episodeId }
      val next = if (index >= 0) nextEpisodeIndex(episodes, index)?.let { episodes[it] } else null
      val series = activeXtreamSeries?.takeIf { it.id == seriesId }
      val state = sessionState.value
      if (next != null && series != null && state.isVodFullscreen && state.currentEpisodeId == episodeId) {
        playEpisode(series, next, resume = false)
      } else if (state.currentEpisodeId == episodeId) {
        exitVodPlayback()
      }
    }
  }

  private fun advanceXugarEpisode() {
    val episodes = xugarEpisodes
    val currentIndex = xugarEpisodeIndex
    val seriesId = xugarSeriesId
    val nextIndex = nextEpisodeIndex(episodes, currentIndex)
    if (nextIndex == null) {
      exitVodPlayback()
      return
    }
    val next = episodes[nextIndex]
    viewModelScope.launch {
      val state = sessionState.value
      if (!state.isVodFullscreen || xugarEpisodes !== episodes || xugarEpisodeIndex != currentIndex) return@launch
      val url = RangerVodBridge.playVod(getApplication(), next.id, next.name, seriesId)
      if (url != null && sessionState.value.isVodFullscreen && xugarEpisodeIndex == currentIndex) {
        playVodUrl(url, next.name, seriesId, episodes, nextIndex)
      } else if (url == null) {
        showStatus("Could not start next episode")
        exitVodPlayback()
      }
    }
  }

  private fun advanceStrorrentEpisode() {
    val queue = strorrentQueue ?: return
    val nextIndex = nextEpisodeIndex(queue.episodes, queue.index)
    if (nextIndex == null) {
      exitVodPlayback()
      return
    }
    val nextEp = queue.episodes[nextIndex]
    viewModelScope.launch {
      if (!sessionState.value.isVodFullscreen || strorrentQueue !== queue) return@launch
      val streams = runCatching {
        StremioClient.streams(queue.meta, nextEp.season, nextEp.number, queue.debridKey)
      }.getOrDefault(emptyList())
      val chosen = selectNextStream(streams, queue.addon, queue.bingeGroup)
      if (chosen == null) {
        showStatus("No streams for next episode")
        exitVodPlayback()
        return@launch
      }
      TorrentStreamBridge.stop()
      val url = if (chosen.url != null) chosen.url else TorrentStreamBridge.resolve(getApplication(), chosen)
      if (url == null) {
        showStatus("Could not start next episode")
        exitVodPlayback()
      } else if (sessionState.value.isVodFullscreen && strorrentQueue === queue) {
        strorrentQueue = queue.copy(index = nextIndex)
        playVodUrl(url, "${queue.meta.name} S${nextEp.season}E${nextEp.number}")
      }
    }
  }

  fun exitVodPlayback() {
    clearSeriesQueues()
    val state = sessionState.value
    val pb = playerController.uiState.value
    viewModelScope.launch {
      if (state.currentMovieId > 0L) {
        db.vodDao().updateMovieProgress(state.currentMovieId, pb.positionMs, pb.durationMs, System.currentTimeMillis())
      } else if (state.currentEpisodeId > 0L) {
        db.vodDao().updateEpisodeProgress(state.currentEpisodeId, pb.positionMs, pb.durationMs)
      } else if (state.currentRecordingId > 0L) {
        db.userActivityDao().updateRecordingProgress(state.currentRecordingId, pb.positionMs)
      }
    }
    playerController.stop()
    sessionState.update {
      it.copy(
        isVodFullscreen = false,
        isFullscreen = false,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        currentSeriesId = -1L,
        currentRecordingId = -1L,
        hasNextEpisode = false,
        introEndMs = 0L,
        introSkipped = false,
        currentVodTitle = "",
        currentVodUrl = "",
        playingChannelId = -1L,
      )
    }
  }

  fun inspectMovie(movie: MovieEntity?) {
    sessionState.update { it.copy(inspectedMovie = movie) }
  }

  fun inspectSeries(series: SeriesEntity?) {
    sessionState.update { it.copy(inspectedSeries = series, inspectedSeriesEpisodes = emptyList()) }
    if (series != null) {
      viewModelScope.launch {
        val eps = playlistRepo.loadEpisodesForSeries(series)
        sessionState.update { it.copy(inspectedSeriesEpisodes = eps) }
      }
    }
  }

  fun toggleMovieFavorite(movie: MovieEntity) {
    viewModelScope.launch {
      val next = !movie.isFavorite
      db.vodDao().setMovieFavorite(movie.id, next)
      sessionState.update {
        it.copy(inspectedMovie = it.inspectedMovie?.takeIf { m -> m.id == movie.id }?.copy(isFavorite = next))
      }
    }
  }

  fun toggleSeriesFavorite(series: SeriesEntity) {
    viewModelScope.launch {
      val next = !series.isFavorite
      db.vodDao().setSeriesFavorite(series.id, next)
      sessionState.update {
        it.copy(inspectedSeries = it.inspectedSeries?.takeIf { s -> s.id == series.id }?.copy(isFavorite = next))
      }
    }
  }

  fun selectMovieCategory(categoryId: Long?) {
    sessionState.update { it.copy(selectedMovieCategoryId = categoryId) }
  }

  fun selectSeriesCategory(categoryId: Long?) {
    sessionState.update { it.copy(selectedSeriesCategoryId = categoryId) }
  }

  fun toggleMultiview(secondaryChannel: ChannelEntity?) {
    if (secondaryChannel == null) exitMultiview()
    else addMultiviewScreen(secondaryChannel)
  }

  /** Resolves any channel into a URL the ExoPlayer multiview slots can play (titan:// → Ranger loopback). */
  private suspend fun multiviewUrlFor(channel: ChannelEntity, prefs: AppPreferences): String {
    val full = fullUrlFor(channel)
    if (full.startsWith("titan://")) {
      val live = runCatching { com.example.titan.RangerVodBridge.playLive(getApplication(), full) }.getOrNull()
      if (live != null) return live
    }
    return playlistRepo.rewriteUdpProxy(full, prefs.udpProxy)
  }

  fun startMultiview(secondChannel: ChannelEntity) {
    viewModelScope.launch {
    val prefs = prefsRepo.current
    val currentIds = sessionState.value.multiviewChannelIds
    val primaryId = currentIds.firstOrNull()
      ?: sessionState.value.playingChannelId.takeIf { it > 0L }
      ?: secondChannel.id
    val newList = listOf(primaryId, secondChannel.id).take(MultiViewSpec.MAX_SCREENS)
    val resolvedUrl = multiviewUrlFor(secondChannel, prefs)
    playerController.playMultiviewSlot(1, resolvedUrl, prefs, activeAudioSlot = 0)
    sessionState.update {
      it.copy(
        isMultiview = true,
        isFullscreen = true,
        multiviewChannelIds = newList,
        activeMultiviewSlot = 0,
        enlargedMultiviewSlot = null,
        isPlayerOsdVisible = true,
      )
    }
    }
  }

  fun addMultiviewScreen(channel: ChannelEntity) {
    val current = sessionState.value
    if (!current.isMultiview || current.multiviewChannelIds.isEmpty()) {
      startMultiview(channel)
      return
    }
    if (current.multiviewChannelIds.size >= MultiViewSpec.MAX_SCREENS) {
      showStatus(getApplication<Application>().getString(com.example.R.string.multiview_max_reached))
      return
    }
    // Reserve the slot before the IO suspension so rapid adds cannot bypass the 9-screen cap.
    val nextSlot = current.multiviewChannelIds.size
    sessionState.update {
      it.copy(
        multiviewChannelIds = it.multiviewChannelIds + channel.id,
        activeMultiviewSlot = nextSlot,
        isPlayerOsdVisible = true,
      )
    }
    viewModelScope.launch {
      val prefs = prefsRepo.current
      val resolvedUrl = multiviewUrlFor(channel, prefs)
      playerController.playMultiviewSlot(nextSlot, resolvedUrl, prefs, activeAudioSlot = nextSlot)
    }
  }

  fun changeMultiviewSlotChannel(slot: Int, channel: ChannelEntity) {
    val current = sessionState.value
    if (slot !in current.multiviewChannelIds.indices) return
    val updated = current.multiviewChannelIds.toMutableList().apply { this[slot] = channel.id }
    if (slot == 0) {
      sessionState.update { it.copy(multiviewChannelIds = updated) }
      playChannel(channel, goFullscreen = true)
      return
    }
    viewModelScope.launch {
      val prefs = prefsRepo.current
      val resolvedUrl = multiviewUrlFor(channel, prefs)
      sessionState.update { it.copy(multiviewChannelIds = updated) }
      playerController.playMultiviewSlot(slot, resolvedUrl, prefs, current.activeMultiviewSlot)
    }
  }

  fun removeMultiviewScreen(slot: Int) {
    val current = sessionState.value
    if (current.multiviewChannelIds.size <= 2) {
      exitMultiview()
      return
    }
    if (slot !in current.multiviewChannelIds.indices) return
    val updated = current.multiviewChannelIds.toMutableList().apply { removeAt(slot) }
    val nextActive = current.activeMultiviewSlot.coerceIn(0, updated.lastIndex)
    val nextEnlarged = when (val enlarged = current.enlargedMultiviewSlot) {
      null -> null
      slot -> null
      in (slot + 1)..current.multiviewChannelIds.lastIndex -> enlarged - 1
      else -> enlarged
    }
    val prefs = prefsRepo.current
    val allChannels = uiState.value.channels
    sessionState.update {
      it.copy(
        playingChannelId = updated.firstOrNull() ?: it.playingChannelId,
        multiviewChannelIds = updated,
        activeMultiviewSlot = nextActive,
        enlargedMultiviewSlot = nextEnlarged,
      )
    }
    if (slot == 0) {
      allChannels.find { it.id == updated[0] }?.let { ch0 -> playChannel(ch0, goFullscreen = true) }
    }
    viewModelScope.launch {
      for (s in 1 until updated.size) {
        allChannels.find { it.id == updated[s] }?.let { ch ->
          val resolved = multiviewUrlFor(ch, prefs)
          playerController.playMultiviewSlot(s, resolved, prefs, nextActive)
        }
      }
      playerController.trimMultiviewPlayers(updated.size)
      playerController.updateMultiviewAudioFocus(nextActive)
    }
  }

  fun selectMultiviewSlot(slot: Int) {
    val current = sessionState.value
    if (slot !in current.multiviewChannelIds.indices) return
    val audioSlot = if (current.isKeepingSound) current.activeAudioSlot else slot
    playerController.updateMultiviewAudioFocus(audioSlot)
    sessionState.update { it.copy(activeMultiviewSlot = slot, activeAudioSlot = audioSlot) }
  }

  fun toggleMultiviewSlotPlay(slot: Int) {
    playerController.toggleMultiviewSlotPlay(slot)
  }

  fun toggleEnlargeMultiviewSlot(slot: Int) {
    val current = sessionState.value
    if (slot !in current.multiviewChannelIds.indices) return
    val next = if (current.enlargedMultiviewSlot == slot) null else slot
    sessionState.update { it.copy(enlargedMultiviewSlot = next) }
  }

  fun promoteMultiviewSlotToFullscreen(slot: Int, channels: List<ChannelEntity>) {
    val targetId = sessionState.value.multiviewChannelIds.getOrNull(slot)
    exitMultiview()
    val ch = channels.find { it.id == targetId } ?: return
    playChannel(ch, goFullscreen = true)
  }

  /** Single OSD visibility for the player controls and the multiview multiscreen menu. */
  fun setPlayerOsdVisible(visible: Boolean) {
    sessionState.update { it.copy(isPlayerOsdVisible = visible) }
  }

  fun requestMultiviewMenuAction(index: Int) {
    sessionState.update { it.copy(pendingMultiviewMenuAction = index) }
  }

  /** TiviMate "Add to Multiview" from the channel options menu. */
  fun startMultiviewFromChannel(channel: ChannelEntity) {
    if (sessionState.value.playingChannelId != channel.id) {
      playChannel(channel, goFullscreen = true)
    } else {
      setFullscreen(true)
    }
    requestMultiviewMenuAction(0)
  }

  fun clearMultiviewMenuAction() {
    sessionState.update { it.copy(pendingMultiviewMenuAction = null) }
  }

  fun exitMultiview() {
    val s = sessionState.value
    if (s.isMultiview && s.multiviewChannelIds.isNotEmpty()) {
      val set = MultiViewScreenSet(
        screens = s.multiviewChannelIds.map { id ->
          MultiViewScreen(
            channelId = id,
            isEnlarged = s.enlargedMultiviewSlot == s.multiviewChannelIds.indexOf(id),
            isKeepingSound = s.isKeepingSound && s.activeAudioSlot == s.multiviewChannelIds.indexOf(id),
          )
        },
        isCornerLayout = s.isCornerLayout,
      )
      prefsRepo.setString(PreferencesRepository.KEY_LAST_MULTIVIEW_SET, MultiViewSpec.toJson(set))
      prefsRepo.setInt(PreferencesRepository.KEY_MULTIVIEW_CORNER, s.multiViewCorner)
    }
    playerController.releaseAllMultiviewPlayers()
    sessionState.update {
      it.copy(
        isMultiview = false,
        multiviewChannelIds = emptyList(),
        activeMultiviewSlot = 0,
        enlargedMultiviewSlot = null,
        isCornerLayout = false,
        isKeepingSound = false,
        activeAudioSlot = 0,
      )
    }
  }

  /** Mirrors TiviMate 6.0.0 C0138.m1292(1..10) with m1279 preconditions. */
  fun handleMultiviewCommand(command: Int) {
    val s = sessionState.value
    val count = s.multiviewChannelIds.size
    val saved = prefsRepo.current.lastMultiViewScreenSet
    if (!MultiViewSpec.canExecute(command, count, saved.isNotBlank() && MultiViewSpec.fromJson(saved) != null)) return
    when (command) {
      MultiViewSpec.CMD_KEEP_SOUND_MODE -> {
        val next = !s.isKeepingSound
        sessionState.update { it.copy(isKeepingSound = next, activeAudioSlot = if (next) it.activeMultiviewSlot else 0) }
        playerController.updateMultiviewAudioFocus(if (next) s.activeMultiviewSlot else 0)
      }
      MultiViewSpec.CMD_ADD_SCREEN, MultiViewSpec.CMD_LET_SOUND_FOLLOW -> requestMultiviewMenuAction(
        if (command == MultiViewSpec.CMD_ADD_SCREEN) 0 else 1
      )
      MultiViewSpec.CMD_REMOVE_SCREEN, MultiViewSpec.CMD_REMOVE_RESELECT -> removeMultiviewScreen(s.activeMultiviewSlot)
      MultiViewSpec.CMD_ENLARGE_REDUCE -> toggleEnlargeMultiviewSlot(s.activeMultiviewSlot)
      MultiViewSpec.CMD_MOVE_TO_CORNER -> {
        // "Right corner": top-right, toggles to bottom-right when already on the right side.
        val next = if (s.isCornerLayout && s.multiViewCorner == 1) 2 else 1
        prefsRepo.setInt(PreferencesRepository.KEY_MULTIVIEW_CORNER, next)
        sessionState.update {
          it.copy(isCornerLayout = true, enlargedMultiviewSlot = null, multiViewCorner = next)
        }
      }
      MultiViewSpec.CMD_KEEP_SOUND_ON_SCREEN -> {
        val next = !s.isKeepingSound
        sessionState.update { it.copy(isKeepingSound = next, activeAudioSlot = s.activeMultiviewSlot) }
        playerController.updateMultiviewAudioFocus(s.activeMultiviewSlot)
      }
      MultiViewSpec.CMD_MOVE_TO_ANOTHER_CORNER -> {
        // "Left corner": top-left, toggles to bottom-left when already on the left side.
        val next = if (s.isCornerLayout && s.multiViewCorner == 0) 3 else 0
        prefsRepo.setInt(PreferencesRepository.KEY_MULTIVIEW_CORNER, next)
        sessionState.update { it.copy(isCornerLayout = true, multiViewCorner = next) }
      }
      MultiViewSpec.CMD_RESTORE_LAST -> restoreLastMultiViewScreens()
    }
  }

  fun cycleMultiViewCorner() {
    val next = MultiViewSpec.nextCorner(sessionState.value.multiViewCorner)
    prefsRepo.setInt(PreferencesRepository.KEY_MULTIVIEW_CORNER, next)
    sessionState.update { it.copy(multiViewCorner = next, isCornerLayout = true) }
  }

  fun toggleMultiViewCornerLayout() {
    sessionState.update { it.copy(isCornerLayout = !it.isCornerLayout) }
  }

  /** Restores the persisted MultiViewScreenSet (TiviMate command 10 / C2027). */
  fun restoreLastMultiViewScreens() {
    val saved = MultiViewSpec.fromJson(prefsRepo.current.lastMultiViewScreenSet) ?: return
    val available = uiState.value.channels.associateBy { it.id }
    val restored = saved.screens.mapNotNull { available[it.channelId] }.take(MultiViewSpec.MAX_SCREENS)
    if (restored.size < 2) return
    exitMultiview()
    restored.forEachIndexed { index, channel ->
      if (index == 0) {
        playChannel(channel, goFullscreen = true)
      } else {
        addMultiviewScreen(channel)
      }
    }
    sessionState.update {
      it.copy(
        isMultiview = true,
        isFullscreen = true,
        isCornerLayout = saved.isCornerLayout,
        multiViewCorner = prefsRepo.current.multiViewCorner,
      )
    }
  }

  fun openSettings(category: SettingsCategory = SettingsCategory.ROOT) {
    val prefs = prefsRepo.current
    if (prefs.parentalEnabled && prefs.requirePinForSettings && !sessionState.value.isSessionPinUnlocked) {
      requestPinFor(PendingPinAction.OPEN_SETTINGS, "Enter PIN for Settings")
      return
    }
    sessionState.update {
      it.copy(
        activeOverlay = ActiveOverlay.Settings,
        settingsCategory = category,
      )
    }
  }

  fun navigateSettingsCategory(category: SettingsCategory) {
    val prefs = prefsRepo.current
    if (category == SettingsCategory.PLAYLISTS && prefs.parentalEnabled &&
      prefs.requirePinForPlaylists && !sessionState.value.isSessionPinUnlocked
    ) {
      requestPinFor(PendingPinAction.OPEN_PLAYLISTS, "Enter PIN for Playlists")
      return
    }
    sessionState.update { it.copy(settingsCategory = category) }
  }

  fun openChannelOptions(channelId: Long) {
    val prefs = prefsRepo.current
    if (prefs.parentalEnabled && prefs.requirePinForChannelOptions && !sessionState.value.isSessionPinUnlocked) {
      sessionState.update { it.copy(selectedChannelId = channelId) }
      requestPinFor(PendingPinAction.OPEN_CHANNEL_OPTIONS, "Enter PIN for Channel options")
      return
    }
    sessionState.update { it.copy(activeOverlay = ActiveOverlay.ChannelOptions(channelId)) }
  }

  fun openGroupOptions(groupId: Long) {
    val prefs = prefsRepo.current
    if (prefs.parentalEnabled && prefs.requirePinForGroupOptions && !sessionState.value.isSessionPinUnlocked) {
      requestPinFor(PendingPinAction.OPEN_GROUP_OPTIONS, "Enter PIN for Group options")
      return
    }
    sessionState.update { it.copy(activeOverlay = ActiveOverlay.GroupOptions(groupId)) }
  }

  fun openOverlay(overlay: ActiveOverlay) {
    sessionState.update { it.copy(activeOverlay = overlay) }
    if (overlay is ActiveOverlay.ChannelOptions) {
      viewModelScope.launch {
        val tvg = db.epgDao().getAllTvgChannels()
        sessionState.update { it.copy(allTvgChannels = tvg) }
      }
    }
  }

  fun closeOverlay() {
    sessionState.update { it.copy(activeOverlay = ActiveOverlay.None, pinErrorMessage = null) }
  }

  fun requestPinFor(action: PendingPinAction, title: String, mode: PinDialogMode = PinDialogMode.VERIFY) {
    sessionState.update {
      it.copy(
        pinErrorMessage = null,
        activeOverlay = ActiveOverlay.PinPrompt(title, mode, action),
      )
    }
  }

  fun submitPin(pin: String, mode: PinDialogMode, action: PendingPinAction) {
    if (pin.length != 4) {
      sessionState.update { it.copy(pinErrorMessage = "PIN must be 4 digits") }
      return
    }
    when (mode) {
      PinDialogMode.CREATE_NEW, PinDialogMode.CHANGE_EXISTING -> {
        prefsRepo.setPin(pin)
        sessionState.update {
          it.copy(
            isSessionPinUnlocked = true,
            pinErrorMessage = null,
            activeOverlay = ActiveOverlay.Settings,
            settingsCategory = SettingsCategory.PARENTAL_CONTROLS,
          )
        }
        showStatus("PIN updated")
      }
      PinDialogMode.VERIFY -> {
        when (val res = prefsRepo.verifyPin(pin)) {
          is PinVerifyResult.Success -> {
            sessionState.update {
              it.copy(
                isSessionPinUnlocked = true,
                pinErrorMessage = null,
                pinLockoutRemainingSec = 0,
                activeOverlay = ActiveOverlay.None,
              )
            }
            when (action) {
              PendingPinAction.OPEN_SETTINGS -> openSettings(SettingsCategory.ROOT)
              PendingPinAction.OPEN_PLAYLISTS -> {
                sessionState.update {
                  it.copy(activeOverlay = ActiveOverlay.Settings, settingsCategory = SettingsCategory.PLAYLISTS)
                }
              }
              PendingPinAction.OPEN_TV_GUIDE -> selectSection(MainSection.TV)
              PendingPinAction.OPEN_CHANNEL_OPTIONS -> {
                val id = sessionState.value.selectedChannelId
                if (id > 0) openChannelOptions(id)
              }
              PendingPinAction.OPEN_GROUP_OPTIONS -> {
                val sel = sessionState.value.groupSelection
                if (sel is GroupSelection.CustomOrPlaylistGroup) openGroupOptions(sel.groupId)
              }
              PendingPinAction.PLAY_BLOCKED_CHANNEL -> {
                sessionState.value.pendingBlockedChannel?.let { ch ->
                  sessionState.update { it.copy(pendingBlockedChannel = null) }
                  playChannel(ch, goFullscreen = sessionState.value.isFullscreen)
                }
              }
              PendingPinAction.CHANGE_PIN -> requestPinFor(PendingPinAction.SETUP_PIN, "Enter new PIN", PinDialogMode.CHANGE_EXISTING)
              PendingPinAction.SETUP_PIN -> Unit
              PendingPinAction.UNLOCK_START -> Unit
            }
          }
          is PinVerifyResult.Invalid -> {
            sessionState.update {
              it.copy(pinErrorMessage = "Incorrect PIN (${res.remainingAttempts} attempts left)")
            }
          }
          is PinVerifyResult.LockedOut -> {
            sessionState.update {
              it.copy(
                pinLockoutRemainingSec = res.remainingSeconds,
                pinErrorMessage = "Too many attempts. Try again in ${res.remainingSeconds}s",
              )
            }
          }
        }
      }
    }
  }

  fun toggleChannelFavorite(channel: ChannelEntity) {
    viewModelScope.launch {
      db.channelDao().setFavorite(channel.id, !channel.isFavorite)
    }
  }

  fun setChannelVisible(channelId: Long, visible: Boolean) {
    viewModelScope.launch { db.channelDao().setVisible(channelId, visible) }
  }

  fun setChannelBlocked(channelId: Long, blocked: Boolean) {
    viewModelScope.launch { db.channelDao().setBlocked(channelId, blocked) }
  }

  fun renameChannel(channelId: Long, customName: String?) {
    viewModelScope.launch { db.channelDao().setCustomName(channelId, customName?.takeIf { it.isNotBlank() }) }
  }

  fun assignChannelEpg(channelId: Long, xmltvId: String?) {
    viewModelScope.launch { db.channelDao().setUserTvgId(channelId, xmltvId) }
  }

  fun setChannelExternalPlayer(channelId: Long, useExternal: Boolean) {
    viewModelScope.launch { db.channelDao().setUseExternalPlayer(channelId, useExternal) }
  }

  fun setGroupVisible(groupId: Long, visible: Boolean) {
    viewModelScope.launch { db.channelGroupDao().setVisible(groupId, visible) }
  }

  fun setGroupBlocked(groupId: Long, blocked: Boolean) {
    viewModelScope.launch { db.channelGroupDao().setBlocked(groupId, blocked) }
  }

  fun renameGroup(groupId: Long, customName: String?) {
    viewModelScope.launch { db.channelGroupDao().setCustomName(groupId, customName?.takeIf { it.isNotBlank() }) }
  }

  fun setGroupSorting(groupId: Long, sort: ChannelSortOrder) {
    viewModelScope.launch { db.channelGroupDao().setSorting(groupId, sort.id) }
  }

  fun resetGroupPositions(groupId: Long) {
    viewModelScope.launch {
      db.channelDao().resetGroupPositions(groupId)
      showStatus("Channel positions reset")
    }
  }

  fun startReorderMode(groupId: Long?) {
    sessionState.update { it.copy(reorderModeGroupId = groupId, activeOverlay = ActiveOverlay.None) }
  }

  fun moveChannelInGroup(first: ChannelEntity, second: ChannelEntity) {
    viewModelScope.launch { playlistRepo.swapChannelOrder(first, second) }
  }

  fun createCustomGroup(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      playlistRepo.createCustomGroup(name)
      showStatus("Group created")
    }
  }

  fun copyOrMoveChannels(channelIds: Set<Long>, targetGroupId: Long, move: Boolean) {
    viewModelScope.launch {
      playlistRepo.copyOrMoveChannels(channelIds, targetGroupId, move)
      sessionState.update { it.copy(activeOverlay = ActiveOverlay.None) }
      showStatus(if (move) "Channels moved" else "Channels copied")
    }
  }

  fun addM3uPlaylist(name: String, urlOrUri: String, epgUrl: String, isLocal: Boolean, vodOnly: Boolean) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.addM3uPlaylist(name, urlOrUri, epgUrl, isLocal, vodOnly)
      sessionState.update {
        it.copy(
          isLoading = false,
          activeOverlay = if (res.isSuccess) ActiveOverlay.None else it.activeOverlay,
        )
      }
      if (res.isSuccess) {
        val pl = res.getOrThrow()
        showStatus("Playlist processed (${pl.channelCount} channels)")
      } else {
        showStatus("Error: ${res.exceptionOrNull()?.localizedMessage ?: "Failed to load playlist"}")
      }
    }
  }

  fun addXtreamPlaylist(name: String, server: String, username: String, password: String, includeVod: Boolean) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.addXtreamPlaylist(name, server, username, password, includeVod)
      sessionState.update {
        it.copy(
          isLoading = false,
          activeOverlay = if (res.isSuccess) ActiveOverlay.None else it.activeOverlay,
        )
      }
      if (res.isSuccess) {
        val pl = res.getOrThrow()
        showStatus("Xtream processed (${pl.channelCount} channels, ${pl.movieCount} movies)")
      } else {
        showStatus("Xtream error: ${res.exceptionOrNull()?.localizedMessage ?: "Connection failed"}")
      }
    }
  }

  fun updateAllPlaylists() {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.updateAllPlaylists()
      if (res.isSuccess) prefsRepo.setLastPlaylistSyncMs(System.currentTimeMillis())
      sessionState.update { it.copy(isLoading = false) }
      showStatus(if (res.isSuccess) "Playlists updated" else "Failed updating playlists")
    }
  }

  fun updatePlaylist(playlist: PlaylistEntity) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.updatePlaylist(playlist)
      sessionState.update { it.copy(isLoading = false) }
      showStatus(if (res.isSuccess) "Playlist updated" else "Playlist update failed")
    }
  }

  /** Called when opening Mi Hogar: refreshes the portal lineup when the cached copy is stale. */
  fun refreshMihogarIfStale() {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching { playlistRepo.syncMihogarLivePlaylists(force = false) }
    }
  }

  fun deletePlaylist(playlistId: Long) {
    viewModelScope.launch {
      playlistRepo.deletePlaylist(playlistId)
      showStatus("Playlist deleted")
    }
  }

  fun addEpgSource(name: String, url: String, offsetHours: Int) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.addEpgSource(name, url, offsetHours)
      sessionState.update {
        it.copy(
          isLoading = false,
          activeOverlay = if (res.isSuccess) ActiveOverlay.Settings else it.activeOverlay,
        )
      }
      showStatus(if (res.isSuccess) "EPG source added" else "EPG error: ${res.exceptionOrNull()?.localizedMessage}")
    }
  }

  fun updateAllEpg() {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.updateAllEpg()
      sessionState.update { it.copy(isLoading = false) }
      showStatus(
        if (res.isSuccess) "EPG updated (${res.getOrDefault(0)} channels)"
        else "EPG update failed",
      )
    }
  }

  fun deleteEpgSource(id: Long) {
    viewModelScope.launch {
      db.epgDao().deleteProgramsBySource(id)
      db.epgDao().deleteTvgChannelsBySource(id)
      db.epgDao().deleteSource(id)
    }
  }

  fun clearAllEpg() {
    viewModelScope.launch {
      db.epgDao().clearAllPrograms()
      showStatus("EPG cleared")
    }
  }

  fun setEpgUpdateInterval(hours: Int) {
    prefsRepo.setInt("epgUpdateIntervalHours", hours)
    EpgSyncWorker.schedule(getApplication(), hours)
  }

  fun addReminder(channel: ChannelEntity, program: TvgProgramEntity) {
    viewModelScope.launch {
      val entity = ReminderEntity(
        channelId = channel.id,
        channelName = channel.displayName,
        channelNumber = channel.tvgChNo,
        programStartSeconds = program.startEpochSeconds,
        programStopSeconds = program.stopEpochSeconds,
        programTitle = program.title,
        programDesc = program.description,
      )
      val id = db.userActivityDao().insertReminder(entity)
      reminderScheduler.schedule(entity.copy(id = id), prefsRepo.current.reminderBeforeMinutes)
      showStatus("Reminder added")
    }
  }

  fun deleteReminder(reminderId: Long) {
    viewModelScope.launch {
      reminderScheduler.cancel(reminderId)
      db.userActivityDao().deleteReminder(reminderId)
      showStatus("Reminder removed")
    }
  }

  fun dismissReminderPopup() {
    sessionState.update { it.copy(activeReminderPopup = null) }
  }

  fun startRecording(
    channel: ChannelEntity,
    programTitle: String,
    startSec: Long,
    stopSec: Long,
    repeatDaily: Boolean = false,
  ) {
    viewModelScope.launch {
      val fullChannel = db.channelDao().getById(channel.id) ?: channel
      val adjStart = startSec - prefsRepo.current.recordingBeforeMinutes * 60L
      val adjStop = stopSec + prefsRepo.current.recordingAfterMinutes * 60L
      val nowSec = System.currentTimeMillis() / 1000L
      // "Save catch-up": a past program with a catch-up source records from the archive URL.
      val catchupUrl = if (startSec < nowSec - 60L) {
        com.example.player.CatchupHelper.buildUrl(fullChannel.catchupSource, startSec, stopSec)
      } else null
      val sourceUrl = catchupUrl ?: fullUrlFor(channel)
      val entity = RecordingEntity(
        channelId = channel.id,
        channelName = channel.displayName,
        programTitle = programTitle.ifBlank { channel.displayName },
        streamUrl = playlistRepo.rewriteUdpProxy(sourceUrl, prefsRepo.current.udpProxy),
        startSeconds = adjStart,
        stopSeconds = adjStop.coerceAtLeast(adjStart + 60L),
        status = "SCHEDULED",
        repeatDaily = repeatDaily,
      )
      val id = db.userActivityDao().insertRecording(entity)
      val inserted = entity.copy(id = id)
      recordingManager.startOrScheduleRecording(inserted)
      showStatus(
        if (adjStart <= System.currentTimeMillis() / 1000L + 5L) "Recording started" else "Recording scheduled",
      )
    }
  }

  fun stopOrDeleteRecording(rec: RecordingEntity) {
    if (rec.status == "RECORDING" || rec.status == "SCHEDULED") {
      recordingManager.stopRecording(rec.id)
      showStatus("Recording stopped")
    } else {
      viewModelScope.launch { db.userActivityDao().deleteRecording(rec.id) }
    }
  }

  fun playRecording(rec: RecordingEntity) {
    val file = File(rec.filePath)
    if (rec.filePath.isBlank() || !file.exists()) {
      showStatus("Recording file unavailable")
      return
    }
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        currentVodTitle = rec.programTitle,
        currentRecordingId = rec.id,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        currentSeriesId = -1L,
        hasNextEpisode = false,
      )
    }
    playerController.playMedia(Uri.fromFile(file).toString(), rec.programTitle, prefsRepo.current, rec.lastPlayedPositionMs)
  }

  fun search(query: String) {
    sessionState.update { it.copy(searchQuery = query, isSearching = true) }
    viewModelScope.launch {
      val res = playlistRepo.searchAll(query)
      sessionState.update { it.copy(searchResults = res, isSearching = false) }
    }
  }

  fun clearSearchQueryHistory() {
    viewModelScope.launch { db.userActivityDao().clearSearchQueries() }
  }

  fun clearWatchHistory() {
    viewModelScope.launch { db.userActivityDao().clearHistory() }
  }

  fun resetWatchTime() {
    viewModelScope.launch {
      db.channelDao().resetAllWatchTime()
      showStatus("Watch time reset")
    }
  }

  fun exportBackup(uri: Uri) {
    viewModelScope.launch {
      val res = playlistRepo.exportBackupJson(uri)
      showStatus(if (res.isSuccess) "Backup created successfully" else "Backup error")
    }
  }

  fun restoreBackup(uri: Uri) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      val res = playlistRepo.restoreBackupJson(uri)
      sessionState.update { it.copy(isLoading = false) }
      showStatus(if (res.isSuccess) "Data restored successfully" else "Restore failed")
    }
  }

  fun currentProgramFor(channel: ChannelEntity): TvgProgramEntity? {
    val key = channel.userTvgId?.takeIf { it.isNotBlank() }
      ?: channel.tvgId?.takeIf { it.isNotBlank() }
      ?: return null
    val list = uiState.value.programsByChannelXmlId[key] ?: return null
    val now = clockSeconds.value
    return list.find { it.startEpochSeconds <= now && now < it.stopEpochSeconds }
  }

  fun checkForUpdates(manual: Boolean = false) {
    viewModelScope.launch {
      val latest = runCatching { updateChecker.latest() }.getOrNull()
      if (latest != null && AppVersion.isNewer(latest.version, BuildConfig.VERSION_NAME)) {
        sessionState.update { it.copy(availableUpdate = latest, downloadedUpdatePath = null) }
      } else if (manual) {
        showStatus(getApplication<Application>().getString(com.example.R.string.update_up_to_date))
      }
    }
  }

  fun downloadUpdate() {
    val state = sessionState.value
    val update = state.availableUpdate ?: return
    state.downloadedUpdatePath?.takeIf { File(it).exists() }?.let { path ->
      sessionState.update { it.copy(pendingInstallPath = path) }
      return
    }
    val url = update.apkUrl
    if (url.isNullOrBlank()) {
      showStatus(getApplication<Application>().getString(com.example.R.string.update_failed))
      return
    }
    viewModelScope.launch {
      sessionState.update { it.copy(updateProgress = 0f) }
      try {
        val file = updateChecker.downloadApk(getApplication(), url) { progress ->
          sessionState.update { it.copy(updateProgress = progress) }
        }
        sessionState.update {
          it.copy(
            updateProgress = null,
            downloadedUpdatePath = file.absolutePath,
            pendingInstallPath = file.absolutePath,
          )
        }
      } catch (_: Exception) {
        sessionState.update { it.copy(updateProgress = null) }
        showStatus(getApplication<Application>().getString(com.example.R.string.update_failed))
      }
    }
  }

  fun dismissUpdate() {
    sessionState.update { it.copy(availableUpdate = null, updateProgress = null) }
  }

  fun clearPendingInstall() {
    sessionState.update { it.copy(pendingInstallPath = null) }
  }

  fun showStatus(message: String) {
    sessionState.update { it.copy(statusBanner = message) }
    viewModelScope.launch {
      delay(3_000L)
      sessionState.update { if (it.statusBanner == message) it.copy(statusBanner = null) else it }
    }
  }

  fun setBufferSize(opt: BufferSizeOption) = prefsRepo.setInt("bufferSize", opt.ordinal)
  fun setAudioDecoder(mode: DecoderMode) = prefsRepo.setString("audioDecoder", mode.id)
  fun setVideoDecoder(mode: DecoderMode) = prefsRepo.setString("videoDecoder", mode.id)
  fun selectTrack(type: Int, opt: TrackOption?) = playerController.selectTrack(type, opt)
  fun setDisplayMode(mode: DisplayMode) = playerController.setDisplayMode(mode)
  fun setPlaybackSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)
  fun setSleepTimer(minutes: Int?) = playerController.setSleepTimer(minutes)

  fun setPlayerEngine(engine: PlayerEngine) {
    if (engine == PlayerEngine.MPVRX && !playerController.mpvController.isSupportedOnDevice()) {
      showStatus(getApplication<Application>().getString(com.example.R.string.mpv_android_o_required))
      prefsRepo.setString("playerEngine", PlayerEngine.EXOPLAYER.id)
      return
    }
    prefsRepo.setString("playerEngine", engine.id)
    playerController.switchEngine(engine, prefsRepo.current)
  }

  fun applyMpvPreset(preset: MpvPreset) {
    prefsRepo.applyMpvPreset(preset)
    playerController.applyMpvFilters(prefsRepo.current)
  }

  fun updateMpvFilter(block: PreferencesRepository.() -> Unit) {
    prefsRepo.block()
    playerController.applyMpvFilters(prefsRepo.current)
  }

  fun resetMpvFilters() {
    prefsRepo.resetMpvFilters()
    playerController.applyMpvFilters(prefsRepo.current)
  }

  override fun onCleared() {
    playerController.releaseAll()
    super.onCleared()
  }

  var lastRemoteInteractionMs: Long = android.os.SystemClock.elapsedRealtime()
  val remoteUiEvents = kotlinx.coroutines.flow.MutableSharedFlow<RemoteAction>(extraBufferCapacity = 16)
  val holdScrollEvents = kotlinx.coroutines.flow.MutableSharedFlow<Pair<Int, Int>>(extraBufferCapacity = 16)
  var isCapturingRemoteKey = false
  var captureLongPress = false
  val pendingCapturedKey = androidx.compose.runtime.mutableStateOf<RemoteKey?>(null)

  fun emitHoldScroll(direction: Int, step: Int) {
    holdScrollEvents.tryEmit(direction to step)
  }

  fun startRemoteKeyCapture(longPress: Boolean) {
    isCapturingRemoteKey = true
    captureLongPress = longPress
    pendingCapturedKey.value = null
  }

  fun stopRemoteKeyCapture() {
    isCapturingRemoteKey = false
    pendingCapturedKey.value = null
  }

  fun captureRemoteKey(keyCode: Int, scanCode: Int): Boolean {
    if (!isCapturingRemoteKey) return false
    isCapturingRemoteKey = false
    if (keyCode == android.view.KeyEvent.KEYCODE_BACK) {
      isCapturingRemoteKey = true
      return false
    }
    pendingCapturedKey.value = RemoteKey(keyCode, scanCode, captureLongPress)
    return true
  }

  fun noteUserInteraction() {
    lastRemoteInteractionMs = android.os.SystemClock.elapsedRealtime()
  }

  fun remoteContext(): RemoteContext =
    if (sessionState.value.isFullscreen && !sessionState.value.isMultiview) RemoteContext.PLAYER
    else RemoteContext.TV_GUIDE

  fun resolveRemoteAction(
    context: RemoteContext,
    keyCode: Int,
    scanCode: Int = -1,
    longPress: Boolean = false,
  ): RemoteAction? = RemoteBindings.resolve(
    context, keyCode, scanCode, longPress, RemoteBindings.fromJson(prefsRepo.current.remoteBindingsJson)
  )

  /** Exhaustive executor for all 40 TiviMate RemoteAction values. UI-only actions emit remoteUiEvents. */
  fun executeRemoteAction(action: RemoteAction, channels: List<ChannelEntity>, heldMs: Long = 0L): Boolean {
    val s = sessionState.value
    val prefs = prefsRepo.current
    val current = channels.firstOrNull { it.id == s.playingChannelId }
    val step = if (heldMs > 0L) com.example.data.prefs.HoldGestures.scrollStep(heldMs) else 1
    val ffMs = if (heldMs > 0L) com.example.data.prefs.HoldGestures.holdSeekMs(heldMs, prefs.skipStepFfSeconds * 1000L)
    else prefs.skipStepFfSeconds * 1000L
    val rwMs = if (heldMs > 0L) com.example.data.prefs.HoldGestures.holdSeekMs(heldMs, prefs.skipStepRwSeconds * 1000L)
    else prefs.skipStepRwSeconds * 1000L
    fun ui() = remoteUiEvents.tryEmit(action).let { true }
    return when (action) {
      RemoteAction.IGNORE -> true
      RemoteAction.WATCH_CHANNEL -> {
        if (current != null) { playChannel(current, goFullscreen = true); true } else false
      }
      RemoteAction.SHOW_MENU,
      RemoteAction.GO_BACK,
      RemoteAction.SHOW_PROGRAM_DESCRIPTION,
      RemoteAction.CHANNEL_OPTIONS,
      RemoteAction.GROUP_OPTIONS,
      RemoteAction.SHOW_CHANNEL_LIST_IN_OVERLAY_MODE,
      RemoteAction.SHOW_CHANNEL_LIST_IN_PREVIEW_MODE,
      RemoteAction.SHOW_TV_GUIDE_GROUPS_IN_OVERLAY_MODE,
      RemoteAction.SHOW_INFO_PANEL,
      RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL,
      RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL,
      RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
      RemoteAction.SHOW_CONTROL_PANEL,
      RemoteAction.SCROLL_TO_NEXT_PROGRAMS,
      RemoteAction.HISTORY,
      RemoteAction.AUDIO_TRACKS,
      RemoteAction.CLOSED_CAPTIONS_ON_OFF,
      RemoteAction.ENTER_CHANNEL_NUMBERS,
      RemoteAction.VOLUME_UP,
      RemoteAction.VOLUME_DOWN,
      RemoteAction.VOLUME_MUTE,
      -> ui()
      RemoteAction.RETURN_TO_PLAYER -> { setFullscreen(true); true }
      RemoteAction.SHOW_GROUPS -> {
        if (s.isFullscreen) { setFullscreen(false); selectSection(MainSection.TV); true }
        else { toggleGroupsPanel(); true }
      }
      RemoteAction.SCROLL_CHANNELS_PAGE_UP, RemoteAction.TURN_ON_NEXT_CHANNEL -> {
        zapChannel(step, channels); true
      }
      RemoteAction.SCROLL_CHANNELS_PAGE_DOWN, RemoteAction.TURN_ON_PREVIOUS_CHANNEL -> {
        zapChannel(-step, channels); true
      }
      RemoteAction.SEARCH -> {
        if (!s.isFullscreen && s.activeOverlay == ActiveOverlay.None) {
          selectSection(MainSection.SEARCH); true
        } else false
      }
      RemoteAction.OPEN_IN_EXTERNAL_PLAYER -> {
        if (current != null) {
          viewModelScope.launch {
            val url = fullUrlFor(current)
            if (url.isNotBlank()) playerController.openInExternalPlayer(url, current.displayName)
          }
          true
        } else false
      }
      RemoteAction.CHANGE_FAVORITE_STATUS -> {
        if (current != null) { toggleChannelFavorite(current); true } else false
      }
      RemoteAction.SHOW_TV_GUIDE_IN_OVERLAY_MODE -> {
        if (s.isFullscreen) setFullscreen(false)
        selectSection(MainSection.TV)
        true
      }
      RemoteAction.TURN_ON_MOST_RECENT_CHANNEL -> { switchToPreviousChannel(channels); true }
      RemoteAction.PLAY_PAUSE -> { playerController.togglePlayPause(); true }
      RemoteAction.STOP_PLAYBACK -> { playerController.stop(); true }
      RemoteAction.GO_TO_LIVE_STREAM -> {
        if (s.isVodFullscreen) { exitVodPlayback(); true }
        else { playerController.seekTo(Long.MAX_VALUE / 4); true }
      }
      RemoteAction.START_STOP_RECORDING, RemoteAction.RECORD -> {
        val active = uiState.value.recordings.firstOrNull {
          it.channelId == s.playingChannelId && (it.status == "RECORDING" || it.status == "SCHEDULED")
        }
        if (active != null) stopOrDeleteRecording(active)
        else if (current != null) {
          val nowSec = System.currentTimeMillis() / 1000L
          startRecording(current, currentProgramFor(current)?.title.orEmpty(), nowSec - 5L, nowSec + 3600L)
        }
        active != null || current != null
      }
      RemoteAction.SETTINGS -> {
        if (!s.isFullscreen) { openSettings(); true } else false
      }
      RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL,
      RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
      -> {
        val forward = action == RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL
        if (prefs.useRwFfPauseInCatchup && (s.isVodFullscreen || !current?.catchupSource.isNullOrBlank())) {
          val delta = if (forward) ffMs else -rwMs
          if (prefs.isTimeshiftEnabled && delta < 0L && !playerController.timeshiftBufferAvailable()) {
            showStatus("Timeshift buffer not ready")
          } else playerController.seekBy(delta)
        } else if (s.isFullscreen) {
          zapChannel(if (forward) 1 else -1, channels)
          remoteUiEvents.tryEmit(action)
        } else {
          zapChannel(if (forward) 1 else -1, channels)
        }
        true
      }
    }
  }

  private data class CoreBundle(
    val prefs: AppPreferences,
    val playlists: List<PlaylistEntity>,
    val groups: List<ChannelGroupEntity>,
    val channels: List<ChannelEntity>,
    val sources: List<TvgSourceEntity>,
  )

  private data class VodEpgBundle(
    val movieCategories: List<MovieCategoryEntity>,
    val movies: List<MovieEntity>,
    val seriesCategories: List<SeriesCategoryEntity>,
    val series: List<SeriesEntity>,
    val programs: List<TvgProgramEntity>,
  )

  private data class ActivityBundle(
    val recordings: List<RecordingEntity>,
    val reminders: List<ReminderEntity>,
    val history: List<HistoryProgramEntity>,
    val queries: List<SearchQueryEntity>,
  )
}
