package com.example.ui.screens

import android.Manifest
import android.view.KeyEvent
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.MovieEntity
import com.example.data.db.SeriesEntity
import com.example.ui.ALL_CATEGORIES_ID
import com.example.ui.ActiveOverlay
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.data.repo.epgKeyFor
import com.example.ui.components.TvSelectableRow
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.rememberCatalogColumns
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.trackTextInput

@Composable
internal fun FocusableFilterChip(
  selected: Boolean,
  label: String,
  tag: String,
  onClick: () -> Unit,
) = FocusableTvChip(selected = selected, label = label, tag = tag, onClick = onClick)

@Composable
internal fun SectionSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholderText: String? = null,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    placeholder = { Text(placeholderText ?: stringResource(R.string.search_in_this_section)) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
        }
      }
    },
    singleLine = true,
    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
      imeAction = androidx.compose.ui.text.input.ImeAction.Search,
    ),
    modifier = modifier.fillMaxWidth().testTag("section_search").trackTextInput(),
  )
}

@Composable
fun MoviesScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val columns = rememberCatalogColumns()
  var query by rememberSaveable { mutableStateOf("") }
  val selectedCatId = when (val chosen = uiState.session.selectedMovieCategoryId) {
    ALL_CATEGORIES_ID -> null
    null -> null // browse every category, grouped, instead of starting in "Estrenos"
    else -> chosen
  }
  val filteredMovies = remember(uiState.movies, selectedCatId, query) {
    val q = query.trim().lowercase()
    val byCat = if (selectedCatId == null) uiState.movies
    else uiState.movies.filter { it.categoryId == selectedCatId }.sortedBy { it.xcId }
    if (q.isBlank()) byCat
    else byCat.filter {
      it.name.contains(q, true) || it.genre.contains(q, true) || it.cast.contains(q, true)
    }
  }
  val groupedMovies = remember(filteredMovies, uiState.movieCategories, selectedCatId) {
    if (selectedCatId != null) listOf(null to filteredMovies)
    else {
      val order = uiState.movieCategories.associateBy { it.id }
      filteredMovies.groupBy { it.categoryId }.toList()
        .sortedBy { (catId, _) -> order[catId]?.positionInPlaylist ?: Int.MAX_VALUE }
    }
  }
  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    Text(stringResource(R.string.nav_movies), style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
    Spacer(Modifier.height(10.dp))
    SectionSearchField(query, { query = it })
    Spacer(Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FocusableFilterChip(
        selected = selectedCatId == null,
        label = stringResource(R.string.all_movies),
        tag = "movie_cat_all",
        onClick = { viewModel.selectMovieCategory(ALL_CATEGORIES_ID) },
      )
      uiState.movieCategories.forEach { cat ->
        FocusableFilterChip(
          selected = selectedCatId == cat.id,
          label = cat.name,
          tag = "movie_cat_${cat.id}",
          onClick = { viewModel.selectMovieCategory(cat.id) },
        )
      }
    }
    Spacer(Modifier.height(12.dp))

    if (filteredMovies.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.no_movies), color = palette.textSecondary)
      }
    } else {
      Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          groupedMovies.forEach { (catId, group) ->
            if (catId != null) {
              item(span = { GridItemSpan(maxLineSpan) }) {
                val name = uiState.movieCategories.firstOrNull { it.id == catId }?.name.orEmpty()
                Text(
                  "$name (${group.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.textPrimary,
                  modifier = Modifier.padding(vertical = 6.dp),
                )
              }
            }
            items(group, key = { it.id }) { movie ->
              VodPosterCard(
                title = movie.name,
                subtitle = listOf(movie.year, movie.genre).filter { it.isNotBlank() }.joinToString(" • "),
                imageUrl = movie.image,
                progressFraction = if (movie.durationMs > 0L) (movie.lastPlayedPositionMs.toFloat() / movie.durationMs).coerceIn(0f, 1f) else 0f,
                tag = "movie_card_${movie.id}",
                onClick = { viewModel.inspectMovie(movie) },
              )
            }
          }
        }
      }
    }
  }

  uiState.session.inspectedMovie?.let { movie ->
    val fallbackSimilar = remember(movie.id, movie.categoryId, movie.playlistId, uiState.movies) {
      similarMovies(movie, uiState.movies)
    }
    val similar = uiState.session.inspectedMovieSimilar.takeIf { it.isNotEmpty() } ?: fallbackSimilar
    MovieDetailDialog(
      movie = movie,
      similar = similar,
      onSelectSimilar = { viewModel.inspectMovie(it) },
      onPlayFromStart = { viewModel.playMovie(movie, resume = false) },
      onResume = { viewModel.playMovie(movie, resume = true) },
      onToggleFavorite = { viewModel.toggleMovieFavorite(movie) },
      onDismiss = { viewModel.inspectMovie(null) },
    )
  }
}

