package com.greatest.player.tv.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.greatest.player.core.data.db.VodEntity
import com.greatest.player.core.playlists.VodRepository
import com.greatest.player.core.vod.MetadataClient
import com.greatest.player.core.vod.VodPrefs
import com.greatest.player.tv.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * VOD screens in the style of the TiviMate reference (3.webp): poster rows grouped by
 * category, plus a detail view with backdrop and IMDb metadata. Root navigation lives in
 * TvMainActivity; this file owns only the VOD content.
 */
@Composable
fun TvVodScreen(
    kind: String,
    repository: VodRepository,
    metadata: MetadataClient,
    prefs: VodPrefs,
    scope: CoroutineScope,
    onOpenDetail: (VodEntity) -> Unit,
) {
    val context = LocalContext.current
    val items by repository.observe(kind).collectAsState(emptyList())
    val categories by repository.observeCategories(kind).collectAsState(emptyList())
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val visible = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.title.contains(query, true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        stringResource(
                            if (kind == "movie") R.string.vod_search_movies else R.string.vod_search_series,
                        ),
                    )
                },
                singleLine = true,
                modifier = Modifier.width(420.dp),
            )
            TextButton(onClick = {
                status = context.getString(R.string.vod_loading_catalog)
                scope.launch {
                    val result = repository.syncCatalog()
                    status = result.fold(
                        onSuccess = { context.getString(R.string.vod_loaded_items, it) },
                        onFailure = { context.getString(R.string.vod_error, it.message) },
                    )
                }
            }) {
                Text(
                    if (status == stringResource(R.string.vod_loading_catalog)) {
                        stringResource(R.string.vod_loading)
                    } else {
                        stringResource(R.string.vod_sync_catalog)
                    },
                )
            }
            Text(
                text = status.ifBlank {
                    stringResource(R.string.vod_counts, items.size, categories.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (visible.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (items.isEmpty()) {
                            stringResource(R.string.vod_empty)
                        } else {
                            stringResource(R.string.vod_no_matches)
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.vod_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            categories.forEach { category ->
                val rowItems = visible.filter { it.categoryName == category }
                if (rowItems.isNotEmpty()) {
                    item(key = "header-$category") {
                        Text(
                            text = stringResource(
                                if (kind == "movie") {
                                    R.string.vod_category_header_movie
                                } else {
                                    R.string.vod_category_header_series
                                },
                                category,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    item(key = "row-$category") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(rowItems, key = { "card-${it.id}" }) { item ->
                                VodPosterCard(item) { onOpenDetail(item) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VodPosterCard(item: VodEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(width = 140.dp, height = 190.dp)
                .clip(RoundedCornerShape(8.dp))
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
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(item.year, item.rating?.let {
                stringResource(R.string.vod_rating, it)
            }).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
fun TvVodDetail(
    item: VodEntity,
    repository: VodRepository,
    metadata: MetadataClient,
    prefs: VodPrefs,
    scope: CoroutineScope,
    onBack: () -> Unit,
    /** The title is forwarded to the player so VOD sessions get the full overlay. */
    onPlay: (url: String, title: String) -> Unit,
) {
    val context = LocalContext.current
    var current by remember(item.id) { mutableStateOf(item) }
    var error by remember { mutableStateOf("") }
    var seriesInfo by remember(item.id) {
        mutableStateOf<com.greatest.player.core.vod.SeriesInfo?>(null)
    }
    var selectedSeason by remember(item.id) { mutableStateOf(1) }

    // Synopsis/cast from the panel and identity/poster from IMDb, both on open.
    androidx.compose.runtime.LaunchedEffect(item.id) {
        runCatching { repository.fetchDetails(item) }.getOrNull()?.let { details ->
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
            seriesInfo = runCatching { repository.seriesInfo(item) }.getOrNull()
            seriesInfo?.episodes?.let { episodes ->
                selectedSeason = episodes.firstOrNull { it.season == 1 }?.season
                    ?: episodes.firstOrNull()?.season ?: 1
            }
        }
        val found = metadata.lookup(
            title = item.title,
            year = item.year,
            kind = item.kind,
            omdbKey = prefs.omdbKey.value,
        )
        if (found != null) {
            repository.saveMetadata(
                item,
                found.imdbId,
                found.poster,
                found.rating,
                found.plot,
            )
            current = current.copy(
                imdbId = found.imdbId ?: current.imdbId,
                imdbPoster = found.poster ?: current.imdbPoster,
                imdbRating = found.rating ?: current.imdbRating,
                plot = found.plot ?: current.plot,
            )
        }
    }

    val backdrop = current.backdrops?.split(",")?.firstOrNull().takeUnless { it.isNullOrBlank() }
        ?: current.imdbPoster ?: current.icon
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.vod_back)) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.BottomStart,
        ) {
            AsyncImage(
                model = backdrop,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color.White,
                )
                Text(
                    text = listOfNotNull(
                        current.year,
                        current.genre,
                        current.imdbRating?.let { stringResource(R.string.vod_imdb_rating, it) }
                            ?: current.rating?.let { stringResource(R.string.vod_rating, it) },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = current.plot ?: stringResource(R.string.vod_no_synopsis),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!current.cast.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.vod_cast, current.cast.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (!current.director.isNullOrBlank()) {
            Text(
                stringResource(R.string.vod_director, current.director.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (!current.imdbId.isNullOrBlank()) {
            Text(
                stringResource(R.string.vod_imdb_id, current.imdbId.orEmpty()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (seriesInfo != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.vod_seasons),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                seriesInfo!!.episodes.map { it.season }.distinct().sorted().forEach { season ->
                    TextButton(onClick = { selectedSeason = season }) {
                        Text(
                            if (season == selectedSeason) {
                                stringResource(R.string.vod_season_selected, season)
                            } else {
                                "$season"
                            },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                seriesInfo!!.episodes.filter { it.season == selectedSeason }.forEach { episode ->
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                scope.launch {
                                    val url = repository.episodeUrl(current, episode.id)
                                    if (url != null) {
                                        onPlay(
                                            url,
                                            context.getString(
                                                R.string.vod_episode_title,
                                                current.title,
                                                episode.season,
                                                episode.number,
                                            ),
                                        )
                                    } else {
                                        error = context.getString(R.string.vod_no_url)
                                    }
                                }
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                            AsyncImage(
                                model = episode.image ?: current.icon,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                            Text(
                                text = stringResource(
                                    R.string.vod_episode_label,
                                    episode.season,
                                    episode.number,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val overview = episode.overview
                            if (!overview.isNullOrBlank()) {
                                Text(
                                    text = overview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!episode.aired.isNullOrBlank()) {
                                Text(
                                    text = episode.aired!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                scope.launch {
                    val url = repository.streamUrl(current)
                    if (url != null) onPlay(url, current.title) else {
                        error = context.getString(R.string.vod_no_url)
                    }
                }
            }) { Text(stringResource(R.string.vod_play)) }
            if (!current.imdbId.isNullOrBlank()) {
                val context = androidx.compose.ui.platform.LocalContext.current
                TextButton(onClick = {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://www.imdb.com/title/${current.imdbId}/"),
                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }) { Text(stringResource(R.string.vod_imdb_page)) }
            }
        }
        if (error.isNotBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}
