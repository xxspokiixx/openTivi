package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioEpisode
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import com.example.strorrent.TorrentStreamBridge
import com.example.ui.StrorrentDialogState
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.TvSelectableRow
import com.example.ui.theme.FocusableTvBox
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.rememberCatalogColumns
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class StrorrentCatalog(val title: String, val all: List<StremioMeta>)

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
  fun updateD(transform: (StrorrentDialogState) -> StrorrentDialogState) {
    viewModel.updateStrorrentDialog(transform)
  }
  var query by rememberSaveable { mutableStateOf("") }
  var type by rememberSaveable { mutableStateOf("movie") }
  var selectedSeason by remember { mutableIntStateOf(1) }
  var lastDialogTransitionMs by remember { mutableStateOf(0L) }
  var loading by remember { mutableStateOf(false) }
  var isResolving by remember { mutableStateOf(false) }
  val lowRam = remember(context) {
    val mgr = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
    val info = android.app.ActivityManager.MemoryInfo().also { mgr?.getMemoryInfo(it) }
    mgr?.isLowRamDevice == true || info.totalMem < 2L * 1024 * 1024 * 1024
  }
  val debridPrefs = remember {
    context.getSharedPreferences("strorrent", android.content.Context.MODE_PRIVATE)
  }
  // Re-read on every recomposition so a key entered in Settings takes effect immediately.
  val debridKey = debridPrefs.getString("realdebrid_key", "").orEmpty()
  val firstStreamFocus = remember { FocusRequester() }

  var results by remember { mutableStateOf<List<StremioMeta>>(emptyList()) }
  var catalogs by remember { mutableStateOf<List<StrorrentCatalog>>(emptyList()) }
  var catalogLoading by remember { mutableStateOf(true) }
  var expanded by remember { mutableStateOf<StrorrentCatalog?>(null) }
  LaunchedEffect(type) {
    catalogLoading = true
    catalogs = emptyList()
    // Show the cached catalogs immediately; refresh in the background.
    val cached = withContext(Dispatchers.IO) { StremioClient.readCache(context, type) }
    if (!cached.isNullOrEmpty()) catalogs = cached.map { StrorrentCatalog(it.first, it.second) }
    val fresh = runCatching { StremioClient.fetchCatalogs(type) }.getOrElse {
      Log.e("StrorrentScreen", "catalog refresh failed", it)
      cached ?: emptyList()
    }
    catalogs = fresh.map { StrorrentCatalog(it.first, it.second) }
    withContext(Dispatchers.IO) { StremioClient.writeCache(context, type, fresh) }
    catalogLoading = false
  }
  LaunchedEffect(query, type) {
    results = if (query.isBlank()) {
      emptyList()
    } else {
      runCatching { withContext(Dispatchers.IO) { StremioClient.search(query, type) } }
        .getOrElse { err ->
          Log.e("StrorrentScreen", "search failed", err)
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
          Log.e("StrorrentScreen", "episode lookup failed", err)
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

  LaunchedEffect(d.meta?.imdbId, d.season, d.episode, debridKey, d.episodesMode) {
    val current = d.meta ?: return@LaunchedEffect
    if (d.episodesMode) return@LaunchedEffect
    loading = true
    updateD { it.copy(status = "", streams = emptyList()) }
    val found = runCatching {
      withContext(Dispatchers.IO) { StremioClient.streams(current, d.season, d.episode, debridKey, lowRam) }
    }.getOrElse { err ->
      Log.e("StrorrentScreen", "stream lookup failed", err)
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

  LaunchedEffect(d.streams) {
    if (d.streams.isNotEmpty() && d.streams.none { it.addon == d.activeTab }) {
      updateD { it.copy(activeTab = d.streams.first().addon) }
    }
  }

  val visibleStreams = d.streams.filter { it.addon == d.activeTab }.take(60)
  val streamFocusKey = "${d.meta?.imdbId}_${d.selectedEpisode?.id}_${d.episodesMode}"
  var lastStreamFocusKey by remember { mutableStateOf("") }
  LaunchedEffect(streamFocusKey, visibleStreams.isNotEmpty()) {
    if (!d.episodesMode && visibleStreams.isNotEmpty() && lastStreamFocusKey != streamFocusKey) {
      lastStreamFocusKey = streamFocusKey
      runCatching { firstStreamFocus.requestFocus() }
    }
  }

  // Runs on entering fullscreen and again on return; handles playback errors and BACK.
  LaunchedEffect(uiState.session.isVodFullscreen, uiState.playback.errorMessage) {
    if (!d.playbackOpen) return@LaunchedEffect
    if (uiState.playback.errorMessage?.isNotBlank() == true) {
      viewModel.exitVodPlayback()
      updateD { it.copy(playbackOpen = false) }
      lastDialogTransitionMs = System.currentTimeMillis()
    } else if (!uiState.session.isVodFullscreen) {
      updateD { it.copy(playbackOpen = false) }
      lastDialogTransitionMs = System.currentTimeMillis()
    }
  }

  fun openMeta(item: StremioMeta) {
    lastDialogTransitionMs = System.currentTimeMillis()
    updateD {
      it.copy(
        meta = item,
        episodesMode = item.type == "series",
        selectedEpisode = null,
        status = "",
        playbackOpen = false,
        streams = emptyList(),
        seriesEpisodes = emptyList(),
      )
    }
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
          Text(
            "${stringResource(R.string.starting_torrent)} ${torrentProgress.percent}% • " +
              "${torrentProgress.doneBytes / (1024 * 1024)} MB • " +
              "${torrentProgress.speedBps / 1024} KB/s • ${torrentProgress.peers} peers",
            color = palette.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
              .weight(1f)
              .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
          )
          TextButton(onClick = {
            scope.launch {
              TorrentStreamBridge.stop()
              isResolving = false
              updateD { it.copy(playbackOpen = false, status = "Download cancelled") }
            }
          }) { Text(stringResource(R.string.cancel), color = palette.accentLight) }
        }
        androidx.compose.material3.LinearProgressIndicator(
          progress = { torrentProgress.percent / 100f },
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          color = palette.accent,
        )
      }
    }
    Text("Strorrent", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
    Spacer(Modifier.height(12.dp))
    val showing = expanded
    if (showing != null) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        FocusableTvBox(onClick = { expanded = null }, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
          Text("←", color = palette.textPrimary)
        }
        Spacer(Modifier.width(12.dp))
        Text(
          "${showing.title} (${showing.all.size})",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
        )
      }
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(rememberCatalogColumns()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(showing.all, key = { "${showing.title}_${it.imdbId}" }) { entry ->
          StremioCard(entry, onClick = { openMeta(entry) })
        }
      }
    } else {
      TextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_in_this_section)) },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
          imeAction = androidx.compose.ui.text.input.ImeAction.Search,
        ),
        modifier = Modifier.fillMaxWidth().testTag("strorrent_search"),
      )
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("movie" to "Movies", "series" to "Series").forEach { (value, label) ->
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
                      onClick = { expanded = catalog },
                      modifier = Modifier
                        .width(120.dp)
                        .height(230.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.panelBg),
                    ) {
                      Text("Ver todos (${catalog.all.size})", color = palette.textPrimary)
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

  d.meta?.let { current ->
    // Ignore focus-loss dismissals right after switching panels; otherwise BACK steps up one level.
    Dialog(onDismissRequest = {
      if (d.playbackOpen || uiState.session.isVodFullscreen) return@Dialog
      if (System.currentTimeMillis() - lastDialogTransitionMs < 500L) return@Dialog
      if (!d.episodesMode && current.type == "series") {
        lastDialogTransitionMs = System.currentTimeMillis()
        updateD { it.copy(episodesMode = true, status = "") }
      } else {
        updateD { it.copy(meta = null) }
      }
    }) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.panelBg,
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .fillMaxHeight(0.86f)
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
          Column {
          if (d.episodesMode) {
            val image = current.backdrop.ifBlank { current.poster }
            if (image.isNotBlank()) {
              AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(8.dp)),
              )
              Spacer(Modifier.height(8.dp))
            }
            Text("${current.year} - ${current.type.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            if (current.plot.isNotBlank()) {
              Spacer(Modifier.height(6.dp))
              Text(current.plot, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, maxLines = 6, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            val seasons = d.seriesEpisodes.map { it.season }.distinct().sorted()
            if (seasons.size > 1) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                seasons.forEach { s ->
                  FocusableTvChip(
                    selected = s == selectedSeason,
                    label = "T$s",
                    tag = "strorrent_season_$s",
                    onClick = { selectedSeason = s },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
            }
            val episodes = d.seriesEpisodes.filter { it.season == selectedSeason }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
              items(episodes, key = { it.id }) { ep ->
                TvSelectableRow(
                  title = "E${ep.number} — ${ep.title}",
                  tag = "strorrent_ep_${ep.id}",
                  onClick = {
                    lastDialogTransitionMs = System.currentTimeMillis()
                    updateD {
                      it.copy(
                        season = ep.season,
                        episode = ep.number,
                        selectedEpisode = ep,
                        episodesMode = false,
                        streams = emptyList(),
                        status = "",
                      )
                    }
                  },
                )
              }
            }
          } else {
            if (current.plot.isNotBlank() || d.selectedEpisode?.description?.isNotBlank() == true) {
              Text(
                d.selectedEpisode?.description?.takeIf { it.isNotBlank() } ?: current.plot,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(8.dp))
            }
            if (loading) Text("Loading streams...", color = palette.textSecondary)
            if (d.status.isNotBlank()) Text(d.status, color = MaterialTheme.colorScheme.error)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StremioAddon.entries.forEach { addon ->
                val count = d.streams.count { it.addon == addon }
                FocusableTvChip(
                  selected = d.activeTab == addon,
                  label = "${addon.label} ($count)",
                  tag = "strorrent_addon_${addon.name}",
                  onClick = { updateD { it.copy(activeTab = addon) } },
                )
              }
            }
            Spacer(Modifier.height(8.dp))
            if (!loading && visibleStreams.isEmpty()) {
              Text(
                if (d.activeTab == StremioAddon.REAL_DEBRID && debridKey.isBlank())
                  "Add a RealDebrid API key in Settings to see Real-Debrid streams"
                else "No streams from ${d.activeTab.label} for this selection",
                color = palette.textSecondary,
              )
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
              itemsIndexed(
                visibleStreams,
                key = { idx, s -> "${s.addon.name}:${s.infoHash ?: s.url ?: s.name}:$idx" },
              ) { idx, stream ->
                TvSelectableRow(
                  title = "${stream.addon.label}: ${stream.name}",
                  subtitle = buildList {
                    if (stream.url != null) add("DIRECT")
                    val text = stream.title.lowercase()
                    if (text.contains("complete") || text.contains("season")) add("PACK")
                    if (lowRam && (text.contains("2160") || text.contains("4k") || text.contains("dolby vision"))) add("4K")
                  }.let { badges -> (badges.joinToString(" • ") + " " + stream.title).take(120) },
                  modifier = if (idx == 0) Modifier.focusRequester(firstStreamFocus) else Modifier,
                  tag = "strorrent_stream_${stream.addon.name}_$idx",
                  onClick = {
                    updateD { it.copy(playbackOpen = true) }
                    scope.launch {
                      isResolving = true
                      try {
                        val url = if (stream.url != null) {
                          stream.url
                        } else {
                          TorrentStreamBridge.resolve(context, stream)
                        }
                        if (url != null) {
                          val epIndex = d.seriesEpisodes.indexOfFirst {
                            it.season == d.season && it.number == d.episode
                          }
                          if (current.type == "series" && epIndex >= 0) {
                            viewModel.playStrorrentStream(
                              url, current, d.seriesEpisodes, epIndex, debridKey, stream,
                            )
                          } else {
                            viewModel.playVodUrl(url, current.name)
                          }
                        } else {
                          updateD { it.copy(playbackOpen = false, status = "Could not resolve this stream") }
                        }
                      } catch (t: Throwable) {
                        Log.e("StrorrentScreen", "playback failed", t)
                        updateD {
                          it.copy(
                            playbackOpen = false,
                            status = "Playback failed: ${t.message ?: t::class.simpleName}",
                          )
                        }
                      } finally {
                        isResolving = false
                      }
                    }
                  },
                )
              }
            }
          }
        }
          Spacer(Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!d.episodesMode) {
              TextButton(onClick = {
                lastDialogTransitionMs = System.currentTimeMillis()
                if (current.type == "series") {
                  updateD { it.copy(episodesMode = true, status = "") }
                } else updateD { it.copy(meta = null) }
              }) { Text("Back") }
            }
            TextButton(onClick = {
              lastDialogTransitionMs = System.currentTimeMillis()
              updateD { it.copy(playbackOpen = false, meta = null) }
            }) { Text("Close") }
          }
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
      .semantics { role = androidx.compose.ui.semantics.Role.Button },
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
    Text(item.name, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(item.year, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
  }
}
