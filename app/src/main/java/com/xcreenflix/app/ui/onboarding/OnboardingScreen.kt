package com.xcreenflix.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfBackground
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val OnboardingPageCount = 4
private const val OnboardingTitle = "Filmes, a qualquer hora"
private const val OnboardingSubtitle =
    "Descubra os títulos em alta, joias escondidas e os lançamentos mais recentes — tudo em um só lugar."

@Composable
fun OnboardingRoute(onFinished: () -> Unit) {
    val backdrops by produceState<List<String>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching { HomeRepository().loadOnboardingBackdrops() }.getOrDefault(emptyList())
        }
    }
    OnboardingScreen(backdrops = backdrops, onFinished = onFinished)
}

@Composable
fun OnboardingScreen(
    backdrops: List<String>?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by rememberSaveable { mutableStateOf(0) }
    val isLast = page == OnboardingPageCount - 1
    val loadingBackdrops = backdrops == null

    BackHandler(enabled = page > 0) {
        page -= 1
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(XfBackground)
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (targetState > initialState) {
                    (
                        slideInHorizontally(animationSpec = tween(560)) { width -> width / 3 } +
                            fadeIn(animationSpec = tween(460))
                        ) togetherWith (
                        slideOutHorizontally(animationSpec = tween(560)) { width -> -width / 4 } +
                            fadeOut(animationSpec = tween(320))
                        )
                } else {
                    (
                        slideInHorizontally(animationSpec = tween(560)) { width -> -width / 3 } +
                            fadeIn(animationSpec = tween(460))
                        ) togetherWith (
                        slideOutHorizontally(animationSpec = tween(560)) { width -> width / 4 } +
                            fadeOut(animationSpec = tween(320))
                        )
                }
            },
            label = "onboarding-background"
        ) { targetPage ->
            OnboardingBackdrop(
                url = backdrops
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { it[targetPage % it.size] },
                loading = loadingBackdrops,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.62f),
                        0.25f to Color.Transparent,
                        0.52f to Color.Transparent,
                        0.78f to Color.Black.copy(alpha = 0.78f),
                        1.0f to Color.Black.copy(alpha = 0.98f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                OnboardingTextButton(
                    text = "Pular",
                    onClick = onFinished
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = OnboardingTitle,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = OnboardingSubtitle,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            Spacer(Modifier.height(22.dp))
            OnboardingDots(
                count = OnboardingPageCount,
                selected = page
            )
            Spacer(Modifier.height(22.dp))

            OnboardingPrimaryButton(
                text = if (isLast) "Continuar" else "Próximo",
                onClick = {
                    if (isLast) onFinished() else page += 1
                }
            )

            Spacer(Modifier.height(8.dp))
            AnimatedVisibility(
                visible = page > 0,
                enter = fadeIn(animationSpec = tween(220)) +
                    slideInVertically(animationSpec = tween(260)) { it / 3 },
                exit = fadeOut(animationSpec = tween(180)) +
                    slideOutVertically(animationSpec = tween(220)) { it / 3 }
            ) {
                OnboardingTextButton(
                    text = "Voltar",
                    icon = Icons.Rounded.ArrowBack,
                    onClick = { page = (page - 1).coerceAtLeast(0) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OnboardingBackdrop(
    url: String?,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "onboarding-ken-burns")
    val scale by transition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onboarding-scale"
    )

    Box(modifier) {
        when {
            url != null -> SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(450)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                loading = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = RectangleShape
                    )
                }
                error = { FallbackBackdrop() }
            }

            loading -> ShimmerBox(
                modifier = Modifier.fillMaxSize(),
                shape = RectangleShape
            )

            else -> FallbackBackdrop()
        }
    }
}

@Composable
private fun FallbackBackdrop() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1B1B20),
                        Color(0xFF09090B),
                        Color(0xFF24170E)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(XfGold.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(850f, 1050f),
                        radius = 1250f
                    )
                )
        )
        Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.05f),
            modifier = Modifier
                .align(Alignment.Center)
                .size(190.dp)
        )
    }
}

@Composable
private fun OnboardingDots(
    count: Int,
    selected: Int
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val active = index == selected
            val width by animateDpAsState(
                targetValue = if (active) 26.dp else 8.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                label = "onboarding-dot-width-$index"
            )
            val color by animateColorAsState(
                targetValue = if (active) XfRed else Color.White.copy(alpha = 0.32f),
                animationSpec = tween(220),
                label = "onboarding-dot-color-$index"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "onboarding-primary-scale"
    )
    val background by animateColorAsState(
        targetValue = if (pressed) Color.Black.copy(alpha = 0.62f) else Color.Transparent,
        animationSpec = tween(120),
        label = "onboarding-primary-background"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) {
            Color.White.copy(alpha = 0.38f)
        } else {
            Color.White.copy(alpha = 0.58f)
        },
        animationSpec = tween(120),
        label = "onboarding-primary-border"
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Spacer(Modifier.width(9.dp))
            Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OnboardingTextButton(
    text: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) Color.Black.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(120),
        label = "onboarding-text-background"
    )

    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.84f)
            )
        }
    }
}
