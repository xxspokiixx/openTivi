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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.R
import com.example.data.repo.ImdbSimilar
import com.example.titan.MihogarDirectClient
import com.example.titan.RangerVodBridge
import com.example.titan.VodEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.rememberCatalogColumns
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import org.json.JSONArray
import com.example.ui.trackTextInput

data class XugarVodItem(
  val id: String,
  val name: String,
  val alias: String,
  val type: String,
  val category: String,
  val score: String,
  val year: String,
  val director: String,
  val cast: String,
  val plot: String,
  val icon: String,
  val backdrop: String,
  val added: String,
)

private var cachedXugarVod: List<XugarVodItem>? = null

private fun loadXugarVod(context: android.content.Context): List<XugarVodItem> {
  cachedXugarVod?.let { return it }
  val text = context.assets.open("xugar_vod.json").bufferedReader().use { it.readText() }
  val array = JSONArray(text)
  return buildList {
    for (i in 0 until array.length()) {
      val o = array.getJSONObject(i)
      add(
        XugarVodItem(
          id = o.optString("id"),
          name = o.optString("name"),
          alias = o.optString("alias"),
          type = o.optString("type"),
          category = o.optString("category"),
          score = o.optString("score"),
          year = o.optString("year"),
          director = o.optString("director"),
          cast = o.optString("cast"),
          plot = o.optString("plot"),
          icon = o.optString("icon"),
          backdrop = o.optString("backdrop"),
          added = o.optString("added"),
        )
      )
    }
  }.distinctBy { it.id }.also { cachedXugarVod = it }
}

private fun seriesBase(label: String): String =
  label.replace(Regex("\\s*(?:S|T|Season|Temporada)\\s*\\d+.*$", RegexOption.IGNORE_CASE), "").trim()

private fun seasonLabel(label: String): String =
  Regex("(?:S|T|Season|Temporada)\\s*(\\d+)", RegexOption.IGNORE_CASE)
    .find(label)?.groups?.get(1)?.value.orEmpty()

private const val NOVEDADES = "Novedades"

enum class XugarVodKind { MOVIES, SERIES }

