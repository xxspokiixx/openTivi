package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repo.ImdbSimilar
import com.example.data.repo.SimilarTitle
import com.example.strorrent.AddonManager
import com.example.strorrent.PlaybackIssue
import com.example.strorrent.PrefsHealthRecordStore
import com.example.strorrent.ResolveOutcome
import com.example.strorrent.StreamClassifier
import com.example.strorrent.StreamFilter
import com.example.strorrent.StreamResolverRegistry
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import com.example.strorrent.StrorrentPlaybackPlanner
import com.example.strorrent.StrorrentPrefs
import com.example.strorrent.TorBoxLogin
import com.example.strorrent.TorrentStreamBridge
import com.example.strorrent.WatchProgressCodec
import com.example.strorrent.formatSize
import com.example.ui.StrorrentDialogState
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.TvSelectableRow
import com.example.ui.theme.FocusableTvBox
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.rememberCatalogColumns
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.trackTextInput

private data class StrorrentCatalog(val title: String, val all: List<StremioMeta>)

private fun formatClockMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val h = totalSec / 3600
  val m = (totalSec % 3600) / 60
  val s = totalSec % 60
  return if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(java.util.Locale.US, "%02d:%02d", m, s)
}

@Composable
private fun playbackIssueText(issue: PlaybackIssue): String = when (issue) {
  is PlaybackIssue.Http -> stringResource(R.string.strorrent_issue_http, issue.code)
  is PlaybackIssue.Engine -> stringResource(
    R.string.strorrent_issue_engine,
    issue.engine.takeIf { it.isNotBlank() } ?: "player",
  )
  is PlaybackIssue.ResolveTimeout -> stringResource(R.string.strorrent_issue_timeout, issue.seconds)
  is PlaybackIssue.Unsupported -> stringResource(R.string.strorrent_issue_unsupported, issue.source)
  is PlaybackIssue.Network -> stringResource(
    R.string.strorrent_issue_network,
    issue.reason.takeIf { it.isNotBlank() } ?: "unknown",
  )
  is PlaybackIssue.Unknown -> stringResource(
    R.string.strorrent_issue_unknown,
    issue.reason.takeIf { it.isNotBlank() } ?: "unknown",
  )
}

