package com.xcreenflix.app.ui.home

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xcreenflix.app.BuildConfig
import com.xcreenflix.app.R
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.ui.components.openTelegramSupport
import com.xcreenflix.app.ui.onboarding.OnboardingPosters

private val SettingsBg = Color.Black
private val SettingsCard = Color.White.copy(alpha = 0.055f)
private val SettingsLine = Color.White.copy(alpha = 0.09f)
private val TelegramBlue = Color(0xFF229ED9)
private val WhatsAppGreen = Color(0xFF25D366)

private const val WHATSAPP_URL = "https://whatsapp.com/channel/0029VbEN7wPCBtxAVJFUgk2c"

/** Vídeo começado; [progress] vai de 0 a 1. */
data class ContinueItem(
    val id: String,
    val title: String,
    val posterUrl: String,
    val progress: Float
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onGenresClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onContinueSeeAllClick: () -> Unit = {},
    onMenuOrderClick: () -> Unit = {},
    onConfigClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    continueWatching: List<ContinueItem> = emptyList(),
    onContinueClick: (ContinueItem) -> Unit = {},
    historyItems: List<MediaItem> = emptyList(),
    onHistoryItemClick: (MediaItem) -> Unit = {}
) {
    val context = LocalContext.current
    fun openWhatsApp() {
        val opened = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_URL))
            )
        }.isSuccess
        if (!opened) {
            Toast.makeText(context, "WhatsApp indisponível", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            SettingsHero(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            SectionTitle("BIBLIOTECA")

            SettingsCardGroup {
                SettingsRow(
                    icon = Icons.Rounded.SmartDisplay,
                    title = "Continuar a ver",
                    subtitle = "Filmes e séries que ainda não terminaste",
                    onClick = onContinueSeeAllClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = "Histórico",
                    subtitle = "Filmes e séries vistos recentemente",
                    onClick = onHistoryClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Favoritos",
                    subtitle = "Filmes e séries que guardaste",
                    onClick = onFavoritesClick
                )
            }

            SectionTitle("APLICAÇÃO")

            SettingsCardGroup {
                SettingsRow(
                    icon = Icons.Rounded.Settings,
                    title = "Configurações",
                    subtitle = "Preferências da aplicação",
                    onClick = onConfigClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Download,
                    title = "Downloads",
                    subtitle = "Gerir conteúdos guardados",
                    onClick = onDownloadsClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Menu,
                    title = "Organização do menu",
                    subtitle = "Escolher a ordem dos separadores",
                    onClick = onMenuOrderClick
                )
            }

            SectionTitle("CONTACTO")

            SettingsCardGroup {
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = "Canal do WhatsApp",
                    subtitle = "Seguir as novidades do XcreenFlix",
                    accent = WhatsAppGreen,
                    onClick = { openWhatsApp() }
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    title = "Ajuda e suporte",
                    subtitle = "Falar com o suporte no Telegram",
                    accent = TelegramBlue,
                    onClick = { openTelegramSupport(context) }
                )
            }

            Text(
                text = "XcreenFlix • ${BuildConfig.VERSION_NAME}",
                color = Color.White.copy(alpha = 0.32f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
                Spacer(Modifier.height(110.dp))
            }
        }

        BottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedIndex = 3,
            onSelect = { index ->
                when (index) {
                    0 -> onHomeClick()
                    1 -> onGenresClick()
                    2 -> onDownloadsClick()
                    else -> {}
                }
            }
        )
    }
}

@Composable
private fun SettingsHero(modifier: Modifier = Modifier) {
    val tiles = listOf(
        OnboardingPosters[0],
        OnboardingPosters[1],
        OnboardingPosters[2],
        OnboardingPosters[3],
        OnboardingPosters[4],
        OnboardingPosters[0]
    )
    Box(modifier = modifier.background(Color.Black)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                tiles.take(3).forEach { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                tiles.drop(3).forEach { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.36f),
                        0.45f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color.Black.copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = "XcreenFlix",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(76.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "XcreenFlix",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroButton(
                    text = "Criar conta",
                    primary = true,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                HeroButton(
                    text = "Entrar",
                    primary = false,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(
                if (primary) Color.White else Color.White.copy(alpha = 0.14f)
            )
            .border(
                width = 1.dp,
                color = if (primary) Color.White else Color.White.copy(alpha = 0.42f),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ContinueWatching(
    items: List<ContinueItem>,
    onItemClick: (ContinueItem) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Continuar a ver",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Ver tudo",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }

        if (items.isEmpty()) {
            Text(
                text = "Ainda não começaste nenhum vídeo",
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 12.sp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { item ->
                    SettingsPreviewCard(
                        title = item.title,
                        subtitle = null,
                        imageUrl = item.posterUrl,
                        progress = item.progress,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryPreview(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Histórico",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Ver tudo",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }

        if (items.isEmpty()) {
            Text(
                text = "Ainda não viste nenhum conteúdo",
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 12.sp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { item ->
                    SettingsPreviewCard(
                        title = item.title,
                        subtitle = item.year?.takeIf { it.isNotBlank() },
                        imageUrl = item.backdropUrl ?: item.posterUrl,
                        progress = null,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsPreviewCard(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    progress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(SettingsCard)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(SettingsLine)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.45f),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsCardGroup(
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SettingsCard)
            .border(
                1.dp,
                Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(24.dp)
            )
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp)
            .height(1.dp)
            .background(SettingsLine)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon, accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.42f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsIcon(icon: ImageVector, accent: Color?) {
    // Só os ícones de contacto (com cor) se mexem.
    val motion = rememberInfiniteTransition(label = "icon")
    val float by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(accent ?: Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    if (accent != null) {
                        translationY = float * 2.dp.toPx()
                        rotationZ = float * 12f
                    }
                }
        )
    }
}
