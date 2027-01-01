package com.xcreenflix.app.ui.splash

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xcreenflix.app.R
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.data.DownloadStore
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StartStage {
    Splash,
    Offline
}

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    onOfflineDownloads: () -> Unit = {}
) {
    val context = LocalContext.current
    var stage by remember { mutableStateOf(StartStage.Splash) }
    var offlineStep by remember { mutableStateOf(0) } // 0 = Sem internet, 1 = ajuda
    var finished by remember { mutableStateOf(false) }

    fun finish() {
        if (finished) return
        finished = true
        onFinished()
    }

    fun openOfflineDownloads() {
        if (finished) return
        finished = true
        onOfflineDownloads()
    }

    fun retry() {
        if (finished) return
        when {
            hasInternet(context) -> finish()
            hasOfflineDownloads(context) -> openOfflineDownloads()
            else -> offlineStep = if (offlineStep == 0) 1 else 0 // alterna entre os dois diálogos
        }
    }

    LaunchedEffect(Unit) {
        delay(2200)
        if (hasInternet(context)) {
            finish()
        } else if (hasOfflineDownloads(context)) {
            openOfflineDownloads()
        } else {
            stage = StartStage.Offline
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        SplashLoading(showProgress = stage == StartStage.Splash)
    }

    if (stage == StartStage.Offline) {
        OfflineDialog(
            step = offlineStep,
            onRetry = { retry() },
            onTelegram = { openTelegram(context) }
        )
    }
}

@Composable
private fun SplashLoading(showProgress: Boolean = true) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }.getOrDefault("1.1.0")
    }
    val enter = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 720,
                easing = FastOutSlowInEasing
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(R.drawable.app_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.Center)
                .size(88.dp)
                .graphicsLayer {
                    alpha = enter.value
                    val scale = 0.86f + 0.14f * enter.value
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
        )

        if (showProgress) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    color = XfRed,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Versão $versionName",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = XfMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfflineDialog(
    step: Int,
    onRetry: () -> Unit,
    onTelegram: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { false } // só some quando a internet volta
        ),
        containerColor = Color(0xFF131316),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            // linha fina no topo do diálogo (dentro do próprio diálogo) + a barrinha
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
        // o conteúdo também surge com fade + subida suave
        val enter = remember { Animatable(0f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, tween(450, delayMillis = 120)) }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }) togetherWith
                    fadeOut(tween(180))
            },
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                },
            label = "offline-dialog"
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(top = 4.dp, bottom = 24.dp)
            ) {
                if (current == 0) {
                    Text(
                        text = "Sem internet",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Não foi possível abrir o catálogo. Confirma o Wi-Fi ou os " +
                            "dados móveis e tenta novamente.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(22.dp))
                    SupportPillButton(
                        text = "Tentar novamente",
                        icon = Icons.Rounded.Refresh,
                        container = Color.Transparent,
                        iconTint = Color.Black,
                        borderColor = Color.White.copy(alpha = 0.35f),
                        onClick = onRetry
                    )
                } else {
                    Text(
                        text = "A ligação continua em baixo?",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "O dispositivo ainda não consegue alcançar o serviço. " +
                            "Tenta de novo ou fala com a nossa equipa no Telegram.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(22.dp))
                    SupportPillButton(
                        text = "Telegram",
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

private fun hasInternet(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private fun hasOfflineDownloads(context: Context): Boolean {
    return runCatching {
        DownloadStore.list(context).any { entry ->
            entry.status == DownloadStatus.COMPLETED &&
                entry.localFile?.let { it.isFile && it.length() > 0L } == true
        }
    }.getOrDefault(false)
}

private val TELEGRAM_URL = com.xcreenflix.app.ui.components.TELEGRAM_SUPPORT_URL

private fun openTelegram(context: Context) {
    // o link t.me abre direto no app do Telegram; sem o app, abre no navegador
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_URL))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "Não foi possível abrir o Telegram.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
