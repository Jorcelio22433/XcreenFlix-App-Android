package com.xcreenflix.app.ui.home

import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.ui.components.BottomNav
import com.xcreenflix.app.ui.components.HomeTopBar
import com.xcreenflix.app.ui.theme.XfBackground
import com.xcreenflix.app.ui.theme.XfGold
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfOnGold
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfText
import kotlinx.coroutines.launch

@Composable
fun HomeRoute(
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onRetry = { viewModel.load(force = true) }
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val scrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 130
        }
    }
    val topBarColor by animateColorAsState(
        targetValue = if (scrolled) XfBackground.copy(alpha = 0.95f) else Color.Transparent,
        animationSpec = tween(240),
        label = "top-bar-color"
    )

    fun showSoon(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val openItem: (MediaItem) -> Unit = { item ->
        showSoon("\"${item.title}\" — detalhes na próxima etapa.")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(XfBackground)
    ) {
        if (state.fatalError != null && state.hero.isEmpty()) {
            ErrorState(
                message = state.fatalError,
                onRetry = onRetry
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 122.dp)
            ) {
                item(key = "hero") {
                    when {
                        state.heroLoading -> ShimmerHero()
                        state.hero.isEmpty() -> HeroUnavailable(onRetry = onRetry)
                        else -> HeroBanner(
                            hero = state.hero,
                            onPlayClick = openItem,
                            onInfoClick = openItem
                        )
                    }
                }

                items(
                    items = state.sections,
                    key = { it.spec.id }
                ) { section ->
                    MediaRow(
                        section = section,
                        onItemClick = openItem,
                        onRetry = onRetry
                    )
                }

                item(key = "tmdb-credit") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Dados e imagens: TMDB",
                            style = MaterialTheme.typography.labelMedium,
                            color = XfMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Este produto usa a API do TMDB, mas não é endossado pelo TMDB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = XfMuted.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (!scrolled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(122.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xB3000000),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        HomeTopBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .background(topBarColor),
            onSearchClick = { showSoon("Pesquisa na próxima etapa.") },
            onNotifyClick = { showSoon("Novidades em breve.") }
        )

        BottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedIndex = 0,
            onSelect = { index ->
                if (index != 0) {
                    val label = when (index) {
                        1 -> "Filmes"
                        2 -> "Séries"
                        3 -> "Animes"
                        else -> "Conta"
                    }
                    showSoon("$label na próxima etapa.")
                }
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp, start = 20.dp, end = 20.dp)
        )
    }
}

@Composable
private fun HeroUnavailable(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = XfGold,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Não foi possível carregar os destaques.",
            style = MaterialTheme.typography.titleMedium,
            color = XfText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = XfGold,
                contentColor = XfOnGold
            ),
            shape = RoundedCornerShape(50)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = "Tentar novamente",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .background(XfSurface, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = XfGold,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Não foi possível abrir o catálogo",
            style = MaterialTheme.typography.headlineSmall,
            color = XfText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = XfMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = XfGold,
                contentColor = XfOnGold
            ),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = "Tentar novamente",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}
