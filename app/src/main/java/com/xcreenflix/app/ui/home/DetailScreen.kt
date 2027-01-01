package com.xcreenflix.app.ui.home

import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.blur
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import kotlinx.coroutines.delay
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.CastMember
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaDetail
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.WatchProgressEntry
import com.xcreenflix.app.data.WatchProgressStore
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfOnGold
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DetailRoute(
    item: MediaItem,
    onBack: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit = {},
    onSeeAllRecommendations: (RecommendationsSpec) -> Unit = {},
    onDetailLoaded: (MediaItem) -> Unit = {},
    onInternalDownload: (DownloadEntry) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val progressFlow = remember(context) { WatchProgressStore.entries(context) }
    val progressEntries by progressFlow.collectAsStateWithLifecycle()
    val repository = remember { HomeRepository() }
    // temporada escolhida por série, mantida depois de fechar o app
    val seasonPrefs = remember(context) {
        context.getSharedPreferences("temporadas", android.content.Context.MODE_PRIVATE)
    }
    var retryToken by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<MediaDetail?>(null) }
    var recommendations by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var selectedSeason by remember(item.id) { mutableStateOf<Int?>(null) }
    var requestedSeason by remember(item.id) { mutableStateOf<Int?>(null) }
    var seasonEpisodes by remember(item.id) { mutableStateOf<List<MediaItem>>(emptyList()) }
    var seasonLoading by remember(item.id) { mutableStateOf(false) }
    var seasonError by remember(item.id) { mutableStateOf(false) }
    var seasonRetryToken by remember(item.id) { mutableIntStateOf(0) }
    var playbackRequest by remember(item.id) { mutableStateOf<PlaybackRequest?>(null) }
    var downloadRequest by remember(item.id) { mutableStateOf<DownloadRequest?>(null) }
    var multiDownloadRequest by remember(item.id) {
        mutableStateOf<MultiEpisodeDownloadRequest?>(null)
    }

    LaunchedEffect(item.id, item.slug, retryToken) {
        loading = true
        error = false
        detail = null
        recommendations = emptyList()
        selectedSeason = null
        requestedSeason = null
        seasonEpisodes = emptyList()
        seasonLoading = false
        seasonError = false
        seasonRetryToken = 0
        try {
            val loaded = repository.loadDetails(item)
            detail = loaded
            onDetailLoaded(loaded.item)
            val initial = loaded.defaultSeason ?: loaded.seasons.firstOrNull()?.number
            val saved = runCatching { seasonPrefs.getInt(item.id.toString(), -1) }.getOrDefault(-1)
            val chosen = loaded.seasons.firstOrNull { it.number == saved }?.number ?: initial
            selectedSeason = chosen
            // os episódios recebidos são da temporada padrão; a guardada carrega ao abrir a lista
            seasonEpisodes = if (chosen == initial) loaded.episodes else emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    LaunchedEffect(seasonRetryToken, item.id, item.slug) {
        if (seasonRetryToken == 0) return@LaunchedEffect
        val target = requestedSeason ?: return@LaunchedEffect
        if (!seasonError && seasonEpisodes.isNotEmpty() &&
            seasonEpisodes.firstOrNull()?.seasonNumber == target
        ) {
            seasonLoading = false
            return@LaunchedEffect
        }
        seasonLoading = true
        seasonError = false
        seasonEpisodes = emptyList()
        try {
            seasonEpisodes = repository.loadSeasonEpisodes(detail?.item ?: item, target)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            seasonError = true
        } finally {
            seasonLoading = false
        }
    }

    LaunchedEffect(detail?.item?.slug, detail?.genreSlugs?.firstOrNull()) {
        val loaded = detail ?: return@LaunchedEffect
        recommendations = runCatching {
            repository.loadRecommendations(
                kind = loaded.item.kind,
                genreSlug = loaded.genreSlugs.firstOrNull(),
                page = 1
            ).items
        }.getOrDefault(emptyList())
    }

    when {
        detail != null -> {
            val loaded = detail!!
            val itemProgressEntries = progressEntries.filter {
                it.mediaKey == WatchProgressStore.keyOf(loaded.item)
            }
            val progressEntry = itemProgressEntries.firstOrNull {
                !it.completed && it.progress < 0.96f
            }
            fun buildRequest(episode: MediaItem?): PlaybackRequest {
                val target = loaded.item
                val isSeries = episode != null || loaded.seasons.isNotEmpty() || loaded.episodes.isNotEmpty()
                val seasonNumber = episode?.seasonNumber ?: if (isSeries) selectedSeason else null
                val episodeNumber = episode?.episodeNumber
                val displayTitle = if (episode != null && episodeNumber != null) {
                    if (seasonNumber != null) "${seasonNumber}T Episódio $episodeNumber"
                    else "Episódio $episodeNumber"
                } else {
                    target.title
                }
                val resumePosition = itemProgressEntries
                    .firstOrNull { it.matchesEpisode(seasonNumber, episodeNumber) }
                    ?.takeIf {
                        !it.completed &&
                            it.positionMs >= 1000L &&
                            it.positionMs < it.durationMs - 5000L &&
                            it.progress < 0.96f
                    }
                    ?.positionMs
                    ?: 0L
                return PlaybackRequest(
                    item = target,
                    season = seasonNumber,
                    episode = episodeNumber,
                    displayTitle = displayTitle,
                    seasons = if (isSeries) loaded.seasons else emptyList(),
                    episodeItem = episode,
                    artworkUrl = episode?.episodeStillUrl,
                    startPositionMs = resumePosition
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                DetailScreen(
                    detail = loaded,
                    recommendations = recommendations,
                    selectedSeason = selectedSeason,
                    seasonEpisodes = seasonEpisodes,
                    seasonLoading = seasonLoading,
                    seasonError = seasonError,
                    progressEntries = itemProgressEntries,
                    playbackActive = playbackRequest != null,
                    downloadActive = downloadRequest != null || multiDownloadRequest != null,
                    onSelectSeason = { number ->
                        val changed = selectedSeason != number
                        selectedSeason = number
                        if (changed) {
                            requestedSeason = number
                            seasonEpisodes = emptyList()
                            seasonLoading = false
                            seasonError = false
                            seasonRetryToken = 0
                        }
                        runCatching {
                            seasonPrefs.edit().putInt(item.id.toString(), number).apply()
                        }
                    },
                    onRequestEpisodes = {
                        val target = selectedSeason
                        requestedSeason = target
                        if (target != null &&
                            (seasonEpisodes.isEmpty() || seasonEpisodes.firstOrNull()?.seasonNumber != target)
                        ) {
                            seasonLoading = true
                            seasonError = false
                        }
                        seasonRetryToken += 1
                    },
                    onRetrySeason = {
                        requestedSeason = selectedSeason
                        seasonLoading = true
                        seasonError = false
                        seasonRetryToken += 1
                    },
                    onBack = onBack,
                    onPlayClick = { episode ->
                        playbackRequest = buildRequest(episode)
                    },
                    onCastClick = { episode ->
                        playbackRequest = buildRequest(episode).copy(startWithWebCast = true)
                    },
                    onDownloadClick = { episode ->
                        val request = buildRequest(episode)
                        downloadRequest = DownloadRequest(
                            item = request.item,
                            season = request.season,
                            episode = request.episode,
                            displayTitle = request.displayTitle
                        )
                    },
                    onDownloadEpisodes = { episodes ->
                        if (episodes.isNotEmpty()) {
                            multiDownloadRequest = MultiEpisodeDownloadRequest(
                                item = loaded.item,
                                season = selectedSeason
                                    ?: episodes.firstOrNull()?.seasonNumber,
                                episodes = episodes
                            )
                        }
                    },
                    onContinueClick = {
                        progressEntry?.let { playbackRequest = it.toPlaybackRequest() }
                    },
                    onRefresh = {
                        // atualiza em silêncio, sem voltar à tela de carregamento
                        runCatching { repository.loadDetails(item) }.onSuccess { detail = it }
                    },
                    onItemClick = onOpenDetail,
                    onSeeAllRecommendations = {
                        onSeeAllRecommendations(
                            RecommendationsSpec(
                                kind = loaded.item.kind,
                                genreSlug = loaded.genreSlugs.firstOrNull(),
                                genreName = loaded.genres.firstOrNull()
                            )
                        )
                    }
                )
                PlaybackHost(
                    request = playbackRequest,
                    onClose = { playbackRequest = null }
                )
                DownloadHost(
                    request = downloadRequest,
                    onClose = { downloadRequest = null },
                    onInternalDownload = onInternalDownload
                )
                MultiEpisodeDownloadHost(
                    request = multiDownloadRequest,
                    onClose = { multiDownloadRequest = null },
                    onInternalDownload = onInternalDownload
                )
            }
        }

        error -> DetailErrorScreen(item = item, onBack = onBack, onRetry = { retryToken += 1 })

        else -> DetailLoadingScreen(item = item, onBack = onBack)
    }
}

@Composable
private fun DetailLoadingScreen(
    item: MediaItem,
    onBack: () -> Unit
) {
    // a imagem aparece primeiro e o "vidro" surge por cima
    val glass = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        glass.animateTo(1f, tween(700, delayMillis = 250))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val image = item.backdropHighUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
        if (!image.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(image)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur((12f * glass.value).dp) // o desfoque só existe no Android 12+
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = glass.value }
                .background(Color.Black.copy(alpha = 0.45f))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.04f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    )
                )
        )
        MorphingLoader(
            modifier = Modifier.align(Alignment.Center)
        )
        DetailBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )
    }
}