@Composable
fun VodXugarScreen(
  kind: XugarVodKind = XugarVodKind.MOVIES,
  modifier: Modifier = Modifier,
  onPlay: (
    url: String,
    title: String,
    seriesId: String,
    episodes: List<VodEpisode>,
    episodeIndex: Int,
    showName: String,
    showImage: String,
    subtitleTitle: String,
    subtitleAltTitle: String,
    subtitleYear: String,
    subtitleSeason: Int,
  ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val bundled by produceState(initialValue = cachedXugarVod.orEmpty(), context) {
    if (value.isEmpty()) value = withContext(Dispatchers.IO) { loadXugarVod(context) }
  }
  val isSeries = kind == XugarVodKind.SERIES
  var freshItems by remember(kind) { mutableStateOf(emptyList<XugarVodItem>()) }
  val items = remember(bundled, freshItems) { (bundled + freshItems).distinctBy { it.id } }
  LaunchedEffect(kind, bundled) {
    if (bundled.isEmpty()) return@LaunchedEffect
    val fresh = withContext(Dispatchers.IO) {
      MihogarDirectClient.init(context.applicationContext)
      MihogarDirectClient.nextColumnAssets(if (isSeries) "masnew_series" else "masnew_movies")
    }
    if (fresh.isNotEmpty()) {
      val known = bundled.map { it.id }.toSet()
      val added = fresh.distinctBy { it.id }.filter { it.id !in known }.map { a ->
        XugarVodItem(
          id = a.id,
          name = a.name,
          alias = a.alias,
          type = if (isSeries) "teleplay" else "movie",
          category = a.category.ifBlank { "Otros" },
          score = "",
          year = a.year,
          director = a.director,
          cast = a.cast,
          plot = a.plot,
          icon = a.icon,
          backdrop = a.backdrop,
          added = a.added,
        )
      }
      android.util.Log.i("XugarFresh", "series=$isSeries bundled=${bundled.size} fresh=${fresh.size} added=${added.size}")
      if (added.isNotEmpty()) freshItems = added
    }
  }
  val sectionType = if (isSeries) "teleplay" else "movie"
  val sectionTitle = if (isSeries) "Series XuGar" else "Movies XuGar"
  var category by remember(kind) { mutableStateOf<String?>(NOVEDADES) }
  var query by remember(kind) { mutableStateOf("") }
  var selected by remember { mutableStateOf<XugarVodItem?>(null) }
  var loading by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  var episodes by remember { mutableStateOf<List<VodEpisode>>(emptyList()) }
  var episodeError by remember { mutableStateOf("") }
  var similarOnline by remember { mutableStateOf<List<XugarVodItem>>(emptyList()) }

  val categories = remember(items, sectionType) {
    listOf(NOVEDADES) + items.filter { it.type == sectionType }.map { it.category }
      .distinct().filter { it.isNotBlank() }.sortedBy { it.lowercase() }
  }
  val searching = query.isNotBlank()
  val visible = remember(items, sectionType, category, query) {
    val q = query.trim().lowercase()
    val base = items.filter {
      it.type == sectionType && (category == null || category == NOVEDADES || it.category == category) &&
        (q.isBlank() || it.name.lowercase().contains(q) || it.alias.lowercase().contains(q))
    }
    when {
      searching -> base.sortedBy { it.name.lowercase() }
      category == NOVEDADES -> base.sortedByDescending { it.added }
      else -> base.sortedWith(compareBy({ it.category.lowercase() }, { it.name.lowercase() }))
    }
  }
  val premieres = remember(items, sectionType) {
    items.filter { it.type == sectionType && it.year == "2026" }.sortedByDescending { it.added }
  }
  val updates = remember(items, sectionType) {
    items.filter { it.type == sectionType && it.added.isNotBlank() }.sortedByDescending { it.added }
  }
  // Search and Novedades are flat lists; browsing stays grouped by category.
  val groups = remember(visible, searching, category) {
    if (searching || category == NOVEDADES) listOf("" to visible)
    else visible.groupBy { it.category }.toList().sortedBy { it.first.lowercase() }
  }

  Column(modifier = modifier.fillMaxSize().background(palette.windowBg).padding(16.dp)) {
    Text("VOD xugar", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
    Spacer(Modifier.height(12.dp))
    LazyVerticalGrid(
      columns = GridCells.Fixed(rememberCatalogColumns()),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Column {
          SectionHeaderXugar(sectionTitle, categories.size - 1)
          SectionSearchXugar(query) { query = it }
          CategoryChipsXugar(categories, category) { category = it }
          Spacer(Modifier.height(8.dp))
        }
      }
      if (category == NOVEDADES && !searching) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Column {
            VodCarouselXugar("Estrenos 2026", premieres) { selected = it }
            Spacer(Modifier.height(20.dp))
            VodCarouselXugar("Ultimas actualizaciones", updates) { selected = it }
          }
        }
      } else {
        groups.forEach { (groupCategory, group) ->
          item(span = { GridItemSpan(maxLineSpan) }) {
            if (groupCategory.isNotBlank()) CategoryGroupHeaderXugar(groupCategory, group.size)
          }
          items(group, key = { "${sectionType}_${it.id}" }) { entry ->
            VodCardXugar(entry, onClick = { selected = entry })
          }
        }
      }
    }
  }

  val seasons = remember(selected, items) {
    val current = selected ?: return@remember emptyList<XugarVodItem>()
    if (current.type != "teleplay") return@remember emptyList<XugarVodItem>()
    val base = seriesBase(current.alias.ifBlank { current.name })
    items.filter { it.type == "teleplay" && seriesBase(it.alias.ifBlank { it.name }).equals(base, true) }
      .sortedBy { seasonLabel(it.alias).toIntOrNull() ?: 99 }
      .distinctBy { seasonLabel(it.alias) }
  }

  LaunchedEffect(selected?.id) {
    val current = selected
    episodes = emptyList()
    episodeError = ""
    if (current?.type == "teleplay") {
      val found = withContext(Dispatchers.IO) {
        MihogarDirectClient.init(context.applicationContext)
        MihogarDirectClient.episodes(current.id)
      }
      episodes = found
      if (found.isEmpty()) episodeError = "Could not load episodes"
    }
  }

  // "More like this" from IMDb recommendations, matched against the XuGar catalog.
  LaunchedEffect(selected?.id) {
    similarOnline = emptyList()
    val current = selected ?: return@LaunchedEffect
    val imdbType = if (current.type == "teleplay") "series" else "movie"
    val suggestions = withContext(Dispatchers.IO) {
      ImdbSimilar.suggestionsFor(
        context.applicationContext,
        listOf(current.name, current.alias),
        current.year.take(4),
        imdbType,
      )
    }
    if (selected?.id == current.id && suggestions.isNotEmpty()) {
      similarOnline = similarXugarOnline(current, items, suggestions)
    }
  }

  fun play(
    contentId: String,
    title: String,
    seriesId: String = "",
    episodeQueue: List<VodEpisode> = emptyList(),
    episodeIndex: Int = -1,
  ) {
    val item = selected
    val isEpisode = episodeIndex >= 0 && episodeQueue.isNotEmpty()
    val subtitleTitle: String
    val subtitleAltTitle: String
    val subtitleSeason: Int
    if (isEpisode) {
      val baseName = seriesBase(item?.name.orEmpty())
      val baseAlias = seriesBase(item?.alias.orEmpty())
      subtitleTitle = baseName.ifBlank { baseAlias }
      subtitleAltTitle = baseAlias.takeIf { it.isNotBlank() && !it.equals(subtitleTitle, true) }.orEmpty()
      subtitleSeason = seasonLabel(item?.alias ?: item?.name.orEmpty()).toIntOrNull() ?: 1
    } else {
      subtitleTitle = item?.name ?: title
      subtitleAltTitle = item?.alias.orEmpty().takeIf { !it.equals(subtitleTitle, true) }.orEmpty()
      subtitleSeason = 0
    }
    val subtitleYear = item?.year.orEmpty()
    loading = true
    error = ""
    scope.launch {
      val url = RangerVodBridge.playVod(context, contentId, title, seriesId)
      if (url != null) {
        val showName = seriesBase(item?.name.orEmpty())
        val showImage = item?.backdrop?.ifBlank { item?.icon }.orEmpty()
        onPlay(
          url, title, seriesId, episodeQueue, episodeIndex, showName, showImage,
          subtitleTitle, subtitleAltTitle, subtitleYear, subtitleSeason,
        )
        selected = null
      } else {
        error = "Could not start playback"
      }
      loading = false
    }
  }

  selected?.let { item ->
    val fallbackSimilar = remember(item.id, items) { similarXugar(item, items) }
    val similar = similarOnline.takeIf { it.isNotEmpty() } ?: fallbackSimilar
    AlertDialog(
      onDismissRequest = { selected = null },
      title = { Text(item.name) },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          if (item.backdrop.isNotBlank()) {
            AsyncImage(
              model = item.backdrop,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.height(8.dp))
          }
          Text("${item.year} - ${item.score}", style = MaterialTheme.typography.bodySmall)
          if (item.director.isNotBlank()) Text("Director: ${item.director}", style = MaterialTheme.typography.bodySmall)
          if (item.cast.isNotBlank()) Text("Cast: ${item.cast}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
          Spacer(Modifier.height(8.dp))
          Text(item.plot, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
          if (similar.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.more_like_this), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              items(similar, key = { it.id }) { s ->
                XugarSimilarCard(s) {
                  selected = s
                  error = ""
                }
              }
            }
          }
          if (seasons.size > 1) {
            Spacer(Modifier.height(10.dp))
            Text("Seasons", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              seasons.forEach { season ->
                CategoryChipXugar("T${seasonLabel(season.alias)}", season.id == item.id) {
                  selected = season
                  error = ""
                }
              }
            }
          }
          if (item.type == "teleplay") {
            Spacer(Modifier.height(10.dp))
            Text("Episodes", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            if (episodes.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                episodes.forEachIndexed { index, ep ->
                  CategoryChipXugar("E${ep.number}", false) {
                    play(ep.id, ep.name, item.id, episodes, index)
                  }
                }
              }
            } else if (episodeError.isNotBlank()) {
              Text(episodeError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
          }
          if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        Row {
          TextButton(onClick = { selected = null; error = "" }) { Text("Close") }
          TextButton(onClick = {
            val current = selected ?: return@TextButton
            if (current.type == "teleplay") {
              val first = episodes.firstOrNull()
              if (first == null) error = "No episodes available" else play(first.id, first.name, current.id, episodes, 0)
            } else {
              play(current.id, current.name)
            }
          }) { Text(if (loading) "Loading..." else "Play") }
        }
      },
    )
  }
}

