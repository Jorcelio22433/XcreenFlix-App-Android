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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    val displayTitle: String = item.title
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
    val repository = remember { HomeRepository() }
    var loading by remember(request) { mutableStateOf(true) }
    var error by remember(request) { mutableStateOf(false) }
    var sources by remember(request) { mutableStateOf<List<PlaySource>>(emptyList()) }
    var retryToken by remember(request) { mutableIntStateOf(0) }
    var playingSource by remember(request) { mutableStateOf<PlaySource?>(null) }
    var selectedPlayer by remember(request) { mutableStateOf<PlayerType?>(null) }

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
                onVlc = { selectedPlayer = PlayerType.VLC }
            )
            else -> ServerChoiceSheet(
                title = activeRequest.displayTitle,
                sources = sources,
                onDismiss = onClose,
                onBack = { selectedPlayer = null },
                onSelect = { source ->
                    if (selectedPlayer == PlayerType.VLC) {
                        if (launchVlc(context, source, activeRequest.displayTitle)) {
                            onClose()
                        }
                    } else {
                        playingSource = source
                    }
                }
            )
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
            onInstall = { openPlayStore(context, app) }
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
    borderColor: Color? = null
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
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(46.dp))
    }
}

private enum class PlayerType { INTERNAL, VLC }

private enum class DownloadApp(
    val label: String,
    val storeId: String,
    val packages: List<String>,
    val filenameExtra: String,
    val description: String,
    val iconRes: Int
) {
    ADM(
        label = "ADM",
        storeId = "com.dv.adm",
        packages = listOf("com.dv.adm"),
        filenameExtra = "com.android.extra.filename",
        description = "um gestor de downloads gratuito para Android, com várias ligações em paralelo e retoma",
        iconRes = R.drawable.adm_icon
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
        iconRes = R.drawable.one_dm_icon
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
    note: String = PLAYER_SERVER_NOTE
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

@Composable
private fun AppRequiredDialog(
    app: DownloadApp,
    onDismiss: () -> Unit,
    onInstall: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 18.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF0B0B0D))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(30.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 26.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(108.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            XfGold.copy(alpha = 0.26f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .border(1.dp, XfGold.copy(alpha = 0.38f), CircleShape)
                        )
                        Image(
                            painter = painterResource(app.iconRes),
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(XfGold.copy(alpha = 0.10f))
                            .border(1.dp, XfGold.copy(alpha = 0.42f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(XfGold)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "APP NECESSÁRIO",
                            color = XfGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Usa o ",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = app.label,
                            color = XfGold,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "O XcreenFlix faz os downloads no ${app.label}, ${app.description}.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color.White.copy(alpha = 0.70f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estado: ",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${app.label} não encontrado",
                            color = Color(0xFFFF8A8F),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFFF8C660),
                                        XfGold,
                                        Color(0xFFE8962A)
                                    )
                                )
                            )
                            .clickable(onClick = onInstall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = XfOnGold,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "Instalar o ${app.label}",
                            color = XfOnGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.035f))
                            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                    ) {
                        AppRequiredStep("1", "Instala o ${app.label} pela Play Store")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.07f))
                        )
                        AppRequiredStep("2", "Volta aqui e toca no servidor novamente")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.07f))
                        )
                        AppRequiredStep("3", "O download começa no ${app.label}")
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "XcreenFlix · Downloads pelo ${app.label}",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRequiredStep(number: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(XfGold.copy(alpha = 0.12f))
                .border(1.dp, XfGold.copy(alpha = 0.38f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = XfGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 13.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    onInternal: () -> Unit,
    onVlc: () -> Unit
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

private fun launchVlc(context: Context, source: PlaySource, title: String): Boolean {
    val videoUri = Uri.parse(source.url)
    val vlcIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(videoUri, "video/*")
        setPackage("org.videolan.vlc")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(vlcIntent)
        true
    } catch (_: Exception) {
        try {
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(videoUri, "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            Toast.makeText(context, "Não foi possível abrir o VLC.", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
