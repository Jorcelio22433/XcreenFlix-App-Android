package com.xcreenflix.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.GenreCard
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class GenresUiState(
    val items: List<GenreCard> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
    val offline: Boolean = false
)

private const val GENRES_OFFLINE_MESSAGE =
    "Verifique sua conexão com a internet e tente novamente. " +
        "Se você acabou de trocar entre Wi-Fi e dados móveis, aguarde alguns segundos."

@Composable
fun GenresRoute(
    searchActive: Boolean,
    searchQuery: String,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onSearchSubmit: (String) -> Unit,
    onHomeClick: () -> Unit,
    onJogosClick: () -> Unit,
    onGenreClick: (GenreCard) -> Unit,
    onPedidosClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    BackHandler(enabled = searchActive) { onSearchClose() }
    BackHandler(enabled = !searchActive) { onHomeClick() }

    val repository = remember { HomeRepository() }
    val cachedGenres = remember { repository.cachedGenres() }
    var retryToken by remember { mutableIntStateOf(0) }
    var state by remember {
        mutableStateOf(
            GenresUiState(
                items = cachedGenres,
                loading = cachedGenres.isEmpty()
            )
        )
    }

    LaunchedEffect(retryToken) {
        if (retryToken == 0 && state.items.isNotEmpty()) return@LaunchedEffect
        val force = retryToken > 0
        val retryingWithoutContent = state.items.isEmpty() && state.error
        state = state.copy(
            loading = true,
            error = retryingWithoutContent && state.error,
            offline = retryingWithoutContent && state.offline
        )
        try {
            val genres = repository.loadGenres(force = force)
            state = GenresUiState(items = genres, loading = false, error = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state = state.copy(
                loading = false,
                error = true,
                offline = isOfflineError(e)
            )
        }
    }

    GenresScreen(
        state = state,
        searchActive = searchActive,
        searchQuery = searchQuery,
        onSearchClick = onSearchClick,
        onSearchQueryChange = onSearchQueryChange,
        onSearchClose = onSearchClose,
        onSearchSubmit = onSearchSubmit,
        onRefresh = { if (!state.loading) retryToken += 1 },
        onHomeClick = onHomeClick,
        onJogosClick = onJogosClick,
        onGenreClick = onGenreClick,
        onPedidosClick = onPedidosClick,
        onHistoryClick = onHistoryClick
    )
}

@Composable
private fun GenresScreen(
    state: GenresUiState,
    searchActive: Boolean,
    searchQuery: String,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onSearchSubmit: (String) -> Unit,
    onRefresh: () -> Unit,
    onHomeClick: () -> Unit,
    onJogosClick: () -> Unit,
    onGenreClick: (GenreCard) -> Unit,
    onPedidosClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    val gridState = rememberLazyGridState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showSoon(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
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
        ) {
            if (searchActive) {
                Spacer(Modifier.height(54.dp))
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopBarIcon(
                        icon = Icons.Rounded.Settings,
                        description = "Definições",
                        onClick = { showSoon("Definições na próxima etapa.") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TopBarIcon(
                            icon = Icons.Rounded.History,
                            description = "Histórico",
                            onClick = onHistoryClick
                        )
                        TopBarIcon(
                            icon = Icons.Rounded.Search,
                            description = "Pesquisar",
                            onClick = onSearchClick
                        )
                    }
                }
            }

            when {
                state.error && state.items.isEmpty() -> {
                    ErrorState(
                        title = if (state.offline) "Sem conexão" else "Não foi possível abrir os gêneros",
                        message = if (state.offline) GENRES_OFFLINE_MESSAGE
                        else "Ocorreu um erro ao carregar os gêneros. Tente novamente.",
                        offline = state.offline,
                        onRetry = onRefresh,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                state.loading && state.items.isEmpty() -> {
                    GenreGridShimmer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                !state.loading && !state.error && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sem géneros de momento.",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 8.dp,
                            bottom = 176.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.error) {
                            item(key = "genres-error", span = { GridItemSpan(maxLineSpan) }) {
                                PageLoadError(onRetry = onRefresh)
                            }
                        }
                        itemsIndexed(
                            items = state.items,
                            key = { _, genre -> genre.slug }
                        ) { _, genre ->
                            GenreGridCard(
                                genre = genre,
                                onClick = { onGenreClick(genre) }
                            )
                        }
                    }
                }
            }
        }

        if (searchActive) {
            HomeSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                onBack = onSearchClose,
                onSubmit = onSearchSubmit,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        BottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedIndex = 1,
            onSelect = { index ->
                when (index) {
                    0 -> onHomeClick()
                    1 -> {}
                    2 -> onJogosClick()
                    3 -> showSoon("Downloads na próxima etapa.")
                    else -> showSoon("Conta na próxima etapa.")
                }
            }
        )

        if (!searchActive) {
            TvPedidosFab(
                onClick = onPedidosClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 104.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp, start = 20.dp, end = 20.dp)
        )
    }
}

private fun isOfflineError(error: Exception): Boolean =
    error is UnknownHostException ||
        error is ConnectException ||
        error is SocketTimeoutException ||
        (error is IOException && error !is HttpException)

@Composable
private fun rememberGenreShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "genre-shimmer")
    val x by transition.animateFloat(
        initialValue = -520f,
        targetValue = 1320f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "genre-shimmer-x"
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFF16161A),
            Color(0xFF34343C),
            Color(0xFF16161A)
        ),
        start = Offset(x, 0f),
        end = Offset(x + 480f, 240f)
    )
}

@Composable
private fun GenreGridShimmer(
    modifier: Modifier = Modifier
) {
    val brush = rememberGenreShimmerBrush()
    val shape = RoundedCornerShape(10.dp)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = 176.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(8) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .clip(shape)
                    .background(brush)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            )
        }
    }
}

@Composable
private fun GenreGridCard(
    genre: GenreCard,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.35f)
            .clip(shape)
            .background(XfSurface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(onClick = onClick)
    ) {
        val backdrop = genre.backdropUrl
        if (!backdrop.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(backdrop)
                    .crossfade(250)
                    .build(),
                contentDescription = genre.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp)
                    )
                },
                error = { GenreBackdropFallback() }
            )
        } else {
            GenreBackdropFallback()
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.04f),
                        0.45f to Color.Black.copy(alpha = 0.18f),
                        1.00f to Color.Black.copy(alpha = 0.94f)
                    )
                )
        )

        Text(
            text = genre.name,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 19.sp
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, end = 52.dp, bottom = 12.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f))
                .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GenreBackdropFallback() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF24242A), Color(0xFF0B0B0D))
                )
            )
    )
}