@Composable
fun StrorrentScreen(
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val d by viewModel.strorrentDialog.collectAsStateWithLifecycle()
  val torrentProgress by TorrentStreamBridge.progress.collectAsStateWithLifecycle()
  val prefs = remember(context) { StrorrentPrefs(context) }
  val addonManager = remember(context) { AddonManager(context) }
  val healthStore = remember(context) { PrefsHealthRecordStore(context) }
  fun updateD(transform: (StrorrentDialogState) -> StrorrentDialogState) {
    viewModel.updateStrorrentDialog(transform)
  }
  var query by rememberSaveable { mutableStateOf("") }
  var type by rememberSaveable { mutableStateOf("movie") }
  var selectedSeason by remember { mutableIntStateOf(1) }
  var loading by remember { mutableStateOf(false) }
  var isResolving by remember { mutableStateOf(false) }
  var showOptions by remember { mutableStateOf(false) }
  var showAddons by remember { mutableStateOf(false) }
  var addons by remember { mutableStateOf(addonManager.load()) }
  var prefsRevision by remember { mutableIntStateOf(0) }
  var searchHistory by remember { mutableStateOf(prefs.searchHistory()) }
  var filter by remember { mutableStateOf(prefs.streamFilter()) }
  // Health probing is optional: it no longer hides links, and blocking the list on 4s probes
  // slows down addons with many direct URLs.
  var applyHealthCheck by remember { mutableStateOf(false) }
  var resolveJob by remember { mutableStateOf<Job?>(null) }
  var progressTick by remember { mutableIntStateOf(0) }

  val deviceLowRam = remember(context) {
    val mgr = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
    val info = android.app.ActivityManager.MemoryInfo().also { mgr?.getMemoryInfo(it) }
    mgr?.isLowRamDevice == true || info.totalMem < 2L * 1024 * 1024 * 1024
  }
  // Re-read prefs touched by the options dialog.
  val debridKey = remember(prefsRevision) { prefs.realdebridKey }
  val torboxKey = remember(prefsRevision) { prefs.torboxKey }

  val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!text.isNullOrBlank()) {
        query = text
        prefs.addSearchQuery(text)
        searchHistory = prefs.searchHistory()
      }
    }
  }

  val firstStreamFocus = remember { FocusRequester() }
  var results by remember { mutableStateOf<List<StremioMeta>>(emptyList()) }
  var catalogs by remember { mutableStateOf<List<StrorrentCatalog>>(emptyList()) }
  var catalogLoading by remember { mutableStateOf(true) }
  var expanded by remember { mutableStateOf<StrorrentCatalog?>(null) }
  var expandedQuery by remember { mutableStateOf("") }
  var expandedLimit by remember { mutableIntStateOf(60) }

  LaunchedEffect(Unit) {
    withContext(Dispatchers.IO) {
      StremioClient.init(context.applicationContext)
      StremioClient.warmUp(context.applicationContext)
    }
    TorBoxLogin.resume(context)
  }

  LaunchedEffect(type, addons) {
    catalogLoading = true
    catalogs = emptyList()
    // Show the cached catalogs immediately; refresh in the background.
    val cached = withContext(Dispatchers.IO) { StremioClient.readCache(context, type) }
    if (!cached.isNullOrEmpty()) catalogs = cached.map { StrorrentCatalog(it.first, it.second) }
    val fresh = runCatching { StremioClient.fetchCatalogs(type) }.getOrElse {
      android.util.Log.e("StrorrentScreen", "catalog refresh failed", it)
      cached ?: emptyList()
    }
    val addonCatalogs = runCatching { StremioClient.fetchAddonCatalogs(addons, type) }.getOrDefault(emptyList())
    catalogs = addonCatalogs.map { StrorrentCatalog(it.first, it.second) } +
      fresh.map { StrorrentCatalog(it.first, it.second) }
    withContext(Dispatchers.IO) { StremioClient.writeCache(context, type, fresh) }
    catalogLoading = false
  }

  LaunchedEffect(query, type) {
    results = if (query.isBlank()) {
      emptyList()
    } else {
      runCatching { withContext(Dispatchers.IO) { StremioClient.search(query, type) } }
        .getOrElse { err ->
          android.util.Log.e("StrorrentScreen", "search failed", err)
          updateD { it.copy(status = "Search failed: ${err.message ?: err::class.simpleName}") }
          emptyList()
        }
    }
  }

  LaunchedEffect(d.meta?.imdbId) {
    val current = d.meta
    val episodes = if (current?.type == "series") {
      runCatching { withContext(Dispatchers.IO) { StremioClient.episodes(current.imdbId) } }
        .getOrElse { err ->
          android.util.Log.e("StrorrentScreen", "episode lookup failed", err)
          updateD { it.copy(status = "Episode lookup failed: ${err.message ?: err::class.simpleName}") }
          emptyList()
        }
    } else emptyList()
    selectedSeason = episodes.firstOrNull()?.season ?: 1
    updateD { it.copy(seriesEpisodes = episodes) }
    if (current != null) {
      val enriched = runCatching { StremioClient.details(current) }.getOrDefault(current)
      if (enriched != current) updateD { it.copy(meta = enriched) }
    }
  }

  LaunchedEffect(d.meta?.imdbId, d.season, d.episode, debridKey, torboxKey, d.episodesMode, addons) {
    val current = d.meta ?: return@LaunchedEffect
    if (d.episodesMode) return@LaunchedEffect
    loading = true
    updateD { it.copy(status = "", streams = emptyList()) }
    val lowRam = prefs.isLowRam(deviceLowRam)
    val found = runCatching {
      withContext(Dispatchers.IO) {
        StremioClient.streams(
          meta = current,
          season = d.season,
          episode = d.episode,
          debridKey = debridKey,
          torboxKey = torboxKey,
          lowRam = lowRam,
          addons = addons,
          checkHealth = applyHealthCheck,
          healthStore = healthStore,
        )
      }
    }.getOrElse { err ->
      android.util.Log.e("StrorrentScreen", "stream lookup failed", err)
      updateD { it.copy(status = "Could not load streams: ${err.message ?: err::class.simpleName}") }
      emptyList()
    }
    updateD {
      it.copy(
        streams = found,
        status = if (found.isEmpty()) "No streams in Spanish/English for this selection" else "",
      )
    }
    loading = false
  }

  LaunchedEffect(d.streams, addons) {
    if (d.streams.isNotEmpty() && d.streams.none { it.addon.id == d.activeTab.id }) {
      updateD { it.copy(activeTab = d.streams.first().addon) }
    }
  }

  val enabledAddons = addons.filter { it.enabled && it.supports(StremioAddon.RES_STREAM) }
  val visibleStreams = remember(d.streams, d.activeTab, filter) {
    d.streams.filter { it.addon.id == d.activeTab.id && StreamClassifier.matches(it, filter) }
  }
  val keyedStreams = remember(visibleStreams) {
    val counts = HashMap<String, Int>()
    visibleStreams.map { s ->
      val base = s.stableKey
      val n = counts[base] ?: 0
      counts[base] = n + 1
      "$base#$n"
    }
  }
  val streamFocusKey = "${d.meta?.imdbId}_${d.selectedEpisode?.id}_${d.episodesMode}"
  var lastStreamFocusKey by remember { mutableStateOf("") }
  LaunchedEffect(streamFocusKey, d.playbackIssue == null) {
    if (!d.episodesMode && d.playbackIssue == null && visibleStreams.isNotEmpty() && lastStreamFocusKey != streamFocusKey) {
      lastStreamFocusKey = streamFocusKey
      runCatching { firstStreamFocus.requestFocus() }
    }
  }

  // Returning from fullscreen (normal exit or Strorrent error handling): close the pending state.
  LaunchedEffect(uiState.session.isVodFullscreen) {
    if (!uiState.session.isVodFullscreen) {
      progressTick++
      if (d.playbackOpen) updateD { it.copy(playbackOpen = false) }
    }
  }

  fun openMeta(item: StremioMeta) {
    updateD {
      it.copy(
        meta = item,
        episodesMode = item.type == "series",
        selectedEpisode = null,
        status = "",
        playbackOpen = false,
        playbackIssue = null,
        failedStream = null,
        streams = emptyList(),
        seriesEpisodes = emptyList(),
      )
    }
  }

  fun stepBack() {
    val current = d.meta ?: return
    if (d.playbackOpen || uiState.session.isVodFullscreen) return
    if (!d.episodesMode && current.type == "series") {
      updateD { it.copy(episodesMode = true, status = "", playbackIssue = null, failedStream = null) }
    } else {
      updateD { it.copy(meta = null, playbackIssue = null, failedStream = null) }
    }
  }

  fun playStream(stream: StremioStream) {
    val current = d.meta ?: return
    val episodes = d.seriesEpisodes
    val season = d.season
    val episode = d.episode
    val key = debridKey
    val tbKey = torboxKey
    updateD { it.copy(playbackOpen = true, playbackIssue = null, failedStream = null, status = "") }
    resolveJob?.cancel()
    resolveJob = scope.launch {
      isResolving = true
      val outcome = try {
        StreamResolverRegistry.resolve(context, stream)
      } catch (c: kotlinx.coroutines.CancellationException) {
        throw c
      } catch (t: Throwable) {
        android.util.Log.e("StrorrentScreen", "resolve failed", t)
        ResolveOutcome.Failed(PlaybackIssue.Network(t.message ?: ""))
      } finally {
        isResolving = false
      }
      when (outcome) {
        is ResolveOutcome.Ready -> {
          val epIndex = episodes.indexOfFirst { it.season == season && it.number == episode }
          viewModel.playStrorrentStream(outcome.url, current, episodes, epIndex, key, tbKey, stream)
        }
        is ResolveOutcome.Failed -> updateD {
          it.copy(playbackOpen = false, playbackIssue = outcome.issue, failedStream = stream)
        }
      }
    }
  }

  fun cycleEngineAndRetry(stream: StremioStream?) {
    prefs.enginePreference = StrorrentPlaybackPlanner.nextEnginePreference(prefs.enginePreference)
    prefsRevision++
    updateD { it.copy(playbackIssue = null, failedStream = null) }
    stream?.let { playStream(it) }
  }

  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    if (isResolving) {
      Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
          val etaText = if (torrentProgress.etaSec >= 0L) " • ETA ${formatClockMs(torrentProgress.etaSec * 1000L)}" else ""
          Text(
            "${stringResource(R.string.starting_torrent)} ${torrentProgress.percent}% • " +
              "${torrentProgress.doneBytes / (1024 * 1024)} MB • " +
              "${torrentProgress.speedBps / 1024} KB/s • ${torrentProgress.peers} peers$etaText",
            color = palette.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
              .weight(1f)
              .semantics { liveRegion = LiveRegionMode.Polite },
          )
          TextButton(onClick = {
            resolveJob?.cancel()
            resolveJob = null
            isResolving = false
            TorrentStreamBridge.stop()
            updateD { it.copy(playbackOpen = false, status = context.getString(R.string.strorrent_download_cancelled)) }
          }) { Text(stringResource(R.string.cancel), color = palette.accentLight) }
        }
        LinearProgressIndicator(
          progress = { torrentProgress.percent / 100f },
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          color = palette.accent,
        )
      }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Text(
        stringResource(R.string.nav_strorrent),
        style = MaterialTheme.typography.headlineSmall,
        color = palette.textPrimary,
        modifier = Modifier.weight(1f),
      )
      FocusableTvBox(
        onClick = { showAddons = true },
        tag = "strorrent_addons_button",
        description = stringResource(R.string.strorrent_addons),
        modifier = Modifier.padding(horizontal = 8.dp),
      ) {
        Text(stringResource(R.string.strorrent_addons), color = palette.textPrimary, modifier = Modifier.padding(8.dp))
      }
      FocusableTvBox(
        onClick = { showOptions = true },
        tag = "strorrent_options_button",
        description = stringResource(R.string.strorrent_settings),
        modifier = Modifier.padding(horizontal = 8.dp),
      ) {
        Text(stringResource(R.string.strorrent_settings), color = palette.textPrimary, modifier = Modifier.padding(8.dp))
      }
    }
    Spacer(Modifier.height(8.dp))
    val showing = expanded
    if (showing != null) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        FocusableTvBox(
          onClick = { expanded = null; expandedQuery = ""; expandedLimit = 60 },
          tag = "strorrent_expanded_back",
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) { Text("←", color = palette.textPrimary) }
        Spacer(Modifier.width(12.dp))
        Text(
          "${showing.title} (${showing.all.size})",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
        )
      }
      Spacer(Modifier.height(8.dp))
      val expandedFiltered = remember(showing, expandedQuery) {
        val q = expandedQuery.trim()
        if (q.isEmpty()) showing.all
        else showing.all.filter {
          it.name.contains(q, ignoreCase = true) || it.year.contains(q, ignoreCase = true)
        }
      }
      TextField(
        value = expandedQuery,
        onValueChange = { expandedQuery = it; expandedLimit = 60 },
        singleLine = true,
        placeholder = { Text(stringResource(R.string.strorrent_filter_catalog)) },
        modifier = Modifier.fillMaxWidth().testTag("strorrent_expanded_filter").trackTextInput(),
      )
      Spacer(Modifier.height(8.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(rememberCatalogColumns()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(expandedFiltered.take(expandedLimit), key = { "${showing.title}_${it.imdbId}" }) { entry ->
          StremioCard(entry, onClick = { openMeta(entry) })
        }
        if (expandedFiltered.size > expandedLimit) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            FocusableTvBox(
              onClick = { expandedLimit += 60 },
              tag = "strorrent_expanded_more",
              modifier = Modifier.padding(8.dp),
            ) {
              Text(
                stringResource(R.string.strorrent_show_more, expandedFiltered.size - expandedLimit),
                color = palette.accentLight,
              )
            }
          }
        }
      }
    } else {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = { Text(stringResource(R.string.search_in_this_section)) },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = {
            if (query.isNotBlank()) {
              prefs.addSearchQuery(query)
              searchHistory = prefs.searchHistory()
            }
          }),
          modifier = Modifier.weight(1f).testTag("strorrent_search").trackTextInput(),
        )
        FocusableTvBox(
          onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
              putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
              putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.strorrent_voice_prompt))
            }
            runCatching { voiceLauncher.launch(intent) }
          },
          tag = "strorrent_voice_button",
          description = stringResource(R.string.strorrent_voice_search),
          modifier = Modifier.padding(4.dp),
        ) {
          Text("🎤", color = palette.textPrimary, modifier = Modifier.padding(8.dp))
        }
      }
      if (query.isBlank() && searchHistory.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            stringResource(R.string.strorrent_search_history),
            color = palette.textSecondary,
            style = MaterialTheme.typography.labelMedium,
          )
          searchHistory.forEach { term ->
            FocusableTvChip(
              selected = false,
              label = term,
              tag = "strorrent_history_$term",
              onClick = { query = term },
            )
          }
          FocusableTvChip(
            selected = false,
            label = stringResource(R.string.strorrent_clear_history),
            tag = "strorrent_history_clear",
            onClick = {
              prefs.clearSearchHistory()
              searchHistory = emptyList()
            },
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("movie" to stringResource(R.string.strorrent_movies), "series" to stringResource(R.string.strorrent_series))
          .forEach { (value, label) ->
            FocusableTvChip(
              selected = type == value,
              label = label,
              tag = "strorrent_type_$value",
              onClick = { type = value; updateD { it.copy(meta = null) }; expanded = null },
            )
          }
      }
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(rememberCatalogColumns()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (query.isBlank() && catalogs.isEmpty() && catalogLoading) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              repeat(5) {
                Box(
                  modifier = Modifier
                    .width(140.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.panelBg),
                )
              }
            }
          }
        } else if (query.isBlank()) {
          catalogs.forEach { catalog ->
            item(span = { GridItemSpan(maxLineSpan) }) {
              Column {
                Text(catalog.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(catalog.all.take(15), key = { "${catalog.title}_${it.imdbId}" }) { entry ->
                    StremioCard(entry, onClick = { openMeta(entry) }, modifier = Modifier.width(180.dp))
                  }
                  item {
                    FocusableTvBox(
                      onClick = {
                        expanded = catalog
                        expandedQuery = ""
                        expandedLimit = 60
                      },
                      modifier = Modifier
                        .width(120.dp)
                        .height(230.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.panelBg),
                    ) {
                      Text(
                        stringResource(R.string.strorrent_show_all, catalog.all.size),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(6.dp),
                      )
                    }
                  }
                }
                Spacer(Modifier.height(12.dp))
              }
            }
          }
        } else {
          items(results, key = { it.imdbId }) { item ->
            StremioCard(item, onClick = { openMeta(item) })
          }
        }
      }
    }
  }

  if (showOptions) {
    StrorrentOptionsDialog(
      prefs = prefs,
      globalPrefs = uiState.prefs,
      viewModel = viewModel,
      onDismiss = {
        showOptions = false
        prefsRevision++
        searchHistory = prefs.searchHistory()
      },
    )
  }
  if (showAddons) {
    StrorrentAddonsDialog(
      onDismiss = {
        showAddons = false
        addons = addonManager.load()
        prefsRevision++
      },
      onChanged = {
        addons = addonManager.load()
        prefsRevision++
      },
    )
  }

  val watchProgress = remember(d.seriesEpisodes, progressTick) { prefs.watchProgressMap() }
  d.meta?.let { current ->
    var imdbSimilar by remember(current.imdbId) { mutableStateOf<List<SimilarTitle>>(emptyList()) }
    LaunchedEffect(current.imdbId, current.type) {
      imdbSimilar = if (current.imdbId.startsWith("tt")) ImdbSimilar.byImdbId(current.imdbId) else emptyList()
    }
    val similar = remember(current.imdbId, current.type, catalogs, results, imdbSimilar) {
      similarStremio(current, catalogs.map { it.all }, results, imdbSimilar)
    }
    Dialog(
      onDismissRequest = { stepBack() },
      properties = DialogProperties(
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
      ),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.panelBg,
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .fillMaxHeight(0.92f)
          .widthIn(max = 760.dp),
      ) {
        Column(modifier = Modifier.fillMaxHeight().padding(20.dp)) {
          Text(
            if (!d.episodesMode && current.type == "series") {
              val epLabel = d.selectedEpisode?.let { "S${it.season}E${it.number}" } ?: "S${d.season}E${d.episode}"
              "${current.name} $epLabel"
            } else current.name,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
          )
          Spacer(Modifier.height(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            if (d.episodesMode) {
              val image = current.backdrop.ifBlank { current.poster }
              if (image.isNotBlank()) {
                AsyncImage(
                  model = image,
                  contentDescription = current.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.height(6.dp))
              }
              Text(
                "${current.year} - ${current.type.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
              )
              if (current.plot.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                  current.plot,
                  style = MaterialTheme.typography.bodySmall,
                  color = palette.textPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (similar.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                StrorrentSimilarRow(similar) { openMeta(it) }
              }
              Spacer(Modifier.height(8.dp))
              val seasons = d.seriesEpisodes.map { it.season }.distinct().sorted()
              if (seasons.size > 1) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  seasons.forEach { s ->
                    FocusableTvChip(
                      selected = s == selectedSeason,
                      label = "S$s",
                      tag = "strorrent_season_$s",
                      onClick = { selectedSeason = s },
                    )
                  }
                }
                Spacer(Modifier.height(6.dp))
              }
              val episodes = d.seriesEpisodes.filter { it.season == selectedSeason }
              val firstEpisodeFocus = remember(selectedSeason) { FocusRequester() }
              LaunchedEffect(selectedSeason, episodes.firstOrNull()?.id) {
                if (episodes.isNotEmpty()) {
                  delay(120)
                  runCatching { firstEpisodeFocus.requestFocus() }
                }
              }
              LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
              ) {
                itemsIndexed(episodes, key = { _, ep -> ep.id }) { index, ep ->
                  val entry = watchProgress[com.example.ui.strorrentVideoId(current, ep.season, ep.number)]
                  val subtitle = when {
                    entry == null || entry.positionMs <= 0L -> null
                    entry.finished -> stringResource(R.string.strorrent_watched)
                    entry.durationMs > 0L ->
                      "${formatClockMs(entry.positionMs)} / ${formatClockMs(entry.durationMs)}"
                    else -> formatClockMs(entry.positionMs)
                  }
                  TvSelectableRow(
                    title = "E${ep.number} — ${ep.title}",
                    subtitle = subtitle,
                    tag = "strorrent_ep_${ep.id}",
                    modifier = if (index == 0) Modifier.focusRequester(firstEpisodeFocus) else Modifier,
                    onClick = {
                      updateD {
                        it.copy(
                          season = ep.season,
                          episode = ep.number,
                          selectedEpisode = ep,
                          episodesMode = false,
                          streams = emptyList(),
                          status = "",
                          playbackIssue = null,
                          failedStream = null,
                        )
                      }
                    },
                  )
                }
              }
            } else {
              val plot = d.selectedEpisode?.description?.takeIf { it.isNotBlank() } ?: current.plot
              if (plot.isNotBlank()) {
                Text(
                  plot,
                  style = MaterialTheme.typography.bodySmall,
                  color = palette.textSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
              }
              if (similar.isNotEmpty()) {
                StrorrentSimilarRow(similar) { openMeta(it) }
                Spacer(Modifier.height(8.dp))
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (loading) Text(stringResource(R.string.strorrent_loading_streams), color = palette.textSecondary)
                if (d.status.isNotBlank()) Text(d.status, color = MaterialTheme.colorScheme.error)
              }
              d.playbackIssue?.let { issue ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .background(palette.panelHeaderBg, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                ) {
                  Text(
                    playbackIssueText(issue),
                    color = palette.danger,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                  )
                  Spacer(Modifier.height(6.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FocusableTvBox(
                      onClick = { d.failedStream?.let { playStream(it) } },
                      tag = "strorrent_issue_retry",
                    ) { Text(stringResource(R.string.strorrent_retry), color = palette.accentLight, modifier = Modifier.padding(6.dp)) }
                    FocusableTvBox(
                      onClick = { updateD { it.copy(playbackIssue = null, failedStream = null) } },
                      tag = "strorrent_issue_another",
                    ) { Text(stringResource(R.string.strorrent_another_stream), color = palette.textPrimary, modifier = Modifier.padding(6.dp)) }
                    FocusableTvBox(
                      onClick = { cycleEngineAndRetry(d.failedStream) },
                      tag = "strorrent_issue_change_engine",
                    ) { Text(stringResource(R.string.strorrent_change_engine), color = palette.textPrimary, modifier = Modifier.padding(6.dp)) }
                  }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                enabledAddons.forEach { addon ->
                  val count = d.streams.count { it.addon.id == addon.id }
                  FocusableTvChip(
                    selected = d.activeTab.id == addon.id,
                    label = "${addon.label} ($count)",
                    tag = "strorrent_addon_${addon.id}",
                    onClick = { updateD { it.copy(activeTab = addon) } },
                  )
                }
              }
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val qualityOptions = listOf("" to stringResource(R.string.strorrent_all), "2160p" to "4K", "1080p" to "1080p", "720p" to "720p", "480p" to "480p")
                qualityOptions.forEach { (value, label) ->
                  FocusableTvChip(
                    selected = filter.quality == value,
                    label = label,
                    tag = "strorrent_filter_quality_${value.ifBlank { "all" }}",
                    onClick = {
                      filter = filter.copy(quality = value)
                      prefs.filterQuality = value
                    },
                  )
                }
                listOf("" to stringResource(R.string.strorrent_all), "es" to "ES", "en" to "EN").forEach { (value, label) ->
                  FocusableTvChip(
                    selected = filter.language == value,
                    label = label,
                    tag = "strorrent_filter_language_${value.ifBlank { "all" }}",
                    onClick = {
                      filter = filter.copy(language = value)
                      prefs.filterLanguage = value
                    },
                  )
                }
                FocusableTvChip(
                  selected = filter.directOnly,
                  label = stringResource(R.string.strorrent_direct_only),
                  tag = "strorrent_filter_direct",
                  onClick = {
                    filter = filter.copy(directOnly = !filter.directOnly)
                    prefs.filterDirectOnly = filter.directOnly
                  },
                )
              }
              Spacer(Modifier.height(8.dp))
              if (!loading && visibleStreams.isEmpty()) {
                Text(
                  if (d.activeTab.needsDebridKey && debridKey.isBlank() && torboxKey.isBlank())
                    stringResource(R.string.strorrent_add_rd_key)
                  else stringResource(R.string.strorrent_no_streams, d.activeTab.label),
                  color = palette.textSecondary,
                )
              }
              LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                itemsIndexed(
                  visibleStreams,
                  key = { idx, _ -> keyedStreams.getOrElse(idx) { "strorrent_stream_$idx" } },
                ) { idx, stream ->
                  val healthBadge = stream.health?.takeIf { it.ok }?.let { "⚡${it.latencyMs}ms" }
                  val size = formatSize(stream.sizeBytes)
                  val lang = stream.languageTag.uppercase()
                  val badges = buildList {
                    if (stream.url != null) add(stringResource(R.string.strorrent_badge_direct))
                    if (StreamClassifier.isSeasonPack(stream)) add(stringResource(R.string.strorrent_badge_pack))
                    if (!lang.isNullOrBlank()) add(lang)
                    if (!size.isNullOrBlank()) add(size)
                    if (healthBadge != null) add(healthBadge)
                  }
                  TvSelectableRow(
                    title = "${stream.addon.label}: ${stream.name}",
                    subtitle = (badges.joinToString(" • ") + " " + stream.title).take(140),
                    modifier = if (idx == 0) Modifier.focusRequester(firstStreamFocus) else Modifier,
                    tag = "strorrent_stream_${stream.addon.id}_$idx",
                    onClick = { playStream(stream) },
                  )
                }
              }
            }
          }
          Spacer(Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!d.episodesMode) {
              TextButton(onClick = { stepBack() }) { Text(stringResource(R.string.back)) }
            }
            TextButton(onClick = {
              updateD { it.copy(playbackOpen = false, meta = null, playbackIssue = null, failedStream = null) }
            }) { Text(stringResource(R.string.close)) }
          }
        }
      }
    }
  }
}

