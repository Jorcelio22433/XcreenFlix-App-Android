package com.xcreenflix.app.ui.home

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.DownloadService
import com.xcreenflix.app.data.DownloadArtwork
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.data.DownloadStore
import com.xcreenflix.app.data.HistoryStore
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.HomeSectionSpec
import com.xcreenflix.app.data.HomeVisibilityPrefs
import com.xcreenflix.app.data.HomeVisibilityStore
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.PlaySource
import com.xcreenflix.app.data.WatchProgressEntry
import com.xcreenflix.app.data.WatchProgressStore
import com.xcreenflix.app.data.homeSectionSpecs
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfOnGold
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfText
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// ============================================================
// TELA INICIAL
// ============================================================

private fun MediaItem.isEpisodeEntry(): Boolean =
    episodeCode != null ||
        episodeLabel != null ||
        episodeStillPath != null ||
        seasonNumber != null ||
        episodeNumber != null

private fun MediaItem.forContentDetails(): MediaItem {
    if (!isEpisodeEntry()) return this
    return copy(
        id = slug?.toIntOrNull() ?: id,
        overview = "",
        posterPath = null,
        backdropPath = null,
        rating = 0.0,
        year = null,
        episodeCode = null,
        episodeLabel = null,
        episodeStillPath = null,
        seasonNumber = null,
        episodeNumber = null,
        audios = emptyList(),
        audiosChecked = false,
        availableAt = null
    )
}

