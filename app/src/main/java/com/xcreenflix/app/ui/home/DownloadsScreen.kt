package com.xcreenflix.app.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.DownloadExportResult
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.data.DownloadStore
import com.xcreenflix.app.ui.components.ShimmerBox
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private val DownloadBg = Color.Black
private val DownloadCard = Color.White.copy(alpha = 0.055f)
private val DownloadLine = Color.White.copy(alpha = 0.12f)
private val DownloadAccent = Color(0xFFDCEBFF)
private val DownloadCardHeight = 94.dp

private data class DownloadSeriesFolder(
    val key: String,
    val title: String,
    val entries: List<DownloadEntry>,
    val seasons: List<Int>
)

private fun buildDownloadFolders(entries: List<DownloadEntry>): List<DownloadSeriesFolder> {
    return entries.groupBy { downloadSeriesKey(it) }.map { (key, group) ->
        val sorted = group.sortedWith(
            compareBy<DownloadEntry> { it.seasonNumber ?: Int.MAX_VALUE }
                .thenBy { it.episodeNumber ?: Int.MAX_VALUE }
                .thenBy { it.title.lowercase(Locale.ROOT) }
        )
        val title = sorted.firstNotNullOfOrNull {
            it.item.title.takeIf { value -> value.isNotBlank() }
        } ?: sorted.firstOrNull()?.title.orEmpty()
        DownloadSeriesFolder(
            key = key,
            title = title.ifBlank { "XcreenFlix" },
            entries = sorted,
            seasons = sorted.mapNotNull { it.seasonNumber }.distinct().sorted()
        )
    }.sortedBy { it.title.lowercase(Locale.ROOT) }
}

private fun downloadSeriesKey(entry: DownloadEntry): String {
    val slug = entry.item.slug?.takeIf { it.isNotBlank() }
    return slug?.lowercase(Locale.ROOT) ?: entry.item.id.toString()
}

private fun folderSummary(folder: DownloadSeriesFolder): String {
    if (folder.seasons.isEmpty()) {
        return if (folder.entries.size == 1) "Concluído" else "${folder.entries.size} itens"
    }
    val seasons = folder.seasons.joinToString(" • ") { "${it}T" }
    return "$seasons • ${episodeCountLabel(folder.entries.size)}"
}

