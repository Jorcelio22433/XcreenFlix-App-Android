package com.xcreenflix.app.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.xcreenflix.app.R
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.PlaySource
import com.xcreenflix.app.ui.components.openTelegramSupport
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfOnGold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class PlaybackRequest(
    val item: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val displayTitle: String = item.title,
    val startWithWebCast: Boolean = false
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
            source = playing,
            title = activeRequest.displayTitle,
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

@Composable
private fun InternalPlayerScreen(
    source: PlaySource,
    title: String,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(Uri.parse(source.url))
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                    setOnErrorListener { _, _, _ ->
                        Toast.makeText(ctx, "Não foi possível reproduzir este vídeo.", Toast.LENGTH_SHORT).show()
                        true
                    }
                }
            },
            onRelease = { view -> view.stopPlayback() }
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Fechar player",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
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
