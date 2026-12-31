package com.xcreenflix.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.ui.components.ShimmerBox
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private val DownloadBg = Color(0xFF070709)
private val DownloadCard = Color.White.copy(alpha = 0.055f)
private val DownloadLine = Color.White.copy(alpha = 0.12f)
private val DownloadAccent = Color(0xFFDCEBFF)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadsScreen(
    entries: List<DownloadEntry>,
    onBack: () -> Unit,
    onPlay: (DownloadEntry) -> Unit,
    onPause: (DownloadEntry) -> Unit,
    onResume: (DownloadEntry) -> Unit,
    onRetry: (DownloadEntry) -> Unit,
    onRemove: (DownloadEntry) -> Unit,
    onHomeClick: () -> Unit = {},
    onGenresClick: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val snackbarHostState = remember { SnackbarHostState() }
    var sheetEntryId by remember { mutableStateOf<String?>(null) }
    val sheetEntry = entries.firstOrNull { it.id == sheetEntryId }
    val active = remember(entries) {
        entries.filter { it.status != DownloadStatus.COMPLETED }
            .sortedByDescending { it.updatedAt }
    }
    val completed = remember(entries) {
        entries.filter { it.status == DownloadStatus.COMPLETED }
            .sortedByDescending { it.updatedAt }
    }

    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DownloadBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DownloadTopIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = "Voltar",
                    onClick = onBack
                )
                AnimatedContent(
                    targetState = pagerState.currentPage,
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 3 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(200)) { -it / 3 })
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    label = "download-header"
                ) { page ->
                    Column {
                        Text(
                            text = if (page == 1) "Baixados" else "Downloads",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (page == 1) "Prontos para veres offline"
                            else "Os teus vídeos offline",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            DownloadTopTabs(
                selected = pagerState.currentPage,
                activeCount = active.size,
                completedCount = completed.size,
                onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val list = if (page == 0) active else completed
                if (entries.isEmpty()) {
                    DownloadEmptyState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 88.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 10.dp,
                            bottom = 128.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (list.isEmpty()) {
                            item(key = "empty") {
                                DownloadSectionEmpty(
                                    if (page == 0) "Nenhum download em andamento"
                                    else "Nenhum download concluído ainda"
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { entry ->
                                if (page == 0) {
                                    ActiveDownloadCard(
                                        entry = entry,
                                        onMore = { sheetEntryId = entry.id },
                                        onPause = { onPause(entry) },
                                        onResume = { onResume(entry) },
                                        onRetry = { onRetry(entry) }
                                    )
                                } else {
                                    CompletedDownloadCard(
                                        entry = entry,
                                        onPlay = { onPlay(entry) },
                                        onMore = { sheetEntryId = entry.id }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        BottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedIndex = 2,
            onSelect = { index ->
                when (index) {
                    0 -> onHomeClick()
                    1 -> onGenresClick()
                    2 -> {}
                    else -> scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("Conta na próxima etapa.")
                    }
                }
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 98.dp, start = 20.dp, end = 20.dp)
        )

        sheetEntry?.let { entry ->
            DownloadActionSheet(
                entry = entry,
                onDismiss = { sheetEntryId = null },
                onPlay = {
                    sheetEntryId = null
                    onPlay(entry)
                },
                onPause = {
                    sheetEntryId = null
                    onPause(entry)
                },
                onResume = {
                    sheetEntryId = null
                    onResume(entry)
                },
                onRetry = {
                    sheetEntryId = null
                    onRetry(entry)
                },
                onRemove = {
                    sheetEntryId = null
                    onRemove(entry)
                }
            )
        }
    }
}

@Composable
private fun DownloadTopTabs(
    selected: Int,
    activeCount: Int,
    completedCount: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        DownloadTab("Baixando", activeCount, selected == 0, { onSelect(0) }, Modifier.weight(1f))
        DownloadTab("Baixados", completedCount, selected == 1, { onSelect(1) }, Modifier.weight(1f))
    }
}

@Composable
private fun DownloadTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        Color.White.copy(alpha = if (selected) 1f else 0.55f), tween(260), label = "tab-text"
    )
    val lineColor by animateColorAsState(
        if (selected) DownloadAccent else DownloadLine, tween(260), label = "tab-line"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (count > 0) "$label ($count)" else label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = textColor,
            modifier = Modifier.padding(vertical = 14.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(lineColor)
        )
    }
}

@Composable
private fun DownloadSectionEmpty(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "download-section-empty")
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "download-section-empty-shimmer"
    )
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.025f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.38f),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.48f)
            )
            Spacer(Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = shimmer * (size.width + 50f) - 50f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.32f),
                                Color.Transparent
                            ),
                            start = Offset(left - 25f, 0f),
                            end = Offset(left + 25f, size.height)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    entry: DownloadEntry,
    onMore: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DownloadCard)
            .border(1.dp, DownloadLine, shape)
            .clickable(onClick = onMore)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DownloadThumbnail(
            entry = entry,
            modifier = Modifier
                .width(108.dp)
                .height(74.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = downloadSubtitle(entry)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            val meta = downloadMeta(entry)
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color.White.copy(alpha = 0.46f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            DownloadProgressBar(progress = entry.progress)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel(entry),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                if (entry.totalBytes > 0L) {
                    Text(
                        text = "${formatBytes(entry.downloadedBytes)} / ${formatBytes(entry.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = Color.White.copy(alpha = 0.44f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 2.5.dp.toPx()
                        val ringTopLeft = Offset(stroke / 2f, stroke / 2f)
                        val ringSize = Size(
                            width = size.width - stroke,
                            height = size.height - stroke
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        val sweep = when (entry.status) {
                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> entry.progress * 360f
                            DownloadStatus.PAUSED, DownloadStatus.FAILED -> entry.progress * 360f
                            DownloadStatus.COMPLETED -> 360f
                        }
                        if (sweep > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(DownloadAccent, Color.White, DownloadAccent)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = ringTopLeft,
                                size = ringSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable {
                                when (entry.status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> onPause()
                                    DownloadStatus.PAUSED -> onResume()
                                    DownloadStatus.FAILED -> onRetry()
                                    DownloadStatus.COMPLETED -> onMore()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val icon: ImageVector = when (entry.status) {
                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> Icons.Rounded.Pause
                            DownloadStatus.PAUSED -> Icons.Rounded.PlayArrow
                            DownloadStatus.FAILED -> Icons.Rounded.Refresh
                            DownloadStatus.COMPLETED -> Icons.Rounded.PlayArrow
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = statusLabel(entry),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedDownloadCard(
    entry: DownloadEntry,
    onPlay: () -> Unit,
    onMore: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DownloadCard)
            .border(1.dp, DownloadLine, shape)
            .clickable(onClick = onPlay)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DownloadThumbnail(
            entry = entry,
            modifier = Modifier
                .width(108.dp)
                .height(74.dp),
            showPlay = true
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = downloadSubtitle(entry)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            val meta = buildList {
                add("Concluído")
                if (entry.totalBytes > 0L) add(formatBytes(entry.totalBytes))
                val details = downloadMeta(entry)
                if (details.isNotBlank()) add(details)
            }.joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = Color.White.copy(alpha = 0.48f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onMore),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Opções",
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DownloadThumbnail(
    entry: DownloadEntry,
    modifier: Modifier = Modifier,
    showPlay: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    ) {
        val imageUrl = entry.artworkUrl
            ?: entry.item.episodeStillUrl
            ?: entry.item.posterUrl
            ?: entry.item.backdropUrl
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = shape) },
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.05f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        )
        if (showPlay) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.50f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Assistir",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun DownloadProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Int = 6
) {
    val value = progress.coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "download-progress-shimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "download-progress-phase"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(value)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(DownloadAccent, Color.White)
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val x = (phase * 1.4f - 0.2f) * size.width
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    start = Offset(x - size.width * 0.18f, 0f),
                    end = Offset(x + size.width * 0.18f, size.height)
                )
            )
        }
    }
}

@Composable
private fun DownloadEmptyState(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "download-empty-animation")
    val float by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "download-empty-float"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "download-empty-pulse"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "download-empty-shimmer"
    )
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val base = size.minDimension * 0.5f
                    for (i in 0..2) {
                        val progress = (pulse - 0.94f) / 0.11f
                        val radius = base * (0.58f + i * 0.16f + progress * 0.06f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f - i * 0.012f),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f - i * 0.025f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    val dotAngle = shimmer * 2f * PI.toFloat()
                    val orbitRadius = base * 0.72f
                    val dot = Offset(
                        x = center.x + sin(dotAngle) * orbitRadius,
                        y = center.y + sin(dotAngle + 1.4f) * orbitRadius * 0.35f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = 2.2.dp.toPx(),
                        center = dot
                    )
                }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .graphicsLayer {
                            translationY = float.dp.toPx()
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Nenhum download ainda",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Os teus filmes e episódios baixados aparecem aqui para veres offline.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                color = Color.White.copy(alpha = 0.52f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = shimmer * (size.width + 70f) - 70f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(x - 35f, 0f),
                            end = Offset(x + 35f, size.height)
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadActionSheet(
    entry: DownloadEntry,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF111114),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 10.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        },
        scrimColor = Color.Black.copy(alpha = 0.58f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 2.dp, bottom = 24.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = downloadSubtitle(entry)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = Color.White.copy(alpha = 0.54f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            if (entry.status == DownloadStatus.COMPLETED) {
                DownloadSheetAction(
                    icon = Icons.Rounded.PlayArrow,
                    label = "Assistir offline",
                    onClick = onPlay
                )
            } else {
                when (entry.status) {
                    DownloadStatus.PAUSED -> DownloadSheetAction(
                        icon = Icons.Rounded.PlayArrow,
                        label = "Retomar",
                        onClick = onResume
                    )
                    DownloadStatus.FAILED -> DownloadSheetAction(
                        icon = Icons.Rounded.Refresh,
                        label = "Tentar novamente",
                        onClick = onRetry
                    )
                    else -> DownloadSheetAction(
                        icon = Icons.Rounded.Pause,
                        label = "Pausar",
                        onClick = onPause
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            DownloadSheetAction(
                icon = Icons.Rounded.DeleteOutline,
                label = "Remover",
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun DownloadSheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 14.5.sp
            ),
            color = Color.White
        )
    }
}

@Composable
private fun DownloadTopIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun DownloadToastOverlay(
    message: String,
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
        delay(2400)
        visible = false
        delay(240)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 104.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xF21A1B20))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                    .padding(start = 10.dp, end = 18.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DownloadAccent.copy(alpha = 0.16f))
                        .border(1.dp, DownloadAccent.copy(alpha = 0.38f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = DownloadAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun statusLabel(entry: DownloadEntry): String = when (entry.status) {
    DownloadStatus.QUEUED -> "Na fila"
    DownloadStatus.DOWNLOADING -> "Baixando..."
    DownloadStatus.PAUSED -> "Pausado"
    DownloadStatus.FAILED -> "Interrompido"
    DownloadStatus.COMPLETED -> "Concluído"
}

private fun downloadSubtitle(entry: DownloadEntry): String {
    val display = entry.displayTitle.takeIf { it.isNotBlank() }
    val episode = entry.episodeLabel
    return when {
        display != null && display != entry.title -> display
        episode != null -> episode
        else -> ""
    }
}

private fun downloadMeta(entry: DownloadEntry): String {
    return listOfNotNull(
        entry.qualityLabel?.takeIf { it.isNotBlank() },
        entry.formatLabel?.takeIf { it.isNotBlank() },
        entry.audioLabel?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT)
    ).distinct().joinToString(" • ")
}

private fun formatBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    val mb = value / (1024.0 * 1024.0)
    return when {
        mb >= 1024.0 -> String.format(Locale.getDefault(), "%.1f GB", mb / 1024.0)
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        else -> String.format(Locale.getDefault(), "%.0f KB", value / 1024.0)
    }
}
