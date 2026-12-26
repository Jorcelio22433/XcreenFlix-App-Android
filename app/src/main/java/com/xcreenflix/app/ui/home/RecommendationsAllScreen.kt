package com.xcreenflix.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xcreenflix.app.data.EpisodesPage
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.MediaKind
import kotlinx.coroutines.CancellationException

data class RecommendationsSpec(
    val kind: MediaKind? = null,
    val genreSlug: String? = null,
    val genreName: String? = null,
    val title: String? = null
)

data class RecommendationsUiState(
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val loading: Boolean = true,
    val error: Boolean = false
)

@Composable
fun RecommendationsAllRoute(
    spec: RecommendationsSpec,
    onBack: () -> Unit,
    initialPage: Int = 1,
    onPageChange: (Int) -> Unit = {},
    onItemClick: (MediaItem) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val repository = remember { HomeRepository() }
    val cache = remember(spec) { mutableMapOf<Int, EpisodesPage>() }
    var page by remember(spec) { mutableIntStateOf(initialPage.coerceAtLeast(1)) }
    var retryToken by remember(spec) { mutableIntStateOf(0) }
    var state by remember(spec) { mutableStateOf(RecommendationsUiState(page = initialPage.coerceAtLeast(1))) }

    LaunchedEffect(page) { onPageChange(page) }

    LaunchedEffect(spec, page, retryToken) {
        val cached = cache[page]
        if (cached != null) {
            state = RecommendationsUiState(
                items = cached.items,
                page = cached.page,
                totalPages = cached.totalPages,
                loading = false,
                error = false
            )
            return@LaunchedEffect
        }
        state = state.copy(page = page, loading = true, error = false)
        try {
            val kind = spec.kind
            val result = if (kind != null) {
                repository.loadRecommendations(kind, spec.genreSlug, page)
            } else {
                repository.loadGenrePage(spec.genreSlug.orEmpty(), page)
            }
            cache[page] = result
            state = RecommendationsUiState(
                items = result.items,
                page = result.page,
                totalPages = result.totalPages,
                loading = false,
                error = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state = state.copy(page = page, loading = false, error = true)
        }
    }

    RecommendationsAllScreen(
        state = state,
        title = spec.title ?: "Recomendados",
        subtitle = spec.genreName ?: "Todos os tipos",
        onBack = onBack,
        onPrev = { if (page > 1 && !state.loading) page -= 1 },
        onNext = { if (page < state.totalPages && !state.loading) page += 1 },
        onRetry = {
            cache.remove(page)
            retryToken += 1
        },
        onItemClick = onItemClick
    )
}

@Composable
private fun RecommendationsAllScreen(
    state: RecommendationsUiState,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val gridState = rememberLazyGridState()
    val seenIds = remember { mutableSetOf<Any>() }
    val showPager = state.totalPages > 1

    LaunchedEffect(state.page) {
        if (state.items.isNotEmpty()) gridState.scrollToItem(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (showPager) Modifier else Modifier.navigationBarsPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.64f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                state.loading && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MorphingLoader()
                    }
                }

                state.error && state.items.isEmpty() -> {
                    EpisodesAllError(onRetry = onRetry)
                }

                !state.loading && !state.error && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sem recomendações de momento.",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }

                else -> {
                    if (state.loading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = Color.White,
                            trackColor = Color.Transparent
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 8.dp,
                            bottom = 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (state.error) {
                            item(key = "page-error", span = { GridItemSpan(maxLineSpan) }) {
                                PageLoadError(onRetry = onRetry)
                            }
                        }
                        itemsIndexed(
                            items = state.items,
                            key = { _, item -> item.slug ?: item.id }
                        ) { index, item ->
                            val animate = remember { seenIds.add(item.slug ?: item.id) }
                            CardEntrance(index = index, animate = animate) {
                                ContentGridCard(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                            }
                        }
                    }
                }
            }

            if (showPager) {
                EpisodesPagerBar(
                    page = state.page,
                    totalPages = state.totalPages,
                    loading = state.loading,
                    onPrev = onPrev,
                    onNext = onNext
                )
            }
        }
    }
}