@Composable
fun HomeRoute(
    offlineDownloadsOnly: Boolean = false,
    onOfflineExit: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var allSectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchResultsQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var allSectionPage by rememberSaveable { mutableIntStateOf(1) }
    var searchPage by rememberSaveable { mutableIntStateOf(1) }
    var recommendationsPage by rememberSaveable { mutableIntStateOf(1) }
    var detailStack by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var episodeOptionsItem by remember { mutableStateOf<MediaItem?>(null) }
    var episodePlaybackRequest by remember { mutableStateOf<PlaybackRequest?>(null) }
    var episodeDownloadRequest by remember { mutableStateOf<DownloadRequest?>(null) }
    var recommendationsSpec by remember { mutableStateOf<RecommendationsSpec?>(null) }
    var recommendationsOverDetail by remember { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showMenuOrganization by rememberSaveable { mutableStateOf(false) }
    var showDownloads by rememberSaveable { mutableStateOf(offlineDownloadsOnly) }
    var returnToSettingsFromDownloads by rememberSaveable { mutableStateOf(false) }
    var returnToSettingsFromHistory by rememberSaveable { mutableStateOf(false) }
    var returnToSettingsFromDetail by rememberSaveable { mutableStateOf(false) }
    var downloadToastMessage by remember { mutableStateOf<String?>(null) }
    var downloadToastKey by remember { mutableIntStateOf(0) }
    var downloadedPlaybackRequest by remember { mutableStateOf<PlaybackRequest?>(null) }
    var showGenres by rememberSaveable { mutableStateOf(false) }
    var showPedidos by rememberSaveable { mutableStateOf(false) }
    var showContinueAll by rememberSaveable { mutableStateOf(false) }
    var returnToHistory by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { HomeRepository() }
    val progressFlow = remember(context) { WatchProgressStore.entries(context) }
    val watchProgress by progressFlow.collectAsStateWithLifecycle()
    val settingsContinueWatching = watchProgress.map { entry ->
        ContinueItem(
            id = entry.entryKey,
            title = entry.item.title,
            posterUrl = (
                entry.artworkUrl
                    ?: entry.item.episodeStillUrl
                    ?: entry.item.backdropUrl
                    ?: entry.item.posterUrl
                ).orEmpty(),
            progress = entry.progress
        )
    }
    val downloadFlow = remember(context) { DownloadStore.entries(context) }
    val downloads by downloadFlow.collectAsStateWithLifecycle()
    val visibilityFlow = remember(context) { HomeVisibilityStore.state(context) }
    val homeVisibility by visibilityFlow.collectAsStateWithLifecycle()
    var historyItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    LaunchedEffect(showSettings) {
        if (showSettings) historyItems = HistoryStore.load(context)
    }
    val allSection = allSectionId?.let { id -> homeSectionSpecs.firstOrNull { it.id == id } }
    val openDetailFrom: (MediaItem, Boolean) -> Unit = { item, fromHistory ->
        val detailItem = if (item.isEpisodeEntry()) item.forContentDetails() else item
        returnToHistory = fromHistory
        detailStack = detailStack + detailItem
    }
    val openDetail: (MediaItem) -> Unit = { item -> openDetailFrom(item, false) }
    val openEpisodeOptions: (MediaItem) -> Unit = { item ->
        episodeOptionsItem = item
    }
    val showDownloadToast: (String) -> Unit = { message ->
        downloadToastMessage = message
        downloadToastKey += 1
    }
    val handleInternalDownload: (DownloadEntry) -> Unit = { entry ->
        episodeDownloadRequest = null
        showDownloads = true
        showGenres = false
        showHistory = false
        showPedidos = false
        showContinueAll = false
        searchResultsQuery = null
        detailStack = emptyList()
        recommendationsSpec = null
        recommendationsOverDetail = false
        searchOpen = false
        searchQuery = ""
        if (entry.status == DownloadStatus.COMPLETED) {
            showDownloadToast("Já tens este download")
        } else {
            DownloadService.start(context.applicationContext, entry.id)
            showDownloadToast("Download iniciado")
        }
    }
    val playDownloaded: (DownloadEntry) -> Unit = { entry ->
        val file = entry.localFile
        if (file != null && file.exists()) {
            val duration = entry.playbackDurationMs
            val savedPosition = entry.playbackPositionMs
            val resumePosition = if (duration > 0L && savedPosition >= (duration * 0.95).toLong()) {
                0L
            } else {
                savedPosition.coerceAtLeast(0L)
            }
            downloadedPlaybackRequest = PlaybackRequest(
                item = entry.item,
                season = entry.seasonNumber,
                episode = entry.episodeNumber,
                displayTitle = entry.displayTitle,
                artworkUrl = entry.artworkUrl,
                prefetchedSources = listOf(
                    PlaySource(
                        url = Uri.fromFile(file).toString(),
                        server = "Download",
                        quality = entry.qualityLabel,
                        audioLabel = entry.audioLabel,
                        format = entry.formatLabel
                    )
                ),
                startPositionMs = resumePosition,
                autoPlayInternal = true,
                saveHistory = false,
                offlineDownloadId = entry.id
            )
        } else {
            showDownloadToast("Ficheiro não encontrado")
        }
    }

    LaunchedEffect(Unit) {
        runCatching { HomeRepository().loadGenres() }
    }

    LaunchedEffect(downloads) {
        downloads.forEach { entry ->
            if (entry.status == DownloadStatus.COMPLETED &&
                entry.localArtworkFile == null &&
                !entry.artworkUrl.isNullOrBlank()
            ) {
                try {
                    DownloadArtwork.ensure(context, entry)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    val showRecommendations = recommendationsSpec != null &&
        (detailStack.isEmpty() || recommendationsOverDetail)

    when {
        showMenuOrganization -> {
            MenuOrganizationScreen(
                visibility = homeVisibility,
                onBack = {
                    showMenuOrganization = false
                    showSettings = true
                },
                onHeroChange = { HomeVisibilityStore.setHeroVisible(context, it) },
                onContinueWatchingChange = {
                    HomeVisibilityStore.setContinueWatchingVisible(context, it)
                },
                onAllSectionsChange = {
                    HomeVisibilityStore.setAllSectionsVisible(context, it)
                },
                onSectionChange = { id, visible ->
                    HomeVisibilityStore.setSectionVisible(context, id, visible)
                },
                onHideAll = { HomeVisibilityStore.hideAll(context) },
                onShowAll = { HomeVisibilityStore.showAll(context) }
            )
        }

        showSettings -> {
            BackHandler(enabled = searchOpen) {
                if (searchResultsQuery != null) {
                    searchResultsQuery = null
                } else {
                    searchOpen = false
                    searchQuery = ""
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    searchOpen && searchResultsQuery != null -> {
                        SearchResultsRoute(
                            query = searchResultsQuery.orEmpty(),
                            initialPage = searchPage,
                            onPageChange = { searchPage = it },
                            onBack = { searchResultsQuery = null },
                            onItemClick = { item ->
                                searchOpen = false
                                searchResultsQuery = null
                                searchQuery = ""
                                returnToSettingsFromDetail = true
                                showSettings = false
                                openDetailFrom(item, false)
                            }
                        )
                    }

                    searchOpen -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        ) {
                            HomeSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onBack = {
                                    searchOpen = false
                                    searchQuery = ""
                                    searchResultsQuery = null
                                },
                                onSubmit = { query ->
                                    val trimmed = query.trim()
                                    if (trimmed.isNotEmpty()) {
                                        searchQuery = trimmed
                                        searchPage = 1
                                        searchResultsQuery = trimmed
                                    }
                                }
                            )
                        }
                    }

                    showContinueAll -> {
                        ContinueWatchingScreen(
                            entries = watchProgress,
                            onBack = { showContinueAll = false },
                            onEntryClick = { entry ->
                                episodePlaybackRequest = entry.toPlaybackRequest()
                            },
                            onEntryRemove = { entry ->
                                WatchProgressStore.remove(context, entry)
                            },
                            onClearAll = {
                                WatchProgressStore.clear(context)
                            }
                        )
                    }

                    else -> {
                        SettingsScreen(
                            onBack = { showSettings = false },
                            onHomeClick = {
                                showSettings = false
                                showDownloads = false
                                returnToSettingsFromDownloads = false
                                returnToSettingsFromHistory = false
                                returnToSettingsFromDetail = false
                                showGenres = false
                                showHistory = false
                                showPedidos = false
                                showContinueAll = false
                                detailStack = emptyList()
                                recommendationsSpec = null
                                recommendationsOverDetail = false
                                searchOpen = false
                                searchQuery = ""
                            },
                            onGenresClick = {
                                showSettings = false
                                showDownloads = false
                                returnToSettingsFromDownloads = false
                                returnToSettingsFromHistory = false
                                returnToSettingsFromDetail = false
                                showGenres = true
                                showHistory = false
                                showPedidos = false
                                showContinueAll = false
                                detailStack = emptyList()
                                recommendationsSpec = null
                                recommendationsOverDetail = false
                                searchOpen = false
                                searchQuery = ""
                            },
                            onHistoryClick = {
                                returnToSettingsFromHistory = true
                                showSettings = false
                                historyItems = HistoryStore.load(context)
                                showHistory = true
                            },
                            onDownloadsClick = {
                                showSettings = false
                                showDownloads = true
                                returnToSettingsFromDownloads = true
                                returnToSettingsFromHistory = false
                                returnToSettingsFromDetail = false
                                showGenres = false
                                showHistory = false
                                showPedidos = false
                                showContinueAll = false
                                searchOpen = false
                                searchQuery = ""
                            },
                            onSearchClick = {
                                searchOpen = true
                                searchQuery = ""
                                searchResultsQuery = null
                            },
                            onMenuOrderClick = { showMenuOrganization = true },
                            onContinueSeeAllClick = { showContinueAll = true },
                            continueWatching = settingsContinueWatching,
                            onContinueClick = { item ->
                                watchProgress.firstOrNull { it.entryKey == item.id }?.let { entry ->
                                    episodePlaybackRequest = entry.toPlaybackRequest()
                                }
                            },
                            historyItems = historyItems,
                            onHistoryItemClick = { item ->
                                returnToSettingsFromDetail = true
                                showSettings = false
                                openDetailFrom(item, false)
                            }
                        )
                    }
                }
                PlaybackHost(
                    request = episodePlaybackRequest,
                    onClose = { episodePlaybackRequest = null }
                )
            }
        }

        showHistory -> {
            HistoryScreen(
                items = historyItems,
                onBack = {
                    showHistory = false
                    if (returnToSettingsFromHistory) {
                        returnToSettingsFromHistory = false
                        showSettings = true
                    }
                },
                onItemClick = { item ->
                    showHistory = false
                    openDetailFrom(item, true)
                },
                onRemove = { item ->
                    HistoryStore.remove(context, item)
                    historyItems = HistoryStore.load(context)
                },
                onClear = {
                    HistoryStore.clear(context)
                    historyItems = emptyList()
                }
            )
        }

        detailStack.isNotEmpty() && !showRecommendations -> {
            Box(modifier = Modifier.fillMaxSize()) {
                detailStack.forEachIndexed { index, stackItem ->
                    key(index, stackItem.slug ?: stackItem.id) {
                        DetailRoute(
                            item = stackItem,
                            onDetailLoaded = { loadedItem ->
                                HistoryStore.add(context, loadedItem)
                                historyItems = HistoryStore.load(context)
                            },
                            onBack = {
                                if (detailStack.size > 1) {
                                    detailStack = detailStack.dropLast(1)
                                } else {
                                    detailStack = emptyList()
                                    recommendationsOverDetail = false
                                    if (returnToHistory) {
                                        returnToHistory = false
                                        historyItems = HistoryStore.load(context)
                                        showHistory = true
                                    } else if (returnToSettingsFromDetail) {
                                        returnToSettingsFromDetail = false
                                        showSettings = true
                                    }
                                }
                            },
                            onOpenDetail = { openDetail(it) },
                            onSeeAllRecommendations = { spec ->
                                recommendationsPage = 1
                                recommendationsSpec = spec
                                recommendationsOverDetail = true
                            },
                            onInternalDownload = handleInternalDownload
                        )
                    }
                }
            }
        }

        showRecommendations -> {
            RecommendationsAllRoute(
                spec = recommendationsSpec!!,
                initialPage = recommendationsPage,
                onPageChange = { recommendationsPage = it },
                onBack = {
                    recommendationsSpec = null
                    recommendationsOverDetail = false
                },
                onItemClick = { item ->
                    recommendationsOverDetail = false
                    openDetail(item)
                }
            )
        }

        allSection != null -> {
            EpisodesAllRoute(
                sectionId = allSection.id,
                title = allSection.title,
                initialPage = allSectionPage,
                onPageChange = { allSectionPage = it },
                onBack = { allSectionId = null },
                onItemClick = { openDetail(it) }
            )
        }

        searchResultsQuery != null -> {
            SearchResultsRoute(
                query = searchResultsQuery.orEmpty(),
                initialPage = searchPage,
                onPageChange = { searchPage = it },
                onBack = { searchResultsQuery = null },
                onItemClick = { openDetail(it) }
            )
        }

        showDownloads -> {
            Box(modifier = Modifier.fillMaxSize()) {
                DownloadsScreen(
                    entries = downloads,
                    offlineOnly = offlineDownloadsOnly,
                    onBack = {
                        if (offlineDownloadsOnly) {
                            onOfflineExit()
                        } else {
                            showDownloads = false
                            searchOpen = false
                            searchQuery = ""
                            if (returnToSettingsFromDownloads) {
                                returnToSettingsFromDownloads = false
                                showSettings = true
                            }
                        }
                    },
                    onSettingsClick = {
                        returnToSettingsFromDownloads = false
                        showSettings = true
                    },
                    onPlay = playDownloaded,
                    onPause = { DownloadService.pause(context.applicationContext, it.id) },
                    onResume = { DownloadService.resume(context.applicationContext, it.id) },
                    onRetry = { DownloadService.retry(context.applicationContext, it.id) },
                    onRemove = { DownloadService.remove(context.applicationContext, it.id) },
                    onHomeClick = {
                        showDownloads = false
                        returnToSettingsFromDownloads = false
                        showGenres = false
                        showHistory = false
                        showPedidos = false
                        showContinueAll = false
                        detailStack = emptyList()
                        recommendationsSpec = null
                        recommendationsOverDetail = false
                        searchOpen = false
                        searchQuery = ""
                    },
                    onGenresClick = {
                        showDownloads = false
                        returnToSettingsFromDownloads = false
                        showGenres = true
                        showHistory = false
                        showPedidos = false
                        showContinueAll = false
                        detailStack = emptyList()
                        recommendationsSpec = null
                        recommendationsOverDetail = false
                        searchOpen = false
                        searchQuery = ""
                    },
                    searchActive = searchOpen,
                    searchQuery = searchQuery,
                    onSearchClick = {
                        searchOpen = true
                        searchQuery = ""
                    },
                    onSearchQueryChange = { searchQuery = it },
                    onSearchClose = {
                        searchOpen = false
                        searchQuery = ""
                    },
                    onSearchSubmit = { query ->
                        val trimmed = query.trim()
                        if (trimmed.isNotEmpty()) {
                            searchQuery = trimmed
                            searchPage = 1
                            searchResultsQuery = trimmed
                        }
                    },
                    onHistoryClick = {
                        returnToSettingsFromHistory = false
                        historyItems = HistoryStore.load(context)
                        showHistory = true
                    }
                )
                downloadToastMessage?.let { message ->
                    key(downloadToastKey) {
                        DownloadToastOverlay(
                            message = message,
                            onFinished = { downloadToastMessage = null }
                        )
                    }
                }
                PlaybackHost(
                    request = downloadedPlaybackRequest,
                    onClose = { downloadedPlaybackRequest = null }
                )
            }
        }

        showGenres -> {
            Box(Modifier.fillMaxSize()) {
                GenresRoute(
                    searchActive = searchOpen,
                    searchQuery = searchQuery,
                    onSearchClick = {
                        searchOpen = true
                        searchQuery = ""
                    },
                    onSearchQueryChange = { searchQuery = it },
                    onSearchClose = {
                        searchOpen = false
                        searchQuery = ""
                    },
                    onSearchSubmit = { query ->
                        val trimmed = query.trim()
                        if (trimmed.isNotEmpty()) {
                            searchQuery = trimmed
                            searchPage = 1
                            searchResultsQuery = trimmed
                        }
                    },
                    onHomeClick = {
                        showGenres = false
                        searchOpen = false
                        searchQuery = ""
                    },
                    onGenreClick = { genre ->
                        recommendationsOverDetail = false
                        recommendationsPage = 1
                        recommendationsSpec = RecommendationsSpec(
                            genreSlug = genre.slug,
                            title = genre.name
                        )
                    },
                    onPedidosClick = { showPedidos = true },
                    onHistoryClick = {
                        returnToSettingsFromHistory = false
                        historyItems = HistoryStore.load(context)
                        showHistory = true
                    },
                    onDownloadsClick = {
                        showDownloads = true
                        showGenres = false
                        showHistory = false
                        showPedidos = false
                        searchOpen = false
                        searchQuery = ""
                    },
                    onSettingsClick = { showSettings = true }
                )
                if (showPedidos) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent()
                                    }
                                }
                            }
                    ) {
                        PedidosRoute(
                            onBack = { showPedidos = false },
                            onItemClick = { openDetail(it) }
                        )
                    }
                }
            }
        }

        else -> {
            BackHandler(enabled = searchOpen) {
                searchOpen = false
                searchQuery = ""
            }
            Box(modifier = Modifier.fillMaxSize()) {
                HomeScreen(
                    state = state,
                    visibility = homeVisibility,
                    onRetry = { viewModel.load(force = true) },
                    onOpenSectionAll = { section ->
                        allSectionPage = 1
                        allSectionId = section.id
                    },
                    onItemClick = { openDetail(it) },
                    onEpisodeClick = openEpisodeOptions,
                    continueWatching = watchProgress,
                    onContinueClick = { entry ->
                        episodePlaybackRequest = entry.toPlaybackRequest()
                    },
                    onContinueRemove = { entry ->
                        WatchProgressStore.remove(context, entry)
                    },
                    onContinueSeeAll = { showContinueAll = true },
                    searchActive = searchOpen,
                    searchQuery = searchQuery,
                    onSearchClick = {
                        searchOpen = true
                        searchQuery = ""
                    },
                    onHistoryClick = {
                        returnToSettingsFromHistory = false
                        historyItems = HistoryStore.load(context)
                        showHistory = true
                    },
                    onGenresClick = {
                        showGenres = true
                        searchOpen = false
                        searchQuery = ""
                    },
                    onDownloadsClick = {
                        showDownloads = true
                        showGenres = false
                        showHistory = false
                        showPedidos = false
                        showContinueAll = false
                        searchOpen = false
                        searchQuery = ""
                    },
                    onSettingsClick = { showSettings = true },
                    onPedidosClick = { showPedidos = true },
                    onSearchQueryChange = { searchQuery = it },
                    onSearchClose = {
                        searchOpen = false
                        searchQuery = ""
                    },
                    onSearchSubmit = { query ->
                        val trimmed = query.trim()
                        if (trimmed.isNotEmpty()) {
                            searchQuery = trimmed
                            searchPage = 1
                            searchResultsQuery = trimmed
                        }
                    }
                )
                if (showPedidos) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent()
                                    }
                                }
                            }
                    ) {
                        PedidosRoute(
                            onBack = { showPedidos = false },
                            onItemClick = { openDetail(it) }
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showContinueAll,
                    enter = slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(340, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(220)),
                    exit = slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(tween(180)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    ContinueWatchingScreen(
                        entries = watchProgress,
                        onBack = { showContinueAll = false },
                        onEntryClick = { entry ->
                            episodePlaybackRequest = entry.toPlaybackRequest()
                        },
                        onEntryRemove = { entry ->
                            WatchProgressStore.remove(context, entry)
                        },
                        onClearAll = {
                            WatchProgressStore.clear(context)
                        }
                    )
                }
                EpisodeOptionsHost(
                    item = episodeOptionsItem,
                    onDismiss = { episodeOptionsItem = null },
                    onWatch = { request ->
                        episodeOptionsItem = null
                        episodePlaybackRequest = request
                        val contentItem = request.item.forContentDetails()
                        scope.launch {
                            val historyItem = runCatching {
                                repository.loadDetails(contentItem).item
                            }.getOrNull() ?: contentItem
                            HistoryStore.add(context, historyItem)
                            historyItems = HistoryStore.load(context)
                        }
                    },
                    onDownload = { request ->
                        episodeOptionsItem = null
                        episodeDownloadRequest = request
                    }
                )
                PlaybackHost(
                    request = episodePlaybackRequest,
                    onClose = { episodePlaybackRequest = null }
                )
                DownloadHost(
                    request = episodeDownloadRequest,
                    onClose = { episodeDownloadRequest = null },
                    onInternalDownload = handleInternalDownload
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    visibility: HomeVisibilityPrefs = HomeVisibilityPrefs(),
    onRetry: () -> Unit,
    onRefresh: () -> Unit = onRetry,
    onOpenSectionAll: (HomeSectionSpec) -> Unit = {},
    onItemClick: (MediaItem) -> Unit = {},
    onEpisodeClick: (MediaItem) -> Unit = onItemClick,
    continueWatching: List<WatchProgressEntry> = emptyList(),
    onContinueClick: (WatchProgressEntry) -> Unit = {},
    onContinueRemove: (WatchProgressEntry) -> Unit = {},
    onContinueSeeAll: () -> Unit = {},
    searchActive: Boolean = false,
    searchQuery: String = "",
    onSearchClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onGenresClick: () -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onPedidosClick: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSearchClose: () -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val openItem: (MediaItem) -> Unit = onItemClick

    // ---- Puxar para atualizar ----
    val density = LocalDensity.current
    val thresholdPx = with(density) { 96.dp.toPx() }   // distância para disparar
    val holdPx = with(density) { 72.dp.toPx() }        // onde fica parado enquanto atualiza
    val maxPullPx = with(density) { 190.dp.toPx() }    // limite do esticão
    val currentOnRefresh by rememberUpdatedState(onRefresh)

    var rawPull by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshSignal by remember { mutableIntStateOf(0) }

    // Enquanto o dedo está na tela segue direto; ao soltar volta com mola
    val pull by animateFloatAsState(
        targetValue = when {
            dragging -> rawPull
            refreshing -> holdPx
            else -> 0f
        },
        animationSpec = if (dragging) snap() else spring(dampingRatio = 0.7f, stiffness = 260f),
        label = "home-pull"
    )

    // Termina a atualização e manda o banner trocar de foto
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1500)
            refreshing = false
            refreshSignal++
        }
    }

    val pullConnection = remember(thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Dedo subindo enquanto está esticado: primeiro desfaz o esticão
                if (source == NestedScrollSource.UserInput && rawPull > 0f && available.y < 0f) {
                    val consumed = maxOf(available.y, -rawPull / 0.5f)
                    rawPull += consumed * 0.5f
                    dragging = true
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Lista já no topo e dedo descendo: estica com resistência
                if (source == NestedScrollSource.UserInput && available.y > 0f && !refreshing) {
                    dragging = true
                    rawPull = minOf(rawPull + available.y * 0.5f, maxPullPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val wasPulling = rawPull > 0f
                dragging = false
                if (rawPull >= thresholdPx && !refreshing) {
                    refreshing = true
                    currentOnRefresh()
                }
                rawPull = 0f
                return if (wasPulling) available else Velocity.Zero
            }
        }
    }

    val showError = state.fatalError != null && state.hero.isEmpty()
    // Guarda o último erro para o texto não sumir durante o fade de saída
    var lastError by remember { mutableStateOf("") }
    var lastOffline by remember { mutableStateOf(false) }
    state.fatalError?.let {
        lastError = it
        lastOffline = state.fatalOffline
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Crossfade(
            targetState = showError,
            modifier = Modifier.fillMaxSize(),
            animationSpec = tween(450),
            label = "home-error-fade"
        ) { error ->
        if (error) {
            ErrorState(
                title = if (lastOffline) "Sem conexão" else "Não foi possível abrir o catálogo",
                message = lastError,
                offline = lastOffline,
                onRetry = onRetry
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(pullConnection),
                contentPadding = PaddingValues(bottom = 122.dp)
            ) {
                if (visibility.showHero) {
                    item(key = "hero") {
                        when {
                            state.heroLoading && state.hero.isEmpty() -> HeroLoading()
                            state.hero.isEmpty() -> HeroUnavailable(onRetry = onRetry)
                            else -> HeroBanner(
                                hero = state.hero,
                                onPlayClick = openItem,
                                onInfoClick = openItem,
                                backdropOf = { it.backdropHighUrl },
                                pullProvider = { pull },
                                refreshSignal = refreshSignal
                            )
                        }
                    }
                }

                if (visibility.showContinueWatching && continueWatching.isNotEmpty()) {
                    item(key = "continuar-assistindo") {
                        Box(Modifier.graphicsLayer { translationY = pull }) {
                            ContinueWatchingRow(
                                entries = continueWatching,
                                onEntryClick = onContinueClick,
                                onEntryRemove = onContinueRemove,
                                onSeeAll = onContinueSeeAll
                            )
                        }
                    }
                }

                items(
                    items = state.sections.filterNot { it.spec.id in visibility.hiddenSections },
                    key = { it.spec.id }
                ) { section ->
                    Box(Modifier.graphicsLayer { translationY = pull }) {
                        MediaRow(
                            section = section,
                            onItemClick = openItem,
                            onEpisodeClick = onEpisodeClick,
                            onMoreClick = { onOpenSectionAll(section.spec) },
                            onRetry = onRetry
                        )
                    }
                }

                item(key = "tmdb-credit") {
                    Column(
                        modifier = Modifier
                            .graphicsLayer { translationY = pull }
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Dados e imagens: TMDB",
                            style = MaterialTheme.typography.labelMedium,
                            color = XfMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Este produto usa a API do TMDB, mas não é endossado pelo TMDB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = XfMuted.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.86f),
                            0.48f to Color.Black.copy(alpha = 0.42f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }
        }

        PullRefreshIndicator(
            pullProvider = { pull },
            thresholdPx = thresholdPx,
            refreshing = refreshing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 58.dp)
        )

        if (searchActive) {
            HomeSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                onBack = onSearchClose,
                onSubmit = onSearchSubmit,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        } else {
            HomeTopBar(
                modifier = Modifier.align(Alignment.TopCenter),
                onSettingsClick = onSettingsClick,
                onSearchClick = onSearchClick,
                onHistoryClick = onHistoryClick
            )
        }

        BottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedIndex = 0,
            onSelect = { index ->
                when (index) {
                    0 -> {}
                    1 -> onGenresClick()
                    2 -> onDownloadsClick()
                    else -> onSettingsClick()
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

/**
 * Bolinha de vidro do puxar-para-atualizar: um arco branco que vai fechando conforme puxa
 * e gira sozinho enquanto atualiza.
 */
@Composable
private fun PullRefreshIndicator(
    pullProvider: () -> Float,
    thresholdPx: Float,
    refreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val spin = remember { Animatable(0f) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            while (isActive) {
                spin.snapTo(0f)
                spin.animateTo(360f, tween(900, easing = LinearEasing))
            }
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = if (refreshing) 1f else (pullProvider() / thresholdPx).coerceIn(0f, 1f)
                alpha = (p * 1.6f).coerceAtMost(1f)
                val s = 0.55f + 0.45f * p
                scaleX = s
                scaleY = s
                translationY = -(1f - p) * 36.dp.toPx()
            }
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.38f))
            .background(Color.White.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            val stroke = 2.8.dp.toPx()
            val p = (pullProvider() / thresholdPx).coerceIn(0f, 1f)
            val start: Float
            val sweep: Float
            if (refreshing) {
                start = spin.value - 90f
                sweep = 270f
            } else {
                start = -90f + p * 120f
                sweep = 20f + p * 280f
            }
            drawArc(
                color = Color.White,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun HeroUnavailable(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = XfGold,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Não foi possível carregar os destaques.",
            style = MaterialTheme.typography.titleMedium,
            color = XfText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = XfGold,
                contentColor = XfOnGold
            ),
            shape = RoundedCornerShape(50)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = "Tentar novamente",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
internal fun ErrorState(
    title: String,
    message: String,
    offline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var retrying by remember { mutableStateOf(false) }

    // Entrada: cada bloco aparece em sequência (sobe, cresce e surge do nada)
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }

    // Ao tentar de novo, o ícone pulsa e o texto fica mais apagado
    val pulseTransition = rememberInfiniteTransition(label = "retry-pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "retry-pulse-scale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (retrying) 0.45f else 1f,
        animationSpec = tween(250),
        label = "retry-text-alpha"
    )

    fun retry() {
        if (retrying) return
        retrying = true
        onRetry()
        scope.launch {
            delay(1200)
            retrying = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 28.dp, end = 28.dp, bottom = 86.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Appear(appear, 0) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val s = if (retrying) pulse else 1f
                    scaleX = s
                    scaleY = s
                }
            ) {
                if (offline) {
                    OfflineRadar()
                } else {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(XfSurface, RoundedCornerShape(26.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = XfGold,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.graphicsLayer { alpha = textAlpha },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Appear(appear, 120) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(14.dp))
            Appear(appear, 220) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    ),
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        Appear(appear, 340) {
            GlassButton(
                text = "Tentar novamente",
                loading = retrying,
                onClick = { retry() }
            )
        }
    }
}

/** Faz o conteúdo surgir com fade + subida + leve crescimento, com atraso para escalonar. */
@Composable
private fun Appear(
    state: MutableTransitionState<Boolean>,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(tween(520, delayMillis, FastOutSlowInEasing)) +
            slideInVertically(tween(520, delayMillis, FastOutSlowInEasing)) { it / 3 } +
            scaleIn(tween(520, delayMillis, FastOutSlowInEasing), initialScale = 0.92f),
        exit = ExitTransition.None
    ) {
        content()
    }
}

/** Botão de vidro: fundo branco translúcido e borda fina. Mostra um ícone a girar enquanto carrega. */
@Composable
private fun GlassButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "glass-press"
    )
    val spinTransition = rememberInfiniteTransition(label = "glass-spin")
    val spin by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass-spin-angle"
    )
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .animateContentSize()
            .clip(shape)
            .background(Color.White.copy(alpha = if (loading) 0.08f else 0.14f), shape)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !loading,
                onClick = onClick
            )
            .padding(horizontal = 34.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = loading,
            enter = fadeIn(tween(200)) + expandHorizontally(tween(250)),
            exit = fadeOut(tween(150)) + shrinkHorizontally(tween(200))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = spin }
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
private fun OfflineRadar(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "offline-radar")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offline-radar-rotation"
    )

    Box(
        modifier = modifier.size(172.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val light = Color(0xFFE4E4EA)
            val mid = Color(0xFF6B6B75)
            val centerRadius = 42.dp.toPx()

            drawCircle(
                color = Color(0xFF1A1A1F),
                radius = 50.dp.toPx(),
                center = c
            )
            drawCircle(
                color = Color(0xFF25252B),
                radius = centerRadius,
                center = c
            )
            drawCircle(
                color = mid,
                radius = centerRadius,
                center = c,
                style = Stroke(width = 2.5.dp.toPx())
            )

            rotate(rotation, pivot = c) {
                val arcs = listOf(
                    Triple(58f, -78f, 72f),
                    Triple(68f, 18f, 62f),
                    Triple(77f, 128f, 48f),
                    Triple(62f, 205f, 36f)
                )
                arcs.forEachIndexed { index, arc ->
                    val (radiusDp, start, sweep) = arc
                    val radius = radiusDp.dp.toPx()
                    drawArc(
                        color = if (index % 2 == 0) {
                            light.copy(alpha = 0.9f)
                        } else {
                            mid.copy(alpha = 0.9f)
                        },
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(c.x - radius, c.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                val dots = listOf(
                    Triple(58f, -135f, 4.5f),
                    Triple(68f, 175f, 4f),
                    Triple(77f, 55f, 3.5f)
                )
                dots.forEach { (radiusDp, angle, dotDp) ->
                    val radians = Math.toRadians(angle.toDouble())
                    val radius = radiusDp.dp.toPx()
                    drawCircle(
                        color = light,
                        radius = dotDp.dp.toPx(),
                        center = Offset(
                            c.x + (radius * cos(radians)).toFloat(),
                            c.y + (radius * sin(radians)).toFloat()
                        )
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = Color(0xFFE4E4EA),
            modifier = Modifier.size(42.dp)
        )
    }
}

// ============================================================
// BANNER DE DESTAQUE
// ============================================================

private const val HeroAutoSlideMillis = 5_000L
private const val HeroMaxPages = 8
private val HeroBannerHeight = 340.dp

/**
 * Banner de destaque: imagem em tela cheia, botão de play de vidro no centro,
 * título embaixo e indicadores. Troca sozinho a cada 5 s.
 *
 * [backdropOf] devolve a URL da imagem larga do item.
 * TODO: ajuste o campo no HomeScreen (ex.: { it.backdropUrl }).
 */
@Composable
fun HeroBanner(
    hero: List<MediaItem>,
    onPlayClick: (MediaItem) -> Unit,
    onInfoClick: (MediaItem) -> Unit,
    backdropOf: (MediaItem) -> String?,
    modifier: Modifier = Modifier,
    /** Distância puxada em px (lida na camada gráfica, sem recompor). O banner dá zoom com ela. */
    pullProvider: () -> Float = { 0f },
    /** Muda a cada atualização concluída: o banner passa para a próxima foto. */
    refreshSignal: Int = 0
) {
    val items = hero.take(HeroMaxPages)
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })

    // Avança a cada 5 s; o efeito não depende de currentPage para a animação não ser cancelada a meio
    LaunchedEffect(items.size) {
        if (items.size > 1) {
            while (isActive) {
                delay(HeroAutoSlideMillis)
                if (!pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(
                        page = (pagerState.currentPage + 1) % items.size,
                        animationSpec = tween(650)
                    )
                }
            }
        }
    }

    // Depois de atualizar, troca a foto do destaque
    LaunchedEffect(refreshSignal) {
        if (refreshSignal > 0 && items.size > 1) {
            pagerState.animateScrollToPage(
                page = (pagerState.currentPage + 1) % items.size,
                animationSpec = tween(650)
            )
        }
    }

    // A altura total inclui a barra de status; a barra de cima sólida tapa o topo da imagem
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val heroHeightPx = with(LocalDensity.current) { (HeroBannerHeight + statusBar).toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(HeroBannerHeight + statusBar)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Zoom a partir do topo: a base desce junto com o conteúdo abaixo
                    val zoom = 1f + pullProvider() / heroHeightPx
                    scaleX = zoom
                    scaleY = zoom
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .clipToBounds()
        ) { page ->
            val item = items[page]
            HeroSlide(
                item = item,
                imageUrl = backdropOf(item),
                onPlayClick = { onPlayClick(item) },
                onInfoClick = { onInfoClick(item) }
            )
        }

        HeroDots(
            count = items.size,
            selected = pagerState.currentPage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .graphicsLayer { translationY = pullProvider() }
        )
    }
}

@Composable
private fun HeroSlide(
    item: MediaItem,
    imageUrl: String?,
    onPlayClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "hero-ken-burns")
    val scale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero-scale"
    )
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero-play-pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onInfoClick
            )
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(300)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = scale; scaleY = scale },
            loading = {
                // Mesmo brilho calmo do banner carregando: sem bloco cinza claro
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(rememberSoftShimmerBrush())
                )
            },
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(XfSurface)
                )
            }
        )
        // Escurece apenas a base (título e indicadores); o topo recebe a sombra global por cima
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.78f to Color.Black.copy(alpha = 0.35f),
                        1.0f to Color.Black.copy(alpha = 0.95f)
                    )
                )
        )

        // Botão de play de vidro, sem anel colorido
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), CircleShape)
                .clickable(onClick = onPlayClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Assistir",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 36.dp)
        )
    }
}