@Composable
private fun DetailErrorScreen(
    item: MediaItem,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(520))
    }
    val pulse by rememberInfiniteTransition(label = "detailErrorPulse").animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "detailErrorButton"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        DetailBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 28f
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Não foi possível carregar os detalhes.",
                style = MaterialTheme.typography.bodyMedium,
                color = XfMuted
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = XfGold,
                    contentColor = XfOnGold
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text("Tentar novamente")
            }
        }
    }
}

@Composable
private fun DetailBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassIconButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        description = "Voltar",
        onClick = onClick,
        modifier = modifier
    )
}

/** Botão redondo de vidro: fundo branco translúcido e borda fina. */
@Composable
private fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 38.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(
    detail: MediaDetail,
    recommendations: List<MediaItem>,
    selectedSeason: Int?,
    seasonEpisodes: List<MediaItem>,
    seasonLoading: Boolean,
    progressEntries: List<WatchProgressEntry> = emptyList(),
    playbackActive: Boolean,
    downloadActive: Boolean,
    seasonError: Boolean,
    onSelectSeason: (Int) -> Unit,
    onRequestEpisodes: () -> Unit,
    onRetrySeason: () -> Unit,
    onBack: () -> Unit,
    onPlayClick: (MediaItem?) -> Unit,
    onCastClick: (MediaItem?) -> Unit,
    onDownloadClick: (MediaItem?) -> Unit,
    onDownloadEpisodes: (List<MediaItem>) -> Unit = {},
    onContinueClick: () -> Unit = {},
    onRefresh: suspend () -> Unit = {},
    onItemClick: (MediaItem) -> Unit = {},
    onSeeAllRecommendations: () -> Unit = {}
) {
    val item = detail.item
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 84.dp.toPx() }
    val maxPullPx = thresholdPx * 1.8f
    var pullPx by remember { mutableFloatStateOf(0f) }
    var refreshing by remember { mutableStateOf(false) }
    var touching by remember { mutableStateOf(false) }

    val pullConnection = remember(thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // ao empurrar de volta para cima, primeiro some o "puxar"
                if (pullPx > 0f && available.y < 0f && !refreshing) {
                    val next = (pullPx + available.y).coerceAtLeast(0f)
                    val used = next - pullPx
                    pullPx = next
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // sobrou rolagem para baixo = a lista já está no topo (só com o dedo na tela)
                if (touching && !refreshing && available.y > 0f) {
                    pullPx = (pullPx + available.y * 0.5f).coerceAtMost(maxPullPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullPx <= 0f || refreshing) return Velocity.Zero
                if (pullPx >= thresholdPx) {
                    refreshing = true
                    scope.launch {
                        val start = System.currentTimeMillis()
                        runCatching { onRefresh() }
                        val rest = 800L - (System.currentTimeMillis() - start)
                        if (rest > 0) delay(rest)
                        animate(pullPx, 0f, animationSpec = tween(300)) { v, _ -> pullPx = v }
                        refreshing = false
                    }
                    animate(pullPx, thresholdPx * 0.8f, animationSpec = tween(200)) { v, _ -> pullPx = v }
                } else {
                    animate(pullPx, 0f, animationSpec = tween(250)) { v, _ -> pullPx = v }
                }
                return available
            }
        }
    }
    var showSeasons by remember(item.id) { mutableStateOf(false) }
    var showEpisodes by remember(item.id) { mutableStateOf(false) }
    // guardado fora do diálogo para a lista voltar na mesma posição
    val episodesListState = rememberLazyListState()
    LaunchedEffect(selectedSeason) {
        episodesListState.scrollToItem(0)
    }
    BackHandler(enabled = showEpisodes && !playbackActive && !downloadActive) {
        showEpisodes = false
    }
    var isFavorite by remember(item.id) { mutableStateOf(false) }
    val repository = remember { HomeRepository() }
    var selectedPerson by remember(item.id) { mutableStateOf<CastMember?>(null) }
    var personItems by remember(item.id) { mutableStateOf<List<MediaItem>>(emptyList()) }
    var personLoading by remember(item.id) { mutableStateOf(false) }
    var personError by remember(item.id) { mutableStateOf(false) }
    var personRetry by remember(item.id) { mutableIntStateOf(0) }
    var personPhoto by remember(item.id) { mutableStateOf<String?>(null) }
    var personDisplayName by remember(item.id) { mutableStateOf<String?>(null) }

    val crew: List<CastMember> = remember(detail.cast, detail.directors) {
        detail.cast + detail.directors.map { CastMember(name = it, character = "Direção") }
    }
    val hasCrew = crew.isNotEmpty()
    val hasRecommendations = recommendations.isNotEmpty()
    val progressEntry = remember(progressEntries) {
        progressEntries.firstOrNull { !it.completed && it.progress < 0.96f }
    }
    val resumeProgress = progressEntry?.progress?.coerceIn(0f, 1f)?.takeIf { it > 0f }

    LaunchedEffect(selectedPerson, personRetry) {
        val person = selectedPerson ?: return@LaunchedEffect
        personLoading = true
        personError = false
        personItems = emptyList()
        personDisplayName = person.name
        personPhoto = person.profilePath
        try {
            val credits = repository.loadPersonCredits(person)
            personItems = credits.items
            personDisplayName = credits.name ?: person.name
            personPhoto = credits.photo ?: person.profilePath
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            personError = true
        } finally {
            personLoading = false
        }
    }

    BackHandler(enabled = selectedPerson != null) {
        selectedPerson = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(entrance())
            .pointerInput(Unit) {
                // só observa se há um dedo na tela (não consome nada)
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touching = true
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                    touching = false
                }
            }
            .nestedScroll(pullConnection)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 126.dp)
        ) {
            item(key = "header") {
                DetailHeader(
                    item = item,
                    isFavorite = isFavorite,
                    onToggleFavorite = { isFavorite = !isFavorite },
                    onBack = onBack,
                    zoom = { 1f + 0.25f * (pullPx / maxPullPx) }
                )
            }

            item(key = "info") {
                DetailInfo(detail = detail)
            }

            if (hasCrew) {
                item(key = "cast") {
                    CastSection(
                        crew = crew,
                        onPersonClick = { selectedPerson = it }
                    )
                }
            }

            if (hasRecommendations) {
                item(key = "recommendations") {
                    Box(modifier = entrance(delayMillis = 300)) {
                        RecommendationsSection(
                            items = recommendations,
                            onItemClick = onItemClick,
                            onSeeAllClick = onSeeAllRecommendations
                        )
                    }
                }
            }

        }

        PullIndicator(
            progress = { (pullPx / thresholdPx).coerceIn(0f, 1f) },
            offsetPx = { pullPx * 0.35f },
            refreshing = refreshing,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.35f to Color.Black.copy(alpha = 0.86f),
                        1f to Color.Black
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (detail.seasons.isNotEmpty() || detail.episodes.isNotEmpty()) {
                if (detail.seasons.isNotEmpty()) {
                    DetailPillButton(
                        text = detail.seasons.firstOrNull { it.number == selectedSeason }?.name
                            ?: detail.seasons.firstOrNull()?.name
                            ?: "Temporada",
                        showPlayIcon = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showEpisodes = false
                            showSeasons = true
                        }
                    )
                }
                DetailPillButton(
                    text = "Ver episódios",
                    showPlayIcon = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        showSeasons = false
                        showEpisodes = true
                        onRequestEpisodes()
                    }
                )
            } else {
                DetailPillButton(
                    text = "Assistir",
                    showPlayIcon = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlayClick(null) }
                )
            }

            // download só em filmes; séries baixam por episódio
            if (detail.seasons.isEmpty() && detail.episodes.isEmpty()) {
                DetailPillButton(
                    text = "Baixar",
                    leadingIcon = Icons.Rounded.Download,
                    showPlayIcon = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onDownloadClick(null) }
                )
            }

            if (resumeProgress != null) {
                ContinueWatchingButton(
                    progress = resumeProgress,
                    positionMs = progressEntry?.positionMs ?: 0L,
                    onClick = onContinueClick
                )
            }
        }

        selectedPerson?.let { person ->
            PersonCreditsOverlay(
                person = person,
                displayName = personDisplayName ?: person.name,
                photoUrl = personPhoto ?: person.profilePath,
                items = personItems,
                loading = personLoading,
                error = personError,
                onRetry = { personRetry += 1 },
                onClose = { selectedPerson = null },
                onItemClick = { media ->
                    onItemClick(media)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showSeasons && !playbackActive && !downloadActive) {
        ModalBottomSheet(
            onDismissRequest = { showSeasons = false },
            containerColor = Color(0xFF141417)
        ) {
            SheetShimmer(rows = detail.seasons.size, rowHeight = 52.dp, loading = false) {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    itemsIndexed(detail.seasons) { _, season ->
                        Text(
                            text = season.name,
                            color = if (season.number == selectedSeason) Color.White else Color.White.copy(alpha = 0.62f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSeasons = false
                                    showEpisodes = false
                                    onSelectSeason(season.number)
                                }
                                .padding(horizontal = 24.dp, vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }

    // tela cheia de episódios com entrada deslizante
    AnimatedVisibility(
        visible = showEpisodes,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(340, easing = FastOutSlowInEasing)
        ) + fadeIn(tween(220)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(280, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(180))
    ) {
        val seasonTitle = detail.seasons.firstOrNull { it.number == selectedSeason }?.name
            ?: selectedSeason?.let { "Temporada $it" }
        EpisodesFullScreen(
            series = detail.item,
            seriesTitle = item.title,
            seasonTitle = seasonTitle,
            episodes = seasonEpisodes,
            seriesAudios = detail.item.audios,
            loading = seasonLoading,
            error = seasonError,
            progressEntries = progressEntries,
            listState = episodesListState,
            onBack = { showEpisodes = false },
            onRetry = onRetrySeason,
            onPlay = { episode -> onPlayClick(episode) },
            onCast = { episode -> onCastClick(episode) },
            onDownload = { episode -> onDownloadClick(episode) },
            onDownloadEpisodes = onDownloadEpisodes
        )
    }
}

@Composable
private fun SheetShimmer(
    rows: Int,
    rowHeight: Dp,
    loading: Boolean = false,
    content: @Composable () -> Unit
) {
    Crossfade(targetState = loading, animationSpec = tween(350), label = "sheet") { isLoading ->
        if (isLoading) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                repeat(rows.coerceIn(1, 6)) {
                    BlackShimmer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .height(rowHeight),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        } else {
            content()
        }
    }
}

@Composable
private fun ContinueWatchingButton(
    progress: Float,
    positionMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "continueProgress"
    )
    val heartbeat = rememberInfiniteTransition(label = "continueHeartbeat")
    val beat by heartbeat.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1800
                0f at 0
                1f at 150
                0f at 330
                0.6f at 430
                0f at 610
                0f at 1800
            }
        ),
        label = "continueHeartbeatScale"
    )
    val timeLabel = formatProgressTime(positionMs)
    Box(
        modifier = modifier
            .size(52.dp)
            .graphicsLayer {
                val pulse = 1f + beat * 0.08f
                scaleX = pulse
                scaleY = pulse
            }
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.dp.toPx()
            val arcSize = Size(
                width = size.width - strokePx,
                height = size.height - strokePx
            )
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = timeLabel,
                    color = Color.White,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun formatProgressTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Composable
private fun DetailPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPlayIcon: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        leadingIcon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showPlayIcon) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = XfRed,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailCircleAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    GlassIconButton(
        icon = icon,
        description = description,
        onClick = onClick,
        tint = tint,
        size = 52.dp
    )
}

@Composable
private fun DetailHeader(
    item: MediaItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    zoom: () -> Float = { 1f }
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    ) {
      // imagem + degradê juntos: o zoom fica preso à área do cabeçalho
      Box(
        modifier = Modifier
            .matchParentSize()
            .clipToBounds()
      ) {
       Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val z = zoom()
                scaleX = z
                scaleY = z
            }
       ) {
        val backdrop = item.backdropHighUrl
        if (!backdrop.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(backdrop)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                error = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) }
            )
        } else {
            ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.30f to Color.Transparent,
                        0.62f to Color.Black.copy(alpha = 0.36f),
                        0.86f to Color.Black.copy(alpha = 0.88f),
                        1.0f to Color.Black
                    )
                )
        )
       }
      }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DetailBackButton(onClick = onBack)
            GlassIconButton(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                description = "Favorito",
                tint = if (isFavorite) XfRed else Color.White,
                onClick = onToggleFavorite
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                letterSpacing = (-0.5).sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun DetailInfo(detail: MediaDetail) {
    val overview = detail.item.overview
    if (overview.isBlank()) return
    SynopsisCard(
        text = overview,
        modifier = Modifier.padding(horizontal = 18.dp).padding(top = 4.dp)
    )
}

@Composable
internal fun PersonCreditsOverlay(
    person: CastMember,
    displayName: String,
    photoUrl: String?,
    items: List<MediaItem>,
    loading: Boolean,
    error: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Fechar",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Conteúdos com $displayName",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 25.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF111113))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PersonAvatar(
                    photoUrl = photoUrl,
                    name = displayName,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 21.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    val countLabel = when {
                        loading -> "A carregar conteúdos..."
                        items.isNotEmpty() -> "${items.size} conteúdos encontrados"
                        else -> "Sem conteúdos disponíveis"
                    }
                    Text(
                        text = listOfNotNull(
                            person.character?.trim()?.takeIf { it.isNotBlank() },
                            "Elenco",
                            countLabel
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dados fornecidos pelo TMDB",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = XfMuted,
                        maxLines = 1
                    )
                }
            }

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        MorphingLoader()
                    }
                }

                error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PageLoadError(onRetry = onRetry)
                    }
                }

                items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum conteúdo encontrado para $displayName.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = XfMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        gridItems(items, key = { "${it.kind.name}:${it.slug ?: it.id}" }) { media ->
                            ContentGridCard(
                                item = media,
                                onClick = { onItemClick(media) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonAvatar(
    photoUrl: String?,
    name: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF202024)),
        contentAlignment = Alignment.Center
    ) {
        val url = photoUrl?.takeIf { it.isNotBlank() }
        if (url != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape
                    )
                },
                error = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = XfMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = XfMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RecommendationsSection(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recomendados",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier.clickable(onClick = onSeeAllClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ver tudo",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.slug ?: it.id }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun CastSection(
    crew: List<CastMember>,
    onPersonClick: (CastMember) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Text(
            text = "Personagens",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(crew) { member ->
                CastCard(member, onClick = { onPersonClick(member) })
            }
        }
    }
}

