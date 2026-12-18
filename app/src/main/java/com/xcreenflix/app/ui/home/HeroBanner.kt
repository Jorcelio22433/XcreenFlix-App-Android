package com.xcreenflix.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.ui.components.HeroActionButton
import com.xcreenflix.app.ui.components.KindChip
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfBackground
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfGoldLight
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.absoluteValue

@Composable
fun HeroBanner(
    hero: List<MediaItem>,
    modifier: Modifier = Modifier,
    onPlayClick: (MediaItem) -> Unit = {},
    onInfoClick: (MediaItem) -> Unit = {}
) {
    if (hero.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { hero.size })

    LaunchedEffect(hero.size) {
        if (hero.size > 1) {
            while (isActive) {
                delay(6500)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % hero.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 650)
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val bannerHeight = (maxWidth * 1.38f).coerceIn(480.dp, 610.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = hero[page]
                val offset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue.coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - offset * 0.22f
                            scaleX = 1f + offset * 0.045f
                            scaleY = 1f + offset * 0.045f
                        }
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(item.backdropUrl)
                            .crossfade(350)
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
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(XfSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = XfGold.copy(alpha = 0.7f),
                                    modifier = Modifier.size(52.dp)
                                )
                            }
                        }
                    )

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0xC8000000),
                                    0.22f to Color.Transparent,
                                    0.48f to Color(0x59000000),
                                    0.78f to Color(0xE6141417),
                                    1.00f to XfBackground
                                )
                            )
                    )
                }
            }

            val safeIndex = pagerState.currentPage.coerceIn(hero.indices)
            val current = hero[safeIndex]

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 58.dp)
            ) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (
                            fadeIn(tween(350)) +
                                slideInVertically(tween(350)) { fullHeight -> fullHeight / 6 }
                            ) togetherWith fadeOut(tween(180))
                    },
                    label = "hero-info"
                ) { item ->
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KindChip(item.kind)
                            HeroMetaPill(text = item.yearLabel)
                            HeroMetaPill(
                                text = item.ratingLabel,
                                highlighted = true
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.9).sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.overview.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = item.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = XfText.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HeroActionButton(
                                text = "Assistir",
                                icon = Icons.Rounded.PlayArrow,
                                primary = true,
                                onClick = { onPlayClick(item) }
                            )
                            HeroActionButton(
                                text = "Detalhes",
                                icon = Icons.Outlined.Info,
                                primary = false,
                                onClick = { onInfoClick(item) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                hero.indices.forEach { index ->
                    HeroDot(active = index == pagerState.currentPage)
                }
            }
        }
    }
}

@Composable
private fun HeroMetaPill(
    text: String,
    highlighted: Boolean = false
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (highlighted) Color(0xB31C1508) else Color(0x99000000))
            .border(
                width = 1.dp,
                color = if (highlighted) XfGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (highlighted) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = XfGoldLight,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            ),
            color = if (highlighted) XfGoldLight else XfText,
            maxLines = 1
        )
    }
}

@Composable
private fun HeroDot(active: Boolean) {
    val width by animateDpAsState(
        targetValue = if (active) 24.dp else 7.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hero-dot-width"
    )
    val color by animateColorAsState(
        targetValue = if (active) XfGold else Color.White.copy(alpha = 0.42f),
        animationSpec = tween(240),
        label = "hero-dot-color"
    )
    Box(
        modifier = Modifier
            .width(width)
            .height(7.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun ShimmerHero(modifier: Modifier = Modifier) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp + statusBar)
        ) {
            ShimmerBox(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(0.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            0.70f to Color(0xA6141417),
                            1.00f to XfBackground
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 58.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(Modifier.width(62.dp).height(25.dp), RoundedCornerShape(50))
                    ShimmerBox(Modifier.width(48.dp).height(25.dp), RoundedCornerShape(50))
                    ShimmerBox(Modifier.width(56.dp).height(25.dp), RoundedCornerShape(50))
                }
                Spacer(Modifier.height(14.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(34.dp),
                    shape = RoundedCornerShape(9.dp)
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(34.dp),
                    shape = RoundedCornerShape(9.dp)
                )
                Spacer(Modifier.height(14.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(12.dp),
                    shape = RoundedCornerShape(6.dp)
                )
                Spacer(Modifier.height(6.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(12.dp),
                    shape = RoundedCornerShape(6.dp)
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShimmerBox(Modifier.width(132.dp).height(46.dp), RoundedCornerShape(50))
                    ShimmerBox(Modifier.width(162.dp).height(46.dp), RoundedCornerShape(50))
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(4) { index ->
                    Box(
                        modifier = Modifier
                            .width(if (index == 0) 24.dp else 7.dp)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == 0) XfGold.copy(alpha = 0.55f)
                                else Color.White.copy(alpha = 0.22f)
                            )
                    )
                }
            }
        }
    }
}
