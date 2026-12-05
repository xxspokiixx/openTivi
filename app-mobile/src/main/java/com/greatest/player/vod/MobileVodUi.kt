package com.greatest.player.vod

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.greatest.player.R
import com.greatest.player.core.data.db.VodEntity
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.vod.SeriesInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Mobile VOD entry point: one tab holds the movie/show catalog and its detail screen. */
@Composable
fun MobileVodScreen(viewModel: VodViewModel, modifier: Modifier = Modifier) {
    var kind by remember { mutableStateOf("movie") }
    var selected by remember { mutableStateOf<VodEntity?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selected != null) { selected = null }

    val detail = selected
    if (detail != null) {
        MobileVodDetail(
            item = detail,
            viewModel = viewModel,
            scope = scope,
            onBack = { selected = null },
            onPlay = { url, name ->
                PlayerActivity.start(context, url, name = name, isVod = true, title = name)
            },
            modifier = modifier,
        )
    } else {
        MobileVodCatalog(
            viewModel = viewModel,
            kind = kind,
            onKindChange = { kind = it },
            onOpenDetail = { selected = it },
            modifier = modifier,
        )
    }
}

@Composable
private fun MobileVodCatalog(
    viewModel: VodViewModel,
    kind: String,
    onKindChange: (String) -> Unit,
    onOpenDetail: (VodEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val movies by viewModel.movies.collectAsState()
    val series by viewModel.series.collectAsState()
    val movieCategories by viewModel.movieCategories.collectAsState()
    val seriesCategories by viewModel.seriesCategories.collectAsState()
    val activePlaylistId by viewModel.activePlaylistId.collectAsState()
    val scope = rememberCoroutineScope()
    var category by remember(kind) { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

    val items = if (kind == "movie") movies else series
    val categories = if (kind == "movie") movieCategories else seriesCategories
    val visible = remember(items, category) {
        if (category == null) items else items.filter { it.categoryName == category }
    }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = kind == "movie",
                onClick = { onKindChange("movie") },
                label = { Text(stringResource(R.string.vod_movies)) },
            )
            FilterChip(
                selected = kind == "series",
                onClick = { onKindChange("series") },
                label = { Text(stringResource(R.string.vod_shows)) },
            )
            if (activePlaylistId != null) {
                TextButton(onClick = {
                    status = context.getString(R.string.vod_loading)
                    scope.launch {
                        status = viewModel.syncCatalog().fold(
                            onSuccess = { context.getString(R.string.vod_loaded, it) },
                            onFailure = { context.getString(R.string.vod_error, it.message) },
                        )
                    }
                }) { Text(stringResource(R.string.vod_sync)) }
            }
        }

        if (categories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { candidate ->
                    FilterChip(
                        selected = category == candidate,
                        onClick = { category = if (category == candidate) null else candidate },
                        label = { Text(candidate, maxLines = 1) },
                    )
                }
            }
        }

        if (status.isNotBlank()) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (visible.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.vod_empty),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.vod_configure_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = { it.id }) { item ->
                    VodPosterCard(item) { onOpenDetail(item) }
                }
            }
        }
    }
}

@Composable
private fun VodPosterCard(item: VodEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = item.imdbPoster ?: item.icon,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(Modifier.padding(8.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(item.year, item.rating?.let { stringResource(R.string.vod_rating, it) })
                .joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MobileVodDetail(
    item: VodEntity,
    viewModel: VodViewModel,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onPlay: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var current by remember(item.id) { mutableStateOf(item) }
    var seriesInfo by remember(item.id) { mutableStateOf<SeriesInfo?>(null) }
    var selectedSeason by remember(item.id) { mutableStateOf(1) }
    var error by remember { mutableStateOf("") }
    val noPlayableUrl = stringResource(R.string.vod_no_url)

    LaunchedEffect(item.id) {
        runCatching { viewModel.fetchDetails(item) }.getOrNull()?.let { details ->
            current = current.copy(
                plot = details.plot ?: current.plot,
                cast = details.cast ?: current.cast,
                director = details.director ?: current.director,
                genre = details.genre ?: current.genre,
                year = details.year ?: current.year,
                backdrops = details.backdrops.joinToString(",").ifBlank { current.backdrops },
            )
        }
        if (item.kind == "series") {
            val info = runCatching { viewModel.seriesInfo(item) }.getOrNull()
            seriesInfo = info
            selectedSeason = info?.episodes?.firstOrNull()?.season ?: 1
        }
    }

    val backdrop = current.backdrops?.split(",")?.firstOrNull().takeUnless { it.isNullOrBlank() }
        ?: current.imdbPoster ?: current.icon

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        TextButton(onClick = onBack) { Text("← ${stringResource(R.string.vod_back)}") }
        if (!backdrop.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = backdrop,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        Text(
            text = current.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val meta = listOfNotNull(
            current.year,
            current.genre,
            current.imdbRating?.let { stringResource(R.string.vod_imdb_rating, it) }
                ?: current.rating?.let { stringResource(R.string.vod_rating, it) },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = current.plot ?: stringResource(R.string.vod_no_synopsis),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val cast = current.cast
        if (!cast.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.vod_cast, cast), style = MaterialTheme.typography.bodyMedium)
        }
        val director = current.director
        if (!director.isNullOrBlank()) {
            Text(stringResource(R.string.vod_director, director), style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(16.dp))
        if (item.kind == "movie") {
            Button(onClick = {
                scope.launch {
                    val url = viewModel.streamUrl(current)
                    if (url != null) onPlay(url, current.title) else error = noPlayableUrl
                }
            }) { Text(stringResource(R.string.vod_play)) }
        } else {
            val info = seriesInfo
            Text(
                text = stringResource(R.string.vod_episodes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            if (info == null || info.episodes.isEmpty()) {
                Text(
                    text = stringResource(R.string.vod_no_episodes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    info.episodes.map { it.season }.distinct().sorted().forEach { season ->
                        FilterChip(
                            selected = season == selectedSeason,
                            onClick = { selectedSeason = season },
                            label = { Text("$season") },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                info.episodes.filter { it.season == selectedSeason }.forEach { episode ->
                    EpisodeCard(
                        item = current,
                        episode = episode,
                        onClick = {
                            scope.launch {
                                val url = viewModel.episodeUrl(current, episode.id)
                                if (url != null) {
                                    onPlay(url, "${current.title} S${episode.season}E${episode.number}")
                                } else {
                                    error = noPlayableUrl
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun EpisodeCard(item: VodEntity, episode: com.greatest.player.core.vod.SeriesEpisode, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .height(64.dp)
                    .fillMaxWidth(0.28f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AsyncImage(
                    model = episode.image ?: item.icon,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.vod_episode_label,
                        episode.season,
                        episode.number,
                        episode.title,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                episode.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                    Text(
                        text = overview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