@Composable
private fun CastCard(
    member: CastMember,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .width(112.dp)
            .clickable(onClick = onClick)
    ) {
        val shape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(shape)
                .background(XfSurface)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
            contentAlignment = Alignment.Center
        ) {
            val profile = member.profilePath
            val photoUrl = profile?.takeIf { it.isNotBlank() }?.let { value ->
                if (value.startsWith("http://") || value.startsWith("https://")) {
                    value.replace(Regex("(image\\.tmdb\\.org/t/p/)[^/]+/"), "$1w342/")
                } else {
                    "https://image.tmdb.org/t/p/w342$value"
                }
            }
            if (photoUrl != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photoUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                    error = { CastPlaceholder() }
                )
            } else {
                CastPlaceholder()
            }
        }
        Text(
            text = member.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (!member.character.isNullOrBlank()) {
            Text(
                text = member.character,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                color = XfMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun CastPlaceholder() {
    Icon(
        imageVector = Icons.Rounded.Person,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.38f),
        modifier = Modifier.size(42.dp)
    )
}

private fun episodeDownloadSelectionKey(item: MediaItem): String {
    return "${item.seasonNumber ?: -1}:${item.episodeNumber ?: -1}:${item.id}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodesFullScreen(
    series: MediaItem,
    seriesTitle: String,
    seasonTitle: String?,
    episodes: List<MediaItem>,
    seriesAudios: List<String>,
    loading: Boolean,
    error: Boolean,
    progressEntries: List<WatchProgressEntry> = emptyList(),
    listState: LazyListState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlay: (MediaItem) -> Unit,
    onCast: (MediaItem) -> Unit,
    onDownload: (MediaItem) -> Unit,
    onDownloadEpisodes: (List<MediaItem>) -> Unit
) {
    var descending by rememberSaveable(series.id, seasonTitle) { mutableStateOf(false) }
    var showDownloadSheet by rememberSaveable(series.id, seasonTitle) {
        mutableStateOf(false)
    }
    var selectedDownloadKeys by remember(series.id, seasonTitle) {
        mutableStateOf<Set<String>>(emptySet())
    }
    val orderedEpisodes = remember(episodes, descending) {
        val comparator = compareBy<MediaItem> { it.episodeNumber ?: Int.MAX_VALUE }
            .thenBy { it.episodeCode.orEmpty() }
            .thenBy { it.episodeLabel.orEmpty() }
        if (episodes.size <= 1) {
            episodes
        } else {
            episodes.sortedWith(if (descending) comparator.reversed() else comparator)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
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
                    text = seriesTitle,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!seasonTitle.isNullOrBlank()) {
                    Text(
                        text = seasonTitle,
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (episodes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.22f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = episodes.size.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = {
                    selectedDownloadKeys = emptySet()
                    showDownloadSheet = true
                },
                enabled = episodes.isNotEmpty(),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Baixar episódios",
                    tint = if (episodes.isNotEmpty()) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.3f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = { descending = !descending },
                enabled = episodes.size > 1,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = if (descending) {
                        "Ordem crescente"
                    } else {
                        "Ordem decrescente"
                    },
                    tint = if (episodes.size > 1) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.3f)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        when {
            loading && episodes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingLoader()
                }
            }

            error && episodes.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Não foi possível carregar os episódios desta temporada.",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = XfGold,
                            contentColor = XfOnGold
                        ),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Tentar novamente")
                    }
                }
            }

            episodes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sem episódios nesta temporada.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 14.sp
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 2.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = orderedEpisodes,
                        key = { index, episode -> "ep-${episode.id}-$index" }
                    ) { index, episode ->
                        val episodeProgress = progressEntries
                            .firstOrNull {
                                it.matchesEpisode(
                                    episode.seasonNumber,
                                    episode.episodeNumber
                                )
                            }
                            ?.progress
                            ?: 0f
                        EpisodeListCard(
                            item = episode,
                            index = index,
                            series = series,
                            seriesAudios = seriesAudios,
                            progress = episodeProgress,
                            onClick = { onPlay(episode) },
                            onCast = { onCast(episode) },
                            onDownload = { onDownload(episode) }
                        )
                    }
                }
            }
        }
        }

        if (showDownloadSheet) {
            val selectedCount = episodes.count {
                episodeDownloadSelectionKey(it) in selectedDownloadKeys
            }
            val allSelected = episodes.isNotEmpty() && selectedCount == episodes.size
            val selectedEpisodes = episodes.filter {
                episodeDownloadSelectionKey(it) in selectedDownloadKeys
            }
            ModalBottomSheet(
                onDismissRequest = { showDownloadSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141417),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = null,
                scrimColor = Color.Black.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 10.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = seriesTitle,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = seasonTitle?.takeIf { it.isNotBlank() }
                                    ?: "Escolhe os episódios",
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showDownloadSheet = false },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 8.dp
                        )
                    ) {
                        items(
                            items = orderedEpisodes,
                            key = { episode ->
                                "select-${episodeDownloadSelectionKey(episode)}"
                            }
                        ) { episode ->
                            val key = episodeDownloadSelectionKey(episode)
                            val selected = key in selectedDownloadKeys
                            val label = episode.episodeLabel
                                ?: episode.episodeNumber?.let { "EP $it" }
                                ?: "Episódio"
                            val subtitle = episode.title.takeIf {
                                it.isNotBlank() && it != label
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (selected) {
                                            Color.White.copy(alpha = 0.07f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        selectedDownloadKeys = if (selected) {
                                            selectedDownloadKeys - key
                                        } else {
                                            selectedDownloadKeys + key
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF25252A))
                                ) {
                                    val still = episode.episodeStillUrl
                                        ?: episode.posterUrl
                                    if (!still.isNullOrBlank()) {
                                        SubcomposeAsyncImage(
                                            model = ImageRequest.Builder(
                                                LocalContext.current
                                            )
                                                .data(still)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            loading = {
                                                BlackShimmer(
                                                    modifier = Modifier.fillMaxSize(),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                            },
                                            error = {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color(0xFF25252A)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(
                                                            alpha = 0.32f
                                                        ),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subtitle != null) {
                                        Text(
                                            text = subtitle,
                                            color = Color.White.copy(alpha = 0.62f),
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) {
                                                Color.White
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            if (selected) {
                                                Color.White
                                            } else {
                                                Color.White.copy(alpha = 0.45f)
                                            },
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selecionado",
                                            tint = Color.Black,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = episodes.isNotEmpty()) {
                                    selectedDownloadKeys = if (allSelected) {
                                        emptySet()
                                    } else {
                                        episodes.map {
                                            episodeDownloadSelectionKey(it)
                                        }.toSet()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (allSelected) {
                                            Color.White
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .border(
                                        1.5.dp,
                                        if (allSelected) {
                                            Color.White
                                        } else {
                                            Color.White.copy(alpha = 0.45f)
                                        },
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (allSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Todos selecionados",
                                        tint = Color.Black,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (allSelected) {
                                    "Desmarcar todos"
                                } else {
                                    "Selecionar todos"
                                },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        val canDownload = selectedCount > 0
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (canDownload) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.12f)
                                    }
                                )
                                .clickable(enabled = canDownload) {
                                    if (selectedEpisodes.isNotEmpty()) {
                                        showDownloadSheet = false
                                        onDownloadEpisodes(selectedEpisodes)
                                    }
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selectedCount > 0) {
                                    "Baixar ($selectedCount)"
                                } else {
                                    "Baixar"
                                },
                                color = if (canDownload) {
                                    Color.Black
                                } else {
                                    Color.White.copy(alpha = 0.45f)
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeListCard(
    item: MediaItem,
    index: Int,
    series: MediaItem,
    seriesAudios: List<String>,
    progress: Float = 0f,
    onClick: () -> Unit,
    onCast: () -> Unit,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    val fallbackAudios = item.audios.ifEmpty { seriesAudios }
    var resolvedAudios by remember(
        item.id,
        item.seasonNumber,
        item.episodeNumber,
        item.audiosChecked
    ) { mutableStateOf<List<String>?>(null) }
    val needsAudioLookup = !item.audiosChecked &&
        item.seasonNumber != null &&
        item.episodeNumber != null
    LaunchedEffect(
        needsAudioLookup,
        item.id,
        item.seasonNumber,
        item.episodeNumber,
        item.audiosChecked
    ) {
        if (!needsAudioLookup) return@LaunchedEffect
        val found = runCatching {
            repository.loadEpisodeAudios(
                series = series,
                season = item.seasonNumber!!,
                episode = item.episodeNumber!!
            )
        }.getOrNull()
        if (!found.isNullOrEmpty()) {
            resolvedAudios = found
        }
    }
    val shownAudios = resolvedAudios ?: fallbackAudios
    val shape = RoundedCornerShape(14.dp)
    var expanded by rememberSaveable(item.id, item.episodeCode) { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 300,
                delayMillis = 50 + index.coerceAtMost(8) * 40,
                easing = FastOutSlowInEasing
            )
        )
    }
    val primary = item.episodeLabel ?: item.episodeCode?.let { "EP $it" } ?: "Episódio"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.value
                translationY = (1f - enter.value) * 18.dp.toPx()
            }
            .clip(shape)
            .background(Color(0xFF1C1C1F))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF28282C))
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                val still = item.episodeStillUrl ?: item.posterUrl
                if (!still.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(still)
                            .crossfade(true)
                            .build(),
                        contentDescription = primary,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            BlackShimmer(
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(0.dp)
                            )
                        },
                        error = {
                            BlackShimmer(
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(0.dp)
                            )
                        }
                    )
                } else {
                    BlackShimmer(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Assistir",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color.White)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = primary,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (shownAudios.isNotEmpty()) {
                    AudioPills(
                        audios = shownAudios,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable(onClick = onDownload),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Baixar",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable(onClick = onCast),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Web Cast",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable { expanded = !expanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp
                        else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Fechar sinopse" else "Abrir sinopse",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (expanded) {
            SynopsisCard(
                text = item.overview.ifBlank { "Sinopse não disponível." },
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
}

@Composable
private fun SynopsisCard(
    text: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    var full by rememberSaveable(text) { mutableStateOf(false) }
    var cut by remember(text) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
            .animateContentSize()
            .padding(10.dp)
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.82f),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = if (full) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!full) cut = it.hasVisualOverflow }
        )
        if (cut || full) {
            Text(
                text = if (full) "Ver menos" else "Ver mais",
                color = XfRed,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable { full = !full }
                    .padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun BlackShimmer(modifier: Modifier = Modifier, shape: Shape) {
    val transition = rememberInfiniteTransition(label = "blackShimmer")
    val x by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "x"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A0A0C), Color(0xFF26262B), Color(0xFF0A0A0C)),
                    start = Offset(x, 0f),
                    end = Offset(x + 500f, 200f)
                )
            )
    )
}

/** Surge a subir com fade; corre só uma vez, mesmo ao rolar a lista. */
@Composable
private fun entrance(delayMillis: Int = 0): Modifier {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(500, delayMillis = delayMillis))
        shown = true
    }
    return Modifier.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 40.dp.toPx()
    }
}

/** Círculo de vidro do "puxar para atualizar": enche ao puxar e gira ao atualizar. */
@Composable
private fun PullIndicator(
    progress: () -> Float,
    offsetPx: () -> Float,
    refreshing: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 18.dp)
            .graphicsLayer {
                val p = progress()
                alpha = if (refreshing) 1f else p
                translationY = offsetPx()
                val sc = 0.6f + 0.4f * p
                scaleX = sc
                scaleY = sc
            }
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.20f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (refreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Canvas(modifier = Modifier.size(24.dp)) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 330f * progress(),
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
