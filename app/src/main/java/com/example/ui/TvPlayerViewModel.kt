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
import com.example.AnimeWebPlayerActivity
import com.example.data.prefs.AppPreferences
import com.example.data.remote.AnimeRepository
import com.example.model.AnimeSource
import com.example.model.EpisodeSummary
import com.example.model.VideoServerOption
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
import com.example.data.repo.CatalogSnapshot
import com.example.data.repo.CatalogSnapshotStore
import com.example.data.repo.ImdbSimilar
import com.example.ui.screens.similarMoviesOnline
import com.example.ui.screens.similarSeriesOnline
import com.example.data.repo.EpgNameIndex
import com.example.data.repo.buildEpgMatchMap
import com.example.data.repo.epgChannelPairs
import com.example.data.repo.epgKeyFor
import com.example.data.repo.isMihogarPlaylist
import com.example.data.prefs.PreferencesRepository
import com.example.data.repo.PlaylistRepository
import com.example.data.repo.SearchResults
import com.example.player.ChannelVariantFinder
import com.example.player.PlaybackUiState
import com.example.player.PlayerController
import com.example.player.TrackOption
import com.example.player.VodHlsProxy
import com.example.reminders.RecordingManager
import com.example.reminders.ReminderBus
import com.example.reminders.ReminderScheduler
import com.example.strorrent.AddonManager
import com.example.strorrent.PlaybackIssue
import com.example.strorrent.ResolveOutcome
import com.example.strorrent.StreamResolverRegistry
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioEpisode
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import com.example.strorrent.StrorrentPlaybackPlanner
import com.example.strorrent.StrorrentPrefs
import com.example.strorrent.StrorrentSubtitle
import com.example.strorrent.SrtConverter
import com.example.strorrent.SubtitleRepository
import com.example.strorrent.TorrentStreamBridge
import com.example.strorrent.nextStrorrentEpisode
import com.example.titan.RangerVodBridge
import com.example.titan.VodEpisode
import com.example.workers.EpgSyncWorker
import android.app.ActivityManager
import android.util.Log
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import java.io.File

/** Index of the episode following [currentIndex], or null when the current one is the last. */
internal fun <T> nextEpisodeIndex(items: List<T>, currentIndex: Int): Int? =
  (currentIndex + 1).takeIf { it in items.indices }

/** Keeps the same release source across episodes when available (matched by addon id). */
internal fun selectNextStream(
  streams: List<StremioStream>,
  preferredAddon: StremioAddon?,
  preferredBingeGroup: String,
): StremioStream? =
  streams.firstOrNull {
    preferredAddon != null && it.addon.id == preferredAddon.id &&
      it.bingeGroup.isNotBlank() && it.bingeGroup == preferredBingeGroup
  } ?: streams.firstOrNull { preferredAddon != null && it.addon.id == preferredAddon.id }
    ?: streams.firstOrNull()

/** Stable per-video key for watch progress and subtitle offsets. */
internal fun strorrentVideoId(meta: StremioMeta, season: Int, episode: Int): String =
  if (meta.type == "series") "${meta.imdbId}:$season:$episode" else meta.imdbId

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
  val playbackIssue: PlaybackIssue? = null,
  val failedStream: StremioStream? = null,
)

private data class AnimePlayback(
  val source: AnimeSource,
  val server: VideoServerOption,
  val episodes: List<EpisodeSummary>,
  val currentIndex: Int,
  val showTitle: String,
  val showImage: String,
)

private data class StrorrentQueue(
  val meta: StremioMeta,
  val episodes: List<StremioEpisode>,
  val index: Int,
  val debridKey: String,
  val torboxKey: String,
  val addon: StremioAddon,
  val bingeGroup: String,
)