@Composable
private fun HeroDots(
    count: Int,
    selected: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val active = index == selected
            val width by animateDpAsState(
                targetValue = if (active) 26.dp else 8.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                label = "hero-dot-width-$index"
            )
            val color by animateColorAsState(
                targetValue = if (active) Color.White else Color.White.copy(alpha = 0.28f),
                animationSpec = tween(220),
                label = "hero-dot-color-$index"
            )
            Box(
                Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

// ============================================================
// BARRA DE CIMA
// ============================================================

/** Barra de cima transparente: definições à esquerda, pesquisa à direita. Sem título. */
@Composable
internal fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopBarIcon(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = "Voltar",
            onClick = onBack
        )

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp
            ),
            cursorBrush = SolidColor(XfRed),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboard?.hide()
                    onSubmit(query)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .padding(horizontal = 8.dp),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Pesquisar",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp
                            ),
                            color = XfMuted.copy(alpha = 0.85f)
                        )
                    }
                    innerTextField()
                }
            }
        )

    }
}

@Composable
fun HomeTopBar(
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopBarIcon(Icons.Rounded.Settings, "Definições", onSettingsClick)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TopBarIcon(Icons.Rounded.History, "Histórico", onHistoryClick)
            TopBarIcon(Icons.Rounded.Search, "Pesquisar", onSearchClick)
        }
    }
}

