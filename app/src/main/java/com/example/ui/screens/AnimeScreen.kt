package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.example.model.AnimeItem
import com.example.model.AnimeSource
import com.example.ui.AnimeUiState
import com.example.ui.AnimeViewModel
import com.example.ui.components.TvSelectableRow
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import androidx.compose.ui.draw.clip

@Composable
fun AnimeScreen(
    viewModel: AnimeViewModel,
    onPlay: (url: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTvPalette.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.refreshSources() }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(
            stringResource(R.string.nav_anime),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.sources.forEach { source ->
                FocusableTvChip(
                    selected = !state.isSearchMode && state.selectedSource == source,
                    label = state.labelFor(source),
                    tag = "anime_source_${source.name}",
                    onClick = { viewModel.selectSource(source) },
                )
            }
        }
        if (!state.isSearchMode && state.selectedSource == AnimeSource.EXPERIMENTAL) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Live", "Movies", "Series").forEach { category ->
                    FocusableTvChip(
                        selected = state.xtreamCategory.equals(category, ignoreCase = true),
                        label = category,
                        tag = "anime_xtream_$category",
                        onClick = { viewModel.selectXtreamCategory(category) },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) viewModel.clearSearch()
                },
                modifier = Modifier.weight(1f).testTag("anime_search_input"),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.anime_search_hint), color = palette.textSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = palette.panelBg,
                    unfocusedContainerColor = palette.panelBg,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accentLight,
                    focusedIndicatorColor = palette.accentLight,
                    unfocusedIndicatorColor = palette.divider,
                ),
            )
            Button(
                onClick = { viewModel.search(query) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.testTag("anime_search_button"),
            ) {
                Text(stringResource(R.string.anime_search))
            }
        }

        Spacer(Modifier.height(8.dp))
        when {
            state.isSearchMode && state.searching -> AnimeLoading(stringResource(R.string.anime_searching_all))
            state.isSearchMode && state.searchError != null -> AnimeMessage(state.searchError.orEmpty(), isError = true)
            state.isSearchMode -> {
                if (state.searchResults.isEmpty()) {
                    AnimeMessage(stringResource(R.string.anime_no_results))
                } else {
                    Text(
                        stringResource(R.string.anime_search_all_results, state.searchResults.size),
                        color = palette.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    AnimeGrid(
                        items = state.searchResults,
                        state = state,
                        onOpen = { viewModel.openDetail(it) },
                    )
                }
            }
            state.feedLoading -> AnimeLoading(stringResource(R.string.anime_loading))
            state.feedError != null && state.feed.isEmpty() -> AnimeMessage(state.feedError.orEmpty(), isError = true)
            state.feed.isEmpty() -> AnimeMessage(stringResource(R.string.anime_empty))
            else -> AnimeGrid(
                items = state.feed,
                state = state,
                onOpen = { viewModel.openDetail(it) },
                showLoadMore = state.hasMore,
                loadingMore = state.loadingMore,
                onLoadMore = { viewModel.loadMore() },
            )
        }
    }

    if (state.detailOpen) {
        AnimeDetailDialog(
            state = state,
            onClose = { viewModel.closeDetail() },
            onSelectEpisode = { viewModel.selectEpisode(it) },
            onPlayServer = { viewModel.playServer(it) { url, title -> onPlay(url, title) } },
        )
    }
}

