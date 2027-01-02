package com.xcreenflix.app.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.xcreenflix.app.R
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.data.DownloadStore
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.MediaKind
import com.xcreenflix.app.data.PlaySource
import com.xcreenflix.app.data.SeasonInfo
import com.xcreenflix.app.data.WatchProgressEntry
import com.xcreenflix.app.data.WatchProgressStore
import com.xcreenflix.app.ui.components.openTelegramSupport
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfOnGold
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PlaybackRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val displayTitle: String = item.title,
    val startWithWebCast: Boolean = false,
    val seasons: List<SeasonInfo> = emptyList(),
    val prefetchedSources: List<PlaySource> = emptyList(),
    val episodeItem: MediaItem? = null,
    val artworkUrl: String? = null,
    val startPositionMs: Long = 0L,
    val autoPlayInternal: Boolean = false,
    val saveHistory: Boolean = true,
    val offlineDownloadId: String? = null
)

fun WatchProgressEntry.toPlaybackRequest(): PlaybackRequest = PlaybackRequest(
    item = item,
    season = seasonNumber,
    episode = episodeNumber,
    displayTitle = playbackTitle,
    artworkUrl = artworkUrl,
    startPositionMs = if (completed) 0L else positionMs,
    autoPlayInternal = true
)

data class DownloadRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val displayTitle: String = item.title,
    val prefetchedSources: List<PlaySource> = emptyList()
)

data class MultiEpisodeDownloadRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episodes: List<MediaItem> = emptyList()
)