@Composable
fun ShowsScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val columns = rememberCatalogColumns()
  val selectedCatId = when (val chosen = uiState.session.selectedSeriesCategoryId) {
    ALL_CATEGORIES_ID -> null
    null -> null // browse every category, grouped, instead of starting in "Estrenos"
    else -> chosen
  }
  var query by rememberSaveable { mutableStateOf("") }
  val filteredSeries = remember(uiState.series, selectedCatId, query) {
    val q = query.trim().lowercase()
    val byCat = if (selectedCatId == null) uiState.series
    else uiState.series.filter { it.categoryId == selectedCatId }.sortedBy { it.xcId }
    if (q.isBlank()) byCat
    else byCat.filter {
      it.name.contains(q, true) || it.genre.contains(q, true) || it.cast.contains(q, true)
    }
  }
  val groupedSeries = remember(filteredSeries, uiState.seriesCategories, selectedCatId) {
    if (selectedCatId != null) listOf(null to filteredSeries)
    else {
      val order = uiState.seriesCategories.associateBy { it.id }
      filteredSeries.groupBy { it.categoryId }.toList()
        .sortedBy { (catId, _) -> order[catId]?.positionInPlaylist ?: Int.MAX_VALUE }
    }
  }
  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    Text(stringResource(R.string.nav_shows), style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
    Spacer(Modifier.height(10.dp))
    SectionSearchField(query, { query = it })
    Spacer(Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FocusableFilterChip(
        selected = selectedCatId == null,
        label = stringResource(R.string.all_shows),
        tag = "show_cat_all",
        onClick = { viewModel.selectSeriesCategory(ALL_CATEGORIES_ID) },
      )
      uiState.seriesCategories.forEach { cat ->
        FocusableFilterChip(
          selected = selectedCatId == cat.id,
          label = cat.name,
          tag = "show_cat_${cat.id}",
          onClick = { viewModel.selectSeriesCategory(cat.id) },
        )
      }
    }
    Spacer(Modifier.height(12.dp))

    if (filteredSeries.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.no_shows), color = palette.textSecondary)
      }
    } else {
      Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          groupedSeries.forEach { (catId, group) ->
            if (catId != null) {
              item(span = { GridItemSpan(maxLineSpan) }) {
                val name = uiState.seriesCategories.firstOrNull { it.id == catId }?.name.orEmpty()
                Text(
                  "$name (${group.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.textPrimary,
                  modifier = Modifier.padding(vertical = 6.dp),
                )
              }
            }
            items(group, key = { it.id }) { show ->
              VodPosterCard(
                title = show.name,
                subtitle = listOf(show.year, show.genre).filter { it.isNotBlank() }.joinToString(" • "),
                imageUrl = show.image,
                progressFraction = 0f,
                tag = "series_card_${show.id}",
                onClick = { viewModel.inspectSeries(show) },
              )
            }
          }
        }
      }
    }
  }

  uiState.session.inspectedSeries?.let { show ->
    val fallbackSimilar = remember(show.id, show.categoryId, show.playlistId, uiState.series) {
      similarSeries(show, uiState.series)
    }
    val similar = uiState.session.inspectedSeriesSimilar.takeIf { it.isNotEmpty() } ?: fallbackSimilar
    SeriesDetailDialog(
      series = show,
      episodes = uiState.session.inspectedSeriesEpisodes,
      similar = similar,
      onSelectSimilar = { viewModel.inspectSeries(it) },
      onPlayEpisode = { ep, resume -> viewModel.playEpisode(show, ep, resume) },
      onToggleFavorite = { viewModel.toggleSeriesFavorite(show) },
      onDismiss = { viewModel.inspectSeries(null) },
    )
  }
}