@Composable
private fun StrorrentSimilarRow(items: List<StremioMeta>, onSelect: (StremioMeta) -> Unit) {
  val palette = LocalTvPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(stringResource(R.string.more_like_this), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
      items(items, key = { it.imdbId }) { meta ->
        var focused by remember { mutableStateOf(false) }
        Row(
          modifier = Modifier
            .width(150.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) palette.focusHighlight else palette.panelHeaderBg)
            .tvDpadActivate(focused) { onSelect(meta) }
            .tvFocusRing(focused, 8.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onSelect(meta) }
            .padding(4.dp)
            .testTag("strorrent_similar_${meta.imdbId}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AsyncImage(
            model = meta.poster,
            contentDescription = meta.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(30.dp).height(36.dp).clip(RoundedCornerShape(4.dp)),
          )
          Text(
            meta.name,
            color = if (focused) palette.selectedItemText else palette.textPrimary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun StremioCard(item: StremioMeta, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(if (focused) palette.focusHighlight else palette.panelBg)
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .padding(8.dp)
      .semantics {
        role = Role.Button
        contentDescription = "${item.name} (${item.year})"
      },
  ) {
    if (item.poster.isNotBlank()) {
      AsyncImage(
        model = item.poster,
        contentDescription = item.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(6.dp)),
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      item.name,
      color = if (focused) palette.selectedItemText else palette.textPrimary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      item.year,
      color = if (focused) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary,
      style = MaterialTheme.typography.bodySmall,
    )
  }
}
