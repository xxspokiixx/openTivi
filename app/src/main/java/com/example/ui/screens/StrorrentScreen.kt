package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioEpisode
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import com.example.strorrent.TorrentStreamBridge
import com.example.ui.TvPlayerViewModel
import com.example.ui.theme.LocalTvPalette
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StrorrentDialog { EPISODES, STREAMS }

private data class StrorrentCatalog(val title: String, val all: List<StremioMeta>)

@Composable
fun StrorrentScreen(
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var query by remember { mutableStateOf("") }
  var type by remember { mutableStateOf("movie") }
  var season by remember { mutableIntStateOf(1) }
  var episode by remember { mutableIntStateOf(1) }
  var meta by remember { mutableStateOf<StremioMeta?>(null) }
  var dialogMode by remember { mutableStateOf(StrorrentDialog.STREAMS) }
  var seriesEpisodes by remember { mutableStateOf<List<StremioEpisode>>(emptyList()) }
  var selectedSeason by remember { mutableIntStateOf(1) }
  var streams by remember { mutableStateOf<List<StremioStream>>(emptyList()) }
  var loading by remember { mutableStateOf(false) }
  var isResolving by remember { mutableStateOf(false) }
  var status by remember { mutableStateOf("") }
  val debridPrefs = remember {
    context.getSharedPreferences("strorrent", android.content.Context.MODE_PRIVATE)
  }
  // Re-read on every recomposition so a key entered in Settings takes effect immediately.
  val debridKey = debridPrefs.getString("realdebrid_key", "").orEmpty()
  var activeTab by remember { mutableStateOf(StremioAddon.TORRENTIO) }

  var results by remember { mutableStateOf<List<StremioMeta>>(emptyList()) }
  var catalogs by remember { mutableStateOf<List<StrorrentCatalog>>(emptyList()) }
  var expanded by remember { mutableStateOf<StrorrentCatalog?>(null) }
  LaunchedEffect(type) {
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
  }
  LaunchedEffect(query, type) {
    results = if (query.isBlank()) {
      emptyList()
    } else {
      runCatching { withContext(Dispatchers.IO) { StremioClient.search(query, type) } }
        .getOrElse {
          Log.e("StrorrentScreen", "search failed", it)
          status = "Search failed: ${it.message ?: it::class.simpleName}"
          emptyList()
        }
    }
  }

  LaunchedEffect(meta?.imdbId) {
    val current = meta
    seriesEpisodes = if (current?.type == "series") {
      runCatching { withContext(Dispatchers.IO) { StremioClient.episodes(current.imdbId) } }
        .getOrElse {
          Log.e("StrorrentScreen", "episode lookup failed", it)
          status = "Episode lookup failed: ${it.message ?: it::class.simpleName}"
          emptyList()
        }
    } else emptyList()
    selectedSeason = seriesEpisodes.firstOrNull()?.season ?: 1
  }

  LaunchedEffect(meta, season, episode, debridKey, dialogMode) {
    val current = meta ?: return@LaunchedEffect
    if (dialogMode == StrorrentDialog.EPISODES) return@LaunchedEffect
    loading = true
    status = ""
    streams = runCatching {
      withContext(Dispatchers.IO) { StremioClient.streams(current, season, episode, debridKey) }
    }.getOrElse {
      Log.e("StrorrentScreen", "stream lookup failed", it)
      status = "Could not load streams: ${it.message ?: it::class.simpleName}"
      emptyList()
    }
    if (streams.isEmpty()) status = "No streams in Spanish/English for this selection"
    loading = false
  }

  LaunchedEffect(streams) {
    if (streams.isNotEmpty() && streams.none { it.addon == activeTab }) {
      activeTab = streams.first().addon
    }
  }

  fun openMeta(item: StremioMeta) {
    meta = item
    dialogMode = if (item.type == "series") StrorrentDialog.EPISODES else StrorrentDialog.STREAMS
    streams = emptyList()
    status = ""
  }

  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    if (isResolving) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        Text("Starting torrent...", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
      }
    }
    Text("Strorrent", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
    Spacer(Modifier.height(12.dp))
    val showing = expanded
    if (showing != null) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelBg)
            .clickable { expanded = null }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        ) { Text("←", color = palette.textPrimary) }
        Spacer(Modifier.width(12.dp))
        Text(
          "${showing.title} (${showing.all.size})",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
        )
      }
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(showing.all, key = { "${showing.title}_${it.imdbId}" }) { entry ->
          StremioCard(entry) { openMeta(entry) }
        }
      }
    } else {
      TextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text("Search movies or series") },
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("movie" to "Movies", "series" to "Series").forEach { (value, label) ->
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(if (type == value) palette.logoBlue else palette.panelBg)
              .clickable { type = value; meta = null; expanded = null }
              .padding(horizontal = 14.dp, vertical = 8.dp),
          ) { Text(label, color = if (type == value) palette.windowBg else palette.textPrimary) }
        }
      }
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (query.isBlank()) {
          catalogs.forEach { catalog ->
            item(span = { GridItemSpan(maxLineSpan) }) {
              Column {
                Text(catalog.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(catalog.all.take(15), key = { "${catalog.title}_${it.imdbId}" }) { entry ->
                    StremioCard(entry) { openMeta(entry) }
                  }
                  item {
                    Box(
                      modifier = Modifier
                        .width(120.dp)
                        .height(230.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.panelBg)
                        .clickable { expanded = catalog },
                      contentAlignment = Alignment.Center,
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
            StremioCard(item) { openMeta(item) }
          }
        }
      }
    }
  }

  meta?.let { current ->
    AlertDialog(
      onDismissRequest = { meta = null },
      title = {
        Text(
          if (dialogMode == StrorrentDialog.STREAMS && current.type == "series") {
            "${current.name} S${season}E${episode}"
          } else current.name,
        )
      },
      text = {
        Column {
          if (dialogMode == StrorrentDialog.EPISODES) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              seriesEpisodes.map { it.season }.distinct().sorted().forEach { s ->
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (s == selectedSeason) palette.logoBlue else palette.panelBg)
                    .clickable { selectedSeason = s }
                    .focusable()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text("T$s", color = if (s == selectedSeason) palette.windowBg else palette.textPrimary)
                }
              }
            }
            Spacer(Modifier.height(8.dp))
            val episodes = seriesEpisodes.filter { it.season == selectedSeason }
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
              items(episodes, key = { it.id }) { ep ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      season = ep.season
                      episode = ep.number
                      dialogMode = StrorrentDialog.STREAMS
                    }
                    .focusable()
                    .padding(vertical = 6.dp),
                ) {
                  Text(
                    "E${ep.number} — ${ep.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                  )
                }
              }
            }
          } else {
            if (loading) Text("Loading streams...", color = palette.textSecondary)
            if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.error)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StremioAddon.entries.forEach { addon ->
                val count = streams.count { it.addon == addon }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeTab == addon) palette.accent else palette.panelBg)
                    .clickable { activeTab = addon }
                    .focusable()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text(
                    "${addon.label} ($count)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activeTab == addon) palette.textPrimary else palette.textSecondary,
                  )
                }
              }
            }
            Spacer(Modifier.height(8.dp))
            val visibleStreams = streams.filter { it.addon == activeTab }.take(60)
            if (!loading && visibleStreams.isEmpty()) {
              Text(
                if (activeTab == StremioAddon.REAL_DEBRID && debridKey.isBlank())
                  "Add a RealDebrid API key in Settings to see Real-Debrid streams"
                else "No streams from ${activeTab.label} for this selection",
                color = palette.textSecondary,
              )
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
              itemsIndexed(visibleStreams, key = { idx, s -> "${s.addon.name}:$idx" }) { _, stream ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      meta = null
                      scope.launch {
                        isResolving = true
                        try {
                          val url = if (stream.url != null) {
                            stream.url
                          } else {
                            status = "Downloading torrent..."
                            TorrentStreamBridge.resolve(context, stream)
                          }
                          if (url != null) {
                            val epIndex = seriesEpisodes.indexOfFirst {
                              it.season == season && it.number == episode
                            }
                            if (current.type == "series" && epIndex >= 0) {
                              viewModel.playStrorrentStream(
                                url, current, seriesEpisodes, epIndex, debridKey, stream,
                              )
                            } else {
                              viewModel.playVodUrl(url, current.name)
                            }
                          } else status = "Could not resolve this stream"
                        } catch (t: Throwable) {
                          Log.e("StrorrentScreen", "playback failed", t)
                          status = "Playback failed: ${t.message ?: t::class.simpleName}"
                        } finally {
                          isResolving = false
                        }
                      }
                    }
                    .focusable()
                    .padding(vertical = 8.dp),
                ) {
                  Text("${stream.addon.label}: ${stream.name}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                  Text(
                    stream.title.take(120),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { meta = null }) { Text("Close") } },
    )
  }
}

@Composable
private fun StremioCard(item: StremioMeta, onClick: () -> Unit) {
  val palette = LocalTvPalette.current
  Column(
    modifier = Modifier
      .width(180.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(palette.panelBg)
      .clickable(onClick = onClick)
      .focusable()
      .padding(8.dp),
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