@Composable
private fun AnimeLoading(label: String) {
    val palette = LocalTvPalette.current
    Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
            Text(label, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AnimeMessage(text: String, isError: Boolean = false) {
    val palette = LocalTvPalette.current
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = if (isError) palette.danger else palette.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AnimeGrid(
    items: List<AnimeItem>,
    state: AnimeUiState,
    onOpen: (AnimeItem) -> Unit,
    showLoadMore: Boolean = false,
    loadingMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
) {
    val palette = LocalTvPalette.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("anime_grid"),
    ) {
        items(items, key = { "${it.source}:${it.id}" }) { item ->
            AnimeCard(
                item = item,
                sourceLabel = state.labelFor(AnimeSource.fromRaw(item.source)),
                onClick = { onOpen(item) },
            )
        }
        if (showLoadMore && onLoadMore != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    FocusableTvChip(
                        selected = false,
                        label = if (loadingMore) stringResource(R.string.anime_loading) else stringResource(R.string.anime_load_more),
                        tag = "anime_load_more",
                        onClick = { if (!loadingMore) onLoadMore() },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeCard(item: AnimeItem, sourceLabel: String, onClick: () -> Unit) {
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
            .semantics {
                role = Role.Button
                contentDescription = "${item.title} ($sourceLabel)"
            }
            .testTag("anime_card_${item.source}_${item.id}"),
    ) {
        if (item.coverUrl.isNotBlank()) {
            AsyncImage(
                model = item.coverUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(palette.panelHeaderBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    item.title.take(2).uppercase(),
                    color = palette.textSecondary,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            item.title,
            color = if (focused) palette.selectedItemText else palette.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(
                sourceLabel.takeIf { it.isNotBlank() },
                item.latestEpisode.takeIf { it > 0 }?.let { "E$it" },
                item.typeLabel.takeIf { it.isNotBlank() && it != "Anime" },
            ).joinToString(" - "),
            color = if (focused) palette.selectedItemText.copy(alpha = 0.72f) else palette.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AnimeDetailDialog(
    state: AnimeUiState,
    onClose: () -> Unit,
    onSelectEpisode: (com.example.model.EpisodeSummary) -> Unit,
    onPlayServer: (com.example.model.VideoServerOption) -> Unit,
) {
    val palette = LocalTvPalette.current
    val item = state.detailItem
    val detail = state.detail
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.panelBg,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.92f).widthIn(max = 1000.dp),
        ) {
            Column(modifier = Modifier.fillMaxHeight().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        detail?.title ?: item?.title ?: stringResource(R.string.nav_anime),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FocusableTvChip(
                        selected = false,
                        label = stringResource(R.string.close),
                        tag = "anime_detail_close",
                        onClick = onClose,
                    )
                }
                Spacer(Modifier.height(12.dp))
                when {
                    state.detailLoading -> AnimeLoading(stringResource(R.string.anime_loading_detail))
                    state.detailError != null -> AnimeMessage(state.detailError.orEmpty(), isError = true)
                    detail == null -> AnimeMessage(stringResource(R.string.anime_no_detail))
                    else -> Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val cover = detail.coverUrl.ifBlank { item?.coverUrl.orEmpty() }
                                if (cover.isNotBlank()) {
                                    AsyncImage(
                                        model = cover,
                                        contentDescription = detail.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.width(120.dp).height(170.dp).clip(RoundedCornerShape(8.dp)),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (detail.status.isNotBlank()) {
                                        Text(detail.status, color = palette.accentLight, style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (detail.genres.isNotEmpty()) {
                                        Text(
                                            detail.genres.joinToString(", "),
                                            color = palette.textSecondary,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        detail.synopsis.ifBlank { stringResource(R.string.anime_no_synopsis) },
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 7,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(R.string.anime_episodes, detail.episodes.size),
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (detail.episodes.isEmpty()) {
                                Text(stringResource(R.string.anime_no_episodes), color = palette.textSecondary)
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                    items(detail.episodes, key = { it.episodeSlug }) { episode ->
                                        TvSelectableRow(
                                            title = "E${episode.episodeNumber} - ${episode.title}",
                                            selected = state.selectedEpisode?.episodeSlug == episode.episodeSlug,
                                            tag = "anime_episode_${episode.episodeNumber}",
                                            onClick = { onSelectEpisode(episode) },
                                        )
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Text(
                                stringResource(R.string.anime_servers),
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(6.dp))
                            when {
                                state.selectedEpisode == null -> Text(
                                    stringResource(R.string.anime_select_episode),
                                    color = palette.textSecondary,
                                )
                                state.serversLoading -> AnimeLoading(stringResource(R.string.anime_loading_servers))
                                state.serversError != null -> AnimeMessage(state.serversError.orEmpty(), isError = true)
                                state.episodeServers.isEmpty() -> AnimeMessage(stringResource(R.string.anime_no_servers))
                                else -> LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                    items(state.episodeServers, key = { "${it.serverName}:${it.audioLang}:${it.embedUrl}" }) { server ->
                                        TvSelectableRow(
                                            title = server.serverName,
                                            subtitle = server.audioLang.takeIf { it.isNotBlank() },
                                            tag = "anime_server_${server.serverName}",
                                            onClick = { onPlayServer(server) },
                                        )
                                    }
                                }
                            }
                            if (state.resolvingServer) {
                                Spacer(Modifier.height(8.dp))
                                AnimeLoading(stringResource(R.string.anime_resolving))
                            }
                            state.playError?.let { error ->
                                Spacer(Modifier.height(8.dp))
                                Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