@Composable
fun RecordingsAndRemindersScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onPickRecordingsFolder: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  var tab by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Ongoing, 2=Scheduled, 3=Reminders
  var pendingDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
  val dateFmt = remember { SimpleDateFormat("MMM d HH:mm", Locale.getDefault()) }

  val filteredRecordings = remember(uiState.recordings, tab) {
    when (tab) {
      1 -> uiState.recordings.filter { it.status == "RECORDING" }
      2 -> uiState.recordings.filter { it.status == "SCHEDULED" }
      else -> uiState.recordings
    }
  }

  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(stringResource(R.string.nav_recordings), style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickRecordingsFolder, modifier = Modifier.testTag("pick_recordings_folder")) {
          Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.recordings_folder))
        }
        Button(
          onClick = { viewModel.openOverlay(ActiveOverlay.CustomRecording(uiState.channels.firstOrNull())) },
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          modifier = Modifier.testTag("custom_recording_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.custom_recording), color = Color.White)
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.recording_ts_hint), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(10.dp))

    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        0 to stringResource(R.string.all_recordings),
        1 to stringResource(R.string.ongoing_recordings),
        2 to stringResource(R.string.scheduled_recordings),
        3 to stringResource(R.string.my_reminders),
      ).forEach { (idx, title) ->
        FocusableFilterChip(
          selected = tab == idx,
          label = title,
          tag = "recording_tab_$idx",
          onClick = { tab = idx },
        )
      }
    }
    Spacer(Modifier.height(12.dp))

    if (tab == 3) {
      if (uiState.reminders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(stringResource(R.string.no_reminders), color = palette.textSecondary)
        }
      } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(uiState.reminders, key = { it.id }) { rem ->
            Card(colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.accentLight)
                  Column {
                    Text(rem.programTitle, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
                    Text("${rem.channelName} • ${dateFmt.format(Date(rem.programStartSeconds * 1000L))}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                  }
                }
                IconButton(onClick = { pendingDelete = rem.programTitle to { viewModel.deleteReminder(rem.id) } }) {
                  Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = palette.danger)
                }
              }
            }
          }
        }
      }
    } else if (filteredRecordings.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.no_recordings), color = palette.textSecondary)
      }
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filteredRecordings, key = { it.id }) { rec ->
          Card(colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Icon(
                  Icons.Default.FiberManualRecord,
                  contentDescription = null,
                  tint = if (rec.status == "RECORDING") palette.danger else palette.accentLight,
                )
                Column {
                  Text(rec.programTitle, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
                  Text(
                    listOfNotNull(
                      rec.channelName,
                      rec.status,
                      rec.failureReason.takeIf { rec.status == "FAILED" && it.isNotBlank() },
                      dateFmt.format(Date(rec.startSeconds * 1000L)),
                    ).joinToString(" • "),
                    color = palette.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
              Row {
                if (rec.status == "COMPLETED" && rec.filePath.isNotBlank()) {
                  IconButton(onClick = { viewModel.playRecording(rec) }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.play), tint = palette.accentLight)
                  }
                }
                IconButton(onClick = {
                  if (rec.status == "RECORDING") viewModel.stopOrDeleteRecording(rec)
                  else pendingDelete = rec.programTitle to { viewModel.stopOrDeleteRecording(rec) }
                }) {
                  Icon(
                    imageVector = if (rec.status == "RECORDING") Icons.Default.Stop else Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = palette.danger,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { (title, action) ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.confirm_delete)) },
      text = { Text(title) },
      confirmButton = {
        TextButton(onClick = { action(); pendingDelete = null }) {
          Text(stringResource(R.string.delete), color = palette.danger)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }
}

@Composable
fun MyListScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val favChannels = remember(uiState.channels) { uiState.channels.filter { it.isFavorite } }
  val favMovies = remember(uiState.movies) { uiState.movies.filter { it.isFavorite } }
  val favSeries = remember(uiState.series) { uiState.series.filter { it.isFavorite } }
  val watchLabel = stringResource(R.string.watch)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(palette.windowBg)
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(stringResource(R.string.nav_my_list), style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)

    if (favChannels.isEmpty()) {
      Text(stringResource(R.string.no_channels), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    SearchResultSection(
      title = "${stringResource(R.string.favorites)} • ${stringResource(R.string.channels_section)}",
      items = favChannels,
      id = { it.id },
      tagPrefix = "mylist_ch",
      imageUrl = { it.logo },
      label = { it.displayName },
      subtitle = { watchLabel },
      onClick = { viewModel.playChannel(it, goFullscreen = true) },
    )

    if (favMovies.isEmpty()) {
      Text(stringResource(R.string.no_movies), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    SearchResultSection(
      title = stringResource(R.string.my_movies),
      items = favMovies,
      id = { it.id },
      tagPrefix = "mylist_mv",
      imageUrl = { it.image },
      label = { it.name },
      subtitle = { it.year },
      onClick = { viewModel.inspectMovie(it) },
    )

    if (favSeries.isEmpty()) {
      Text(stringResource(R.string.no_shows), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    SearchResultSection(
      title = stringResource(R.string.my_shows),
      items = favSeries,
      id = { it.id },
      tagPrefix = "mylist_sr",
      imageUrl = { it.image },
      label = { it.name },
      subtitle = { it.year },
      onClick = { viewModel.inspectSeries(it) },
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(stringResource(R.string.watch_history), style = MaterialTheme.typography.titleMedium, color = palette.accentLight)
      if (uiState.history.isNotEmpty()) {
        TextButton(onClick = { viewModel.clearWatchHistory() }) {
          Text(stringResource(R.string.clear_history), color = palette.danger)
        }
      }
    }
    if (uiState.history.isEmpty()) {
      Text(stringResource(R.string.no_history), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    SearchResultSection(
      title = stringResource(R.string.watch_history),
      items = uiState.history,
      id = { it.id },
      tagPrefix = "mylist_hist",
      imageUrl = { it.channelLogo },
      label = { it.programTitle },
      subtitle = { it.channelName },
      onClick = { entry ->
        uiState.channels.find { it.id == entry.channelId }?.let { viewModel.playChannel(it, goFullscreen = true) }
      },
    )
  }
}

@Composable
fun SearchScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val session = uiState.session
  var queryText by remember(session.searchQuery) { mutableStateOf(session.searchQuery) }

  val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
    if (res.resultCode == Activity.RESULT_OK) {
      val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
      if (spoken.isNotBlank()) {
        queryText = spoken
        viewModel.search(spoken)
      }
    }
  }

  val launchVoiceIntent = {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_search))
    }
    runCatching { speechLauncher.launch(intent) }
      .onFailure { viewModel.showStatus("Voice recognition unavailable on this device") }
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    if (granted) launchVoiceIntent() else viewModel.showStatus("Microphone permission denied")
  }

  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = queryText,
        onValueChange = {
          queryText = it
          viewModel.search(it)
        },
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (queryText.isNotEmpty()) {
            IconButton(onClick = { queryText = ""; viewModel.search("") }) {
              Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear_query))
            }
          }
        },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("search_input").trackTextInput(),
      )
      IconButton(
        onClick = {
          val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
          if (granted) launchVoiceIntent() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        modifier = Modifier.testTag("voice_search_button"),
      ) {
        Icon(Icons.Default.Mic, contentDescription = stringResource(R.string.voice_search), tint = palette.accentLight)
      }
    }

    Spacer(Modifier.height(10.dp))

    if (uiState.prefs.showSearchHistory && queryText.isBlank() && uiState.searchQueries.isNotEmpty()) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.search_history), style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
        TextButton(onClick = { viewModel.clearSearchQueryHistory() }) {
          Text(stringResource(R.string.clear), color = palette.accentLight)
        }
      }
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        uiState.searchQueries.forEach { sq ->
          FocusableFilterChip(
            selected = false,
            label = sq.query,
            tag = "search_history_${sq.query}",
            onClick = { queryText = sq.query; viewModel.search(sq.query) },
          )
        }
      }
    }

    if (session.isSearching) {
      Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.accent)
      }
    } else {
      val res = session.searchResults
      val hasAny = res.channels.isNotEmpty() || res.programs.isNotEmpty() || res.movies.isNotEmpty() || res.series.isNotEmpty()
      if (queryText.isNotBlank() && !hasAny) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(stringResource(R.string.nothing_found), color = palette.textSecondary)
        }
      } else {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            SearchResultSection(
              title = stringResource(R.string.channels_section),
              items = res.channels,
              id = { it.id },
              tagPrefix = "search_ch",
              imageUrl = { it.logo },
              label = { it.displayName },
              onClick = { viewModel.playChannel(it, goFullscreen = true) },
            )
          }
          item {
            SearchResultSection(
              title = stringResource(R.string.programs_section),
              items = res.programs,
              id = { it.id },
              tagPrefix = "search_pr",
              imageUrl = { prog -> uiState.channels.find { epgKeyFor(it, uiState.epgMatchByChannelId) == prog.xmltvChannelId }?.logo },
              label = { it.title },
              subtitle = { prog ->
                uiState.channels.find { epgKeyFor(it, uiState.epgMatchByChannelId) == prog.xmltvChannelId }?.displayName ?: prog.xmltvChannelId
              },
              onClick = { prog ->
                uiState.channels.find { epgKeyFor(it, uiState.epgMatchByChannelId) == prog.xmltvChannelId }?.let {
                  viewModel.playChannel(it, goFullscreen = true)
                }
              },
            )
          }
          item {
            SearchResultSection(
              title = stringResource(R.string.movies_section),
              items = res.movies,
              id = { it.id },
              tagPrefix = "search_mv",
              imageUrl = { it.image },
              label = { it.name },
              subtitle = { it.year },
              onClick = { viewModel.inspectMovie(it) },
            )
          }
          item {
            SearchResultSection(
              title = stringResource(R.string.shows_section),
              items = res.series,
              id = { it.id },
              tagPrefix = "search_sr",
              imageUrl = { it.image },
              label = { it.name },
              subtitle = { it.year },
              onClick = { viewModel.inspectSeries(it) },
            )
          }
        }
      }
    }
  }
}