@Composable
internal fun TopBarIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "topbar-press"
    )
    Box(
        modifier = Modifier
            .size(46.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

// ============================================================
// BOTÃO FLUTUANTE DA TV — ABRE PEDIDOS
// ============================================================

@Composable
internal fun TvPedidosFab(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    iconSize: Dp = 72.dp
) {
    val transition = rememberInfiniteTransition(label = "tv-pedidos")
    val bob by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv-bob"
    )
    val sway by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv-sway"
    )
    val glow by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv-glow"
    )
    val eyes by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv-eyes"
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "tv-press"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClickLabel = "Abrir Pedidos",
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer {
                translationY = bob.dp.toPx()
                rotationZ = sway
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(clickModifier)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.minDimension / 72f
            val w = size.width
            val h = size.height
            val cx = w / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4EA8FF).copy(alpha = 0.36f * glow),
                        Color(0xFF4EA8FF).copy(alpha = 0.12f * glow),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.56f),
                    radius = 35f * u
                ),
                radius = 35f * u,
                center = Offset(cx, h * 0.56f)
            )

            val antennaColor = Color(0xFF9ADEFF)
            drawLine(
                color = antennaColor,
                start = Offset(26f * u, 27f * u),
                end = Offset(17f * u, 11f * u),
                strokeWidth = 3f * u,
                cap = StrokeCap.Round
            )
            drawLine(
                color = antennaColor,
                start = Offset(46f * u, 27f * u),
                end = Offset(55f * u, 11f * u),
                strokeWidth = 3f * u,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFE6F7FF),
                radius = 2.2f * u,
                center = Offset(17f * u, 11f * u)
            )
            drawCircle(
                color = Color(0xFFE6F7FF),
                radius = 2.2f * u,
                center = Offset(55f * u, 11f * u)
            )

            val footColor = Color(0xFF2B8EFF)
            drawLine(
                color = footColor,
                start = Offset(25f * u, 57f * u),
                end = Offset(21f * u, 64f * u),
                strokeWidth = 3.2f * u,
                cap = StrokeCap.Round
            )
            drawLine(
                color = footColor,
                start = Offset(47f * u, 57f * u),
                end = Offset(51f * u, 64f * u),
                strokeWidth = 3.2f * u,
                cap = StrokeCap.Round
            )

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF7DD4FF), Color(0xFF2D8CFF), Color(0xFF155CEB)),
                    start = Offset(10f * u, 23f * u),
                    end = Offset(62f * u, 59f * u)
                ),
                topLeft = Offset(10f * u, 23f * u),
                size = Size(52f * u, 35f * u),
                cornerRadius = CornerRadius(10f * u, 10f * u)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.38f),
                topLeft = Offset(11f * u, 24f * u),
                size = Size(50f * u, 33f * u),
                cornerRadius = CornerRadius(9f * u, 9f * u),
                style = Stroke(width = 1.2f * u)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B2C55), Color(0xFF041225)),
                    startY = 29f * u,
                    endY = 49f * u
                ),
                topLeft = Offset(17f * u, 29f * u),
                size = Size(38f * u, 20f * u),
                cornerRadius = CornerRadius(5.5f * u, 5.5f * u)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(19f * u, 31f * u),
                size = Size(15f * u, 2.2f * u),
                cornerRadius = CornerRadius(1.1f * u, 1.1f * u)
            )

            val eyeHeight = 9f * u * eyes
            val eyeWidth = 3.6f * u
            val eyeTop = 39f * u - eyeHeight / 2f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(31.5f * u - eyeWidth / 2f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = CornerRadius(eyeWidth / 2f, eyeWidth / 2f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(40.5f * u - eyeWidth / 2f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = CornerRadius(eyeWidth / 2f, eyeWidth / 2f)
            )

            drawCircle(
                color = Color(0xFF9BE3FF).copy(alpha = 0.9f),
                radius = 1.6f * u,
                center = Offset(51f * u, 54f * u)
            )
        }
    }
}

