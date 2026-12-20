package com.xcreenflix.app.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.EpisodesPage
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import kotlinx.coroutines.CancellationException

data class EpisodesAllUiState(
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val loading: Boolean = true,
    val error: Boolean = false
)

@Composable
fun EpisodesAllRoute(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    val cache = remember { mutableMapOf<Int, EpisodesPage>() }
    var page by remember { mutableIntStateOf(1) }
    var retryToken by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf(EpisodesAllUiState()) }

    LaunchedEffect(page, retryToken) {
        val cached = cache[page]
        if (cached != null) {
            state = EpisodesAllUiState(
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
            val result = repository.loadEpisodesPage(page)
            cache[page] = result
            state = EpisodesAllUiState(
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

    EpisodesAllScreen(
        state = state,
        onBack = onBack,
        onPrev = {
            if (page > 1 && !state.loading) page -= 1
        },
        onNext = {
            if (page < state.totalPages && !state.loading) page += 1
        },
        onRetry = {
            cache.remove(page)
            retryToken += 1
        },
        onFilterClick = {
            Toast.makeText(context, "Filtros em breve.", Toast.LENGTH_SHORT).show()
        },
        onItemClick = {
            Toast.makeText(context, "\"${it.title}\" — detalhes na próxima etapa.", Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
fun EpisodesAllScreen(
    state: EpisodesAllUiState,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onFilterClick: () -> Unit = {},
    onItemClick: (MediaItem) -> Unit = {}
) {
    val listState = rememberLazyListState()

    LaunchedEffect(state.page) {
        if (state.items.isNotEmpty()) listState.scrollToItem(0)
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
            EpisodesAllTopBar(
                onBack = onBack,
                onFilterClick = onFilterClick
            )

            when {
                state.loading && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = XfRed)
                    }
                }

                state.error && state.items.isEmpty() -> {
                    EpisodesAllError(onRetry = onRetry)
                }

                else -> {
                    if (state.loading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = XfRed,
                            trackColor = Color.Transparent
                        )
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 10.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.error) {
                            item(key = "page-error") {
                                PageLoadError(onRetry = onRetry)
                            }
                        }

                        items(
                            items = state.items,
                            key = { it.id }
                        ) { item ->
                            EpisodeListCard(
                                item = item,
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }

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

@Composable
private fun EpisodesAllTopBar(
    onBack: () -> Unit,
    onFilterClick: () -> Unit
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
                text = "Últimos Episódios",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Todos os tipos",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.64f)
            )
        }
        IconButton(onClick = onFilterClick) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Filtros",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun EpisodeListCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0C0C0E))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(118.dp)
                .height(74.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(XfSurface)
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.episodeStillUrl ?: item.posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp)
                    )
                },
                error = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp)
                    )
                }
            )

            val audio = item.audios
                .map { listAudioLabel(it) }
                .firstOrNull { it.isNotBlank() }
            if (audio != null) {
                ListAudioBadge(
                    label = audio,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val episodeText = item.episodeLabel
                ?: item.episodeCode?.takeIf { it.isNotBlank() }?.let { "EP $it" }
            if (!episodeText.isNullOrBlank()) {
                Text(
                    text = episodeText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = item.overview.ifBlank {
                    "Não temos sinopse deste episódio no momento, estamos trabalhando nisto."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = Color.White.copy(alpha = 0.74f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun listAudioLabel(audio: String): String = when (audio.lowercase()) {
    "dub", "dubbed", "dublado" -> "DUB"
    "leg", "sub", "subbed", "legendado" -> "LEG"
    else -> audio.uppercase()
}

@Composable
private fun ListAudioBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val background = when (label) {
        "DUB" -> Color(0xFF26735A)
        "LEG" -> Color(0xFFB87324)
        else -> Color(0xFF3A3A3F)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.ExtraBold
        ),
        color = Color.White,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
private fun EpisodesPagerBar(
    page: Int,
    totalPages: Int,
    loading: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PagerButton(
            text = "Voltar",
            icon = Icons.Rounded.ChevronLeft,
            primary = false,
            iconAfter = false,
            enabled = page > 1 && !loading,
            onClick = onPrev,
            modifier = Modifier.weight(1f)
        )

        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PÁGINA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1
            )
            Text(
                text = "$page de $totalPages",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.sp
                ),
                color = Color.White,
                maxLines = 1
            )
        }

        PagerButton(
            text = "Avançar",
            icon = Icons.Rounded.ChevronRight,
            primary = true,
            iconAfter = true,
            enabled = page < totalPages && !loading,
            onClick = onNext,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PagerButton(
    text: String,
    icon: ImageVector,
    primary: Boolean,
    iconAfter: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val background = if (primary) {
        if (enabled) XfRed else XfRed.copy(alpha = 0.32f)
    } else {
        Color(0xFF151518)
    }
    val contentColor = if (enabled) Color.White else Color.White.copy(alpha = 0.32f)
    val borderColor = when {
        primary -> Color.Transparent
        enabled -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.06f)
    }

    Row(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (!iconAfter) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            color = contentColor,
            maxLines = 1
        )
        if (iconAfter) {
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ColumnScope.EpisodesAllError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            tint = XfRed,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Não foi possível carregar os episódios.",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = XfRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(50)
        ) {
            Text("Tentar novamente", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PageLoadError(onRetry: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(XfSurface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(onClick = onRetry)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Não foi possível carregar esta página. Toque para tentar novamente.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
