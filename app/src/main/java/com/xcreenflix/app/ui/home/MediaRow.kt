package com.xcreenflix.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.SectionStyle
import com.xcreenflix.app.ui.components.KindChip
import com.xcreenflix.app.ui.components.SectionHeader
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.components.ShimmerCardsRow
import com.xcreenflix.app.ui.theme.XfLine
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfSurfaceElevated
import com.xcreenflix.app.ui.theme.XfText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun MediaRow(
    section: HomeSectionUi,
    modifier: Modifier = Modifier,
    onItemClick: (MediaItem) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    if (section.spec.id == "ultimos-episodios") {
        EpisodesRow(
            section = section,
            modifier = modifier,
            onItemClick = onItemClick,
            onRetry = onRetry
        )
        return
    }

    val isTopTen = section.spec.style == SectionStyle.TOP_TEN
    val cardWidth = if (isTopTen) 134.dp else 128.dp

    Column(modifier = modifier.fillMaxWidth().padding(top = 28.dp)) {
        SectionHeader(
            title = section.spec.title,
            subtitle = section.spec.subtitle,
            showMore = !isTopTen
        )

        when {
            section.loading -> {
                ShimmerCardsRow(
                    modifier = Modifier.padding(top = 14.dp),
                    count = 4,
                    cardWidth = cardWidth
                )
            }

            section.error || section.items.isEmpty() -> {
                SectionMessage(
                    message = if (section.error) {
                        "Não foi possível carregar esta lista."
                    } else {
                        "Sem títulos disponíveis de momento."
                    },
                    showRetry = section.error,
                    onRetry = onRetry,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }

            else -> {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 10 }
                ) {
                    if (isTopTen) {
                        TopTenRow(
                            items = section.items.take(10),
                            onItemClick = onItemClick
                        )
                    } else {
                        PostersRow(
                            items = section.items,
                            onItemClick = onItemClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodesRow(
    section: HomeSectionUi,
    modifier: Modifier = Modifier,
    onItemClick: (MediaItem) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 28.dp)) {
        SectionHeader(
            title = section.spec.title,
            subtitle = section.spec.subtitle
        )

        when {
            section.loading -> {
                EpisodesShimmerRow(
                    modifier = Modifier.padding(top = 14.dp)
                )
            }

            section.error || section.items.isEmpty() -> {
                SectionMessage(
                    message = if (section.error) {
                        "Não foi possível carregar os episódios."
                    } else {
                        "Sem episódios disponíveis de momento."
                    },
                    showRetry = section.error,
                    onRetry = onRetry,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }

            else -> {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 10 }
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = section.items.distinctBy { it.id },
                            key = { _, item -> item.id }
                        ) { _, item ->
                            EpisodeCard(
                                item = item,
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        label = "episodeCardScale"
    )

    Column(
        modifier = Modifier
            .width(224.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(shape)
                .background(XfSurface)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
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
                        shape = RoundedCornerShape(8.dp)
                    )
                },
                error = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            )

            val labels = item.audios
                .map { audioLabel(it) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(2)

            if (labels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    labels.forEach { label ->
                        EpisodeBadge(label)
                    }
                }
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp)
        )

        val episodeText = item.episodeLabel
            ?: item.episodeCode?.takeIf { it.isNotBlank() }?.let { "EP $it" }
        if (!episodeText.isNullOrBlank()) {
            Text(
                text = episodeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

private fun audioLabel(audio: String): String = when (audio.lowercase()) {
    "dub", "dubbed", "dublado" -> "DUB"
    "leg", "sub", "subbed", "legendado" -> "LEG"
    "original" -> "ORIG"
    else -> audio.uppercase()
}

@Composable
private fun EpisodeBadge(label: String) {
    val background = when (label) {
        "DUB" -> Color(0xFF1F7A5A)
        "LEG" -> Color(0xFF8A6A22)
        else -> Color(0xFF3A3A3F)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.sp,
            lineHeight = 10.sp
        ),
        color = Color.White,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(background)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

@Composable
private fun EpisodesShimmerRow(
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(3) {
            Column(modifier = Modifier.width(224.dp)) {
                ShimmerBox(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    shape = RoundedCornerShape(8.dp)
                )
                ShimmerBox(
                    modifier = Modifier.padding(top = 8.dp).width(170.dp).height(14.dp),
                    shape = RoundedCornerShape(4.dp)
                )
                ShimmerBox(
                    modifier = Modifier.padding(top = 6.dp).width(58.dp).height(11.dp),
                    shape = RoundedCornerShape(4.dp)
                )
            }
        }
    }
}

@Composable
private fun PostersRow(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> "${item.kind.name}-${item.id}" }
        ) { index, item ->
            AnimatedCard(index = index) {
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun TopTenRow(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> "top-${item.kind.name}-${item.id}" }
        ) { index, item ->
            AnimatedCard(index = index) {
                TopTenCard(
                    item = item,
                    rank = index + 1,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun AnimatedCard(
    index: Int,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val translation = remember { Animatable(26f) }

    LaunchedEffect(Unit) {
        val delayMillis = index.coerceAtMost(7) * 35
        coroutineScope {
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, delayMillis = delayMillis)
                )
            }
            launch {
                translation.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, delayMillis = delayMillis)
                )
            }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            translationX = translation.value
        }
    ) {
        content()
    }
}

@Composable
private fun PosterCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "poster-card-scale"
    )
    val shape = RoundedCornerShape(8.dp)

    Column(
        modifier = Modifier
            .width(128.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(XfSurface)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
        ) {
            PosterArtwork(item = item)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = XfText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.yearLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = XfMuted,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = item.ratingLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopTenCard(
    item: MediaItem,
    rank: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "top-card-scale"
    )
    val shape = RoundedCornerShape(8.dp)
    val posterHeight = 201.dp

    Column(
        modifier = Modifier
            .width(134.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .width(134.dp)
                .height(posterHeight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(XfSurface)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            ) {
                PosterArtwork(item = item, showRating = false)
            }
            Text(
                text = rank.toString(),
                style = TextStyle(
                    fontSize = 64.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-3).sp
                ),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 5.dp, bottom = 2.dp)
            )
            RatingPill(
                item = item,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = XfText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.yearLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = XfMuted,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = item.kind.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = XfMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BoxScope.PosterArtwork(
    item: MediaItem,
    showRating: Boolean = true
) {
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(item.posterUrl)
            .crossfade(300)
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
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    0.00f to Color(0x22000000),
                    0.55f to Color.Transparent,
                    1.00f to Color(0x88000000)
                )
            )
    )
    KindChip(
        kind = item.kind,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(7.dp)
    )
    if (showRating) {
        RatingPill(
            item = item,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
        )
    }
}

@Composable
private fun RatingPill(
    item: MediaItem,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC0A0A0C))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(10.dp)
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = item.ratingLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 0.2.sp
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionMessage(
    message: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape)
            .background(XfSurface)
            .border(1.dp, XfLine, shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = XfMuted,
            modifier = Modifier.weight(1f)
        )
        if (showRetry) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Tentar novamente",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}