@Composable
fun PlaybackHost(
    request: PlaybackRequest?,
    onClose: () -> Unit
) {
    val activeRequest = request ?: return
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    var loading by remember(request) { mutableStateOf(request.prefetchedSources.isEmpty()) }
    var error by remember(request) { mutableStateOf(false) }
    var sources by remember(request) {
        mutableStateOf(request.prefetchedSources)
    }
    var retryToken by remember(request) { mutableIntStateOf(0) }
    var playingSource by remember(request) { mutableStateOf<PlaySource?>(null) }
    var selectedPlayer by remember(request) {
        mutableStateOf(
            when {
                request.autoPlayInternal -> PlayerType.INTERNAL
                else -> null
            }
        )
    }
    var missingApp by remember(request) { mutableStateOf<DownloadApp?>(null) }

    LaunchedEffect(request, retryToken) {
        val current = request ?: return@LaunchedEffect
        if (current.prefetchedSources.isNotEmpty() && retryToken == 0) {
            loading = false
            error = false
            sources = current.prefetchedSources
            return@LaunchedEffect
        }
        loading = true
        error = false
        sources = emptyList()
        try {
            val loaded = repository.loadSources(
                item = current.item,
                season = current.season,
                episode = current.episode
            )
            if (loaded.isEmpty()) {
                error = true
            } else {
                sources = loaded
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    val playing = playingSource
    if (playing != null) {
        InternalPlayerScreen(
            request = activeRequest,
            initialSource = playing,
            onClose = {
                playingSource = null
                onClose()
            }
        )
        return
    }

    if (sources.isNotEmpty()) {
        when (selectedPlayer) {
            null -> if (request.startWithWebCast) {
                CastChoiceSheet(
                    title = activeRequest.displayTitle,
                    onDismiss = onClose,
                    onWebCast = { selectedPlayer = PlayerType.WEB_CAST }
                )
            } else {
                PlayerChoiceSheet(
                    title = activeRequest.displayTitle,
                    onDismiss = onClose,
                    onInternal = { selectedPlayer = PlayerType.INTERNAL },
                    onVlc = { selectedPlayer = PlayerType.VLC },
                    onWebCast = { selectedPlayer = PlayerType.WEB_CAST }
                )
            }
            else -> {
                val isExternal = selectedPlayer == PlayerType.VLC || selectedPlayer == PlayerType.WEB_CAST
                val externalSources = remember(sources, request) {
                    sources.filter {
                        it.format?.equals("iframe", ignoreCase = true) != true &&
                            !(it.externalUrl ?: it.url).isNullOrBlank()
                    }
                }
                ServerChoiceSheet(
                    title = activeRequest.displayTitle,
                    sources = if (isExternal) externalSources else sources,
                    emptyMessage = when (selectedPlayer) {
                        PlayerType.VLC -> "Nenhum servidor disponível para o VLC."
                        PlayerType.WEB_CAST -> "Nenhum servidor disponível para o Web Cast."
                        else -> null
                    },
                    onDismiss = onClose,
                    onBack = { selectedPlayer = null },
                    onSelect = { source ->
                        when (selectedPlayer) {
                            PlayerType.VLC -> {
                                if (launchVlc(context, source, externalTitle(activeRequest))) {
                                    onClose()
                                } else {
                                    missingApp = DownloadApp.VLC
                                }
                            }
                            PlayerType.WEB_CAST -> {
                                if (launchWebCast(context, source, externalTitle(activeRequest))) {
                                    onClose()
                                } else {
                                    missingApp = DownloadApp.WEB_CAST
                                }
                            }
                            else -> playingSource = source
                        }
                    }
                )
            }
        }
    } else {
        VideoLinkStatusSheet(
            title = activeRequest.displayTitle,
            loading = loading,
            error = error,
            onRetry = {
                loading = true
                error = false
                retryToken += 1
            },
            onTelegram = { openTelegramSupport(context) },
            onDismiss = onClose
        )
    }

    missingApp?.let { app ->
        AppRequiredDialog(
            app = app,
            onDismiss = { missingApp = null },
            onInstall = { openPlayStore(context, app) },
            onTelegram = { openTelegramSupport(context) }
        )
    }
}

@Composable
fun DownloadHost(
    request: DownloadRequest?,
    onClose: () -> Unit,
    onInternalDownload: (DownloadEntry) -> Unit = {}
) {
    val activeRequest = request ?: return
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    var loading by remember(request) { mutableStateOf(request.prefetchedSources.isEmpty()) }
    var error by remember(request) { mutableStateOf(false) }
    var sources by remember(request) {
        mutableStateOf(request.prefetchedSources)
    }
    var retryToken by remember(request) { mutableIntStateOf(0) }
    var selectedApp by remember(request) { mutableStateOf<DownloadApp?>(null) }
    var internalDownload by remember(request) { mutableStateOf(false) }
    var missingApp by remember(request) { mutableStateOf<DownloadApp?>(null) }

    LaunchedEffect(request, retryToken) {
        val current = request ?: return@LaunchedEffect
        if (current.prefetchedSources.isNotEmpty() && retryToken == 0) {
            loading = false
            error = false
            sources = current.prefetchedSources
            return@LaunchedEffect
        }
        loading = true
        error = false
        sources = emptyList()
        try {
            val loaded = repository.loadSources(
                item = current.item,
                season = current.season,
                episode = current.episode
            )
            if (loaded.isEmpty()) {
                error = true
            } else {
                sources = loaded
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    val internalSources = remember(sources, request) {
        val direct = sources.filter { source ->
            val format = source.format?.lowercase()
            val url = source.externalUrl?.takeIf { it.isNotBlank() } ?: source.url
            format != "iframe" && url.startsWith("http", ignoreCase = true)
        }
        direct.ifEmpty { sources }
    }
    val startInternalDownload: (PlaySource) -> Unit = { source ->
        val entry = DownloadStore.enqueue(
            context = context.applicationContext,
            item = activeRequest.item,
            season = activeRequest.season,
            episode = activeRequest.episode,
            displayTitle = activeRequest.displayTitle,
            artworkUrl = activeRequest.item.episodeStillUrl
                ?: activeRequest.item.backdropUrl
                ?: activeRequest.item.posterUrl,
            source = source
        )
        onInternalDownload(entry)
        onClose()
    }

    when {
        sources.isEmpty() -> VideoLinkStatusSheet(
            title = activeRequest.displayTitle,
            loading = loading,
            error = error,
            onRetry = {
                loading = true
                error = false
                retryToken += 1
            },
            onTelegram = { openTelegramSupport(context) },
            onDismiss = onClose
        )

        internalDownload -> ServerChoiceSheet(
            title = activeRequest.displayTitle,
            sources = internalSources,
            note = "Escolhe o servidor para baixar dentro do app.",
            emptyMessage = "Nenhum servidor disponível para baixar.",
            onDismiss = onClose,
            onBack = { internalDownload = false },
            onSelect = startInternalDownload
        )

        selectedApp == null -> DownloadAppChoiceSheet(
            title = activeRequest.displayTitle,
            onDismiss = onClose,
            onAdm = { selectedApp = DownloadApp.ADM },
            onOneDm = { selectedApp = DownloadApp.ONE_DM },
            onInternalDownload = { internalDownload = true }
        )

        else -> {
            val app = selectedApp
            ServerChoiceSheet(
                title = activeRequest.displayTitle,
                sources = sources,
                note = "Escolhe o servidor e o download abre no ${app?.label}.",
                onDismiss = onClose,
                onBack = { selectedApp = null },
                onSelect = { source ->
                    if (app != null && launchDownloadApp(context, app, source, activeRequest.displayTitle)) {
                        onClose()
                    } else if (app != null) {
                        missingApp = app
                    }
                }
            )
        }
    }

    missingApp?.let { app ->
        AppRequiredDialog(
            app = app,
            onDismiss = { missingApp = null },
            onInstall = { openPlayStore(context, app) },
            onTelegram = { openTelegramSupport(context) }
        )
    }
}

private fun episodeDownloadKey(item: MediaItem): String {
    return "${item.seasonNumber ?: -1}:${item.episodeNumber ?: -1}:${item.id}"
}

private fun pickEpisodeDownloadSource(
    sources: List<PlaySource>,
    chosen: PlaySource
): PlaySource? {
    val direct = sources.filter { source ->
        val format = source.format?.lowercase()
        val url = source.externalUrl?.takeIf { it.isNotBlank() } ?: source.url
        format != "iframe" && url.startsWith("http", ignoreCase = true)
    }
    val pool = direct.ifEmpty { sources }
    val chosenAudio = audioTag(chosen)
    val audioPool = if (chosenAudio != null) {
        pool.filter { audioTag(it) == chosenAudio }
    } else {
        pool
    }
    if (chosenAudio != null && audioPool.isEmpty()) return null
    return audioPool.firstOrNull {
        it.server == chosen.server && it.serverIndex == chosen.serverIndex
    } ?: audioPool.firstOrNull { it.server == chosen.server }
        ?: audioPool.getOrNull(chosen.serverIndex)
        ?: audioPool.firstOrNull()
}

private fun audioTag(source: PlaySource): String? {
    val raw = source.audioLabel?.takeIf { it.isNotBlank() }
        ?: source.audio?.takeIf { it.isNotBlank() }
        ?: return null
    val normalized = raw.trim().lowercase()
    return when {
        normalized.startsWith("dub") -> "DUB"
        normalized.startsWith("leg") || normalized.startsWith("sub") -> "LEG"
        else -> raw.trim().uppercase()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiEpisodeDownloadHost(
    request: MultiEpisodeDownloadRequest?,
    onClose: () -> Unit,
    onInternalDownload: (DownloadEntry) -> Unit = {}
) {
    val active = request ?: return
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    var loading by remember(active) { mutableStateOf(true) }
    var error by remember(active) { mutableStateOf(false) }
    var retryToken by remember(active) { mutableIntStateOf(0) }
    var sourcesByEpisode by remember(active) {
        mutableStateOf<Map<String, List<PlaySource>>>(emptyMap())
    }

    LaunchedEffect(active, retryToken) {
        loading = true
        error = false
        sourcesByEpisode = emptyMap()
        try {
            val loaded = coroutineScope {
                active.episodes.map { episode ->
                    async {
                        val sources = try {
                            repository.loadSources(
                                item = active.item,
                                season = episode.seasonNumber ?: active.season,
                                episode = episode.episodeNumber
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            emptyList()
                        }
                        episodeDownloadKey(episode) to sources
                    }
                }.awaitAll()
            }.toMap()
            sourcesByEpisode = loaded
            error = loaded.values.all { it.isEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    if (!loading && !error) {
        val baseSources = active.episodes.asSequence()
            .mapNotNull { episode ->
                sourcesByEpisode[episodeDownloadKey(episode)]?.takeIf { it.isNotEmpty() }
            }
            .firstOrNull()
            .orEmpty()
        val internalSources = remember(baseSources) {
            val direct = baseSources.filter { source ->
                val format = source.format?.lowercase()
                val url = source.externalUrl?.takeIf { it.isNotBlank() } ?: source.url
                format != "iframe" && url.startsWith("http", ignoreCase = true)
            }
            direct.ifEmpty { baseSources }
        }
        if (internalSources.isNotEmpty()) {
            ServerChoiceSheet(
                title = active.item.title,
                sources = internalSources,
                note = "Escolhe o servidor. Só entram os episódios com o áudio escolhido.",
                onDismiss = onClose,
                onBack = onClose,
                onSelect = { source ->
                    val entries = active.episodes.mapNotNull { episode ->
                        val season = episode.seasonNumber ?: active.season
                        val episodeNumber = episode.episodeNumber ?: return@mapNotNull null
                        val pool = sourcesByEpisode[episodeDownloadKey(episode)].orEmpty()
                        val picked = pickEpisodeDownloadSource(pool, source)
                            ?: return@mapNotNull null
                        DownloadStore.enqueue(
                            context = context.applicationContext,
                            item = active.item,
                            season = season,
                            episode = episodeNumber,
                            displayTitle = episodeDisplayTitle(episode),
                            artworkUrl = episode.episodeStillUrl
                                ?: episode.posterUrl
                                ?: active.item.posterUrl,
                            source = picked
                        )
                    }
                    if (entries.isNotEmpty()) {
                        if (entries.size < active.episodes.size) {
                            Toast.makeText(
                                context,
                                "${entries.size} de ${active.episodes.size} episódios disponíveis neste áudio.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        val first = entries.firstOrNull {
                            it.status != DownloadStatus.COMPLETED
                        } ?: entries.first()
                        onInternalDownload(first)
                    } else {
                        Toast.makeText(
                            context,
                            "Nenhum episódio selecionado está disponível neste áudio.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onClose()
                }
            )
            return
        }
    }

    MultiDownloadStatusSheet(
        loading = loading,
        onRetry = { retryToken += 1 },
        onDismiss = onClose
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiDownloadStatusSheet(
    loading: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF1B1B1F),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (loading) {
                MorphingLoader(diameter = 48.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "A carregar servidores...",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 14.sp
                )
            } else {
                Text(
                    text = "Não foi possível carregar os servidores.",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                PlayerPillButton(
                    text = "Tentar novamente",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRetry,
                    height = 42.dp
                )
            }
        }
    }
}

@Composable
fun EpisodeOptionsHost(
    item: MediaItem?,
    onDismiss: () -> Unit,
    onWatch: (PlaybackRequest) -> Unit,
    onDownload: (DownloadRequest) -> Unit
) {
    val active = item ?: return
    val context = LocalContext.current
    val title = remember(active) { episodeDisplayTitle(active) }
    val resumePosition = remember(active) {
        WatchProgressStore.resumePositionFor(
            context = context,
            parent = active,
            season = active.seasonNumber,
            episode = active.episodeNumber
        )
    }

    EpisodeOptionsSheet(
        title = title,
        onDismiss = onDismiss,
        onWatch = {
            onWatch(
                PlaybackRequest(
                    item = active,
                    season = active.seasonNumber,
                    episode = active.episodeNumber,
                    displayTitle = title,
                    episodeItem = active,
                    artworkUrl = active.episodeStillUrl,
                    startPositionMs = resumePosition
                )
            )
        },
        onDownload = {
            onDownload(
                DownloadRequest(
                    item = active,
                    season = active.seasonNumber,
                    episode = active.episodeNumber,
                    displayTitle = title
                )
            )
        },
        onCast = {
            onWatch(
                PlaybackRequest(
                    item = active,
                    season = active.seasonNumber,
                    episode = active.episodeNumber,
                    displayTitle = title,
                    startWithWebCast = true,
                    episodeItem = active,
                    artworkUrl = active.episodeStillUrl,
                    startPositionMs = resumePosition
                )
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeOptionsSheet(
    title: String,
    onDismiss: () -> Unit,
    onWatch: () -> Unit,
    onDownload: () -> Unit,
    onCast: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF17171A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 18.dp)
        ) {
            Text(
                text = "Opções",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            PlayerOptionRow(
                label = "Assistir",
                index = 0,
                icon = { EpisodeOptionIcon(Icons.Rounded.PlayArrow) },
                onClick = onWatch
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "Baixar",
                index = 1,
                icon = { EpisodeOptionIcon(Icons.Rounded.Download) },
                onClick = onDownload
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "Espelhar",
                index = 2,
                icon = { EpisodeOptionIcon(Icons.Rounded.Cast) },
                onClick = onCast
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Assistir abre o player interno, VLC ou Web Cast. Baixar escolhe o app de download.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EpisodeOptionIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoLinkStatusSheet(
    title: String,
    loading: Boolean,
    error: Boolean,
    onRetry: () -> Unit,
    onTelegram: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF131316),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.4f))
                )
            }
        },
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 4.dp, bottom = 24.dp)
        ) {
            if (loading) {
                MorphingLoader(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Text(
                    text = "Vídeo indisponível",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 22.sp
                    ),
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (error) {
                        "Não foi possível encontrar um link para \"$title\". " +
                            "Tenta novamente ou fala com a nossa equipa no Telegram."
                    } else {
                        "Não foi possível carregar o link deste vídeo. " +
                            "Tenta novamente ou fala com a nossa equipa no Telegram."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(22.dp))
                SupportPillButton(
                    text = "Abrir Telegram",
                    icon = Icons.Rounded.Send,
                    container = Color(0xFF229ED9),
                    iconTint = Color(0xFF229ED9),
                    onClick = onTelegram
                )
                Spacer(Modifier.height(12.dp))
                SupportPillButton(
                    text = "Tentar novamente",
                    icon = Icons.Rounded.Refresh,
                    container = Color.Transparent,
                    iconTint = Color.Black,
                    borderColor = Color.White.copy(alpha = 0.35f),
                    onClick = onRetry
                )
            }
        }
    }
}

@Composable
private fun SupportPillButton(
    text: String,
    icon: ImageVector,
    container: Color,
    iconTint: Color,
    onClick: () -> Unit,
    borderColor: Color? = null,
    textColor: Color = Color.White
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(container)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(46.dp))
    }
}

private enum class PlayerType { INTERNAL, VLC, WEB_CAST }

private enum class DownloadApp(
    val label: String,
    val storeId: String,
    val packages: List<String>,
    val filenameExtra: String,
    val description: String,
    val iconRes: Int,
    val verb: String,
    val retryStep: String,
    val startStep: String,
    val footerLabel: String
) {
    ADM(
        label = "ADM",
        storeId = "com.dv.adm",
        packages = listOf("com.dv.adm"),
        filenameExtra = "com.android.extra.filename",
        description = "um gestor de downloads gratuito para Android, com várias ligações em paralelo e retoma",
        iconRes = R.drawable.adm_icon,
        verb = "faz os downloads",
        retryStep = "toca no servidor novamente",
        startStep = "O download começa no ADM",
        footerLabel = "Downloads pelo ADM"
    ),
    ONE_DM(
        label = "1DM",
        storeId = "idm.internet.download.manager",
        packages = listOf(
            "idm.internet.download.manager.plus",
            "idm.internet.download.manager",
            "idm.internet.download.manager.adm.lite"
        ),
        filenameExtra = "extra_filename",
        description = "um gestor de downloads gratuito para Android, rápido e com retoma",
        iconRes = R.drawable.one_dm_icon,
        verb = "faz os downloads",
        retryStep = "toca no servidor novamente",
        startStep = "O download começa no 1DM",
        footerLabel = "Downloads pelo 1DM"
    ),
    VLC(
        label = "VLC",
        storeId = "org.videolan.vlc",
        packages = listOf("org.videolan.vlc"),
        filenameExtra = "",
        description = "um player gratuito para Android, com melhor suporte de áudio e formatos",
        iconRes = R.drawable.vlc_icon,
        verb = "abre o vídeo",
        retryStep = "assiste de novo",
        startStep = "O vídeo começa a tocar",
        footerLabel = "Player externo VLC"
    ),
    WEB_CAST(
        label = "Web Cast",
        storeId = "com.instantbits.cast.webvideo",
        packages = listOf("com.instantbits.cast.webvideo"),
        filenameExtra = "",
        description = "um recetor gratuito para Chromecast, Roku e DLNA",
        iconRes = R.drawable.webcast_icon,
        verb = "transmite o vídeo",
        retryStep = "tenta de novo",
        startStep = "O vídeo abre no Web Cast",
        footerLabel = "Player externo Web Cast"
    )
}

private const val PLAYER_SERVER_NOTE =
    "Se tiver algum problema com o áudio, como falta de áudio, áudio dessincronizado ou algo semelhante, tente usar um dos players externos."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerChoiceSheet(
    title: String,
    sources: List<PlaySource>,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onSelect: (PlaySource) -> Unit,
    note: String = PLAYER_SERVER_NOTE,
    emptyMessage: String? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF1B1B1F),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 52.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sources.isEmpty() && !emptyMessage.isNullOrBlank()) {
                    item {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 18.dp)
                        )
                    }
                }
                itemsIndexed(
                    items = sources,
                    key = { index, source -> "server-$index-${source.url}" }
                ) { index, source ->
                    ServerOptionRow(
                        index = index,
                        label = source.server?.takeIf { it.isNotBlank() } ?: "Servidor ${index + 1}",
                        badge = serverBadge(source),
                        onClick = { onSelect(source) }
                    )
                }
                if (sources.isNotEmpty()) {
                    item {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = Color.White.copy(alpha = 0.62f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, start = 4.dp, end = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerOptionRow(
    index: Int,
    label: String,
    badge: String?,
    onClick: () -> Unit
) {
    val (motion, animatedClick) = rememberCardMotion(index, onClick)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .then(motion)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF28262F))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .clickable(onClick = animatedClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFF36343F)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            val shape = RoundedCornerShape(6.dp)
            val color = when (badge.uppercase()) {
                "DUB" -> Color(0xFF42A83A)
                "LEG" -> Color(0xFF00A9E0)
                else -> Color.White.copy(alpha = 0.16f)
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                ),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .clip(shape)
                    .background(color)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun serverBadge(source: PlaySource): String? {
    audioTag(source)?.let { return it }
    return source.quality?.takeIf { it.isNotBlank() }?.uppercase()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadAppChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    onAdm: () -> Unit,
    onOneDm: () -> Unit,
    onInternalDownload: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF17171A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            PlayerOptionRow(
                label = "ADM",
                index = 0,
                icon = { DownloadOptionIcon(DownloadApp.ADM) },
                onClick = onAdm
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "1DM",
                index = 1,
                icon = { DownloadOptionIcon(DownloadApp.ONE_DM) },
                onClick = onOneDm
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "Baixar pelo app",
                index = 2,
                icon = {
                    Image(
                        painter = painterResource(R.drawable.app_icon),
                        contentDescription = "Baixar pelo app",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                },
                onClick = onInternalDownload
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Baixa no próprio app para veres offline. ADM e 1DM abrem noutra aplicação.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DownloadOptionIcon(app: DownloadApp) {
    Image(
        painter = painterResource(app.iconRes),
        contentDescription = app.label,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRequiredDialog(
    app: DownloadApp,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
    onTelegram: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF131316),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.4f))
                )
            }
        },
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 4.dp, bottom = 24.dp)
        ) {
            Text(
                text = "Instalação necessária",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp
                ),
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Antes de continuar, você precisa fazer o download do seguinte app " +
                    "(${app.label}). Após feito o download, volte aqui e continue sua ação.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = Color.White.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(22.dp))
            SupportPillButton(
                text = "Instalar ${app.label}",
                icon = Icons.Rounded.Download,
                container = XfGold,
                iconTint = XfOnGold,
                textColor = XfOnGold,
                onClick = onInstall
            )
            Spacer(Modifier.height(12.dp))
            SupportPillButton(
                text = "Telegram",
                icon = Icons.Rounded.Send,
                container = Color(0xFF229ED9),
                iconTint = Color(0xFF229ED9),
                onClick = onTelegram
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CastChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    onWebCast: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF17171A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 18.dp)
        ) {
            Text(
                text = "Como deseja transmitir?",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            PlayerOptionRow(
                label = "Web Cast",
                index = 0,
                icon = { WebCastOptionIcon() },
                onClick = onWebCast
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Escolhe o Web Cast e depois o servidor para transmitir na TV.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WebCastOptionIcon() {
    Image(
        painter = painterResource(R.drawable.webcast_icon),
        contentDescription = "Web Cast",
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    onInternal: () -> Unit,
    onVlc: () -> Unit,
    onWebCast: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF17171A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            PlayerOptionRow(
                label = "Player Interno 1",
                index = 0,
                icon = {
                    Image(
                        painter = painterResource(R.drawable.app_icon),
                        contentDescription = "Player Interno",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                },
                onClick = onInternal
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "VLC",
                index = 1,
                icon = {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF4F4F4)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.vlc_icon),
                            contentDescription = "VLC",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                        )
                    }
                },
                onClick = onVlc
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "Web Cast",
                index = 2,
                icon = { WebCastOptionIcon() },
                onClick = onWebCast
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Se tiver algum problema com o áudio, como falta de áudio, áudio dessincronizado ou algo semelhante, tente usar um dos players externos.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlayerOptionRow(
    label: String,
    index: Int,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val (motion, animatedClick) = rememberCardMotion(index, onClick)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .then(motion)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF28262F))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .clickable(onClick = animatedClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF36343F)),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

// entrada em cascata e "afundar" ao tocar
@Composable
private fun rememberCardMotion(index: Int, onClick: () -> Unit): Pair<Modifier, () -> Unit> {
    val scope = rememberCoroutineScope()
    val entrance = remember { Animatable(0f) }
    val press = remember { Animatable(1f) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, tween(320, delayMillis = 80 + index.coerceAtMost(5) * 70))
    }
    val modifier = Modifier.graphicsLayer {
        alpha = entrance.value
        translationY = (1f - entrance.value) * 24.dp.toPx()
        scaleX = press.value
        scaleY = press.value
    }
    val click: () -> Unit = {
        if (!busy) {
            busy = true
            scope.launch {
                press.animateTo(0.94f, tween(80))
                press.animateTo(1f, tween(120))
                busy = false
                onClick()
            }
        }
    }
    return modifier to click
}

private data class PlaybackTarget(
    val season: Int?,
    val episode: Int?,
    val nonce: Int
)

private fun isSameSeries(first: MediaItem, second: MediaItem): Boolean {
    val firstSlug = first.slug?.takeIf { it.isNotBlank() }
    val secondSlug = second.slug?.takeIf { it.isNotBlank() }
    if (firstSlug != null && secondSlug != null) {
        return firstSlug.equals(secondSlug, ignoreCase = true)
    }
    return first.id == second.id
}

private fun DownloadEntry.toEpisodeMedia(): MediaItem {
    val season = seasonNumber
    val episode = episodeNumber
    val label = when {
        season != null && episode != null -> "EP ${season}x${episode}"
        episode != null -> "EP $episode"
        else -> item.episodeLabel
    }
    return item.copy(
        seasonNumber = season ?: item.seasonNumber,
        episodeNumber = episode ?: item.episodeNumber,
        episodeLabel = label ?: item.episodeLabel,
        title = item.title.ifBlank { title }
    )
}

private fun DownloadEntry.toOfflineSource(): PlaySource? {
    val file = localFile?.takeIf { it.exists() } ?: return null
    return PlaySource(
        url = Uri.fromFile(file).toString(),
        server = "Download",
        quality = qualityLabel,
        audioLabel = audioLabel,
        format = formatLabel
    )
}

private fun offlineEpisodeKey(season: Int?, episode: Int?): String {
    return "${season ?: -1}:${episode ?: -1}"
}

private class PlayerVideoRef {
    var textureView: TextureView? = null
    var player: MediaPlayer? = null
    var surface: Surface? = null
    var videoWidth: Int = 0
    var videoHeight: Int = 0
}

@Composable
private fun InternalPlayerScreen(
    request: PlaybackRequest,
    initialSource: PlaySource,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    val activity = remember(context) { context.findActivity() }
    val playerWindow = activity?.window
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val isSeries = request.item.kind != MediaKind.MOVIE ||
        request.seasons.isNotEmpty() ||
        request.season != null ||
        request.episode != null

    var seasons by remember(request) {
        mutableStateOf(request.seasons.sortedBy { it.number })
    }
    val episodeCache = remember(request) { mutableStateMapOf<Int, List<MediaItem>>() }

    var currentSeason by remember(request) { mutableStateOf(request.season) }
    var currentEpisode by remember(request) { mutableStateOf(request.episode) }
    var currentEpisodeMedia by remember(request) { mutableStateOf(request.episodeItem) }
    var currentDownloadId by remember(request) { mutableStateOf(request.offlineDownloadId) }
    var currentSource by remember(request) { mutableStateOf(initialSource) }
    var sourceAttempt by remember(request) { mutableIntStateOf(0) }
    var target by remember(request) {
        mutableStateOf(PlaybackTarget(request.season, request.episode, 0))
    }

    var preparing by remember(request) { mutableStateOf(true) }
    var sourceLoading by remember(request) { mutableStateOf(false) }
    var buffering by remember(request) { mutableStateOf(false) }
    var isPlaying by remember(request) { mutableStateOf(false) }
    var ended by remember(request) { mutableStateOf(false) }
    var durationMs by remember(request) { mutableIntStateOf(0) }
    var currentPosition by remember(request) {
        mutableIntStateOf(
            request.startPositionMs
                .coerceAtLeast(0L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        )
    }
    var lastProgressSavedAt by remember(request) { mutableLongStateOf(0L) }
    var scrubbing by remember(request) { mutableStateOf(false) }
    var playbackError by remember(request) { mutableStateOf<String?>(null) }
    var episodeError by remember(request) { mutableStateOf<String?>(null) }
    var suppressAutoNext by remember(request) { mutableStateOf(true) }

    var controlsVisible by remember(request) { mutableStateOf(true) }
    var interactionTick by remember(request) { mutableIntStateOf(0) }
    var advancedByCompletion by remember(request) { mutableStateOf(false) }
    var advanceToken by remember(request) { mutableIntStateOf(0) }

    var showEpisodePicker by remember(request) { mutableStateOf(false) }
    var pickerSeason by remember(request) { mutableStateOf<Int?>(null) }
    var pickerLoading by remember(request) { mutableStateOf(false) }
    var pickerError by remember(request) { mutableStateOf(false) }
    var pickerRetry by remember(request) { mutableIntStateOf(0) }

    var zoom by remember(request) { mutableFloatStateOf(1f) }
    var playbackSpeed by remember(request) { mutableFloatStateOf(1f) }
    var showSpeedPicker by remember(request) { mutableStateOf(false) }
    var showZoomPicker by remember(request) { mutableStateOf(false) }
    var locked by remember(request) { mutableStateOf(false) }
    var unlockVisible by remember(request) { mutableStateOf(false) }
    var unlockTick by remember(request) { mutableIntStateOf(0) }
    var subtitleCues by remember(request) { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitleName by remember(request) { mutableStateOf<String?>(null) }
    var subtitleError by remember(request) { mutableStateOf<String?>(null) }
    var showSubtitlePicker by remember(request) { mutableStateOf(false) }
    var hud by remember(request) { mutableStateOf<PlayerHud?>(null) }
    var hudTick by remember(request) { mutableIntStateOf(0) }
    var brightness by remember(request) {
        mutableFloatStateOf(
            playerWindow?.attributes?.screenBrightness
                ?.takeIf { it in 0f..1f }
                ?: currentScreenBrightness(context)
        )
    }
    var volume by remember(request) {
        mutableIntStateOf(
            runCatching {
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrDefault(0)
        )
    }

    val videoRef = remember(request) { PlayerVideoRef() }
    val backgroundInteraction = remember { MutableInteractionSource() }

    val releasePlayer: () -> Unit = {
        videoRef.player?.let { mp ->
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.setOnInfoListener(null) }
            runCatching { mp.setOnVideoSizeChangedListener(null) }
            runCatching { mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        videoRef.player = null
        runCatching { videoRef.surface?.release() }
        videoRef.surface = null
    }

    val seasonOptions = remember(seasons, currentSeason, pickerSeason) {
        if (seasons.isNotEmpty()) {
            seasons.sortedBy { it.number }
        } else {
            listOfNotNull(currentSeason, pickerSeason, 1)
                .distinct()
                .sorted()
                .map { SeasonInfo(number = it, name = "Temporada $it") }
        }
    }

    val downloadFlow = remember(context) { DownloadStore.entries(context) }
    val downloads by downloadFlow.collectAsStateWithLifecycle()
    val offlinePlayback = request.offlineDownloadId != null
    val offlineEntries = remember(downloads, request.item, offlinePlayback) {
        if (!offlinePlayback) {
            emptyList()
        } else {
            downloads.filter { entry ->
                entry.status == DownloadStatus.COMPLETED &&
                    entry.localFile?.exists() == true &&
                    isSameSeries(entry.item, request.item)
            }.sortedWith(
                compareBy<DownloadEntry> { it.seasonNumber ?: 1 }
                    .thenBy { it.episodeNumber ?: Int.MAX_VALUE }
            )
        }
    }
    val offlineSeasonOptions = remember(offlineEntries) {
        offlineEntries.mapNotNull { it.seasonNumber }
            .distinct()
            .sorted()
            .map { number -> SeasonInfo(number = number, name = "Temporada $number") }
    }
    val pickerSeasonOptions = if (offlinePlayback) offlineSeasonOptions else seasonOptions
    val offlineArtwork = offlineEntries.mapNotNull { entry ->
        val artwork = entry.localArtworkFile ?: return@mapNotNull null
        offlineEpisodeKey(entry.seasonNumber, entry.episodeNumber) to artwork
    }.toMap()

    fun offlineEntryFor(season: Int?, episode: Int?): DownloadEntry? {
        if (!offlinePlayback) return null
        val targetSeason = season ?: 1
        return offlineEntries.firstOrNull { entry ->
            (entry.seasonNumber ?: 1) == targetSeason && entry.episodeNumber == episode
        }
    }

    val currentOfflineArtwork = offlineEntryFor(currentSeason, currentEpisode)?.localArtworkFile
    val episodeArtwork: Any? = currentOfflineArtwork
        ?: currentEpisodeMedia?.episodeStillUrl
        ?: request.episodeItem?.episodeStillUrl
        ?: request.artworkUrl
        ?: request.item.episodeStillUrl
        ?: request.item.backdropHighUrl
        ?: request.item.backdropUrl
        ?: request.item.posterUrl

    val saveProgressNow: () -> Unit = {
        val duration = durationMs
        if (duration > 0 && !preparing && !ended) {
            val downloadId = currentDownloadId
            if (downloadId != null) {
                DownloadStore.updatePlaybackProgress(
                    context = context,
                    id = downloadId,
                    positionMs = currentPosition.toLong(),
                    durationMs = duration.toLong()
                )
            } else if (request.saveHistory) {
                WatchProgressStore.record(
                    context = context,
                    parent = request.item,
                    seasonNumber = currentSeason,
                    episodeNumber = currentEpisode,
                    artworkUrl = currentEpisodeMedia?.episodeStillUrl
                        ?: request.episodeItem?.episodeStillUrl
                        ?: request.artworkUrl
                        ?: request.item.episodeStillUrl,
                    positionMs = currentPosition.toLong(),
                    durationMs = duration.toLong()
                )
            }
        }
    }

    val saveAndClose: () -> Unit = {
        saveProgressNow()
        onClose()
    }

    val touchControls: () -> Unit = {
        controlsVisible = true
        interactionTick += 1
    }

    val applyBrightness: (Float) -> Unit = { value ->
        val window = activity?.window
        if (window != null) {
            runCatching {
                val attrs = window.attributes
                attrs.screenBrightness = value.coerceIn(0f, 1f)
                window.attributes = attrs
            }
        }
    }

    val applyVolume: (Int) -> Unit = { value ->
        runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                value.coerceIn(0, max),
                0
            )
        }
    }

    val applyPlaybackSpeed: (Float) -> Unit = { speed ->
        playbackSpeed = speed
        val mp = videoRef.player
        if (mp != null && !preparing && !ended) {
            val wasPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
            runCatching {
                mp.setPlaybackParams(PlaybackParams().setSpeed(speed))
                if (!wasPlaying && mp.isPlaying) mp.pause()
            }
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val displayName = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        runCatching { cursor.getString(0) }.getOrNull()
                    } else {
                        null
                    }
                }?.takeIf { it.isNotBlank() }
                    ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                    ?: "Legenda"
                val bytes = context.contentResolver.openInputStream(uri)
                    ?.use { it.readBytes() }
                    ?: error("Sem acesso ao ficheiro")
                if (bytes.isEmpty()) error("Ficheiro vazio")
                val cues = parseSubtitleCues(decodeSubtitleBytes(bytes))
                if (cues.isEmpty()) error("Sem falas reconhecidas")
                displayName to cues
            }
            result.onSuccess { (name, cues) ->
                subtitleCues = cues
                subtitleName = name
                subtitleError = null
                showSubtitlePicker = false
                touchControls()
            }.onFailure {
                subtitleError = "Não foi possível ler esta legenda. Usa um ficheiro SRT ou VTT."
            }
        }
    }

    val openEpisodePicker: () -> Unit = {
        val initial = currentSeason?.takeIf { season -> pickerSeasonOptions.any { it.number == season } }
            ?: pickerSeason?.takeIf { season -> pickerSeasonOptions.any { it.number == season } }
            ?: pickerSeasonOptions.firstOrNull()?.number
            ?: currentSeason
            ?: 1
        pickerSeason = initial
        pickerLoading = false
        pickerRetry = 0
        pickerError = false
        showEpisodePicker = true
        showSpeedPicker = false
        showZoomPicker = false
        showSubtitlePicker = false
        hud = null
        controlsVisible = false
    }

    val openSpeedPicker: () -> Unit = {
        showSpeedPicker = true
        showZoomPicker = false
        showSubtitlePicker = false
        showEpisodePicker = false
        hud = null
        controlsVisible = false
    }

    val openZoomPicker: () -> Unit = {
        showZoomPicker = true
        showSpeedPicker = false
        showSubtitlePicker = false
        showEpisodePicker = false
        hud = null
        controlsVisible = false
    }

    val openSubtitlePicker: () -> Unit = {
        showSubtitlePicker = true
        showZoomPicker = false
        showSpeedPicker = false
        showEpisodePicker = false
        hud = null
        controlsVisible = false
    }

    val lockPlayer: () -> Unit = {
        locked = true
        unlockVisible = false
        controlsVisible = false
        showEpisodePicker = false
        showSpeedPicker = false
        showZoomPicker = false
        showSubtitlePicker = false
        hud = null
        interactionTick += 1
    }

    val unlockPlayer: () -> Unit = {
        locked = false
        unlockVisible = false
        controlsVisible = true
        interactionTick += 1
    }

    val selectEpisode: (Int, Int, MediaItem?) -> Unit = { season, episode, media ->
        saveProgressNow()
        showEpisodePicker = false
        advanceToken = 0
        advancedByCompletion = false
        if (offlinePlayback) {
            val entry = offlineEntryFor(season, episode)
            currentDownloadId = entry?.id
            currentEpisodeMedia = media ?: entry?.toEpisodeMedia()
        } else {
            currentEpisodeMedia = media
        }
        currentSeason = season
        currentEpisode = episode
        ended = false
        target = PlaybackTarget(season, episode, target.nonce + 1)
    }

    val retryLoad: () -> Unit = {
        episodeError = null
        preparing = true
        advanceToken = 0
        advancedByCompletion = false
        target = PlaybackTarget(currentSeason, currentEpisode, target.nonce + 1)
    }

    val retryPlayback: () -> Unit = {
        playbackError = null
        preparing = true
        buffering = false
        isPlaying = false
        ended = false
        suppressAutoNext = true
        durationMs = 0
        currentPosition = 0
        sourceAttempt += 1
    }

    val togglePlayPause: () -> Unit = {
        val mp = videoRef.player
        if (mp != null) {
            if (ended) {
                ended = false
                runCatching { mp.seekTo(0) }
                runCatching {
                    mp.setPlaybackParams(PlaybackParams().setSpeed(playbackSpeed))
                }
                runCatching { mp.start() }
                isPlaying = true
            } else if (runCatching { mp.isPlaying }.getOrDefault(false)) {
                runCatching { mp.pause() }
                buffering = false
                isPlaying = false
                saveProgressNow()
            } else {
                runCatching {
                    mp.setPlaybackParams(PlaybackParams().setSpeed(playbackSpeed))
                }
                runCatching { mp.start() }
                isPlaying = true
            }
            touchControls()
        }
    }

    val seekBy: (Int) -> Unit = { deltaMs ->
        val mp = videoRef.player
        if (mp != null && durationMs > 0) {
            val nextPosition = (currentPosition + deltaMs).coerceIn(0, durationMs)
            runCatching { mp.seekTo(nextPosition) }
            currentPosition = nextPosition
            touchControls()
        }
    }

    val skipNext: () -> Unit = {
        if (currentEpisode != null) {
            saveProgressNow()
            touchControls()
            advancedByCompletion = false
            advanceToken += 1
        }
    }

    BackHandler {
        when {
            showEpisodePicker -> {
                showEpisodePicker = false
                touchControls()
            }
            showSpeedPicker -> {
                showSpeedPicker = false
                touchControls()
            }
            showZoomPicker -> {
                showZoomPicker = false
                touchControls()
            }
            showSubtitlePicker -> {
                showSubtitlePicker = false
                touchControls()
            }
            locked -> unlockPlayer()
            else -> saveAndClose()
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val originalOrientation = activity?.requestedOrientation
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            saveProgressNow()
            releasePlayer()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null) {
                runCatching {
                    val attrs = window.attributes
                    attrs.screenBrightness = originalBrightness
                    window.attributes = attrs
                }
            }
            if (activity != null && originalOrientation != null) {
                activity.requestedOrientation = originalOrientation
            }
        }
    }

    LaunchedEffect(request.item.id, request.item.kind, isSeries) {
        if (!isSeries || request.seasons.isNotEmpty()) return@LaunchedEffect
        try {
            val detail = repository.loadDetails(request.item, request.season)
            if (detail.seasons.isNotEmpty()) {
                seasons = detail.seasons.sortedBy { it.number }
            }
            val fallbackSeason = request.season
                ?: detail.defaultSeason
                ?: detail.seasons.firstOrNull()?.number
            if (currentSeason == null && fallbackSeason != null) {
                currentSeason = fallbackSeason
            }
            if (fallbackSeason != null && detail.episodes.isNotEmpty()) {
                val matching = detail.episodes.filter {
                    it.seasonNumber == null || it.seasonNumber == fallbackSeason
                }
                if (matching.isNotEmpty()) {
                    episodeCache[fallbackSeason] = matching
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(target) {
        if (target.nonce == 0) return@LaunchedEffect
        val targetSeason = target.season
        val targetEpisode = target.episode
        sourceLoading = true
        preparing = true
        buffering = false
        isPlaying = false
        ended = false
        playbackError = null
        episodeError = null
        suppressAutoNext = true
        durationMs = 0
        currentPosition = 0
        showEpisodePicker = false
        showSpeedPicker = false
        showZoomPicker = false
        showSubtitlePicker = false
        locked = false
        unlockVisible = false
        hud = null
        subtitleCues = emptyList()
        subtitleName = null
        subtitleError = null
        runCatching { videoRef.player?.pause() }
        try {
            if (offlinePlayback) {
                val entry = offlineEntryFor(targetSeason, targetEpisode)
                val source = entry?.toOfflineSource()
                if (entry == null || source == null) {
                    episodeError = "Este episódio não está disponível offline."
                    preparing = false
                    suppressAutoNext = false
                } else {
                    currentDownloadId = entry.id
                    currentEpisodeMedia = entry.toEpisodeMedia()
                    currentSource = source
                    sourceAttempt += 1
                }
            } else {
                val loaded = repository.loadSources(request.item, targetSeason, targetEpisode)
                val chosen = choosePlaybackSource(loaded, currentSource)
                if (chosen == null) {
                    episodeError = if (isSeries) {
                        "Não encontrámos um servidor disponível para este episódio."
                    } else {
                        "Não encontrámos um servidor disponível para este vídeo."
                    }
                    preparing = false
                    suppressAutoNext = false
                } else {
                    currentSource = chosen
                    sourceAttempt += 1
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            episodeError = if (offlinePlayback) {
                "Não foi possível reproduzir este episódio offline."
            } else {
                "Não foi possível carregar o link deste vídeo. Verifica a ligação e tenta novamente."
            }
            preparing = false
            suppressAutoNext = false
        } finally {
            sourceLoading = false
        }
    }

    LaunchedEffect(advanceToken) {
        if (advanceToken == 0) return@LaunchedEffect
        val auto = advancedByCompletion
        val season = currentSeason
        val episode = currentEpisode
        if (season == null || episode == null) {
            if (auto) ended = true
            return@LaunchedEffect
        }
        if (offlinePlayback) {
            val currentIndex = offlineEntries.indexOfFirst { entry ->
                entry.episodeNumber == episode && (entry.seasonNumber ?: 1) == season
            }
            val next = if (currentIndex >= 0) {
                offlineEntries.getOrNull(currentIndex + 1)
            } else {
                offlineEntries.firstOrNull { entry ->
                    val entrySeason = entry.seasonNumber ?: 1
                    entrySeason > season ||
                        (entrySeason == season && (entry.episodeNumber ?: -1) > episode)
                }
            }
            val nextEpisode = next?.episodeNumber
            if (next != null && nextEpisode != null) {
                val nextSeason = next.seasonNumber ?: season
                if (auto) showEpisodePicker = false
                currentDownloadId = next.id
                currentSeason = nextSeason
                currentEpisode = nextEpisode
                currentEpisodeMedia = next.toEpisodeMedia()
                ended = false
                target = PlaybackTarget(nextSeason, nextEpisode, target.nonce + 1)
            } else if (auto) {
                ended = true
            } else {
                Toast.makeText(
                    context,
                    "Não há próximo episódio disponível offline.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return@LaunchedEffect
        }
        try {
            val episodes = episodeCache[season]
                ?: repository.loadSeasonEpisodes(request.item, season)
                    .also { episodeCache[season] = it }
            val currentIndex = episodes.indexOfFirst { (it.episodeNumber ?: -1) == episode }
            val next = if (currentIndex >= 0) {
                episodes.getOrNull(currentIndex + 1)
            } else {
                episodes.firstOrNull { (it.episodeNumber ?: -1) > episode }
            }
            if (next != null) {
                val nextEpisode = next.episodeNumber
                if (nextEpisode != null) {
                    val nextSeason = next.seasonNumber ?: season
                    if (auto) showEpisodePicker = false
                    currentSeason = nextSeason
                    currentEpisode = nextEpisode
                    currentEpisodeMedia = next
                    ended = false
                    target = PlaybackTarget(nextSeason, nextEpisode, target.nonce + 1)
                    return@LaunchedEffect
                }
            }

            var allSeasons = seasonOptions
            if (seasons.isEmpty()) {
                try {
                    val detail = repository.loadDetails(request.item, season)
                    if (detail.seasons.isNotEmpty()) {
                        seasons = detail.seasons.sortedBy { it.number }
                        allSeasons = seasons
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            val nextSeason = allSeasons.map { it.number }.sorted().firstOrNull { it > season }
            if (nextSeason != null) {
                val nextEpisodes = episodeCache[nextSeason]
                    ?: repository.loadSeasonEpisodes(request.item, nextSeason)
                        .also { episodeCache[nextSeason] = it }
                val first = nextEpisodes.firstOrNull()
                val firstEpisode = first?.episodeNumber ?: 1
                if (auto) showEpisodePicker = false
                currentSeason = nextSeason
                currentEpisode = firstEpisode
                currentEpisodeMedia = first
                ended = false
                target = PlaybackTarget(nextSeason, firstEpisode, target.nonce + 1)
                return@LaunchedEffect
            }

            if (auto) {
                ended = true
            } else {
                Toast.makeText(
                    context,
                    "Não há próximo episódio disponível.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (auto) {
                ended = true
                Toast.makeText(
                    context,
                    "Não foi possível carregar o próximo episódio.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    context,
                    "Não foi possível encontrar o próximo episódio.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(showEpisodePicker, pickerSeason, pickerRetry) {
        if (!showEpisodePicker) return@LaunchedEffect
        if (offlinePlayback) {
            pickerLoading = false
            pickerError = false
            return@LaunchedEffect
        }
        val season = pickerSeason ?: return@LaunchedEffect
        if (pickerRetry == 0 && episodeCache.containsKey(season)) return@LaunchedEffect
        pickerLoading = true
        pickerError = false
        try {
            val loaded = repository.loadSeasonEpisodes(request.item, season)
            episodeCache[season] = loaded
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            pickerError = true
        } finally {
            pickerLoading = false
        }
    }

    val showLoading = preparing || sourceLoading
    val hasError = playbackError != null || episodeError != null
    val showControls = controlsVisible &&
        !locked &&
        !showEpisodePicker &&
        !showSpeedPicker &&
        !showZoomPicker &&
        !showSubtitlePicker &&
        !showLoading &&
        !hasError
    val blockingOverlay = showLoading ||
        hasError ||
        showEpisodePicker ||
        showSpeedPicker ||
        showZoomPicker ||
        showSubtitlePicker
    val activeSubtitle = remember(currentPosition, subtitleCues) {
        if (subtitleCues.isEmpty()) {
            null
        } else {
            subtitleCues.firstOrNull {
                currentPosition >= it.startMs && currentPosition < it.endMs
            }?.text
        }
    }

    LaunchedEffect(showControls, interactionTick, isPlaying, scrubbing) {
        if (showControls && isPlaying && !scrubbing) {
            delay(3500)
            controlsVisible = false
        }
    }

    LaunchedEffect(hud, hudTick) {
        if (hud != null) {
            delay(1200)
            hud = null
        }
    }

    LaunchedEffect(unlockVisible, unlockTick) {
        if (unlockVisible) {
            delay(2200)
            unlockVisible = false
        }
    }

    LaunchedEffect(currentSource.url, sourceAttempt, preparing) {
        while (true) {
            val mp = videoRef.player
            if (mp != null && !preparing && !hasError) {
                if (!scrubbing) {
                    currentPosition = runCatching { mp.currentPosition }
                        .getOrDefault(currentPosition)
                        .coerceAtLeast(0)
                }
                val duration = runCatching { mp.duration }.getOrDefault(durationMs)
                if (duration > 0) durationMs = duration
                if (!ended && !hasError && durationMs > 0) {
                    val now = System.currentTimeMillis()
                    if (now - lastProgressSavedAt >= 3000L) {
                        lastProgressSavedAt = now
                        saveProgressNow()
                    }
                }
            }
            delay(150)
        }
    }

    val headerTitle = if (currentSeason != null && currentEpisode != null) {
        request.item.title
    } else {
        request.displayTitle
    }
    val headerMeta = listOfNotNull(
        if (currentSeason != null && currentEpisode != null) {
            "EP ${currentSeason}x${currentEpisode}"
        } else {
            null
        },
        playerSourceMeta(currentSource)
    ).joinToString("  •  ")
    val pickerEpisodes = if (offlinePlayback) {
        val season = pickerSeason ?: currentSeason
        offlineEntries
            .filter { (it.seasonNumber ?: 1) == (season ?: 1) }
            .map { it.toEpisodeMedia() }
    } else {
        pickerSeason?.let { episodeCache[it] } ?: emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val playbackSource = currentSource
        val playbackKey = "${playbackSource.url}#$sourceAttempt"
        key(playbackKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    if (videoRef.textureView != null || videoRef.player != null) {
                        videoRef.textureView?.surfaceTextureListener = null
                        videoRef.textureView = null
                        releasePlayer()
                    }
                    val texture = TextureView(ctx)
                    videoRef.videoWidth = 0
                    videoRef.videoHeight = 0
                    texture.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            if (videoRef.textureView !== texture) return
                            if (videoRef.player != null) return
                            if (episodeError != null || playbackError != null) return
                            preparing = true
                            buffering = false
                            isPlaying = false
                            ended = false
                            suppressAutoNext = true
                            try {
                                val mp = MediaPlayer()
                                videoRef.player = mp
                                val surface = Surface(surfaceTexture)
                                videoRef.surface = surface
                                mp.setDataSource(ctx, Uri.parse(playbackSource.url))
                                mp.setSurface(surface)
                                mp.isLooping = false
                                mp.setOnPreparedListener { prepared ->
                                    val resumeAt = currentPosition.coerceAtLeast(0)
                                    durationMs = prepared.duration.coerceAtLeast(0)
                                    currentPosition = if (
                                        resumeAt > 0 && resumeAt < durationMs
                                    ) {
                                        runCatching { prepared.seekTo(resumeAt) }
                                        resumeAt
                                    } else {
                                        0
                                    }
                                    preparing = false
                                    buffering = false
                                    isPlaying = true
                                    ended = false
                                    suppressAutoNext = false
                                    if (playbackSpeed != 1f) {
                                        runCatching {
                                            prepared.setPlaybackParams(
                                                PlaybackParams().setSpeed(playbackSpeed)
                                            )
                                        }
                                    }
                                    runCatching { prepared.start() }
                                    controlsVisible = true
                                    interactionTick += 1
                                }
                                mp.setOnCompletionListener { _ ->
                                    isPlaying = false
                                    buffering = false
                                    ended = true
                                    val completedDownloadId = currentDownloadId
                                    if (completedDownloadId != null) {
                                        DownloadStore.updatePlaybackProgress(
                                            context = context,
                                            id = completedDownloadId,
                                            positionMs = 0L,
                                            durationMs = durationMs.toLong()
                                        )
                                    } else if (request.saveHistory) {
                                        WatchProgressStore.complete(context, request.item, currentSeason, currentEpisode)
                                    }
                                    locked = false
                                    unlockVisible = false
                                    showSpeedPicker = false
                                    showZoomPicker = false
                                    showSubtitlePicker = false
                                    hud = null
                                    controlsVisible = true
                                    interactionTick += 1
                                    if (!suppressAutoNext) {
                                        advancedByCompletion = true
                                        advanceToken += 1
                                    }
                                }
                                mp.setOnErrorListener { _, _, _ ->
                                    preparing = false
                                    buffering = false
                                    isPlaying = false
                                    locked = false
                                    unlockVisible = false
                                    showSpeedPicker = false
                                    showZoomPicker = false
                                    showSubtitlePicker = false
                                    hud = null
                                    suppressAutoNext = false
                                    playbackError =
                                        "Não foi possível reproduzir este vídeo. Tenta novamente ou escolhe outro episódio."
                                    true
                                }
                                mp.setOnVideoSizeChangedListener { _, width, height ->
                                    videoRef.videoWidth = width
                                    videoRef.videoHeight = height
                                    applyVideoTransform(texture, width, height)
                                }
                                mp.setOnInfoListener { _, what, _ ->
                                    when (what) {
                                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> buffering = true
                                        MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                        MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> {
                                            buffering = false
                                        }
                                    }
                                    false
                                }
                                mp.prepareAsync()
                            } catch (_: Exception) {
                                releasePlayer()
                                preparing = false
                                buffering = false
                                isPlaying = false
                                locked = false
                                unlockVisible = false
                                suppressAutoNext = false
                                playbackError =
                                    "Não foi possível reproduzir este vídeo. Tenta novamente ou escolhe outro episódio."
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            applyVideoTransform(
                                texture,
                                videoRef.videoWidth,
                                videoRef.videoHeight
                            )
                        }

                        override fun onSurfaceTextureDestroyed(
                            surfaceTexture: SurfaceTexture
                        ): Boolean {
                            if (videoRef.textureView === texture) {
                                releasePlayer()
                            }
                            return true
                        }

                        override fun onSurfaceTextureUpdated(
                            surfaceTexture: SurfaceTexture
                        ) = Unit
                    }
                    videoRef.textureView = texture
                    texture
                },
                update = { view ->
                    view.scaleX = zoom
                    view.scaleY = zoom
                },
                onRelease = { view ->
                    view.surfaceTextureListener = null
                    if (videoRef.textureView === view) {
                        videoRef.textureView = null
                        releasePlayer()
                    }
                }
            )
        }

        if (showLoading || hasError) {
            PlayerArtworkBackdrop(artwork = episodeArtwork)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(alpha = if (showLoading) 0.5f else 0.68f)
                    )
            )
        }

        if (!locked && !blockingOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                if (isPlaying) {
                                    controlsVisible = !controlsVisible
                                } else {
                                    controlsVisible = true
                                }
                                interactionTick += 1
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        var mode = 0
                        var startBrightness = 0f
                        var startVolume = 0
                        var totalFraction = 0f
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                mode = if (offset.x < size.width / 2f) 1 else 2
                                totalFraction = 0f
                                if (mode == 1) {
                                    startBrightness = brightness
                                } else {
                                    startVolume = runCatching {
                                        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    }.getOrDefault(volume)
                                    volume = startVolume
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val span = size.height.coerceAtLeast(1) * 0.7f
                                totalFraction += -dragAmount / span
                                if (mode == 1) {
                                    val next = (startBrightness + totalFraction)
                                        .coerceIn(0.01f, 1f)
                                    brightness = next
                                    applyBrightness(next)
                                    hud = PlayerHud(PlayerHudKind.BRIGHTNESS, next)
                                    hudTick += 1
                                } else if (mode == 2) {
                                    val max = runCatching {
                                        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    }.getOrDefault(15).coerceAtLeast(1)
                                    val nextNorm = (
                                        startVolume / max.toFloat() + totalFraction
                                        ).coerceIn(0f, 1f)
                                    val next = (nextNorm * max)
                                        .roundToInt()
                                        .coerceIn(0, max)
                                    volume = next
                                    applyVolume(next)
                                    hud = PlayerHud(PlayerHudKind.VOLUME, nextNorm)
                                    hudTick += 1
                                }
                            }
                        )
                    }
            )
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerControls(
                title = headerTitle,
                meta = headerMeta,
                isPlaying = isPlaying,
                ended = ended,
                buffering = buffering,
                durationMs = durationMs,
                currentPosition = currentPosition,
                isSeries = isSeries,
                hasEpisode = currentEpisode != null,
                zoom = zoom,
                playbackSpeed = playbackSpeed,
                subtitleActive = subtitleCues.isNotEmpty(),
                onBack = saveAndClose,
                onTogglePlay = togglePlayPause,
                onReplay10 = { seekBy(-10_000) },
                onForward10 = { seekBy(10_000) },
                onSeek = { position ->
                    scrubbing = true
                    currentPosition = position
                    interactionTick += 1
                },
                onSeekFinished = {
                    runCatching { videoRef.player?.seekTo(currentPosition) }
                    scrubbing = false
                    touchControls()
                },
                onEpisodes = openEpisodePicker,
                onSkipNext = skipNext,
                onSpeed = openSpeedPicker,
                onSubtitles = openSubtitlePicker,
                onZoom = openZoomPicker,
                onLock = lockPlayer
            )
        }

        if (!activeSubtitle.isNullOrBlank() &&
            !showLoading &&
            !hasError &&
            !showEpisodePicker &&
            !showSpeedPicker &&
            !showZoomPicker &&
            !showSubtitlePicker
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = 28.dp,
                        end = 28.dp,
                        bottom = if (showControls) 118.dp else 28.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeSubtitle,
                    color = Color.White,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (hud != null && !locked && !blockingOverlay) {
            PlayerGestureHud(
                hud = hud!!,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (buffering && !showControls && !showLoading && !hasError) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
            )
        }

        if (showLoading) {
            PlayerLoadingOverlay(onBack = saveAndClose)
        } else if (hasError) {
            PlayerErrorOverlay(
                title = if (episodeError != null) {
                    "Episódio indisponível"
                } else {
                    "Não foi possível reproduzir"
                },
                message = episodeError ?: playbackError.orEmpty(),
                onBack = saveAndClose,
                onRetry = {
                    if (episodeError != null) retryLoad() else retryPlayback()
                },
                onEpisodes = if (isSeries) {
                    { openEpisodePicker() }
                } else {
                    null
                }
            )
        }

        if (showEpisodePicker) {
            EpisodePickerOverlay(
                seasons = pickerSeasonOptions,
                selectedSeason = pickerSeason,
                episodes = pickerEpisodes,
                localArtwork = offlineArtwork,
                loading = pickerLoading,
                error = pickerError,
                currentSeason = currentSeason,
                currentEpisode = currentEpisode,
                onDismiss = {
                    showEpisodePicker = false
                    touchControls()
                },
                onSelectSeason = { number ->
                    if (number != pickerSeason) {
                        pickerSeason = number
                        pickerRetry = 0
                        pickerError = false
                    }
                },
                onRetry = { pickerRetry += 1 },
                onSelectEpisode = { season, episode, media ->
                    if (season == currentSeason &&
                        episode == currentEpisode &&
                        playbackError == null &&
                        episodeError == null
                    ) {
                        showEpisodePicker = false
                        touchControls()
                    } else {
                        selectEpisode(season, episode, media)
                    }
                }
            )
        }

        if (showSpeedPicker) {
            PlayerSpeedOverlay(
                selectedSpeed = playbackSpeed,
                onDismiss = {
                    showSpeedPicker = false
                    touchControls()
                },
                onSelect = { selectedSpeed ->
                    applyPlaybackSpeed(selectedSpeed)
                    showSpeedPicker = false
                    touchControls()
                }
            )
        }

        if (showZoomPicker) {
            PlayerZoomOverlay(
                selectedZoom = zoom,
                onDismiss = {
                    showZoomPicker = false
                    touchControls()
                },
                onSelect = { selectedZoom ->
                    zoom = selectedZoom
                    showZoomPicker = false
                    touchControls()
                }
            )
        }

        if (showSubtitlePicker) {
            PlayerSubtitleOverlay(
                subtitleName = subtitleName,
                error = subtitleError,
                onDismiss = {
                    showSubtitlePicker = false
                    touchControls()
                },
                onChooseFile = {
                    subtitleError = null
                    subtitlePicker.launch(arrayOf("*/*"))
                },
                onDisable = {
                    subtitleCues = emptyList()
                    subtitleName = null
                    subtitleError = null
                    showSubtitlePicker = false
                    touchControls()
                }
            )
        }

        if (locked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = backgroundInteraction,
                        indication = null
                    ) {
                        unlockVisible = true
                        unlockTick += 1
                    }
            )
            AnimatedVisibility(
                visible = unlockVisible,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
            ) {
                PlayerIconButton(
                    icon = Icons.Rounded.LockOpen,
                    contentDescription = "Desbloquear controlos",
                    onClick = unlockPlayer,
                    size = 48.dp,
                    iconSize = 26.dp,
                    background = Color.Black.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun PlayerArtworkBackdrop(
    artwork: Any?
) {
    val hasArtwork = when (artwork) {
        is String -> artwork.isNotBlank()
        else -> artwork != null
    }
    if (hasArtwork && artwork != null) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(32.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0C0C0F))
        )
    }
}

private fun Modifier.blockPlayerTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}

@Composable
private fun PlayerLoadingOverlay(
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blockPlayerTouches()
        )
        PlayerIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Fechar player",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp),
            size = 44.dp,
            iconSize = 24.dp,
            background = Color.Black.copy(alpha = 0.35f)
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MorphingLoader(diameter = 64.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = "A preparar o vídeo...",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
private fun PlayerErrorOverlay(
    title: String,
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEpisodes: (() -> Unit)?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blockPlayerTouches()
        )
        PlayerIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Fechar player",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp),
            size = 44.dp,
            iconSize = 24.dp,
            background = Color.Black.copy(alpha = 0.35f)
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            PlayerPillButton(
                text = "Tentar novamente",
                icon = Icons.Rounded.Refresh,
                onClick = onRetry,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
            )
            if (onEpisodes != null) {
                Spacer(Modifier.height(10.dp))
                PlayerPillButton(
                    text = "Escolher episódio",
                    icon = Icons.Rounded.PlaylistPlay,
                    onClick = onEpisodes,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(),
                    solid = false
                )
            }
        }
    }
}

@Composable
private fun PlayerControls(
    title: String,
    meta: String,
    isPlaying: Boolean,
    ended: Boolean,
    buffering: Boolean,
    durationMs: Int,
    currentPosition: Int,
    isSeries: Boolean,
    hasEpisode: Boolean,
    zoom: Float,
    playbackSpeed: Float,
    subtitleActive: Boolean,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onReplay10: () -> Unit,
    onForward10: () -> Unit,
    onSeek: (Int) -> Unit,
    onSeekFinished: () -> Unit,
    onEpisodes: () -> Unit,
    onSkipNext: () -> Unit,
    onSpeed: () -> Unit,
    onSubtitles: () -> Unit,
    onZoom: () -> Unit,
    onLock: () -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1)
    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Fechar player",
                onClick = onBack,
                size = 44.dp,
                iconSize = 24.dp,
                background = Color.Transparent
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = meta,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            PlayerIconButton(
                icon = Icons.Rounded.Replay10,
                contentDescription = "Retroceder 10 segundos",
                onClick = onReplay10,
                size = 52.dp,
                iconSize = 30.dp
            )
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                if (buffering && !ended) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(48.dp)
                    )
                } else {
                    PlayerIconButton(
                        icon = when {
                            ended -> Icons.Rounded.Replay
                            isPlaying -> Icons.Rounded.Pause
                            else -> Icons.Rounded.PlayArrow
                        },
                        contentDescription = when {
                            ended -> "Reproduzir novamente"
                            isPlaying -> "Pausar"
                            else -> "Reproduzir"
                        },
                        onClick = onTogglePlay,
                        size = 72.dp,
                        iconSize = 40.dp,
                        background = Color.Black.copy(alpha = 0.45f)
                    )
                }
            }
            PlayerIconButton(
                icon = Icons.Rounded.Forward10,
                contentDescription = "Avançar 10 segundos",
                onClick = onForward10,
                size = 52.dp,
                iconSize = 30.dp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.86f)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatPlayerTime(currentPosition),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
                Slider(
                    value = currentPosition
                        .coerceIn(0, safeDuration)
                        .toFloat(),
                    onValueChange = { onSeek(it.toInt()) },
                    onValueChangeFinished = onSeekFinished,
                    valueRange = 0f..safeDuration.toFloat(),
                    enabled = durationMs > 0,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.26f),
                        disabledThumbColor = Color.White.copy(alpha = 0.5f),
                        disabledActiveTrackColor = Color.White.copy(alpha = 0.35f),
                        disabledActiveTickColor = Color.Transparent,
                        disabledInactiveTickColor = Color.Transparent,
                        disabledInactiveTrackColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Text(
                    text = formatPlayerTime(durationMs),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSeries) {
                    PlayerPillButton(
                        text = "Episódios",
                        icon = Icons.Rounded.PlaylistPlay,
                        onClick = onEpisodes,
                        height = 40.dp,
                        solid = false
                    )
                }
                Spacer(Modifier.weight(1f))
                PlayerPillButton(
                    text = formatPlaybackSpeed(playbackSpeed),
                    icon = Icons.Rounded.Speed,
                    onClick = onSpeed,
                    height = 40.dp,
                    solid = false
                )
                PlayerCardIconButton(
                    icon = Icons.Rounded.Subtitles,
                    contentDescription = if (subtitleActive) "Legendas ativas" else "Legendas",
                    onClick = onSubtitles,
                    active = subtitleActive
                )
                if (hasEpisode) {
                    PlayerCardIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Próximo episódio",
                        onClick = onSkipNext
                    )
                }
                PlayerCardIconButton(
                    icon = Icons.Rounded.ZoomIn,
                    contentDescription = "Zoom",
                    onClick = onZoom,
                    active = zoom > 1.001f
                )
                PlayerCardIconButton(
                    icon = Icons.Rounded.ScreenLockLandscape,
                    contentDescription = "Trancar ecrã",
                    onClick = onLock
                )
            }
        }
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 26.dp,
    background: Color = Color.Black.copy(alpha = 0.32f),
    enabled: Boolean = true,
    active: Boolean = false,
    borderColor: Color? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.86f else 1f,
        animationSpec = tween(90),
        label = "player-button-press"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (active) Color.White.copy(alpha = 0.22f) else background)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.32f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun PlayerCardIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false
) {
    PlayerIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = 40.dp,
        iconSize = 23.dp,
        background = if (active) {
            Color.White.copy(alpha = 0.22f)
        } else {
            Color.Black.copy(alpha = 0.32f)
        },
        enabled = enabled,
        borderColor = if (active) {
            Color.White.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.22f)
        }
    )
}

@Composable
private fun PlayerPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    solid: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "player-pill-press"
    )
    val foreground = if (solid) Color.Black else Color.White
    Row(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (solid) Color.White else Color.Black.copy(alpha = 0.32f))
            .border(
                width = 1.dp,
                color = if (solid) Color.Transparent else Color.White.copy(alpha = 0.22f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = foreground,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            maxLines = 1
        )
    }
}