/** One Strorrent playback attempt with the engine fallback chain. */
private data class StrorrentPlaybackSession(
  val meta: StremioMeta,
  val episodes: List<StremioEpisode>,
  val episodeIndex: Int,
  val debridKey: String,
  val torboxKey: String,
  val stream: StremioStream,
  val url: String,
  val videoId: String,
  val title: String,
  val chain: List<PlayerEngine>,
  val attempt: Int,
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
  ANIME,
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

/** Bottom-right startup/manual update banner shown while catalog/EPG refreshes run. */
enum class StartupUpdateBanner { UPDATING, COMPLETE, PLAYLISTS_UPDATING, EPG_UPDATING }

private enum class ChannelRecoveryMode { MANUAL, VARIANT }

private const val CHANNEL_MAX_ATTEMPTS = 3
private const val CHANNEL_ATTEMPT_TIMEOUT_MS = 8_000L
private const val CHANNEL_RETRY_DELAY_MS = 300L
private const val MIN_UPDATE_FREE_BYTES = 100L * 1024 * 1024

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
  /** True when live recovery exhausted retries and variants; the surface shows the no-signal image. */
  val channelNoSignal: Boolean = false,
  /** Current live connection attempt (1..3); 0 hides the attempt banner. */
  val channelAttempt: Int = 0,
  val channelAttemptSecondsLeft: Int = 0,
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
  val isStrorrentPlayback: Boolean = false,
  val currentVodTitle: String = "",
  val currentVodUrl: String = "",
  val currentMovieId: Long = -1L,
  val currentEpisodeId: Long = -1L,
  val currentSeriesId: Long = -1L,
  val currentRecordingId: Long = -1L,
  /** Recording row id for an active VOD recording started from the fullscreen player. */
  val vodRecordingId: Long = -1L,
  // Subtitle lookup context for the current VOD playback (all five VOD sections).
  val subtitleVideoKey: String = "",
  val subtitleTitle: String = "",
  val subtitleAltTitle: String = "",
  val subtitleYear: String = "",
  val subtitleType: String = "movie",
  val subtitleSeason: Int = 0,
  val subtitleEpisode: Int = 0,
  val subtitleImdbId: String = "",
  val hasNextEpisode: Boolean = false,
  val nextEpisodeSeason: Int = 0,
  val nextEpisodeNumber: Int = 0,
  val nextEpisodeTitle: String = "",
  val nextEpisodeThumbnail: String = "",
  val nextEpisodeLabel: String = "",
  val nextUpShowName: String = "",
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
  val inspectedMovieSimilar: List<MovieEntity> = emptyList(),
  val inspectedSeries: SeriesEntity? = null,
  val inspectedSeriesEpisodes: List<EpisodeEntity> = emptyList(),
  val inspectedSeriesSimilar: List<SeriesEntity> = emptyList(),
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
  /** Name-resolved EPG id for channels that have no tvgId/userTvgId (e.g. XuGar TV). */
  val epgMatchByChannelId: Map<Long, String> = emptyMap(),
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

  /** Background DB write for UI actions: a saturated writer (long sync) must never crash the app. */
  private fun launchDbWrite(block: suspend () -> Unit) {
    viewModelScope.launch {
      runCatching { block() }.onFailure { Log.w("TvPlayerViewModel", "db write skipped: ${it.message}") }
    }
  }

  /** Retries a DB write while a long catalog sync holds Room's single writer connection. */
  private suspend fun <T> dbRetry(block: suspend () -> T): T {
    var last: Throwable? = null
    repeat(3) { attempt ->
      try {
        return block()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        last = e
        Log.w("TvPlayerViewModel", "db busy (attempt ${attempt + 1}): ${e.message}")
        if (attempt < 2) delay(1500)
      }
    }
    throw last ?: IllegalStateException("DB write failed")
  }

  val prefsRepo = PreferencesRepository(application)
  val playlistRepo = PlaylistRepository(application, db, prefsRepo)
  val playerController = PlayerController(application)
  private val reminderScheduler = ReminderScheduler(application)
  private val recordingManager = RecordingManager(application, db, prefsRepo)
  private var vodRecordingPath: String = ""
  private var channelStallJob: Job? = null
  private var channelRecoveryHandling = false
  private var channelRecoveryExhausted = false
  private val channelRecoveryVisited = mutableSetOf<Long>()
  private val updateChecker = UpdateChecker()

  private val sessionState = MutableStateFlow(TvUiSessionState())
  val clockSeconds = MutableStateFlow(System.currentTimeMillis() / 1000L)
  private val _startupUpdateBanner = MutableStateFlow<StartupUpdateBanner?>(null)
  val startupUpdateBanner: StateFlow<StartupUpdateBanner?> = _startupUpdateBanner.asStateFlow()
  private var startupBannerJob: Job? = null
  private var snapshotSaveJob: Job? = null
  private var lastSnapshotSource: CatalogSnapshot? = null
  private var zappingCacheReady = false
  private var zappingChannelsRef: Any? = null
  private var zappingGroupsRef: Any? = null
  private var zappingHistoryRef: Any? = null
  private var zappingSelection: Any? = null
  private var zappingSection: Any? = null
  private var zappingSort: Any? = null
  private var zappingFavFirst: Boolean = false
  private var zappingHiddenGroups: Boolean = false
  private var zappingCache: List<ChannelEntity> = emptyList()
  private val _strorrentDialog = MutableStateFlow(StrorrentDialogState())
  val strorrentDialog: StateFlow<StrorrentDialogState> = _strorrentDialog.asStateFlow()

  fun updateStrorrentDialog(transform: (StrorrentDialogState) -> StrorrentDialogState) {
    _strorrentDialog.update(transform)
  }
  private var xugarSeriesId = ""
  private var xugarEpisodes: List<VodEpisode> = emptyList()
  private var xugarEpisodeIndex = -1
  private var xugarShowName = ""
  private var xugarShowImage = ""
  private var xugarSubtitleTitle = ""
  private var xugarSubtitleAltTitle = ""
  private var xugarSubtitleYear = ""
  private var xugarSubtitleSeason = 0
  private var strorrentQueue: StrorrentQueue? = null
  private var strorrentPlayback: StrorrentPlaybackSession? = null
  private var animePlayback: AnimePlayback? = null
  private val animeRepository by lazy { AnimeRepository(application) }
  private var strorrentPriorityJob: Job? = null
  private val strorrentPrefs by lazy { StrorrentPrefs(getApplication()) }
  private val strorrentAddons by lazy { AddonManager(getApplication()) }
  private val subtitleRepository by lazy { SubtitleRepository(getApplication()) }
  private val strorrentEngine by lazy {
    PlayerControllerStrorrentEngine(playerController) { prefsRepo.current }
  }
  private var activeXtreamSeries: SeriesEntity? = null
  private var autoStartedLastChannel = false
  /** True once the XuGar TV default ("XuGar en vivo") category was selected in this process. */
  var mihogarDefaultApplied: Boolean = false
  /** True once the TV section's default category was selected in this process. */
  var tvDefaultApplied: Boolean = false
  private var cachedProgramsRef: List<TvgProgramEntity>? = null
  private var cachedProgramMap: Map<String, List<TvgProgramEntity>> = emptyMap()
  private var epgIndexTvgRef: List<TvgChannelEntity>? = null
  private var epgIndexProgramsRef: Map<String, List<TvgProgramEntity>>? = null
  private var epgIndex: EpgNameIndex? = null
  private var epgMatchChannelsRef: List<ChannelEntity>? = null
  private var epgMatchIndexRef: EpgNameIndex? = null
  private var epgMatchMap: Map<Long, String> = emptyMap()

  private val lowRamDevice: Boolean by lazy { com.example.isLowRamDevice(getApplication()) }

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

  private val vodEpgFlow = combine(
    playlistRepo.movieCategories,
    playlistRepo.movies,
    playlistRepo.seriesCategories,
    playlistRepo.series,
    epgProgramsFlow,
  ) { mCats, movies, sCats, series, progs ->
    VodEpgBundle(mCats, movies, sCats, series, progs)
  }

  private val vodDataFlow = combine(vodEpgFlow, playlistRepo.tvgChannels) { vod, epgChannels ->
    vod.copy(epgChannels = epgChannels)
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
    val matchIndex = if (epgIndex != null && epgIndexTvgRef === vodEpg.epgChannels && epgIndexProgramsRef === progMap) {
      epgIndex
    } else {
      epgIndexTvgRef = vodEpg.epgChannels
      epgIndexProgramsRef = progMap
      EpgNameIndex(epgChannelPairs(vodEpg.epgChannels), progMap.keys).also { epgIndex = it }
    }
    val epgMatch = if (epgMatchChannelsRef === core.channels && epgMatchIndexRef === matchIndex) {
      epgMatchMap
    } else {
      epgMatchChannelsRef = core.channels
      epgMatchIndexRef = matchIndex
      buildEpgMatchMap(core.channels, matchIndex).also { epgMatchMap = it }
    }
    val state = TvPlayerScreenState(
      prefs = core.prefs,
      playlists = core.playlists,
      groups = core.groups,
      channels = core.channels,
      epgSources = core.sources,
      epgMatchByChannelId = epgMatch,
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
    onCatalogData(core, vodEpg)
    state
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TvPlayerScreenState(),
  )

  init {
    viewModelScope.launch {
      playerController.uiState.collect { onPlaybackStateForChannelRecovery(it) }
    }
    viewModelScope.launch {
      // Cached guide is already on screen; refresh playlists/catalogs in the background with banners.
      val startedAt = android.os.SystemClock.elapsedRealtime()
      showStartupBanner(StartupUpdateBanner.UPDATING, 3_000L)
      // Let the first cached frame settle before background disk/network work starts.
      delay(400L)
      withContext(Dispatchers.IO) { refreshCatalogsInBackground() }
      val remaining = 3_000L - (android.os.SystemClock.elapsedRealtime() - startedAt)
      if (remaining > 0L) delay(remaining)
      showStartupBanner(StartupUpdateBanner.COMPLETE, 3_000L)
    }
    viewModelScope.launch {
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
      // Strorrent-only: turn player errors into typed issues, trying the next engine first.
      playerController.uiState
        .map { it.errorMessage }
        .distinctUntilChanged()
        .collect { message ->
          if (message.isNullOrBlank()) return@collect
          val sp = strorrentPlayback ?: return@collect
          val state = sessionState.value
          if (!state.isVodFullscreen || !state.isStrorrentPlayback) return@collect
          handleStrorrentError(sp, message)
        }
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
      // Mi Hogar live lineup refreshes automatically while the app stays open.
      while (isActive) {
        delay(30 * 60 * 1000L)
        runCatching { playlistRepo.syncMihogarLivePlaylists(force = false) }
      }
    }
  }

  private fun showStartupBanner(kind: StartupUpdateBanner?, durationMs: Long) {
    startupBannerJob?.cancel()
    _startupUpdateBanner.value = kind
    if (kind != null && durationMs > 0L) {
      startupBannerJob = viewModelScope.launch {
        delay(durationMs)
        if (_startupUpdateBanner.value == kind) _startupUpdateBanner.value = null
      }
    }
  }

  /** Background catalog refresh run after the cached guide is shown; never blocks the main thread. */
  private suspend fun refreshCatalogsInBackground() {
    // Androids no longer store the 7-day EPG on small TVs; trim whatever older builds left behind.
    if (lowRamDevice) runCatching { playlistRepo.pruneEpgOutsideRetention() }
    // Mi Hogar playlist bootstrap (staleness-aware live refresh).
    runCatching { playlistRepo.ensureMiHogarPlaylist() }
      .onFailure { Log.e("TvPlayerViewModel", "startup Mi Hogar refresh failed", it) }
    // Provision EPG sources before the long playlist sync so XuGar/global EPG appears sooner.
    runCatching { playlistRepo.ensureXtreamEpgSources() }
    runCatching { playlistRepo.ensureGlobalEpgSources() }
      .onFailure { Log.e("TvPlayerViewModel", "global EPG bootstrap failed", it) }
    // On weak TVs avoid wiping/reinserting the whole catalog on every launch; manual refresh
    // and the 12h timer keep it current.
    runCatching {
      val nowMs = System.currentTimeMillis()
      val minIntervalMs = if (lowRamDevice) 12 * 60 * 60 * 1000L else 0L
      if (nowMs - prefsRepo.lastPlaylistSyncMs() < minIntervalMs) {
        playlistRepo.syncMihogarLivePlaylists(force = false)
      } else {
        playlistRepo.updateAllPlaylists(mihogarForce = false)
          .onSuccess { prefsRepo.setLastPlaylistSyncMs(nowMs) }
      }
    }.onFailure { Log.e("TvPlayerViewModel", "startup playlist refresh failed", it) }
    if (prefsRepo.current.shouldUpdateTvGuideOnAppStart) {
      val intervalH = prefsRepo.current.epgUpdateIntervalHours
      val last = prefsRepo.current.lastTvGuideUpdateTime
      val fresh = intervalH > 0 && last > 0L &&
        System.currentTimeMillis() - last < intervalH * 60 * 60 * 1000L
      if (!fresh) runCatching { playlistRepo.updateAllEpg() }
    }
  }

  /** Persists the last loaded catalog shortly after it changes so the next launch paints instantly. */
  private fun onCatalogData(core: CoreBundle, vod: VodEpgBundle) {
    val snap = CatalogSnapshot(
      playlists = core.playlists,
      groups = core.groups,
      channels = core.channels,
      epgSources = core.sources,
      movieCategories = vod.movieCategories,
      movies = vod.movies,
      seriesCategories = vod.seriesCategories,
      series = vod.series,
    )
    val prev = lastSnapshotSource
    if (prev != null && prev.playlists === snap.playlists && prev.groups === snap.groups &&
      prev.channels === snap.channels && prev.epgSources === snap.epgSources &&
      prev.movieCategories === snap.movieCategories && prev.movies === snap.movies &&
      prev.seriesCategories === snap.seriesCategories && prev.series === snap.series
    ) return
    lastSnapshotSource = snap
    snapshotSaveJob?.cancel()
    snapshotSaveJob = viewModelScope.launch {
      delay(8_000L)
      if (!playlistRepo.roomCatalogReady) return@launch
      val app = getApplication<Application>()
      withContext(Dispatchers.IO) { runCatching { CatalogSnapshotStore.write(app, snap) } }
    }
  }

  /** Memoized channel list for zapping/remote actions; recomputes only when its inputs change. */
  fun zappingChannelsCached(): List<ChannelEntity> {
    val state = uiState.value
    val selection = state.session.groupSelection
    val section = state.session.section
    val sort = state.prefs.globalChannelSorting
    val favFirst = state.prefs.showFavoriteChannelsFirst
    val hiddenGroups = state.prefs.showChannelsFromHiddenGroups
    if (zappingCacheReady && zappingChannelsRef === state.channels && zappingGroupsRef === state.groups &&
      zappingHistoryRef === state.history && zappingSelection == selection && zappingSection == section &&
      zappingSort == sort && zappingFavFirst == favFirst && zappingHiddenGroups == hiddenGroups
    ) return zappingCache
    zappingCache = state.zappingChannels()
    zappingChannelsRef = state.channels
    zappingGroupsRef = state.groups
    zappingHistoryRef = state.history
    zappingSelection = selection
    zappingSection = section
    zappingSort = sort
    zappingFavFirst = favFirst
    zappingHiddenGroups = hiddenGroups
    zappingCacheReady = true
    return zappingCache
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
    playChannelInternal(channel, goFullscreen, ChannelRecoveryMode.MANUAL)
  }

  private fun playChannelInternal(
    channel: ChannelEntity,
    goFullscreen: Boolean,
    recoveryMode: ChannelRecoveryMode,
  ) {
    when (recoveryMode) {
      ChannelRecoveryMode.MANUAL -> startChannelRecoveryEpisode(channel.id)
      ChannelRecoveryMode.VARIANT -> {
        resetChannelAttempt()
        channelRecoveryExhausted = false
        channelRecoveryVisited += channel.id
        if (sessionState.value.channelNoSignal) sessionState.update { it.copy(channelNoSignal = false) }
      }
    }
    finishVodRecording()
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
      val externalUrl = if (fullUrl.startsWith("titan://")) {
        runCatching { com.example.titan.RangerVodBridge.playLive(getApplication(), fullUrl) }.getOrNull()
      } else fullUrl
      if (externalUrl == null) {
        showStatus("Could not start this channel")
        return@launch
      }
      val ok = playerController.openInExternalPlayer(externalUrl, channel.displayName)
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
        channelNoSignal = false,
        currentRecordingId = -1L,
      )
    }

    val isTitanChannel = fullUrl.startsWith("titan://")
    beginChannelAttempt(channel.id, 1)
    val started = startLivePlayback(channel, fullUrl)
    if (!started) {
      triggerChannelRecovery(channel)
      return@launch
    }
    if (isTitanChannel) return@launch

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

  /** Resolves the channel stream (fresh Titan license when needed) and starts playback. */
  private suspend fun startLivePlayback(channel: ChannelEntity, fullUrl: String): Boolean {
    val prefs = prefsRepo.current
    val isTitanChannel = fullUrl.startsWith("titan://")
    // Titan portal streams (MPEG-TS with MPEG-2 audio) need the mpvRx engine; direct extra
    // streams (TVMas/MiHogarTV HLS) keep the user's engine and prefs so ExoPlayer handles them.
    val playbackPrefs = if (isTitanChannel) {
      prefs.copy(
        userAgent = "Mozilla/5.0",
        // Mi Hogar streams include MPEG-2 audio that ExoPlayer's MediaCodec renderer cannot decode.
        playerEngine = if (playerController.mpvController.isSupportedOnDevice()) PlayerEngine.MPVRX else prefs.playerEngine,
      )
    } else prefs
    if (isTitanChannel) {
      return try {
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
          true
        } else {
          showStatus("Could not start this channel")
          false
        }
      } catch (t: Throwable) {
        Log.e("TvPlayerViewModel", "live playback failed", t)
        showStatus("Could not start this channel")
        false
      }
    }
    val resolvedUrl = playlistRepo.rewriteUdpProxy(fullUrl, prefs.udpProxy)
    playerController.playMedia(resolvedUrl, channel.displayName, playbackPrefs)
    prefsRepo.setLong("lastPlayedChannelId", channel.id)
    return true
  }

  private suspend fun replayLiveChannel(channel: ChannelEntity): Boolean {
    val prefs = prefsRepo.current
    if (channel.useExternalPlayer || prefs.useExternalPlayer) return false
    return startLivePlayback(channel, fullUrlFor(channel))
  }

  // --- Live channel recovery: retry 3 times, then switch to a same-source quality variant ---

  private fun startChannelRecoveryEpisode(channelId: Long) {
    resetChannelAttempt()
    channelRecoveryHandling = false
    channelRecoveryExhausted = false
    channelRecoveryVisited.clear()
    channelRecoveryVisited += channelId
    if (sessionState.value.channelNoSignal) sessionState.update { it.copy(channelNoSignal = false) }
  }

  private fun stopChannelRecovery() {
    resetChannelAttempt()
    channelRecoveryExhausted = false
    channelRecoveryVisited.clear()
    if (sessionState.value.channelNoSignal) sessionState.update { it.copy(channelNoSignal = false) }
  }

  private fun resetChannelAttempt() {
    channelStallJob?.cancel()
    channelStallJob = null
    val s = sessionState.value
    if (s.channelAttempt != 0 || s.channelAttemptSecondsLeft != 0) {
      sessionState.update { it.copy(channelAttempt = 0, channelAttemptSecondsLeft = 0) }
    }
  }

  private fun beginChannelAttempt(channelId: Long, attempt: Int) {
    val seconds = (CHANNEL_ATTEMPT_TIMEOUT_MS / 1000L).toInt()
    sessionState.update { it.copy(channelAttempt = attempt, channelAttemptSecondsLeft = seconds) }
    channelStallJob?.cancel()
    channelStallJob = viewModelScope.launch {
      var remaining = seconds
      while (remaining > 0 && isActive) {
        delay(1000L)
        remaining--
        val s = sessionState.value
        if (s.playingChannelId != channelId || s.isVodFullscreen || s.isMultiview || s.channelNoSignal ||
          s.channelAttempt != attempt
        ) return@launch
        sessionState.update { it.copy(channelAttemptSecondsLeft = remaining) }
        if (remaining <= 0 && !playerController.uiState.value.isPlaying) {
          val channel = uiState.value.channels.firstOrNull { it.id == channelId } ?: return@launch
          triggerChannelRecovery(channel)
        }
      }
    }
  }

  private fun onPlaybackStateForChannelRecovery(pb: PlaybackUiState) {
    val s = sessionState.value
    val channelId = s.playingChannelId
    if (channelId <= 0L || s.isVodFullscreen || s.isMultiview || s.channelNoSignal || channelRecoveryExhausted) {
      if (s.channelAttempt != 0) resetChannelAttempt()
      return
    }
    if (!pb.errorMessage.isNullOrBlank()) {
      val channel = uiState.value.channels.firstOrNull { it.id == channelId } ?: return
      triggerChannelRecovery(channel)
      return
    }
    if (pb.isPlaying && !pb.isBuffering) {
      if (s.channelAttempt != 0) resetChannelAttempt()
      channelRecoveryExhausted = false
    } else if (pb.isBuffering && s.channelAttempt == 0) {
      beginChannelAttempt(channelId, 1)
    }
  }

  private fun triggerChannelRecovery(channel: ChannelEntity) {
    if (channelRecoveryHandling) return
    val s = sessionState.value
    if (s.playingChannelId != channel.id || s.isVodFullscreen || s.isMultiview || s.channelNoSignal) return
    channelStallJob?.cancel()
    channelStallJob = null
    channelRecoveryHandling = true
    viewModelScope.launch {
      try {
        recoverLiveChannel(channel)
      } finally {
        channelRecoveryHandling = false
        val pb = playerController.uiState.value
        val cur = sessionState.value
        if (cur.playingChannelId > 0L && !cur.isVodFullscreen && !cur.isMultiview && !cur.channelNoSignal &&
          !pb.errorMessage.isNullOrBlank() && !channelRecoveryExhausted
        ) {
          uiState.value.channels.firstOrNull { it.id == cur.playingChannelId }?.let { triggerChannelRecovery(it) }
        }
      }
    }
  }

  private suspend fun recoverLiveChannel(channel: ChannelEntity) {
    while (true) {
      val s = sessionState.value
      if (s.playingChannelId != channel.id || s.isVodFullscreen || s.isMultiview || s.channelNoSignal) {
        resetChannelAttempt()
        return
      }
      val nextAttempt = if (s.channelAttempt <= 0) 1 else s.channelAttempt + 1
      if (nextAttempt <= CHANNEL_MAX_ATTEMPTS) {
        Log.i("ChannelRecovery", "attempt $nextAttempt/$CHANNEL_MAX_ATTEMPTS channel=${channel.displayName}")
        beginChannelAttempt(channel.id, nextAttempt)
        if (replayLiveChannel(channel)) return
        resetChannelAttempt()
        delay(CHANNEL_RETRY_DELAY_MS)
        continue
      }
      resetChannelAttempt()
      val variant = nextChannelVariant(channel)
      if (variant != null) {
        Log.i("ChannelRecovery", "switching ${channel.displayName} -> ${variant.displayName}")
        showStatus("Switching to ${variant.displayName}")
        playChannelInternal(variant, s.isFullscreen, ChannelRecoveryMode.VARIANT)
        return
      }
      Log.i("ChannelRecovery", "no variant available for ${channel.displayName}; showing no signal")
      channelRecoveryExhausted = true
      sessionState.update { it.copy(channelNoSignal = true, channelAttempt = 0, channelAttemptSecondsLeft = 0) }
      runCatching { playerController.stop() }
      return
    }
  }

  private fun nextChannelVariant(channel: ChannelEntity): ChannelEntity? {
    val state = uiState.value
    val mihogarIds = state.playlists.filter { isMihogarPlaylist(it) }.map { it.id }.toSet()
    return ChannelVariantFinder.findNextVariant(
      current = channel,
      channels = state.channels,
      mihogarPlaylistIds = mihogarIds,
      triedIds = channelRecoveryVisited,
    )
  }

  /** Re-syncs XuGar TV licenses after a failed titan start and returns the channel's fresh URL. */
  private suspend fun refreshMihogarChannelUrl(channel: ChannelEntity): String? {
    val playlist = uiState.value.playlists.firstOrNull { isMihogarPlaylist(it) } ?: return null
    runCatching { playlistRepo.syncMihogarLive(playlist, force = true) }
    return runCatching { db.channelDao().getUrlById(channel.id) }.getOrNull()
  }

  fun zapChannel(delta: Int, visibleChannels: List<ChannelEntity>) {
    // VOD playback must never jump to a live channel from the D-pad/channel keys.
    if (sessionState.value.isVodFullscreen) return
    if (visibleChannels.isEmpty()) return
    val currentId = sessionState.value.playingChannelId
    val idx = visibleChannels.indexOfFirst { it.id == currentId }
    val nextIdx = if (idx == -1) 0 else ((idx + delta) % visibleChannels.size + visibleChannels.size) % visibleChannels.size
    playChannel(visibleChannels[nextIdx], goFullscreen = sessionState.value.isFullscreen)
  }

  fun switchToPreviousChannel(allChannels: List<ChannelEntity>) {
    if (sessionState.value.isVodFullscreen) return
    val prevId = sessionState.value.previousChannelId
    val prevCh = allChannels.find { it.id == prevId } ?: return
    playChannel(prevCh, goFullscreen = sessionState.value.isFullscreen)
  }

  fun setFullscreen(fullscreen: Boolean) {
    sessionState.update {
      it.copy(
        isFullscreen = fullscreen,
        isVodFullscreen = if (!fullscreen) false else it.isVodFullscreen,
        isStrorrentPlayback = if (!fullscreen) false else it.isStrorrentPlayback,
      )
    }
  }

  fun playMovie(movie: MovieEntity, resume: Boolean) {
    stopChannelRecovery()
    viewModelScope.launch {
    finishVodRecording()
    val prefs = prefsRepo.current
    val fullUrl = withContext(Dispatchers.IO) { db.vodDao().getMovieUrlById(movie.id) } ?: movie.url
    val startMs = if (resume && movie.lastPlayedPositionMs > 0L) movie.lastPlayedPositionMs else 0L
    if (prefs.useExternalPlayer) {
      if (!playerController.openInExternalPlayer(fullUrl, movie.name, startMs)) {
        showStatus("No external players found for this format")
      }
      return@launch
    }
    val playUrl = vodPlaybackUrl(fullUrl)
    clearSeriesQueues()
    xugarShowName = movie.name
    xugarShowImage = ""
    sessionState.update {
      it.copy(
        inspectedMovie = null,
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = false,
        currentVodTitle = movie.name,
        currentVodUrl = playUrl,
        currentMovieId = movie.id,
        currentEpisodeId = -1L,
        subtitleVideoKey = "xtream:movie:${movie.id}",
        subtitleTitle = movie.name,
        subtitleAltTitle = "",
        subtitleYear = movie.year,
        subtitleType = "movie",
        subtitleSeason = 0,
        subtitleEpisode = 0,
        subtitleImdbId = "",
        hasNextEpisode = false,
        nextEpisodeSeason = 0,
        nextEpisodeNumber = 0,
        nextEpisodeTitle = "",
        nextEpisodeLabel = "",
        nextEpisodeThumbnail = "",
        nextUpShowName = movie.name,
      )
    }
    playerController.playMedia(playUrl, movie.name, prefs, startMs)
    }
  }

  /** Plays a loopback HLS URL produced by the Titan Ranger SDK for VOD xugar. */
  fun playVodUrl(
    url: String,
    title: String,
    seriesId: String = "",
    episodes: List<VodEpisode> = emptyList(),
    episodeIndex: Int = -1,
    showName: String = "",
    showImage: String = "",
    subtitleTitle: String = "",
    subtitleAltTitle: String = "",
    subtitleYear: String = "",
    subtitleSeason: Int = 0,
    headers: Map<String, String> = emptyMap(),
  ) {
    stopChannelRecovery()
    finishVodRecording()
    activeXtreamSeries = null
    xugarSeriesId = seriesId
    xugarEpisodes = episodes
    xugarEpisodeIndex = episodeIndex
    xugarShowName = showName
    xugarShowImage = showImage
    xugarSubtitleTitle = subtitleTitle
    xugarSubtitleAltTitle = subtitleAltTitle
    xugarSubtitleYear = subtitleYear
    xugarSubtitleSeason = subtitleSeason
    val prefs = prefsRepo.current
    strorrentPlayback = null
    strorrentPriorityJob?.cancel()
    if (prefs.useExternalPlayer) {
      if (!playerController.openInExternalPlayer(url, title)) {
        showStatus("No external players found for this format")
      }
      return
    }
    // Referer-protected streams must use the direct URL so the header reaches the CDN;
    // the local HLS proxy cannot forward per-stream headers.
    val playUrl = if (headers.isEmpty()) vodPlaybackUrl(url) else url
    val next = nextEpisodeIndex(episodes, episodeIndex)?.let { episodes.getOrNull(it) }
    val isSeries = episodes.isNotEmpty()
    val epNumber = if (isSeries) episodes.getOrNull(episodeIndex)?.number ?: 0 else 0
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = false,
        currentVodTitle = title,
        currentVodUrl = playUrl,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        subtitleVideoKey = if (isSeries) "xugar:$seriesId:$subtitleSeason:$epNumber" else "xugar:$title",
        subtitleTitle = subtitleTitle.ifBlank { if (isSeries) showName else title },
        subtitleAltTitle = subtitleAltTitle,
        subtitleYear = subtitleYear,
        subtitleType = if (isSeries) "series" else "movie",
        subtitleSeason = if (isSeries) subtitleSeason else 0,
        subtitleEpisode = epNumber,
        subtitleImdbId = "",
        hasNextEpisode = hasNextQueuedEpisode(),
        nextEpisodeSeason = 0,
        nextEpisodeNumber = next?.number ?: 0,
        nextEpisodeTitle = next?.name.orEmpty(),
        nextEpisodeLabel = next?.let { "E${it.number} • ${it.name}" }.orEmpty(),
        nextEpisodeThumbnail = if (next != null) showImage else "",
        nextUpShowName = showName,
        // shortcut: 90s intro window when the provider exposes no intro markers.
        introEndMs = if (episodes.isNotEmpty()) 90_000L else 0L,
        introSkipped = false,
      )
    }
    // Torrent files are sparse while libtorrent fills them; ExoPlayer's Matroska extractor
    // chokes on the zero-filled holes, mpv reads them as they arrive.
    val enginePrefs = if (playUrl.startsWith("file://")) prefs.copy(playerEngine = PlayerEngine.MPVRX) else prefs
    playerController.playMedia(playUrl, title, enginePrefs, headers = headers)
  }

  fun playAnime(request: AnimePlayRequest) {
    stopChannelRecovery()
    finishVodRecording()
    clearSeriesQueues()
    val prefs = prefsRepo.current
    val episode = request.episodes.getOrNull(request.episodeIndex)
    // Sources list episodes newest-first; play next follows episode numbers ascending.
    val orderedEpisodes = request.episodes.sortedBy { it.episodeNumber }
    val currentIndex = orderedEpisodes.indexOfFirst { it.episodeSlug == episode?.episodeSlug }
      .takeIf { it >= 0 } ?: request.episodeIndex
    val next = nextEpisodeIndex(orderedEpisodes, currentIndex)?.let { orderedEpisodes[it] }
    animePlayback = AnimePlayback(
      source = request.source,
      server = request.server,
      episodes = orderedEpisodes,
      currentIndex = currentIndex,
      showTitle = request.showTitle,
      showImage = request.showImage,
    )
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = false,
        currentVodTitle = request.title,
        currentVodUrl = request.url,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        currentSeriesId = -1L,
        currentRecordingId = -1L,
        subtitleVideoKey = if (episode != null) "anime:${request.source.name}:${episode.episodeSlug}" else "anime:${request.source.name}:${request.title}",
        subtitleTitle = request.showTitle,
        subtitleAltTitle = "",
        subtitleYear = "",
        subtitleType = if (request.episodes.isNotEmpty()) "series" else "movie",
        subtitleSeason = 0,
        subtitleEpisode = episode?.episodeNumber ?: 0,
        subtitleImdbId = "",
        hasNextEpisode = next != null,
        nextEpisodeSeason = 0,
        nextEpisodeNumber = next?.episodeNumber ?: 0,
        nextEpisodeTitle = next?.title.orEmpty(),
        nextEpisodeLabel = next?.let {
          if (it.title.isNotBlank() && it.title != "Episode ${it.episodeNumber}") "E${it.episodeNumber} - ${it.title}"
          else "E${it.episodeNumber}"
        }.orEmpty(),
        nextEpisodeThumbnail = if (next != null) request.showImage else "",
        nextUpShowName = request.showTitle,
        // Anime episodes get the same 90s skip-intro window as XuGar/Shows playback.
        introEndMs = if (episode != null) 90_000L else 0L,
        introSkipped = false,
      )
    }
    playerController.playMedia(request.url, request.title, prefs, headers = request.headers)
  }

  private fun advanceAnimeEpisode() {
    val current = animePlayback ?: return
    val nextIndex = nextEpisodeIndex(current.episodes, current.currentIndex)
    if (nextIndex == null) {
      exitVodPlayback()
      return
    }
    val nextEp = current.episodes[nextIndex]
    viewModelScope.launch {
      val state = sessionState.value
      if (!state.isVodFullscreen || animePlayback !== current) return@launch
      val servers = animeRepository.fetchEpisodeServers(current.source, nextEp.episodeSlug).getOrDefault(emptyList())
      val ordered = servers.sortedBy { if (it.serverName.equals(current.server.serverName, ignoreCase = true)) 0 else 1 }
      var chosenUrl: String? = null
      var chosenServer: VideoServerOption? = null
      var chosenHeaders: Map<String, String> = emptyMap()
      for (server in ordered) {
        val url = animeRepository.resolveDirectStream(server, current.source) ?: continue
        val referer = server.streamReferer?.takeIf { it.isNotBlank() }
          ?: current.source.baseUrl.takeIf { it.isNotBlank() }
        chosenUrl = url
        chosenServer = server
        chosenHeaders = buildMap { if (referer != null) put("Referer", referer) }
        break
      }
      if (animePlayback !== current || !sessionState.value.isVodFullscreen) return@launch
      val selectedServer = chosenServer
      val selectedUrl = chosenUrl
      if (selectedUrl != null && selectedServer != null) {
        val title = buildString {
          append(current.showTitle)
          append(" - E${nextEp.episodeNumber}")
          if (nextEp.title.isNotBlank() && nextEp.title != "Episode ${nextEp.episodeNumber}") append(" - ${nextEp.title}")
        }
        playAnime(
          AnimePlayRequest(
            url = selectedUrl,
            title = title,
            headers = chosenHeaders,
            source = current.source,
            server = selectedServer,
            episodes = current.episodes,
            episodeIndex = nextIndex,
            showTitle = current.showTitle,
            showImage = current.showImage,
          ),
        )
      } else {
        val embed = ordered.firstOrNull { it.embedUrl.startsWith("http", ignoreCase = true) }
        if (embed != null) {
          exitVodPlayback()
          runCatching { AnimeWebPlayerActivity.start(getApplication(), embed.embedUrl, embed.streamReferer ?: current.source.baseUrl) }
        } else {
          showStatus("No server for next episode")
          exitVodPlayback()
        }
      }
    }
  }

  /** Plays a resolved Stremio stream and remembers the series episode order for auto-advance. */
  fun playStrorrentStream(
    url: String,
    meta: StremioMeta,
    episodes: List<StremioEpisode>,
    episodeIndex: Int,
    debridKey: String,
    torboxKey: String,
    stream: StremioStream,
  ) {
    stopChannelRecovery()
    finishVodRecording()
    strorrentQueue = StrorrentQueue(
      meta = meta,
      episodes = episodes,
      index = episodeIndex,
      debridKey = debridKey,
      torboxKey = torboxKey,
      addon = stream.addon,
      bingeGroup = stream.bingeGroup,
    )
    val ep = episodes.getOrNull(episodeIndex)
    val title = if (ep != null) "${meta.name} S${ep.season}E${ep.number}" else meta.name
    val videoId = strorrentVideoId(meta, ep?.season ?: 1, ep?.number ?: 1)
    _strorrentDialog.update { it.copy(playbackIssue = null, failedStream = null) }
    val chain = StrorrentPlaybackPlanner.engineChain(
      preference = strorrentPrefs.enginePreference,
      isLocalFile = url.startsWith("file://"),
      mpvSupported = strorrentEngine.isMpvSupported(),
      globalDefault = strorrentEngine.defaultEngine(),
    )
    val startMs = strorrentPrefs.watchProgress(videoId)?.resumePositionMs() ?: 0L
    strorrentPlayback = StrorrentPlaybackSession(
      meta = meta,
      episodes = episodes,
      episodeIndex = episodeIndex,
      debridKey = debridKey,
      torboxKey = torboxKey,
      stream = stream,
      url = url,
      videoId = videoId,
      title = title,
      chain = chain,
      attempt = 0,
    )
    startStrorrentAttempt(startMs)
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
          if (state.isVodFullscreen && state.isStrorrentPlayback && state.currentVodTitle == title &&
            strorrentPlayback?.videoId == videoId && strorrentPlayback?.url == url
          ) {
            sessionState.update { it.copy(introEndMs = endMs, introSkipped = false) }
          }
        }
      }
    }
  }

  /** Starts (or falls back to) the engine selected by [StrorrentPlaybackSession.attempt]. */
  private fun startStrorrentAttempt(startMs: Long) {
    val sp = strorrentPlayback ?: return
    val engine = sp.chain.getOrNull(sp.attempt) ?: run {
      finishStrorrentFailure(sp, PlaybackIssue.Engine("engine"))
      return
    }
    val currentEpisode = sp.episodes.getOrNull(sp.episodeIndex)
    val playUrl = vodPlaybackUrl(sp.url)
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = true,
        currentVodTitle = sp.title,
        currentVodUrl = playUrl,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        currentSeriesId = -1L,
        subtitleVideoKey = sp.videoId,
        subtitleTitle = sp.meta.name,
        subtitleAltTitle = "",
        subtitleYear = sp.meta.year,
        subtitleType = if (sp.meta.type == "series") "series" else "movie",
        subtitleSeason = currentEpisode?.season ?: 0,
        subtitleEpisode = currentEpisode?.number ?: 0,
        subtitleImdbId = sp.meta.imdbId,
        hasNextEpisode = hasNextQueuedEpisode(),
        introEndMs = if (sp.episodes.isNotEmpty()) 90_000L else 0L,
        introSkipped = false,
      )
    }
    val currentEp = sp.episodes.getOrNull(sp.episodeIndex)
    val nextEp = if (currentEp != null) nextStrorrentEpisode(sp.episodes, currentEp.season, currentEp.number) else null
    val nextThumb = nextEp?.thumbnail?.takeIf { it.isNotBlank() }
      ?: sp.meta.backdrop.ifBlank { sp.meta.poster }
    sessionState.update {
      it.copy(
        nextEpisodeSeason = nextEp?.season ?: 0,
        nextEpisodeNumber = nextEp?.number ?: 0,
        nextEpisodeTitle = nextEp?.title.orEmpty(),
        nextEpisodeLabel = nextEp?.let { "S${it.season}E${it.number} • ${it.title}" }.orEmpty(),
        nextEpisodeThumbnail = if (nextEp != null) nextThumb else "",
        nextUpShowName = sp.meta.name,
      )
    }
    strorrentEngine.play(playUrl, sp.title, engine, startMs)
    strorrentEngine.setSubtitleDelayMs(strorrentPrefs.subtitleOffsetMs(sp.videoId))
    startStrorrentPositionPriorityJob()
  }

  private fun startStrorrentPositionPriorityJob() {
    strorrentPriorityJob?.cancel()
    strorrentPriorityJob = viewModelScope.launch {
      while (isActive) {
        delay(3_000L)
        val sp = strorrentPlayback ?: break
        if (!sessionState.value.isVodFullscreen || !sessionState.value.isStrorrentPlayback) break
        val hash = sp.stream.infoHash ?: continue
        val durationMs = playerController.progress.value.durationMs
        if (durationMs > 0L) {
          TorrentStreamBridge.prioritizeAt(hash, strorrentEngine.currentPositionMs(), durationMs)
        }
      }
    }
  }

  private fun handleStrorrentError(sp: StrorrentPlaybackSession, message: String) {
    if (strorrentPlayback !== sp) return
    val issue = StrorrentPlaybackPlanner.issueFromErrorMessage(message) ?: PlaybackIssue.Unknown(message)
    val nextEngine = sp.chain.getOrNull(sp.attempt + 1)
    if (StrorrentPlaybackPlanner.canFallback(issue, nextEngine) && nextEngine != null) {
      val positionMs = strorrentEngine.currentPositionMs()
      Log.w("Strorrent", "engine ${sp.chain.getOrNull(sp.attempt)} failed ($message); trying $nextEngine")
      strorrentPlayback = sp.copy(attempt = sp.attempt + 1)
      strorrentEngine.stop()
      startStrorrentAttempt(positionMs)
    } else {
      val finalIssue = when (issue) {
        is PlaybackIssue.Http -> issue
        is PlaybackIssue.Engine -> PlaybackIssue.Engine(sp.chain.getOrNull(sp.attempt)?.name?.lowercase().orEmpty())
        else -> issue
      }
      finishStrorrentFailure(sp, finalIssue)
    }
  }

  private fun finishStrorrentFailure(sp: StrorrentPlaybackSession, issue: PlaybackIssue) {
    _strorrentDialog.update {
      it.copy(
        meta = sp.meta,
        episodesMode = sp.meta.type == "series" && sp.episodes.isEmpty(),
        season = sp.episodes.getOrNull(sp.episodeIndex)?.season ?: it.season,
        episode = sp.episodes.getOrNull(sp.episodeIndex)?.number ?: it.episode,
        selectedEpisode = sp.episodes.getOrNull(sp.episodeIndex) ?: it.selectedEpisode,
        seriesEpisodes = sp.episodes.ifEmpty { it.seriesEpisodes },
        failedStream = sp.stream,
        playbackIssue = issue,
        playbackOpen = false,
        status = "",
      )
    }
    exitVodPlayback()
  }

  /** Downloads and applies a subtitle to the current VOD playback (any section). */
  fun applyStrorrentSubtitle(subtitle: StrorrentSubtitle?) {
    if (subtitle == null) {
      playerController.clearExternalSubtitle()
      return
    }
    val videoKey = sessionState.value.subtitleVideoKey
    viewModelScope.launch {
      val file = subtitleRepository.download(subtitle, strorrentPrefs)
      if (file == null) {
        showStatus("Subtitle download failed")
        return@launch
      }
      val state = sessionState.value
      if (!state.isVodFullscreen || state.subtitleVideoKey != videoKey) return@launch
      playerController.setExternalSubtitle(
        "file://${file.absolutePath}",
        SrtConverter.mimeTypeFor(file),
        subtitle.language,
        subtitle.label,
      )
      playerController.setSubtitleDelayMs(strorrentPrefs.subtitleOffsetMs(videoKey))
    }
  }

  /** Persists the per-video subtitle delay and applies it live (mpv sub-delay; Media3 keeps UI state). */
  fun setStrorrentSubtitleOffset(videoId: String, offsetMs: Long) {
    strorrentPrefs.setSubtitleOffsetMs(videoId, offsetMs)
    if (sessionState.value.subtitleVideoKey == videoId) playerController.setSubtitleDelayMs(offsetMs)
  }

  fun strorrentSubtitleOffset(videoId: String): Long = strorrentPrefs.subtitleOffsetMs(videoId)

  /** Netflix-style one-click skip from the intro window to its end boundary. */
  fun skipIntro() {
    val endMs = sessionState.value.introEndMs
    if (endMs > 0L) {
      sessionState.update { it.copy(introSkipped = true) }
      playerController.seekTo(endMs)
    }
  }

  private fun hasNextQueuedEpisode(): Boolean {
    animePlayback?.let { anime ->
      if (nextEpisodeIndex(anime.episodes, anime.currentIndex) != null) return true
    }
    if (xugarEpisodes.isNotEmpty()) {
      return nextEpisodeIndex(xugarEpisodes, xugarEpisodeIndex) != null
    }
    val queue = strorrentQueue
    return queue != null && nextEpisodeIndex(queue.episodes, queue.index) != null
  }

  fun playEpisode(series: SeriesEntity, episode: EpisodeEntity, resume: Boolean) {
    stopChannelRecovery()
    viewModelScope.launch {
    finishVodRecording()
    val prefs = prefsRepo.current
    clearSeriesQueues()
    activeXtreamSeries = series
    val (fullUrl, nextEpisode) = withContext(Dispatchers.IO) {
      val eps = db.vodDao().getEpisodesForSeriesLight(series.id)
      val idx = eps.indexOfFirst { it.id == episode.id }
      val url = db.vodDao().getEpisodeUrlById(episode.id) ?: episode.url
      val next = if (idx >= 0) nextEpisodeIndex(eps, idx)?.let { eps[it] } else null
      url to next
    }
    val playUrl = vodPlaybackUrl(fullUrl)
    val startMs = if (resume && episode.lastPlayedPositionMs > 0L) episode.lastPlayedPositionMs else 0L
    val title = "${series.name} • S${episode.seasonNumber}E${episode.episodeNumber} ${episode.title}"
    if (prefs.useExternalPlayer) {
      if (!playerController.openInExternalPlayer(fullUrl, title, startMs)) {
        showStatus("No external players found for this format")
      }
      return@launch
    }
    sessionState.update {
      it.copy(
        inspectedSeries = null,
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = false,
        currentVodTitle = title,
        currentVodUrl = playUrl,
        currentMovieId = -1L,
        currentSeriesId = series.id,
        currentEpisodeId = episode.id,
        subtitleVideoKey = "xtream:episode:${episode.id}",
        subtitleTitle = series.name,
        subtitleAltTitle = "",
        subtitleYear = series.year,
        subtitleType = "series",
        subtitleSeason = episode.seasonNumber,
        subtitleEpisode = episode.episodeNumber,
        subtitleImdbId = "",
        hasNextEpisode = nextEpisode != null,
        nextEpisodeSeason = nextEpisode?.seasonNumber ?: 0,
        nextEpisodeNumber = nextEpisode?.episodeNumber ?: 0,
        nextEpisodeTitle = nextEpisode?.title.orEmpty(),
        nextEpisodeLabel = nextEpisode?.let { "S${it.seasonNumber}E${it.episodeNumber} • ${it.title}" }.orEmpty(),
        nextEpisodeThumbnail = if (nextEpisode != null) series.image.orEmpty() else "",
        nextUpShowName = series.name,
        introEndMs = 90_000L,
        introSkipped = false,
      )
    }
    playerController.playMedia(playUrl, title, prefs, startMs)
    withContext(Dispatchers.IO) {
      runCatching { db.vodDao().updateSeriesLastEpisode(series.id, episode.id, System.currentTimeMillis()) }
        .onFailure { Log.w("TvPlayerViewModel", "db write skipped: ${it.message}") }
    }
    }
  }

  private fun clearSeriesQueues() {
    xugarSeriesId = ""
    xugarEpisodes = emptyList()
    xugarEpisodeIndex = -1
    strorrentQueue = null
    strorrentPlayback = null
    animePlayback = null
    strorrentPriorityJob?.cancel()
    strorrentPriorityJob = null
    activeXtreamSeries = null
    xugarSubtitleTitle = ""
    xugarSubtitleAltTitle = ""
    xugarSubtitleYear = ""
    xugarSubtitleSeason = 0
  }

  /** Manual "next episode" action from the credits button, independent of the autoplay setting. */
  fun skipToNextEpisode() {
    onPlaybackEnded(force = true)
  }

  private fun onPlaybackEnded(force: Boolean = false) {
    val state = sessionState.value
    if (!state.isVodFullscreen || (!force && !prefsRepo.current.autoPlayNextEpisode)) return
    if (animePlayback != null) {
      advanceAnimeEpisode()
    } else if (state.currentEpisodeId > 0L && state.currentSeriesId > 0L) {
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
        playVodUrl(
          url, next.name, seriesId, episodes, nextIndex, xugarShowName, xugarShowImage,
          xugarSubtitleTitle, xugarSubtitleAltTitle, xugarSubtitleYear, xugarSubtitleSeason,
        )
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
    // Mark the finished episode as watched so its row restarts instead of resuming at credits.
    strorrentPlayback?.let { sp ->
      val progress = playerController.progress.value
      if (progress.durationMs > 0L) {
        strorrentPrefs.saveWatchProgress(sp.videoId, progress.durationMs, progress.durationMs)
      }
    }
    val nextEp = queue.episodes[nextIndex]
    viewModelScope.launch {
      if (!sessionState.value.isVodFullscreen || strorrentQueue !== queue) return@launch
      val lowRam = strorrentPrefs.isLowRam(lowRamDevice)
      val streams = runCatching {
        StremioClient.streams(
          meta = queue.meta,
          season = nextEp.season,
          episode = nextEp.number,
          debridKey = queue.debridKey,
          torboxKey = queue.torboxKey,
          lowRam = lowRam,
          addons = strorrentAddons.load(),
          checkHealth = false,
        )
      }.getOrDefault(emptyList())
      val chosen = selectNextStream(streams, queue.addon, queue.bingeGroup)
      if (chosen == null) {
        showStatus("No streams for next episode")
        exitVodPlayback()
        return@launch
      }
      TorrentStreamBridge.stop()
      when (val outcome = StreamResolverRegistry.resolve(getApplication(), chosen)) {
        is ResolveOutcome.Ready -> {
          if (sessionState.value.isVodFullscreen && strorrentQueue === queue) {
            playStrorrentStream(outcome.url, queue.meta, queue.episodes, nextIndex, queue.debridKey, queue.torboxKey, chosen)
          }
        }
        is ResolveOutcome.Failed -> {
          showStatus("Could not start next episode")
          exitVodPlayback()
        }
      }
    }
  }

  fun exitVodPlayback() {
    stopChannelRecovery()
    finishVodRecording()
    strorrentPlayback?.let { sp ->
      val progress = playerController.progress.value
      if (progress.positionMs > 0L || progress.durationMs > 0L) {
        strorrentPrefs.saveWatchProgress(sp.videoId, progress.positionMs, progress.durationMs)
      }
    }
    clearSeriesQueues()
    val state = sessionState.value
    val pb = playerController.uiState.value
    launchDbWrite {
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
        isStrorrentPlayback = false,
        currentMovieId = -1L,
        currentEpisodeId = -1L,
        currentSeriesId = -1L,
        currentRecordingId = -1L,
        hasNextEpisode = false,
        nextEpisodeSeason = 0,
        nextEpisodeNumber = 0,
        nextEpisodeTitle = "",
        nextEpisodeLabel = "",
        nextEpisodeThumbnail = "",
        nextUpShowName = "",
        introEndMs = 0L,
        introSkipped = false,
        currentVodTitle = "",
        currentVodUrl = "",
        playingChannelId = -1L,
        subtitleVideoKey = "",
        subtitleTitle = "",
        subtitleAltTitle = "",
        subtitleYear = "",
        subtitleType = "movie",
        subtitleSeason = 0,
        subtitleEpisode = 0,
        subtitleImdbId = "",
      )
    }
  }

  fun inspectMovie(movie: MovieEntity?) {
    sessionState.update { it.copy(inspectedMovie = movie, inspectedMovieSimilar = emptyList()) }
    if (movie != null) {
      viewModelScope.launch {
        val enriched = runCatching { playlistRepo.loadMovieDetails(movie) }.getOrNull() ?: movie
        if (enriched != movie) {
          sessionState.update {
            if (it.inspectedMovie?.id == movie.id) it.copy(inspectedMovie = enriched) else it
          }
        }
        val originalTitle = runCatching { playlistRepo.resolveOriginalTitle(enriched) }.getOrNull()
        val suggestions = ImdbSimilar.suggestionsFor(
          getApplication(),
          listOfNotNull(enriched.name, originalTitle),
          enriched.year.take(4),
          "movie",
        )
        if (suggestions.isEmpty()) return@launch
        val matched = similarMoviesOnline(enriched, uiState.value.movies, suggestions)
        if (matched.isNotEmpty()) {
          sessionState.update {
            if (it.inspectedMovie?.id == movie.id) it.copy(inspectedMovieSimilar = matched) else it
          }
        }
      }
    }
  }

  fun inspectSeries(series: SeriesEntity?) {
    sessionState.update {
      it.copy(inspectedSeries = series, inspectedSeriesEpisodes = emptyList(), inspectedSeriesSimilar = emptyList())
    }
    if (series != null) {
      viewModelScope.launch {
        val details = runCatching { playlistRepo.loadSeriesDetails(series) }.getOrNull()
        val target = details?.series ?: series
        if (details != null) {
          sessionState.update {
            if (it.inspectedSeries?.id != series.id) it
            else it.copy(inspectedSeries = details.series, inspectedSeriesEpisodes = details.episodes)
          }
        }
        val suggestions = ImdbSimilar.suggestionsFor(
          getApplication(),
          listOf(target.name),
          target.year.take(4),
          "series",
        )
        if (suggestions.isEmpty()) return@launch
        val matched = similarSeriesOnline(target, uiState.value.series, suggestions)
        if (matched.isNotEmpty()) {
          sessionState.update {
            if (it.inspectedSeries?.id == series.id) it.copy(inspectedSeriesSimilar = matched) else it
          }
        }
      }
    }
  }

  fun toggleMovieFavorite(movie: MovieEntity) {
    launchDbWrite {
      val next = !movie.isFavorite
      db.vodDao().setMovieFavorite(movie.id, next)
      sessionState.update {
        it.copy(inspectedMovie = it.inspectedMovie?.takeIf { m -> m.id == movie.id }?.copy(isFavorite = next))
      }
    }
  }

  fun toggleSeriesFavorite(series: SeriesEntity) {
    launchDbWrite {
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
    launchDbWrite {
      db.channelDao().setFavorite(channel.id, !channel.isFavorite)
    }
  }

  fun setChannelVisible(channelId: Long, visible: Boolean) {
    launchDbWrite { db.channelDao().setVisible(channelId, visible) }
  }

  fun setChannelBlocked(channelId: Long, blocked: Boolean) {
    launchDbWrite { db.channelDao().setBlocked(channelId, blocked) }
  }

  fun renameChannel(channelId: Long, customName: String?) {
    launchDbWrite { db.channelDao().setCustomName(channelId, customName?.takeIf { it.isNotBlank() }) }
  }

  fun assignChannelEpg(channelId: Long, xmltvId: String?) {
    launchDbWrite { db.channelDao().setUserTvgId(channelId, xmltvId) }
  }

  fun setChannelExternalPlayer(channelId: Long, useExternal: Boolean) {
    launchDbWrite { db.channelDao().setUseExternalPlayer(channelId, useExternal) }
  }

  fun setGroupVisible(groupId: Long, visible: Boolean) {
    launchDbWrite { db.channelGroupDao().setVisible(groupId, visible) }
  }

  fun setGroupBlocked(groupId: Long, blocked: Boolean) {
    launchDbWrite { db.channelGroupDao().setBlocked(groupId, blocked) }
  }

  fun renameGroup(groupId: Long, customName: String?) {
    launchDbWrite { db.channelGroupDao().setCustomName(groupId, customName?.takeIf { it.isNotBlank() }) }
  }

  fun setGroupSorting(groupId: Long, sort: ChannelSortOrder) {
    launchDbWrite { db.channelGroupDao().setSorting(groupId, sort.id) }
  }

  fun resetGroupPositions(groupId: Long) {
    launchDbWrite {
      db.channelDao().resetGroupPositions(groupId)
      showStatus("Channel positions reset")
    }
  }

  fun startReorderMode(groupId: Long?) {
    sessionState.update { it.copy(reorderModeGroupId = groupId, activeOverlay = ActiveOverlay.None) }
  }

  fun moveChannelInGroup(first: ChannelEntity, second: ChannelEntity) {
    viewModelScope.launch {
      runCatching { playlistRepo.swapChannelOrder(first, second) }
        .onFailure { Log.w("TvPlayerViewModel", "channel reorder failed: ${it.message}") }
    }
  }

  fun createCustomGroup(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val res = runCatching { playlistRepo.createCustomGroup(name) }
      if (res.isSuccess) showStatus("Group created")
    }
  }

  fun copyOrMoveChannels(channelIds: Set<Long>, targetGroupId: Long, move: Boolean) {
    viewModelScope.launch {
      val ok = runCatching { playlistRepo.copyOrMoveChannels(channelIds, targetGroupId, move) }.isSuccess
      if (ok) {
        sessionState.update { it.copy(activeOverlay = ActiveOverlay.None) }
        showStatus(if (move) "Channels moved" else "Channels copied")
      }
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
      showStartupBanner(StartupUpdateBanner.PLAYLISTS_UPDATING, 0L)
      val res = runCatching { playlistRepo.updateAllPlaylists() }.getOrElse { Result.failure(it) }
      if (res.isSuccess) prefsRepo.setLastPlaylistSyncMs(System.currentTimeMillis())
      sessionState.update { it.copy(isLoading = false) }
      showStartupBanner(if (res.isSuccess) StartupUpdateBanner.COMPLETE else null, 3_000L)
      showStatus(if (res.isSuccess) "Playlists updated" else "Failed updating playlists")
    }
  }

  fun updatePlaylist(playlist: PlaylistEntity) {
    viewModelScope.launch {
      sessionState.update { it.copy(isLoading = true) }
      showStartupBanner(StartupUpdateBanner.PLAYLISTS_UPDATING, 0L)
      val res = runCatching { playlistRepo.updatePlaylist(playlist) }.getOrElse { Result.failure(it) }
      sessionState.update { it.copy(isLoading = false) }
      showStartupBanner(if (res.isSuccess) StartupUpdateBanner.COMPLETE else null, 3_000L)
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
      val ok = runCatching { playlistRepo.deletePlaylist(playlistId) }.isSuccess
      showStatus(if (ok) "Playlist deleted" else "Could not delete playlist")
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
      showStartupBanner(StartupUpdateBanner.EPG_UPDATING, 0L)
      val res = runCatching { playlistRepo.updateAllEpg() }.getOrElse { Result.failure(it) }
      sessionState.update { it.copy(isLoading = false) }
      showStartupBanner(null, 0L)
      showStatus(
        if (res.isSuccess) "EPG updated (${res.getOrDefault(0)} channels)"
        else "EPG update failed",
      )
    }
  }

  fun deleteEpgSource(id: Long) {
    launchDbWrite {
      while (db.epgDao().deleteProgramsBySourceBatch(id, com.example.data.repo.EPG_DELETE_CHUNK) > 0) {
        // each batch releases the writer
      }
      db.epgDao().deleteTvgChannelsBySource(id)
      db.epgDao().deleteSource(id)
    }
  }

  fun clearAllEpg() {
    launchDbWrite {
      while (db.epgDao().deleteProgramsBatch(com.example.data.repo.EPG_DELETE_CHUNK) > 0) {
        // each batch releases the writer
      }
      showStatus("EPG cleared")
    }
  }

  fun setEpgUpdateInterval(hours: Int) {
    prefsRepo.setInt("epgUpdateIntervalHours", hours)
    EpgSyncWorker.schedule(getApplication(), hours)
  }

  fun addReminder(channel: ChannelEntity, program: TvgProgramEntity) {
    launchDbWrite {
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
    launchDbWrite {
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
    launchDbWrite {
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
      if (rec.id == sessionState.value.vodRecordingId) {
        stopVodRecording()
      } else {
        recordingManager.stopRecording(rec.id)
        showStatus("Recording stopped")
      }
    } else {
      launchDbWrite { db.userActivityDao().deleteRecording(rec.id) }
    }
  }

  private fun isHlsUrl(url: String): Boolean {
    val path = url.substringBefore('?').substringBefore('#')
    return path.endsWith(".m3u8", ignoreCase = true)
  }

  /** Routes VOD HLS playback through the loopback proxy so a recording can tee the segments. */
  private fun vodPlaybackUrl(url: String): String {
    return if (url.startsWith("http", ignoreCase = true) && isHlsUrl(url)) {
      runCatching { VodHlsProxy.start(url) }.getOrDefault(url)
    } else {
      url
    }
  }

  private fun vodSectionLabel(): String = when (sessionState.value.section) {
    MainSection.VODXUGAR -> "Movies XuGar"
    MainSection.SERIESXUGAR -> "Series XuGar"
    MainSection.MOVIES -> "Movies"
    MainSection.SHOWS -> "Shows"
    MainSection.STRORRENT -> "Strorrent"
    else -> "VOD"
  }

  /** Record button in the VOD fullscreen controls. */
  fun startVodRecording() {
    val state = sessionState.value
    if (!state.isVodFullscreen) return
    val playUrl = state.currentVodUrl
    if (playUrl.isBlank()) {
      showStatus("Nothing to record")
      return
    }
    if (playUrl.startsWith("file://")) {
      showStatus("Recording is not available for torrent playback")
      return
    }
    val proxied = VodHlsProxy.isProxyUrl(playUrl)
    if (!proxied && (!playUrl.startsWith("http", ignoreCase = true) || isHlsUrl(playUrl))) {
      showStatus("Recording is not available for this stream")
      return
    }
    val title = state.currentVodTitle.ifBlank { "Recording" }
    val sectionLabel = vodSectionLabel()
    val nowSec = System.currentTimeMillis() / 1000L
    viewModelScope.launch {
      runCatching {
        val entity = RecordingEntity(
          channelId = 0L,
          channelName = sectionLabel,
          programTitle = title,
          streamUrl = if (proxied) VodHlsProxy.upstreamFor(playUrl) else playUrl,
          startSeconds = nowSec,
          stopSeconds = Long.MAX_VALUE,
          status = if (proxied) "RECORDING" else "SCHEDULED",
        )
        val id = dbRetry { db.userActivityDao().insertRecording(entity) }
        val inserted = entity.copy(id = id)
        if (proxied) {
          val output = recordingManager.openOutput(inserted, "ts")
          if (output == null) {
            runCatching {
              db.userActivityDao().updateRecording(
                inserted.copy(status = "FAILED", failureReason = "Cannot create output file"),
              )
            }
            showStatus("Could not start recording")
            return@runCatching
          }
          vodRecordingPath = output.path
          VodHlsProxy.setRecording(output.stream)
          sessionState.update { it.copy(vodRecordingId = id) }
          showStatus("Recording started")
          runCatching { dbRetry { db.userActivityDao().updateRecordingStatus(id, "RECORDING", output.path) } }
        } else {
          recordingManager.startOrScheduleRecording(inserted)
          sessionState.update { it.copy(vodRecordingId = id) }
          showStatus("Recording started")
        }
      }.onFailure {
        Log.e("TvPlayerViewModel", "start VOD recording failed", it)
        showStatus("Could not start recording")
      }
    }
  }

  fun stopVodRecording() {
    val state = sessionState.value
    val id = state.vodRecordingId
    if (id <= 0L) return
    val sink = VodHlsProxy.clearRecording()
    if (sink != null) {
      val path = vodRecordingPath
      runCatching { sink.close() }
      vodRecordingPath = ""
      viewModelScope.launch {
        runCatching {
          val hasData = path.isNotBlank() &&
            (path.startsWith("content://") || File(path).length() > 0L)
          dbRetry { db.userActivityDao().updateRecordingStatus(id, if (hasData) "COMPLETED" else "FAILED", path) }
        }
      }
    } else {
      recordingManager.stopRecording(id)
    }
    sessionState.update { it.copy(vodRecordingId = -1L) }
    showStatus("Recording stopped")
  }

  /** Finalizes any active VOD recording and tears down the HLS proxy when playback ends or changes. */
  private fun finishVodRecording() {
    val id = sessionState.value.vodRecordingId
    val sink = VodHlsProxy.clearRecording()
    if (sink != null) {
      val path = vodRecordingPath
      runCatching { sink.close() }
      vodRecordingPath = ""
      if (id > 0L) {
        viewModelScope.launch {
          runCatching {
            val hasData = path.isNotBlank() &&
              (path.startsWith("content://") || File(path).length() > 0L)
            dbRetry { db.userActivityDao().updateRecordingStatus(id, if (hasData) "COMPLETED" else "FAILED", path) }
          }
        }
      }
    } else if (id > 0L) {
      recordingManager.stopRecording(id)
    }
    if (id > 0L) sessionState.update { it.copy(vodRecordingId = -1L) }
    VodHlsProxy.stop()
  }

  fun playRecording(rec: RecordingEntity) {
    stopChannelRecovery()
    finishVodRecording()
    val file = File(rec.filePath)
    if (rec.filePath.isBlank() || !file.exists()) {
      showStatus("Recording file unavailable")
      return
    }
    sessionState.update {
      it.copy(
        isVodFullscreen = true,
        isFullscreen = true,
        isStrorrentPlayback = false,
        currentVodTitle = rec.programTitle,
        currentVodUrl = "",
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
      val res = runCatching { playlistRepo.searchAll(query) }.getOrNull()
      sessionState.update {
        it.copy(searchResults = res ?: it.searchResults, isSearching = false)
      }
    }
  }

  fun clearSearchQueryHistory() {
    launchDbWrite { db.userActivityDao().clearSearchQueries() }
  }

  fun clearWatchHistory() {
    launchDbWrite { db.userActivityDao().clearHistory() }
  }

  fun resetWatchTime() {
    launchDbWrite {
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
    val state = uiState.value
    val key = epgKeyFor(channel, state.epgMatchByChannelId) ?: return null
    val list = state.programsByChannelXmlId[key] ?: return null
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

  @OptIn(coil.annotation.ExperimentalCoilApi::class)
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
      val app = getApplication<Application>()
      sessionState.update { it.copy(updateProgress = 0f) }
      try {
        val freeBefore = runCatching {
          app.imageLoader.diskCache?.clear()
          UpdateChecker.deleteStaleApks(app)
          android.os.StatFs(app.cacheDir.absolutePath).availableBytes
        }.getOrDefault(Long.MAX_VALUE)
        if (freeBefore < MIN_UPDATE_FREE_BYTES) {
          sessionState.update { it.copy(updateProgress = null) }
          showStatus(app.getString(com.example.R.string.update_low_storage))
          return@launch
        }
        val file = updateChecker.downloadApk(app, url) { progress ->
          sessionState.update { it.copy(updateProgress = progress) }
        }
        val freeAfter = runCatching {
          android.os.StatFs(app.cacheDir.absolutePath).availableBytes
        }.getOrDefault(Long.MAX_VALUE)
        sessionState.update {
          it.copy(updateProgress = null, downloadedUpdatePath = file.absolutePath)
        }
        // The system installer stages and copies the APK, so it needs at least twice its size.
        if (freeAfter < file.length() * 2) {
          showStatus(app.getString(com.example.R.string.update_low_storage))
          return@launch
        }
        sessionState.update { it.copy(pendingInstallPath = file.absolutePath) }
      } catch (_: Exception) {
        sessionState.update { it.copy(updateProgress = null) }
        showStatus(app.getString(com.example.R.string.update_failed))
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
    val s = sessionState.value
    if (s.playingChannelId > 0L && !s.isVodFullscreen && !s.isMultiview && !s.channelNoSignal) {
      // Re-open live through the resolver so Titan licenses and mpv-only channels are handled;
      // replaying PlayerController's last URL directly fails with a playback error.
      viewModelScope.launch {
        val channel = uiState.value.channels.firstOrNull { it.id == s.playingChannelId } ?: return@launch
        val fullUrl = fullUrlFor(channel)
        resetChannelAttempt()
        channelRecoveryHandling = false
        channelRecoveryExhausted = false
        beginChannelAttempt(channel.id, 1)
        if (!startLivePlayback(channel, fullUrl)) triggerChannelRecovery(channel)
      }
    } else {
      playerController.switchEngine(engine, prefsRepo.current)
    }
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
      RemoteAction.STOP_PLAYBACK -> { stopChannelRecovery(); playerController.stop(); true }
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
    val epgChannels: List<TvgChannelEntity> = emptyList(),
  )

  private data class ActivityBundle(
    val recordings: List<RecordingEntity>,
    val reminders: List<ReminderEntity>,
    val history: List<HistoryProgramEntity>,
    val queries: List<SearchQueryEntity>,
  )
}
