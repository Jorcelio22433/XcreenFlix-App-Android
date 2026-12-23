package com.xcreenflix.app.ui.splash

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
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfOnGold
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
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(StartStage.Splash) }
    var retrying by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    fun finish() {
        if (finished) return
        finished = true
        onFinished()
    }

    fun checkConnection(openDialogOnFailure: Boolean) {
        if (retrying || finished) return
        retrying = true
        scope.launch {
            delay(650)
            val online = hasInternet(context)
            retrying = false
            if (online) {
                finish()
            } else if (openDialogOnFailure) {
                showSupportDialog = true
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(2200)
        if (hasInternet(context)) {
            finish()
        } else {
            stage = StartStage.Offline
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                fadeIn(tween(320)) togetherWith fadeOut(tween(220))
            },
            label = "start-stage"
        ) { target ->
            when (target) {
                StartStage.Splash -> SplashLoading()
                StartStage.Offline -> OfflineStartScreen(
                    retrying = retrying,
                    onRetry = { checkConnection(openDialogOnFailure = true) }
                )
            }
        }
    }

    if (showSupportDialog) {
        StartSupportDialog(
            onDismiss = { showSupportDialog = false },
            onRetry = {
                showSupportDialog = false
                checkConnection(openDialogOnFailure = false)
            },
            onTelegram = {
                showSupportDialog = false
                openTelegram(context)
            }
        )
    }
}

@Composable
private fun SplashLoading() {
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    XfGold.copy(alpha = 0.16f * enter.value),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Image(
                    painter = painterResource(R.drawable.app_logo),
                    contentDescription = "XcreenFlix",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(144.dp)
                        .graphicsLayer {
                            alpha = enter.value
                            val scale = 0.86f + 0.14f * enter.value
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(34.dp))
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "XcreenFlix",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    letterSpacing = 0.4.sp
                ),
                color = XfText,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 14.dp.toPx()
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Filmes, séries, animes e novelas",
                style = MaterialTheme.typography.bodyMedium,
                color = XfMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value * 0.9f
                }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = XfGold,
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

@Composable
private fun OfflineStartScreen(
    retrying: Boolean,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF12151B))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(XfRed.copy(alpha = 0.16f))
                            .border(1.dp, XfRed.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.app_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SEM LIGAÇÃO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.3.sp
                            ),
                            color = XfRed
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Não foi possível abrir o catálogo",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                lineHeight = 25.sp
                            ),
                            color = XfText
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0B0D11))
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "A ligação à internet ainda não está disponível.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 21.sp
                        ),
                        color = XfText
                    )
                    Spacer(Modifier.height(12.dp))
                    OfflineBullet("Confirma se o Wi-Fi ou os dados móveis estão ativos.")
                    Spacer(Modifier.height(8.dp))
                    OfflineBullet("Aguarda alguns segundos e tenta novamente.")
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Quando a ligação voltar, o catálogo será carregado automaticamente.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = XfMuted
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onRetry,
                    enabled = !retrying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = XfSurface,
                        contentColor = XfText,
                        disabledContainerColor = XfSurface,
                        disabledContentColor = XfText
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    if (retrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = XfGold,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "A verificar ligação...",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    } else {
                        Text(
                            text = "Tentar novamente",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Aguardando ligação à internet",
                style = MaterialTheme.typography.labelMedium,
                color = XfMuted
            )
        }
    }
}

@Composable
private fun OfflineBullet(text: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(XfGold)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 20.sp
            ),
            color = XfText.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun StartSupportDialog(
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onTelegram: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF161A22))
                .border(1.dp, XfGold.copy(alpha = 0.34f), RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(XfGold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = XfGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AJUDA RÁPIDA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            fontSize = 10.sp
                        ),
                        color = XfGold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "A ligação continua em baixo?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            lineHeight = 22.sp
                        ),
                        color = XfText
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = XfMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "O dispositivo continua sem conseguir alcançar o serviço. " +
                    "Podes tentar novamente agora ou entrar no Telegram para falar " +
                    "com a nossa equipa e acompanhar o estado do catálogo.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 21.sp
                ),
                color = XfText.copy(alpha = 0.86f)
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onTelegram,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = XfGold,
                    contentColor = XfOnGold
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Entrar no Telegram",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color.White.copy(alpha = 0.18f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = XfText)
            ) {
                Text(
                    text = "Tentar novamente",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp
                )
            }
        }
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

private fun openTelegram(context: Context) {
    val launchIntent = context.packageManager
        .getLaunchIntentForPackage("org.telegram.messenger")
    val intent = launchIntent ?: Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=org.telegram.messenger")
    )
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(
            context,
            "Não foi possível abrir o Telegram.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