internal fun <T> splitSearchPages(
  items: List<T>,
  perColumn: Int = 10,
  columnsPerPage: Int = 2,
): List<List<List<T>>> = items.chunked(perColumn).chunked(columnsPerPage)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> SearchResultSection(
  title: String,
  items: List<T>,
  id: (T) -> Long,
  tagPrefix: String,
  imageUrl: (T) -> String?,
  label: (T) -> String,
  subtitle: (T) -> String? = { null },
  onClick: (T) -> Unit,
) {
  if (items.isEmpty()) return
  val palette = LocalTvPalette.current
  val pages = splitSearchPages(items)
  val pagerState = rememberPagerState(pageCount = { pages.size })
  val scope = rememberCoroutineScope()
  val reducedMotion = rememberReducedMotion()

  Surface(
    color = palette.accentTranslucent,
    shape = RoundedCornerShape(6.dp),
    modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_section"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier.size(width = 4.dp, height = 22.dp).background(palette.accent),
      )
      Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      Text("${items.size}", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
  }
  Spacer(Modifier.height(6.dp))

  HorizontalPager(
    state = pagerState,
    pageSpacing = 8.dp,
    modifier = Modifier.fillMaxWidth().height(640.dp),
  ) { page ->
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      pages[page].forEach { column ->
        Column(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          column.forEach { item ->
            SearchResultRow(
              imageUrl = imageUrl(item),
              title = label(item),
              subtitle = subtitle(item),
              tag = "${tagPrefix}_${id(item)}",
              onClick = { onClick(item) },
            )
          }
        }
      }
    }
  }
  if (pages.size > 1) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      pages.indices.forEach { index ->
        TextButton(
          onClick = {
            scope.launch {
              if (reducedMotion) pagerState.scrollToPage(index)
              else pagerState.animateScrollToPage(index)
            }
          },
          modifier = Modifier.testTag("${tagPrefix}_page_$index"),
        ) {
          Text(if (pagerState.currentPage == index) "●" else "○", color = palette.accentLight)
        }
      }
    }
  }
}

