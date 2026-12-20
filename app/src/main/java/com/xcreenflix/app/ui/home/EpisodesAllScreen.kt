package com.xcreenflix.app.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.xcreenflix.app.ui.theme.tint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException

data class EpisodesAllUiState(
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val loading: Boolean = true,
    val error: Boolean = false
)

@Composable
fun EpisodesAllRoute(
    sectionId: String,
    title: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    val isEpisodes = sectionId == "ultimos-episodios"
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
            val result = repository.loadListPage(sectionId, page)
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
        title = title,
        isEpisodes = isEpisodes,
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
        onItemClick = {
            Toast.makeText(context, "\"${it.title}\" — detalhes na próxima etapa.", Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
fun EpisodesAllScreen(
    state: EpisodesAllUiState,
    title: String = "Últimos Episódios",
    isEpisodes: Boolean = true,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (MediaItem) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    // Entrada da tela: barras entram de cima e de baixo, os cards surgem em sequência
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
    // Cards que já animaram não repetem a animação ao voltar na rolagem
    val seenIds = remember { mutableSetOf<Any>() }

    LaunchedEffect(state.page) {
        if (state.items.isNotEmpty()) {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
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
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value
                    translationY = -(1f - enter.value) * 24.dp.toPx()
                }
            ) {
                EpisodesAllTopBar(
                    title = title,
                    subtitle = "Todos os tipos",
                    onBack = onBack
                )
            }

            when {
                state.loading && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MorphingLoader(
                            modifier = Modifier.graphicsLayer {
                                alpha = enter.value
                                val scale = 0.6f + 0.4f * enter.value
                                scaleX = scale
                                scaleY = scale
                            }
                        )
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
                            color = Color.White,
                            trackColor = Color.Transparent
                        )
                    }

                    if (isEpisodes) {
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

                            itemsIndexed(
                                items = state.items,
                                key = { _, item -> item.id }
                            ) { index, item ->
                                val animate = remember { seenIds.add(item.id) }
                                CardEntrance(index = index, animate = animate) {
                                    EpisodeListCard(
                                        item = item,
                                        onClick = { onItemClick(item) }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = gridState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 10.dp,
                                end = 10.dp,
                                top = 8.dp,
                                bottom = 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (state.error) {
                                item(
                                    key = "page-error",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    PageLoadError(onRetry = onRetry)
                                }
                            }

                            gridItemsIndexed(
                                items = state.items,
                                key = { _, item -> item.id }
                            ) { index, item ->
                                val animate = remember { seenIds.add(item.id) }
                                CardEntrance(index = index, animate = animate) {
                                    ContentGridCard(
                                        item = item,
                                        onClick = { onItemClick(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                }
            ) {
                EpisodesPagerBar(
                    page = state.page,
                    totalPages = state.totalPages,
                    loading = state.loading,
                    contentMode = !isEpisodes,
                    onPrev = onPrev,
                    onNext = onNext
                )
            }
        }
    }
}

@Composable
private fun EpisodesAllTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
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
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.64f)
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

@Composable
private fun ContentGridCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    val audio = item.audios
        .map { listAudioLabel(it) }
        .firstOrNull { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(XfSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.posterUrl)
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
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 17.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.kind.label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = item.kind.tint(),
                maxLines = 1
            )
            if (audio != null) {
                Text(
                    text = "  |  ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White.copy(alpha = 0.45f),
                    maxLines = 1
                )
                Text(
                    text = audio,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (audio == "DUB") Color(0xFF8FD16A) else Color(0xFFE0B040),
                    maxLines = 1
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = item.yearLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.sp
                ),
                color = Color(0xFFE0B040),
                maxLines = 1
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
    contentMode: Boolean,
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
            accentRed = false,
            iconAfter = false,
            enabled = page > 1 && !loading,
            onClick = onPrev,
            modifier = Modifier.weight(1f)
        )

        Column(
            modifier = if (contentMode) {
                Modifier
                    .clip(RoundedCornerShape(50))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            } else {
                Modifier.padding(horizontal = 6.dp)
            },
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
            text = if (contentMode) "Avançar" else "Próximo",
            icon = Icons.Rounded.ChevronRight,
            primary = true,
            accentRed = contentMode,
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
    accentRed: Boolean,
    iconAfter: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        primary && accentRed -> if (enabled) XfRed else XfRed.copy(alpha = 0.32f)
        primary -> if (enabled) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f)
        else -> Color(0xFF151518)
    }
    val contentColor = if (enabled) Color.White else Color.White.copy(alpha = 0.32f)
    val borderColor = when {
        primary && accentRed -> Color.Transparent
        primary && enabled -> Color.White.copy(alpha = 0.35f)
        primary -> Color.White.copy(alpha = 0.10f)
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
            text = "Não foi possível carregar a lista.",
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

/**
 * Indicador de carregamento: uma forma macia que gira e se transforma sozinha
 * (3, 4, 5 e 6 lóbulos), com um leve pulsar. Branco por padrão.
 */
@Composable
private fun MorphingLoader(
    modifier: Modifier = Modifier,
    diameter: Dp = 56.dp,
    color: Color = Color.White
) {
    val transition = rememberInfiniteTransition(label = "morph-loader")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "morph-loader-t"
    )

    Canvas(modifier = modifier.size(diameter)) {
        val twoPi = (2.0 * PI).toFloat()
        val lobes = intArrayOf(3, 4, 5, 6)
        val amplitude = 0.17f

        // Cada número de lóbulos "aparece" em um momento do ciclo, e os vizinhos se misturam
        val weights = FloatArray(lobes.size) { i ->
            0.5f + 0.5f * cos(twoPi * (t - i / lobes.size.toFloat()))
        }
        val pulse = 0.92f + 0.08f * sin(twoPi * t * 2f)
        val maxRadius = size.minDimension / 2f
        val baseRadius = maxRadius / (1f + amplitude * 2f) * pulse

        val path = Path()
        val steps = 144
        for (s in 0..steps) {
            val theta = twoPi * s / steps
            var r = 1f
            for (i in lobes.indices) {
                r += amplitude * weights[i] * cos(lobes[i] * theta)
            }
            val x = center.x + baseRadius * r * cos(theta)
            val y = center.y + baseRadius * r * sin(theta)
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        rotate(degrees = t * 720f, pivot = center) {
            drawPath(path = path, color = color)
        }
    }
}

/** Cada card sobe e surge com atraso crescente; o atraso para de crescer a partir do 9º. */
@Composable
private fun CardEntrance(
    index: Int,
    animate: Boolean,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 420,
                    delayMillis = 120 + index.coerceAtMost(8) * 45,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 28.dp.toPx()
        }
    ) {
        content()
    }
}