@Composable
private fun XugarSimilarCard(item: XugarVodItem, onClick: () -> Unit) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Column(
    modifier = Modifier
      .width(96.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(if (focused) palette.focusHighlight else Color.Transparent)
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused, 8.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .padding(4.dp)
      .testTag("xugar_similar_${item.id}"),
  ) {
    AsyncImage(
      model = item.icon.ifBlank { item.backdrop },
      contentDescription = item.name,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(6.dp)),
    )
    Spacer(Modifier.height(4.dp))
    Text(
      item.name,
      color = if (focused) palette.selectedItemText else palette.textPrimary,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun VodCardXugar(item: XugarVodItem, onClick: () -> Unit) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(if (focused) palette.focusHighlight else palette.panelBg)
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .padding(8.dp)
      .testTag("xugar_vod_${item.id}"),
  ) {
    AsyncImage(
      model = item.icon.ifBlank { item.backdrop },
      contentDescription = item.name,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(6.dp)),
    )
    Spacer(Modifier.height(6.dp))
    Text(item.name, color = if (focused) palette.selectedItemText else palette.textPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(item.category, color = if (focused) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
  }
}

@Composable
private fun VodCarouselXugar(
  title: String,
  entries: List<XugarVodItem>,
  onSelect: (XugarVodItem) -> Unit,
) {
  if (entries.isEmpty()) return
  val palette = LocalTvPalette.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
    Spacer(Modifier.height(8.dp))
    LazyRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(entries, key = { it.id }) { entry ->
        Box(modifier = Modifier.width(180.dp)) {
          VodCardXugar(entry) { onSelect(entry) }
        }
      }
    }
  }
}