@Composable
private fun SearchResultRow(
  imageUrl: String?,
  title: String,
  subtitle: String?,
  tag: String,
  onClick: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Card(
    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable { onClick() }.testTag(tag),
    colors = CardDefaults.cardColors(containerColor = palette.panelBg),
    shape = RoundedCornerShape(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
          model = imageUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)),
        )
      } else {
        Icon(Icons.Default.Movie, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(40.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!subtitle.isNullOrBlank()) {
          Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@Composable
internal fun VodPosterCard(
  title: String,
  subtitle: String,
  imageUrl: String?,
  progressFraction: Float,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  val compact = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp < 600
  Card(
    modifier = modifier
      .fillMaxWidth()
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused, 10.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable { onClick() }
      .testTag(tag),
    colors = CardDefaults.cardColors(containerColor = if (focused) palette.focusHighlight else palette.panelBg),
    shape = RoundedCornerShape(10.dp),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(if (compact) 1f else 2f / 3f)
          .background(palette.panelHeaderBg),
        contentAlignment = Alignment.Center,
      ) {
        if (!imageUrl.isNullOrBlank()) {
          AsyncImage(
            model = imageUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(Icons.Default.Movie, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(36.dp))
        }
        if (progressFraction > 0.02f) {
          LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
            color = palette.accent,
            trackColor = Color.Black.copy(alpha = 0.5f),
          )
        }
      }
      Column(modifier = Modifier.padding(if (compact) 6.dp else 10.dp)) {
        Text(
          title,
          color = if (focused) palette.selectedItemText else palette.textPrimary,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
          Text(
            subtitle,
            color = if (focused) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

private data class SimilarCardItem(
  val key: String,
  val tag: String,
  val title: String,
  val image: String?,
  val onClick: () -> Unit,
)

@Composable
private fun SimilarCard(item: SimilarCardItem) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Column(
    modifier = Modifier
      .width(104.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(if (focused) palette.focusHighlight else Color.Transparent)
      .tvDpadActivate(focused, item.onClick)
      .tvFocusRing(focused, 8.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable { item.onClick() }
      .padding(4.dp)
      .testTag(item.tag),
  ) {
    AsyncImage(
      model = item.image,
      contentDescription = item.title,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(6.dp)).background(palette.panelHeaderBg),
    )
    Spacer(Modifier.height(4.dp))
    Text(
      item.title,
      color = if (focused) palette.selectedItemText else palette.textPrimary,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MoreLikeThisRow(items: List<SimilarCardItem>) {
  if (items.isEmpty()) return
  val palette = LocalTvPalette.current
  Text(stringResource(R.string.more_like_this), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
    items(items, key = { it.key }) { item -> SimilarCard(item) }
  }
}

@Composable
private fun MovieDetailDialog(
  movie: MovieEntity,
  similar: List<MovieEntity>,
  onSelectSimilar: (MovieEntity) -> Unit,
  onPlayFromStart: () -> Unit,
  onResume: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier.widthIn(max = 560.dp).heightIn(max = 460.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
    ) {
      Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(movie.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        val meta = listOf(movie.year, movie.genre, if (movie.rating > 0) "★ ${movie.rating}" else "").filter { it.isNotBlank() }.joinToString(" • ")
        if (meta.isNotBlank()) Text(meta, color = palette.accentLight, style = MaterialTheme.typography.labelMedium)
        if (movie.plot.isNotBlank()) Text(movie.plot, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
        if (movie.cast.isNotBlank()) Text("Cast: ${movie.cast}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        MoreLikeThisRow(
          similar.map {
            SimilarCardItem("movie_${it.id}", "similar_movie_${it.id}", it.name, it.image) { onSelectSimilar(it) }
          },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (movie.lastPlayedPositionMs > 5_000L) {
            Button(onClick = onResume, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
              Text(stringResource(R.string.resume), color = Color.White)
            }
          }
          Button(onClick = onPlayFromStart, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
            Text(stringResource(R.string.play_from_beginning), color = Color.White)
          }
          IconButton(onClick = onToggleFavorite) {
            Icon(
              imageVector = if (movie.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
              contentDescription = stringResource(R.string.add_to_my_list),
              tint = palette.accentLight,
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }
}

@Composable
private fun SeriesDetailDialog(
  series: SeriesEntity,
  episodes: List<com.example.data.db.EpisodeEntity>,
  similar: List<SeriesEntity>,
  onSelectSimilar: (SeriesEntity) -> Unit,
  onPlayEpisode: (com.example.data.db.EpisodeEntity, Boolean) -> Unit,
  onToggleFavorite: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted() }
  var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier.widthIn(max = 620.dp).heightIn(max = 460.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
    ) {
      Column(
        modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(series.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
          IconButton(onClick = onToggleFavorite) {
            Icon(
              imageVector = if (series.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
              contentDescription = stringResource(R.string.add_to_my_list),
              tint = palette.accentLight,
            )
          }
        }
        if (series.plot.isNotBlank()) {
          Text(series.plot, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        if (seasons.isNotEmpty()) {
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            seasons.forEach { sNum ->
              FocusableFilterChip(
                selected = selectedSeason == sNum,
                label = stringResource(R.string.season_label, sNum),
                tag = "season_chip_$sNum",
                onClick = { selectedSeason = sNum },
              )
            }
          }
        }
        LazyColumn(modifier = Modifier.height(180.dp)) {
          val seasonEps = episodes.filter { it.seasonNumber == selectedSeason }
          items(seasonEps, key = { it.id }) { ep ->
            val resumeLabel = stringResource(R.string.resume)
            val subtitle = buildList {
              if (ep.lastPlayedPositionMs > 5_000L) add(resumeLabel)
              if (ep.plot.isNotBlank()) add(ep.plot)
            }.joinToString(" · ").ifBlank { null }
            TvSelectableRow(
              title = "E${ep.episodeNumber} · ${ep.title}",
              subtitle = subtitle,
              tag = "ep_${ep.id}",
              onClick = { onPlayEpisode(ep, ep.lastPlayedPositionMs > 5_000L) },
            )
          }
        }
        MoreLikeThisRow(
          similar.map {
            SimilarCardItem("series_${it.id}", "similar_series_${it.id}", it.name, it.image) { onSelectSimilar(it) }
          },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }
}