private val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private enum class PlayerHudKind {
    BRIGHTNESS,
    VOLUME
}

private data class PlayerHud(
    val kind: PlayerHudKind,
    val value: Float
)

private data class SubtitleCue(
    val startMs: Int,
    val endMs: Int,
    val text: String
)

@Composable
private fun PlayerGestureHud(
    hud: PlayerHud,
    modifier: Modifier = Modifier
) {
    val value = hud.value.coerceIn(0f, 1f)
    val icon = when (hud.kind) {
        PlayerHudKind.BRIGHTNESS -> Icons.Rounded.BrightnessMedium
        PlayerHudKind.VOLUME -> if (value <= 0.001f) {
            Icons.Rounded.VolumeOff
        } else {
            Icons.Rounded.VolumeUp
        }
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black.copy(alpha = 0.64f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(140.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.24f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value)
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${(value * 100).roundToInt()}%",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun PlayerSpeedOverlay(
    selectedSpeed: Float,
    onDismiss: () -> Unit,
    onSelect: (Float) -> Unit
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF131316))
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null
                ) {}
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Velocidade",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Escolhe a velocidade de reprodução",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp
                    )
                }
                PlayerIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Fechar velocidade",
                    onClick = onDismiss,
                    size = 42.dp,
                    iconSize = 22.dp,
                    background = Color.Transparent
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PLAYBACK_SPEEDS, key = { it.toString() }) { speed ->
                    PlayerSpeedChip(
                        speed = speed,
                        selected = speed == selectedSpeed,
                        onClick = { onSelect(speed) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "A velocidade mantém-se ao mudar de episódio.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = Color.White.copy(alpha = 0.58f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlayerSpeedChip(
    speed: Float,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(90),
        label = "speed-chip-press"
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(
            text = formatPlaybackSpeed(speed),
            color = if (selected) Color.Black else Color.White,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

private val PLAYER_ZOOM_LEVELS = listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)

@Composable
private fun PlayerZoomOverlay(
    selectedZoom: Float,
    onDismiss: () -> Unit,
    onSelect: (Float) -> Unit
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF131316))
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null
                ) {}
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zoom",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Escolhe o zoom da imagem",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp
                    )
                }
                PlayerIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Fechar zoom",
                    onClick = onDismiss,
                    size = 42.dp,
                    iconSize = 22.dp,
                    background = Color.Transparent
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PLAYER_ZOOM_LEVELS, key = { it.toString() }) { level ->
                    PlayerZoomChip(
                        level = level,
                        selected = kotlin.math.abs(level - selectedZoom) < 0.01f,
                        onClick = { onSelect(level) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Também podes fazer zoom com dois dedos sobre o vídeo.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = Color.White.copy(alpha = 0.58f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlayerZoomChip(
    level: Float,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(90),
        label = "zoom-chip-press"
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(
            text = "${(level * 100).roundToInt()}%",
            color = if (selected) Color.Black else Color.White,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayerSubtitleOverlay(
    subtitleName: String?,
    error: String?,
    onDismiss: () -> Unit,
    onChooseFile: () -> Unit,
    onDisable: () -> Unit
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF131316))
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null
                ) {}
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Legendas",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = if (subtitleName != null) {
                            "Ativa: $subtitleName"
                        } else {
                            "Nenhuma legenda ativa"
                        },
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PlayerIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Fechar legendas",
                    onClick = onDismiss,
                    size = 42.dp,
                    iconSize = 22.dp,
                    background = Color.Transparent
                )
            }
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            PlayerPillButton(
                text = if (subtitleName != null) {
                    "Trocar legenda"
                } else {
                    "Escolher legenda (SRT/VTT)"
                },
                icon = Icons.Rounded.Subtitles,
                onClick = onChooseFile,
                modifier = Modifier.fillMaxWidth()
            )
            if (subtitleName != null) {
                Spacer(Modifier.height(10.dp))
                PlayerPillButton(
                    text = "Desativar legenda",
                    icon = Icons.Rounded.Close,
                    onClick = onDisable,
                    modifier = Modifier.fillMaxWidth(),
                    solid = false
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Escolhe um ficheiro SRT ou VTT guardado no dispositivo. A legenda aparece por cima do vídeo e acompanha o tempo de reprodução.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EpisodePickerOverlay(
    seasons: List<SeasonInfo>,
    selectedSeason: Int?,
    episodes: List<MediaItem>,
    localArtwork: Map<String, File>,
    loading: Boolean,
    error: Boolean,
    currentSeason: Int?,
    currentEpisode: Int?,
    onDismiss: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onRetry: () -> Unit,
    onSelectEpisode: (Int, Int, MediaItem) -> Unit
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    val selectedSeasonInfo = seasons.firstOrNull { it.number == selectedSeason }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF131316))
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null
                ) {}
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Temporadas e episódios",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    if (!selectedSeasonInfo?.name.isNullOrBlank()) {
                        Text(
                            text = selectedSeasonInfo?.name.orEmpty(),
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                PlayerIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Fechar episódios",
                    onClick = onDismiss,
                    size = 42.dp,
                    iconSize = 22.dp,
                    background = Color.Transparent
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(seasons, key = { it.number }) { season ->
                    PlayerSeasonChip(
                        season = season,
                        selected = season.number == selectedSeason,
                        onClick = { onSelectSeason(season.number) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            when {
                loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingLoader(diameter = 48.dp)
                }

                error -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Não foi possível carregar os episódios.",
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    PlayerPillButton(
                        text = "Tentar novamente",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRetry,
                        height = 42.dp
                    )
                }

                episodes.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhum episódio disponível nesta temporada.",
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = episodes,
                        key = { index, item ->
                            "picker-${item.id}-${item.seasonNumber}-${item.episodeNumber}-$index"
                        }
                    ) { index, item ->
                        val seasonNumber = item.seasonNumber ?: selectedSeason ?: 1
                        val episodeNumber = item.episodeNumber ?: (index + 1)
                        val selected = seasonNumber == currentSeason &&
                            episodeNumber == currentEpisode
                        PlayerEpisodeRow(
                            item = item,
                            index = index,
                            selected = selected,
                            artwork = localArtwork[
                                offlineEpisodeKey(seasonNumber, episodeNumber)
                            ],
                            onClick = {
                                onSelectEpisode(seasonNumber, episodeNumber, item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSeasonChip(
    season: SeasonInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(90),
        label = "season-chip-press"
    )
    val label = season.name.takeIf { it.isNotBlank() } ?: "Temporada ${season.number}"
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayerEpisodeRow(
    item: MediaItem,
    index: Int,
    selected: Boolean,
    artwork: File?,
    onClick: () -> Unit
) {
    val (motion, animatedClick) = rememberCardMotion(index, onClick)
    val interaction = remember { MutableInteractionSource() }
    val rowShape = RoundedCornerShape(14.dp)
    val primary = item.episodeLabel ?: item.episodeNumber?.let { "EP $it" } ?: "Episódio"
    val secondary = item.title.takeIf { it.isNotBlank() && it != primary }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .then(motion)
            .clip(rowShape)
            .background(
                if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 1.dp,
                color = if (selected) {
                    Color.White.copy(alpha = 0.55f)
                } else {
                    Color.White.copy(alpha = 0.10f)
                },
                shape = rowShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = animatedClick
            )
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(100.dp)
                .height(62.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF25252A)),
            contentAlignment = Alignment.Center
        ) {
            val still = item.episodeStillUrl ?: item.posterUrl
            val imageModel: Any? = artwork ?: still
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = primary,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primary,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!secondary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = secondary,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = if (selected) Icons.Rounded.PlayArrow else Icons.Rounded.ChevronRight,
            contentDescription = if (selected) "A reproduzir" else null,
            tint = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun choosePlaybackSource(
    sources: List<PlaySource>,
    preferred: PlaySource?
): PlaySource? {
    val playable = sources.filter {
        it.format?.equals("iframe", ignoreCase = true) != true &&
            !it.url.isNullOrBlank()
    }
    if (playable.isEmpty()) return null
    if (preferred == null) return playable.firstOrNull()
    val preferredServer = preferred.server?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
    val preferredAudio = (preferred.audioLabel ?: preferred.audio)
        ?.trim()
        ?.lowercase()
        ?.takeIf { it.isNotBlank() }
    val preferredQuality = preferred.quality?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

    if (preferredServer != null) {
        playable.getOrNull(preferred.serverIndex)?.let { source ->
            val sameServer = source.server?.trim()?.lowercase() == preferredServer
            val sameAudio = preferredAudio == null ||
                (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio
            val sameQuality = preferredQuality == null ||
                source.quality?.trim()?.lowercase() == preferredQuality
            if (sameServer && sameAudio && sameQuality) return source
        }
        playable.firstOrNull { source ->
            source.server?.trim()?.lowercase() == preferredServer &&
                (preferredAudio == null ||
                    (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio) &&
                (preferredQuality == null ||
                    source.quality?.trim()?.lowercase() == preferredQuality)
        }?.let { return it }
        playable.firstOrNull { source ->
            source.server?.trim()?.lowercase() == preferredServer
        }?.let { return it }
    } else {
        playable.getOrNull(preferred.serverIndex)?.let { return it }
    }

    if (preferredAudio != null) {
        playable.firstOrNull { source ->
            (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio &&
                (preferredQuality == null ||
                    source.quality?.trim()?.lowercase() == preferredQuality)
        }?.let { return it }
        playable.firstOrNull { source ->
            (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio
        }?.let { return it }
    }
    return playable.getOrNull(preferred.serverIndex) ?: playable.firstOrNull()
}

private fun playerSourceMeta(source: PlaySource?): String? {
    if (source == null) return null
    val badge = serverBadge(source)
    val audio = source.audioLabel?.takeIf { it.isNotBlank() } ?: badge
    val server = source.server?.takeIf { it.isNotBlank() }
    val quality = source.quality?.takeIf { it.isNotBlank() }
    val parts = listOfNotNull(server, audio, quality)
        .distinctBy { it.trim().lowercase() }
    return parts.joinToString("  •  ").takeIf { it.isNotBlank() }
}

private fun applyVideoTransform(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int
) {
    val viewWidth = textureView.width.toFloat()
    val viewHeight = textureView.height.toFloat()
    if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) {
        return
    }
    val scaleX = viewWidth / videoWidth.toFloat()
    val scaleY = viewHeight / videoHeight.toFloat()
    val uniform = minOf(scaleX, scaleY)
    val matrix = Matrix()
    matrix.setScale(
        uniform / scaleX,
        uniform / scaleY,
        viewWidth / 2f,
        viewHeight / 2f
    )
    textureView.setTransform(matrix)
}

private fun formatPlaybackSpeed(speed: Float): String {
    val value = if (speed % 1f == 0f) {
        speed.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')
    }
    return "${value}x"
}

private fun currentScreenBrightness(context: Context): Float {
    return runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS
        ) / 255f
    }.getOrDefault(0.5f).coerceIn(0.05f, 1f)
}

private fun decodeSubtitleBytes(bytes: ByteArray): String {
    if (bytes.size >= 2) {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 == 0xFF && b1 == 0xFE) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (b0 == 0xFE && b1 == 0xFF) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
    }
    val start = if (bytes.size >= 3 &&
        (bytes[0].toInt() and 0xFF) == 0xEF &&
        (bytes[1].toInt() and 0xFF) == 0xBB &&
        (bytes[2].toInt() and 0xFF) == 0xBF
    ) {
        3
    } else {
        0
    }
    return String(bytes, start, bytes.size - start, Charsets.UTF_8)
}

private val SUBTITLE_TIME_REGEX =
    Regex("""(?:(\d{1,3}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})""")

private fun parseSubtitleTime(raw: String): Int? {
    val match = SUBTITLE_TIME_REGEX.find(raw) ?: return null
    val hours = match.groupValues[1].toIntOrNull() ?: 0
    val minutes = match.groupValues[2].toIntOrNull() ?: return null
    val seconds = match.groupValues[3].toIntOrNull() ?: return null
    val millis = match.groupValues[4].padEnd(3, '0').take(3).toIntOrNull() ?: 0
    return (((hours * 60 + minutes) * 60 + seconds) * 1000 + millis).coerceAtLeast(0)
}

private fun parseSubtitleCues(raw: String): List<SubtitleCue> {
    val normalized = raw
        .removePrefix("\uFEFF")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    val blocks = normalized.split(Regex("""\n\s*\n"""))
    val cues = mutableListOf<SubtitleCue>()
    for (block in blocks) {
        val lines = block.lines()
        val timingIndex = lines.indexOfFirst { it.contains("-->") }
        if (timingIndex < 0) continue
        val timing = lines[timingIndex]
        val arrow = timing.indexOf("-->")
        if (arrow < 0) continue
        val start = parseSubtitleTime(timing.substring(0, arrow)) ?: continue
        val end = parseSubtitleTime(timing.substring(arrow + 3)) ?: continue
        if (end <= start) continue
        val text = lines.drop(timingIndex + 1)
            .joinToString("\n")
            .replace(Regex("""<[^>]*>"""), "")
            .replace(Regex("""\{\\[^}]*\}"""), "")
            .trim()
        if (text.isNotEmpty()) {
            cues.add(SubtitleCue(start, end, text))
        }
    }
    return cues.sortedBy { it.startMs }
}

private fun episodeDisplayTitle(item: MediaItem): String {
    val base = item.title.takeIf { it.isNotBlank() } ?: "XcreenFlix"
    val episode = item.episodeLabel?.takeIf { it.isNotBlank() }
        ?: if (item.seasonNumber != null && item.episodeNumber != null) {
            "EP ${item.seasonNumber}x${item.episodeNumber}"
        } else {
            null
        }
    return if (episode != null && !base.contains(episode, ignoreCase = true)) {
        "$base • $episode"
    } else {
        base
    }
}

private fun formatPlayerTime(ms: Int): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private fun launchDownloadApp(
    context: Context,
    app: DownloadApp,
    source: PlaySource,
    title: String
): Boolean {
    val uri = Uri.parse(source.url)
    for (pkg in app.packages) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setData(uri)
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("secure_uri", true)
            putExtra(app.filenameExtra, title)
            putExtra("title", title)
        }
        try {
            context.startActivity(intent)
            return true
        } catch (_: Exception) {
        }
    }
    return false
}

private fun isAppInstalled(context: Context, packages: List<String>): Boolean {
    val pm = context.packageManager
    return packages.any { pkg ->
        try {
            pm.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}

private fun openPlayStore(context: Context, app: DownloadApp) {
    val market = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=${app.storeId}")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(market)
    } catch (_: Exception) {
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=${app.storeId}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(web)
        } catch (_: Exception) {
            Toast.makeText(context, "Não foi possível abrir a Play Store.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun externalTitle(request: PlaybackRequest): String {
    val base = request.item.title.takeIf { it.isNotBlank() } ?: "XcreenFlix"
    return if (request.season != null && request.episode != null) {
        "$base EP ${request.season}x${request.episode}"
    } else {
        base
    }
}

private fun launchVlc(context: Context, source: PlaySource, title: String): Boolean {
    val raw = source.externalUrl ?: source.url
    val videoUri = Uri.parse(raw)
    val vlcIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(videoUri, "video/*")
        setPackage("org.videolan.vlc")
        putExtra("title", title)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(vlcIntent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun launchWebCast(context: Context, source: PlaySource, title: String): Boolean {
    val raw = source.externalUrl ?: source.url
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(raw), "video/*")
        setPackage("com.instantbits.cast.webvideo")
        putExtra("title", title)
        putExtra("secure_uri", true)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
