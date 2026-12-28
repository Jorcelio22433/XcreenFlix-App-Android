package com.xcreenflix.app.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.MediaPlayer
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.runtime.mutableIntStateOf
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
import coil.compose.AsyncImage
import com.xcreenflix.app.R
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.MediaKind
import com.xcreenflix.app.data.PlaySource
import com.xcreenflix.app.data.SeasonInfo
import com.xcreenflix.app.ui.components.openTelegramSupport
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfOnGold
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PlaybackRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val displayTitle: String = item.title,
    val startWithWebCast: Boolean = false,
    val seasons: List<SeasonInfo> = emptyList()
)

data class DownloadRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val displayTitle: String = item.title
)

@Composable
fun PlaybackHost(
    request: PlaybackRequest?,
    onClose: () -> Unit
) {
    val activeRequest = request ?: return
    val context = LocalContext.current
    val webCastMissing = request.startWithWebCast &&
        !isAppInstalled(context, DownloadApp.WEB_CAST.packages)
    val repository = remember { HomeRepository() }
    var loading by remember(request) { mutableStateOf(true) }
    var error by remember(request) { mutableStateOf(false) }
    var sources by remember(request) { mutableStateOf<List<PlaySource>>(emptyList()) }
    var retryToken by remember(request) { mutableIntStateOf(0) }
    var playingSource by remember(request) { mutableStateOf<PlaySource?>(null) }
    var selectedPlayer by remember(request) {
        mutableStateOf(if (request.startWithWebCast) PlayerType.WEB_CAST else null)
    }
    var missingApp by remember(request) { mutableStateOf<DownloadApp?>(null) }

    LaunchedEffect(request, retryToken) {
        val current = request ?: return@LaunchedEffect
        if (webCastMissing) {
            loading = false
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

    if (webCastMissing) {
        AppRequiredDialog(
            app = DownloadApp.WEB_CAST,
            onDismiss = onClose,
            onInstall = { openPlayStore(context, DownloadApp.WEB_CAST) },
            onTelegram = { openTelegramSupport(context) }
        )
        return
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
            null -> PlayerChoiceSheet(
                title = activeRequest.displayTitle,
                onDismiss = onClose,
                onInternal = { selectedPlayer = PlayerType.INTERNAL },
                onVlc = { selectedPlayer = PlayerType.VLC },
                onWebCast = { selectedPlayer = PlayerType.WEB_CAST }
            )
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
                    onBack = {
                        if (request.startWithWebCast) onClose() else selectedPlayer = null
                    },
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
    onClose: () -> Unit
) {
    val activeRequest = request ?: return
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    var loading by remember(request) { mutableStateOf(true) }
    var error by remember(request) { mutableStateOf(false) }
    var sources by remember(request) { mutableStateOf<List<PlaySource>>(emptyList()) }
    var retryToken by remember(request) { mutableIntStateOf(0) }
    var selectedApp by remember(request) { mutableStateOf<DownloadApp?>(null) }
    var missingApp by remember(request) { mutableStateOf<DownloadApp?>(null) }

    LaunchedEffect(request, retryToken) {
        val current = request ?: return@LaunchedEffect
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

    when (val app = selectedApp) {
        null -> if (sources.isNotEmpty()) {
            DownloadAppChoiceSheet(
                title = activeRequest.displayTitle,
                onDismiss = onClose,
                onAdm = { selectedApp = DownloadApp.ADM },
                onOneDm = { selectedApp = DownloadApp.ONE_DM }
            )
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

        else -> if (sources.isNotEmpty()) {
            ServerChoiceSheet(
                title = activeRequest.displayTitle,
                sources = sources,
                note = "Escolhe o servidor e o download abre no ${app.label}.",
                onDismiss = onClose,
                onBack = { selectedApp = null },
                onSelect = { source ->
                    if (launchDownloadApp(context, app, source, activeRequest.displayTitle)) {
                        onClose()
                    } else {
                        missingApp = app
                    }
                }
            )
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
            .height(48.dp)
            .then(motion)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.04f),
                        Color.White.copy(alpha = 0.10f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .clickable(onClick = animatedClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            val shape = RoundedCornerShape(50)
            val color = when (badge.uppercase()) {
                "DUB" -> Color(0xFF7BD36B)
                "LEG" -> Color(0xFF4FD1C5)
                else -> Color.White.copy(alpha = 0.84f)
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                ),
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .clip(shape)
                    .background(color.copy(alpha = 0.12f))
                    .border(1.dp, color.copy(alpha = 0.62f), shape)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

private fun serverBadge(source: PlaySource): String? {
    val raw = source.audioLabel?.takeIf { it.isNotBlank() }
        ?: source.audio?.takeIf { it.isNotBlank() }
        ?: return source.quality?.takeIf { it.isNotBlank() }?.uppercase()
    val normalized = raw.trim().lowercase()
    return when {
        normalized.startsWith("dub") -> "DUB"
        normalized.startsWith("leg") || normalized.startsWith("sub") -> "LEG"
        else -> raw.trim().uppercase()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadAppChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    onAdm: () -> Unit,
    onOneDm: () -> Unit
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
                            .clip(RoundedCornerShape(9.dp))
                    )
                },
                onClick = {}
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Escolhe o app de downloads. Se ele não estiver instalado, mostramos como instalar.",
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
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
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
                            .clip(RoundedCornerShape(9.dp))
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
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF0B0B0D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.vlc_icon),
                            contentDescription = "VLC",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                },
                onClick = onVlc
            )
            Spacer(Modifier.height(10.dp))
            PlayerOptionRow(
                label = "Web Cast",
                index = 2,
                icon = {
                    Image(
                        painter = painterResource(R.drawable.webcast_icon),
                        contentDescription = "Web Cast",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                },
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
            .then(motion)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.04f),
                        Color.White.copy(alpha = 0.10f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .clickable(onClick = animatedClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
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

private class PlayerVideoRef {
    var view: VideoView? = null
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
    var currentEpisodeMedia by remember(request) { mutableStateOf<MediaItem?>(null) }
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
    var currentPosition by remember(request) { mutableIntStateOf(0) }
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

    var landscape by remember(request) { mutableStateOf(true) }
    val videoRef = remember(request) { PlayerVideoRef() }
    val backgroundInteraction = remember { MutableInteractionSource() }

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

    val episodeArtwork = currentEpisodeMedia?.episodeStillUrl
        ?: request.item.backdropHighUrl
        ?: request.item.backdropUrl
        ?: request.item.posterUrl

    val touchControls: () -> Unit = {
        controlsVisible = true
        interactionTick += 1
    }

    val openEpisodePicker: () -> Unit = {
        val initial = currentSeason?.takeIf { season -> seasonOptions.any { it.number == season } }
            ?: pickerSeason?.takeIf { season -> seasonOptions.any { it.number == season } }
            ?: seasonOptions.firstOrNull()?.number
            ?: 1
        pickerSeason = initial
        pickerRetry = 0
        pickerError = false
        showEpisodePicker = true
        controlsVisible = false
    }

    val selectEpisode: (Int, Int, MediaItem?) -> Unit = { season, episode, media ->
        showEpisodePicker = false
        advanceToken = 0
        advancedByCompletion = false
        currentSeason = season
        currentEpisode = episode
        currentEpisodeMedia = media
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
        val vv = videoRef.view
        if (vv != null) {
            if (ended) {
                ended = false
                vv.seekTo(0)
                vv.start()
                isPlaying = true
            } else if (vv.isPlaying) {
                vv.pause()
                buffering = false
                isPlaying = false
            } else {
                vv.start()
                isPlaying = true
            }
            touchControls()
        }
    }

    val seekBy: (Int) -> Unit = { deltaMs ->
        val vv = videoRef.view
        if (vv != null && durationMs > 0) {
            val nextPosition = (currentPosition + deltaMs).coerceIn(0, durationMs)
            vv.seekTo(nextPosition)
            currentPosition = nextPosition
            touchControls()
        }
    }

    val toggleFullscreen: () -> Unit = {
        val next = !landscape
        landscape = next
        activity?.requestedOrientation = if (next) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        touchControls()
    }

    val skipNext: () -> Unit = {
        if (currentEpisode != null) {
            touchControls()
            advancedByCompletion = false
            advanceToken += 1
        }
    }

    BackHandler {
        if (showEpisodePicker) {
            showEpisodePicker = false
            touchControls()
        } else {
            onClose()
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val originalOrientation = activity?.requestedOrientation
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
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
        videoRef.view?.pause()
        try {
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
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            episodeError =
                "Não foi possível carregar o link deste vídeo. Verifica a ligação e tenta novamente."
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
        !showEpisodePicker &&
        !showLoading &&
        !hasError

    LaunchedEffect(showControls, interactionTick, isPlaying, scrubbing) {
        if (showControls && isPlaying && !scrubbing) {
            delay(3500)
            controlsVisible = false
        }
    }

    LaunchedEffect(currentSource.url, sourceAttempt, preparing) {
        while (true) {
            val vv = videoRef.view
            if (vv != null && !preparing && !hasError) {
                if (!scrubbing) {
                    currentPosition = runCatching { vv.currentPosition }
                        .getOrDefault(currentPosition)
                        .coerceAtLeast(0)
                }
                val duration = runCatching { vv.duration }.getOrDefault(durationMs)
                if (duration > 0) durationMs = duration
            }
            delay(400)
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
    val pickerEpisodes = pickerSeason?.let { episodeCache[it] } ?: emptyList()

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
                    VideoView(ctx).apply {
                        videoRef.view = this
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            durationMs = mp.duration.coerceAtLeast(0)
                            currentPosition = 0
                            preparing = false
                            buffering = false
                            isPlaying = true
                            ended = false
                            suppressAutoNext = false
                            start()
                            controlsVisible = true
                            interactionTick += 1
                        }
                        setOnCompletionListener { _ ->
                            isPlaying = false
                            buffering = false
                            ended = true
                            controlsVisible = true
                            interactionTick += 1
                            if (!suppressAutoNext) {
                                advancedByCompletion = true
                                advanceToken += 1
                            }
                        }
                        setOnErrorListener { _, _, _ ->
                            preparing = false
                            buffering = false
                            isPlaying = false
                            suppressAutoNext = false
                            playbackError =
                                "Não foi possível reproduzir este vídeo. Tenta novamente ou escolhe outro episódio."
                            true
                        }
                        setOnInfoListener { _, what, _ ->
                            when (what) {
                                MediaPlayer.MEDIA_INFO_BUFFERING_START -> buffering = true
                                MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> buffering = false
                            }
                            false
                        }
                        setVideoURI(Uri.parse(playbackSource.url))
                    }
                },
                onRelease = { view ->
                    if (videoRef.view === view) videoRef.view = null
                    view.setOnPreparedListener(null)
                    view.setOnCompletionListener(null)
                    view.setOnErrorListener(null)
                    view.setOnInfoListener(null)
                    view.stopPlayback()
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = backgroundInteraction,
                    indication = null
                ) {
                    if (!showLoading && !hasError && !showEpisodePicker) {
                        if (isPlaying) {
                            controlsVisible = !controlsVisible
                        } else {
                            controlsVisible = true
                        }
                        interactionTick += 1
                    }
                }
        )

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
                landscape = landscape,
                onBack = onClose,
                onTogglePlay = togglePlayPause,
                onReplay10 = { seekBy(-10_000) },
                onForward10 = { seekBy(10_000) },
                onSeek = { position ->
                    scrubbing = true
                    currentPosition = position
                    interactionTick += 1
                },
                onSeekFinished = {
                    videoRef.view?.seekTo(currentPosition)
                    scrubbing = false
                    touchControls()
                },
                onEpisodes = openEpisodePicker,
                onSkipNext = skipNext,
                onFullscreen = toggleFullscreen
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
            PlayerLoadingOverlay(onBack = onClose)
        } else if (hasError) {
            PlayerErrorOverlay(
                title = if (episodeError != null) {
                    "Episódio indisponível"
                } else {
                    "Não foi possível reproduzir"
                },
                message = episodeError ?: playbackError.orEmpty(),
                onBack = onClose,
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
                seasons = seasonOptions,
                selectedSeason = pickerSeason,
                episodes = pickerEpisodes,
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
    }
}

@Composable
private fun PlayerArtworkBackdrop(
    artwork: String?
) {
    if (!artwork.isNullOrBlank()) {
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

@Composable
private fun PlayerLoadingOverlay(
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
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
    landscape: Boolean,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onReplay10: () -> Unit,
    onForward10: () -> Unit,
    onSeek: (Int) -> Unit,
    onSeekFinished: () -> Unit,
    onEpisodes: () -> Unit,
    onSkipNext: () -> Unit,
    onFullscreen: () -> Unit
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                if (hasEpisode) {
                    PlayerIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Próximo episódio",
                        onClick = onSkipNext,
                        size = 44.dp,
                        iconSize = 26.dp,
                        background = Color.Transparent
                    )
                }
                PlayerIconButton(
                    icon = if (landscape) {
                        Icons.Rounded.FullscreenExit
                    } else {
                        Icons.Rounded.Fullscreen
                    },
                    contentDescription = if (landscape) {
                        "Sair do ecrã inteiro"
                    } else {
                        "Ecrã inteiro"
                    },
                    onClick = onFullscreen,
                    size = 44.dp,
                    iconSize = 26.dp,
                    background = Color.Transparent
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
    background: Color = Color.Black.copy(alpha = 0.32f)
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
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
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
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

@Composable
private fun EpisodePickerOverlay(
    seasons: List<SeasonInfo>,
    selectedSeason: Int?,
    episodes: List<MediaItem>,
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
            if (!still.isNullOrBlank()) {
                AsyncImage(
                    model = still,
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
    val preferredServer = preferred.server?.trim()?.lowercase()
    val preferredAudio = (preferred.audioLabel ?: preferred.audio)?.trim()?.lowercase()
    val preferredQuality = preferred.quality?.trim()?.lowercase()
    return playable.firstOrNull { source ->
        source.server?.trim()?.lowercase() == preferredServer &&
            (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio &&
            source.quality?.trim()?.lowercase() == preferredQuality
    } ?: playable.firstOrNull { source ->
        source.server?.trim()?.lowercase() == preferredServer
    } ?: playable.firstOrNull { source ->
        (source.audioLabel ?: source.audio)?.trim()?.lowercase() == preferredAudio
    } ?: playable.firstOrNull()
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