// ============================================================
// MENU DE BAIXO
// ============================================================

private data class NavItem(val label: String, val icon: ImageVector)

private val NavItems = listOf(
    NavItem("Início", Icons.Rounded.Home),
    NavItem("Gêneros", Icons.Rounded.Category),
    NavItem("Downloads", Icons.Rounded.Download),
    NavItem("Conta", Icons.Rounded.Person)
)

private val NavSelected = Color.White
private val NavIdle = Color.White.copy(alpha = 0.62f)

@Composable
fun BottomNav(
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    // Entrada: sobe de baixo com fade
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }

    val barShape = RoundedCornerShape(50)
    val pillShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .graphicsLayer {
                translationY = (1f - appear.value) * 180f
                alpha = appear.value
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(barShape)
                .background(Color(0xF2000000))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), barShape)
                .padding(5.dp)
        ) {
            val itemWidth = maxWidth / NavItems.size
            // Destaque que desliza até o item selecionado
            val indicatorX by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                label = "nav-indicator"
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)), pillShape)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavItems.forEachIndexed { index, item ->
                    NavButton(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavButton(
    item: NavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "nav-press"
    )
    // Ícone "pula" ao ser selecionado
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = 420f),
        label = "nav-icon-scale"
    )
    val color by animateColorAsState(
        targetValue = if (selected) NavSelected else NavIdle,
        animationSpec = tween(220),
        label = "nav-color"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = color,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
        Text(
            text = item.label,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ============================================================
// SHIMMER DAS LISTAS
// ============================================================

// Cores baixas e bem próximas, para o brilho ficar calmo em fundo preto
private val ShimmerBase = Color(0xFF0B0B0D)
private val ShimmerHighlight = Color(0xFF1D1D21)

/** Pincel de shimmer suave: varredura lenta (2,4 s). Crie uma vez por linha e reuse nos blocos. */
@Composable
fun rememberSoftShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "soft-shimmer")
    val x by transition.animateFloat(
        initialValue = -500f,
        targetValue = 1500f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "soft-shimmer-x"
    )
    return Brush.linearGradient(
        colors = listOf(ShimmerBase, ShimmerHighlight, ShimmerBase),
        start = Offset(x, 0f),
        end = Offset(x + 500f, 250f)
    )
}