private fun episodeCountLabel(count: Int): String {
    return if (count == 1) "1 episódio" else "$count episódios"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadsScreen(
    entries: List<DownloadEntry>,
    offlineOnly: Boolean = false,
    onBack: () -> Unit,
    onPlay: (DownloadEntry) -> Unit,
    onPause: (DownloadEntry) -> Unit,
    onResume: (DownloadEntry) -> Unit,
    onRetry: (DownloadEntry) -> Unit,
    onRemove: (DownloadEntry) -> Unit,
    onHomeClick: () -> Unit = {},
    onGenresClick: () -> Unit = {},
    searchActive: Boolean = false,
    searchQuery: String = "",
    onSearchClick: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSearchClose: () -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
    onHistoryClick: () -> Unit = {}
) {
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
    var selectedSeriesKey by remember { mutableStateOf<String?>(null) }
    var selectedSeason by remember { mutableStateOf<Int?>(null) }
    val folders = remember(completed) { buildDownloadFolders(completed) }
    val selectedFolder = folders.firstOrNull { it.key == selectedSeriesKey }

    LaunchedEffect(folders) {
        val folder = folders.firstOrNull { it.key == selectedSeriesKey }
        if (selectedSeriesKey != null && folder == null) {
            selectedSeriesKey = null
            selectedSeason = null
        } else if (selectedSeason != null && folder?.seasons?.contains(selectedSeason) != true) {
            selectedSeason = null
        }
    }

    val leaveFolderLevel: () -> Unit = {
        if (selectedSeason != null) {
            selectedSeason = null
        } else {
            selectedSeriesKey = null
            selectedSeason = null
        }
    }
    BackHandler(enabled = searchActive) { onSearchClose() }
    BackHandler(enabled = !searchActive) {
        if (selectedSeriesKey != null) {
            leaveFolderLevel()
        } else {
            onBack()
        }
    }

    val pagerState = rememberPagerState(pageCount = { if (offlineOnly) 1 else 2 })
    val scope = rememberCoroutineScope()
    val listBottomPadding = if (offlineOnly) 24.dp else 128.dp
    val emptyBottomPadding = if (offlineOnly) 24.dp else 88.dp

    fun showSoon(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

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
            if (searchActive) {
                Spacer(Modifier.height(54.dp))
            } else if (!offlineOnly) {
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
            } else {
                Spacer(Modifier.height(8.dp))
            }

            if (offlineOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (completed.isNotEmpty()) {
                            "Baixados (${completed.size})"
                        } else {
                            "Baixados"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = Color.White
                    )
                }
            } else {
                DownloadTopTabs(
                    selected = pagerState.currentPage,
                    activeCount = active.size,
                    completedCount = completed.size,
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (!offlineOnly && page == 0) {
                    if (active.isEmpty()) {
                        DownloadEmptyState(
                            title = "Nenhum download em andamento",
                            subtitle = "Quando começares a baixar um filme ou episódio, o progresso aparece aqui.",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = emptyBottomPadding)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 10.dp,
                                bottom = listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(active, key = { it.id }) { entry ->
                                ActiveDownloadCard(
                                    entry = entry,
                                    onMore = { sheetEntryId = entry.id },
                                    onPause = { onPause(entry) },
                                    onResume = { onResume(entry) },
                                    onRetry = { onRetry(entry) }
                                )
                            }
                        }
                    }
                } else {
                    val folder = selectedFolder
                    when {
                        completed.isEmpty() -> {
                            DownloadEmptyState(
                                title = "Nenhum download concluído ainda",
                                subtitle = "Os filmes e episódios que terminares de baixar ficam aqui para veres offline.",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = emptyBottomPadding)
                            )
                        }

                        folder == null -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 10.dp,
                                    bottom = listBottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(folders, key = { it.key }) { item ->
                                    DownloadFolderCard(
                                        title = item.title,
                                        subtitle = folderSummary(item),
                                        artworkEntry = item.entries.first(),
                                        onClick = {
                                            selectedSeriesKey = item.key
                                            selectedSeason = null
                                        }
                                    )
                                }
                            }
                        }

                        folder.seasons.isNotEmpty() && selectedSeason == null -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                DownloadFolderHeader(
                                    title = folder.title,
                                    subtitle = folderSummary(folder),
                                    onBack = leaveFolderLevel
                                )
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 10.dp,
                                        bottom = listBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(folder.seasons, key = { it }) { season ->
                                        val seasonEntries = folder.entries.filter {
                                            it.seasonNumber == season
                                        }
                                        DownloadFolderCard(
                                            title = "${season}T",
                                            subtitle = episodeCountLabel(seasonEntries.size),
                                            artworkEntry = seasonEntries.first(),
                                            onClick = { selectedSeason = season }
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            val season = selectedSeason
                            val episodes = if (season != null) {
                                folder.entries.filter { it.seasonNumber == season }
                            } else {
                                folder.entries
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                DownloadFolderHeader(
                                    title = folder.title,
                                    subtitle = if (season != null) {
                                        "${season}T • ${episodeCountLabel(episodes.size)}"
                                    } else {
                                        "Filme"
                                    },
                                    onBack = leaveFolderLevel
                                )
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 10.dp,
                                        bottom = listBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(episodes, key = { it.id }) { entry ->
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

        if (!offlineOnly) {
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
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (offlineOnly) 24.dp else 98.dp,
                    start = 20.dp,
                    end = 20.dp
                )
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
                .height(2.dp)
                .background(lineColor)
        )
    }
}

@Composable
private fun DownloadFolderHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopBarIcon(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = "Voltar",
            onClick = onBack
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 21.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                color = Color.White.copy(alpha = 0.52f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DownloadFolderCard(
    title: String,
    subtitle: String,
    artworkEntry: DownloadEntry,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val artworkShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DownloadCardHeight)
            .clip(shape)
            .background(DownloadCard)
            .border(1.dp, DownloadLine, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(108.dp)
                .height(74.dp)
                .clip(artworkShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), artworkShape)
        ) {
            DownloadArtworkImage(
                entry = artworkEntry,
                modifier = Modifier.fillMaxSize(),
                shape = artworkShape
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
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
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Abrir pasta",
            tint = Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(24.dp)
        )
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
            .height(DownloadCardHeight)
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = downloadSubtitle(entry)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            val meta = downloadMeta(entry)
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp
                    ),
                    color = Color.White.copy(alpha = 0.46f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            DownloadProgressBar(
                progress = entry.progress,
                modifier = Modifier.fillMaxWidth(0.68f),
                height = 4
            )
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel(entry),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                if (entry.totalBytes > 0L) {
                    Text(
                        text = "${formatBytes(entry.downloadedBytes)} / ${formatBytes(entry.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp
                        ),
                        color = Color.White.copy(alpha = 0.44f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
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
            .height(DownloadCardHeight)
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = downloadSubtitle(entry)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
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
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp
                ),
                color = Color.White.copy(alpha = 0.48f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            val duration = entry.playbackDurationMs
            val position = entry.playbackPositionMs
            val hasResume = duration > 0L &&
                position > 0L &&
                position < (duration * 0.95).toLong()
            if (hasResume) {
                val fraction = (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Continuar em ${formatPlaybackTime(position)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = DownloadAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(fraction * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp
                        ),
                        color = DownloadAccent.copy(alpha = 0.78f)
                    )
                }
                Spacer(Modifier.height(3.dp))
                DownloadProgressBar(
                    progress = fraction,
                    modifier = Modifier.fillMaxWidth(0.68f),
                    height = 4
                )
            }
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
private fun DownloadArtworkImage(
    entry: DownloadEntry,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    val context = LocalContext.current
    val imageData = entry.localArtworkFile
        ?: entry.artworkUrl
        ?: entry.item.episodeStillUrl
        ?: entry.item.posterUrl
        ?: entry.item.backdropUrl
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(imageData)
            .crossfade(true)
            .build(),
        contentDescription = entry.title,
        contentScale = ContentScale.Crop,
        modifier = modifier,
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
}

@Composable
private fun DownloadThumbnail(
    entry: DownloadEntry,
    modifier: Modifier = Modifier,
    showPlay: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    ) {
        DownloadArtworkImage(
            entry = entry,
            modifier = Modifier.fillMaxSize(),
            shape = shape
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
private fun DownloadEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember(entry.id) { mutableStateOf(false) }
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
                val canResume = entry.playbackDurationMs > 0L &&
                    entry.playbackPositionMs > 0L &&
                    entry.playbackPositionMs < (entry.playbackDurationMs * 0.95).toLong()
                DownloadSheetAction(
                    icon = Icons.Rounded.PlayArrow,
                    label = if (canResume) {
                        "Continuar em ${formatPlaybackTime(entry.playbackPositionMs)}"
                    } else {
                        "Assistir offline"
                    },
                    onClick = onPlay
                )
                Spacer(Modifier.height(8.dp))
                DownloadSheetAction(
                    icon = Icons.Rounded.Save,
                    label = if (saving) "A guardar..." else "Salvar",
                    enabled = !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    DownloadStore.exportToPublicStorage(
                                        context.applicationContext,
                                        entry
                                    )
                                }.getOrDefault(DownloadExportResult.FAILED)
                            }
                            saving = false
                            val message = when (result) {
                                DownloadExportResult.SAVED ->
                                    "Guardado em Download/XcreenFlix"
                                DownloadExportResult.EXISTS ->
                                    "Este conteúdo já está guardado no armazenamento."
                                DownloadExportResult.FAILED ->
                                    "Não foi possível salvar no armazenamento."
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    }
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
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (enabled) Color.White else Color.White.copy(alpha = 0.42f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(enabled = enabled, onClick = onClick)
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
                tint = contentColor,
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
            color = contentColor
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

private fun formatPlaybackTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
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