@Composable
private fun SectionSearchXugar(query: String, onQueryChange: (String) -> Unit) {
  TextField(
    value = query,
    onValueChange = onQueryChange,
    placeholder = { Text(stringResource(R.string.search_in_this_section)) },
    singleLine = true,
    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
      imeAction = androidx.compose.ui.text.input.ImeAction.Search,
    ),
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
        }
      }
    },
    modifier = Modifier.fillMaxWidth().testTag("xugar_section_search").trackTextInput(),
  )
}

@Composable
private fun CategoryGroupHeaderXugar(category: String, count: Int) {
  val palette = LocalTvPalette.current
  Text(
    text = "$category ($count)",
    style = MaterialTheme.typography.titleMedium,
    color = palette.textSecondary,
    modifier = Modifier.padding(vertical = 8.dp),
  )
}

@Composable
private fun SectionHeaderXugar(title: String, categoryCount: Int) {
  val palette = LocalTvPalette.current
  Column {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = palette.textPrimary,
    )
    Text(
      text = "$categoryCount categories",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textSecondary,
    )
    Spacer(Modifier.height(10.dp))
  }
}

@Composable
private fun CategoryChipsXugar(
  categories: List<String>,
  selected: String?,
  onSelect: (String?) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CategoryChipXugar("All", selected == null) { onSelect(null) }
    categories.forEach { c -> CategoryChipXugar(c, selected == c) { onSelect(c) } }
  }
}

@Composable
private fun CategoryChipXugar(label: String, selected: Boolean, onClick: () -> Unit) {
  FocusableTvChip(
    selected = selected,
    label = label,
    tag = "xugar_chip_$label",
    onClick = onClick,
  )
}