@Composable
fun SoftShimmerBlock(
    brush: Brush,
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp
) {
    Box(
        modifier = modifier
            .background(brush, RoundedCornerShape(corner))
    )
}

/**
 * Linha completa de placeholders: título + cards de pôster.
 * Use enquanto a seção carrega e também quando ela não tem conteúdo (sem texto de erro).
 */
@Composable
fun ShimmerMediaRow(
    modifier: Modifier = Modifier,
    cardCount: Int = 6
) {
    val brush = rememberSoftShimmerBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        SoftShimmerBlock(
            brush = brush,
            corner = 8.dp,
            modifier = Modifier
                .padding(start = 20.dp)
                .width(150.dp)
                .height(18.dp)
        )
        Spacer(Modifier.height(14.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(cardCount) {
                Column {
                    SoftShimmerBlock(
                        brush = brush,
                        modifier = Modifier.size(width = 116.dp, height = 170.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    SoftShimmerBlock(brush, Modifier.width(90.dp).height(12.dp), corner = 6.dp)
                    Spacer(Modifier.height(6.dp))
                    SoftShimmerBlock(brush, Modifier.width(60.dp).height(10.dp), corner = 5.dp)
                }
            }
        }
    }
}

// ============================================================
// BANNER CARREGANDO
// ============================================================

/**
 * Placeholder do banner: brilho bem escuro e calmo que se dissolve em preto na base,
 * então não há corte entre o banner e a lista. Repete o layout final (play, título, indicadores).
 */
@Composable
private fun HeroLoading(modifier: Modifier = Modifier) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val brush = rememberSoftShimmerBrush()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(HeroBannerHeight + statusBar)
            .background(Color.Black)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(brush)
        )
        // Dissolve topo e base no preto da tela
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.55f),
                        0.30f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.82f to Color.Black.copy(alpha = 0.80f),
                        1.00f to Color.Black
                    )
                )
        )

        // Botão de play de vidro, bem discreto
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), CircleShape)
        )

        // Título
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 38.dp)
                .width(150.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.07f))
        )

        // Indicadores
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(5) { index ->
                Box(
                    Modifier
                        .width(if (index == 0) 26.dp else 8.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = if (index == 0) 0.16f else 0.08f))
                )
            }
        }
    }
}
