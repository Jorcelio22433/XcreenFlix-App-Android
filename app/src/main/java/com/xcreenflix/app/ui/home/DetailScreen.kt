package com.xcreenflix.app.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.CastMember
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaDetail
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.ui.components.ShimmerBox
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DetailRoute(
    item: MediaItem,
    onBack: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit = {},
    onSeeAllRecommendations: (RecommendationsSpec) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val repository = remember { HomeRepository() }
    var retryToken by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<MediaDetail?>(null) }
    var recommendations by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    LaunchedEffect(item.id, item.slug, retryToken) {
        loading = true
        error = false
        detail = null
        recommendations = emptyList()
        try {
            detail = repository.loadDetails(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    LaunchedEffect(detail?.item?.slug, detail?.genreSlugs?.firstOrNull()) {
        val loaded = detail ?: return@LaunchedEffect
        recommendations = runCatching {
            repository.loadRecommendations(
                kind = loaded.item.kind,
                genreSlug = loaded.genreSlugs.firstOrNull(),
                page = 1
            ).items
        }.getOrDefault(emptyList())
    }

    when {
        detail != null -> DetailScreen(
            detail = detail!!,
            recommendations = recommendations,
            onBack = onBack,
            onPlayClick = {
                Toast.makeText(context, "Reprodutor em breve.", Toast.LENGTH_SHORT).show()
            },
            onItemClick = onOpenDetail,
            onSeeAllRecommendations = {
                onSeeAllRecommendations(
                    RecommendationsSpec(
                        kind = detail!!.item.kind,
                        genreSlug = detail!!.genreSlugs.firstOrNull(),
                        genreName = detail!!.genres.firstOrNull()
                    )
                )
            }
        )

        error -> DetailErrorScreen(item = item, onBack = onBack, onRetry = { retryToken += 1 })

        else -> DetailLoadingScreen(item = item, onBack = onBack)
    }
}

@Composable
private fun DetailLoadingScreen(
    item: MediaItem,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .background(XfSurface)
        ) {
            val backdrop = item.backdropUrl
            if (!backdrop.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(backdrop)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                    error = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) }
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.45f),
                            0.55f to Color.Black.copy(alpha = 0.45f),
                            1f to Color.Black
                        )
                    )
            )
        }
        MorphingLoader(
            modifier = Modifier.align(Alignment.Center)
        )
        DetailBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )
    }
}

@Composable
private fun DetailErrorScreen(
    item: MediaItem,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        DetailBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Não foi possível carregar os detalhes.",
                style = MaterialTheme.typography.bodyMedium,
                color = XfMuted
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = XfRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text("Tentar novamente")
            }
        }
    }
}

@Composable
private fun DetailBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassIconButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        description = "Voltar",
        onClick = onClick,
        modifier = modifier
    )
}

/** Botão redondo de vidro: fundo branco translúcido e borda fina. */
@Composable
private fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun DetailScreen(
    detail: MediaDetail,
    recommendations: List<MediaItem>,
    onBack: () -> Unit,
    onPlayClick: () -> Unit,
    onItemClick: (MediaItem) -> Unit = {},
    onSeeAllRecommendations: () -> Unit = {}
) {
    val item = detail.item
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selectedSeason by remember(item.id) { mutableStateOf<Int?>(null) }
    var isFavorite by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(detail.seasons) {
        if (selectedSeason == null) {
            selectedSeason = detail.seasons.firstOrNull()?.number
        }
    }

    val crew: List<CastMember> = remember(detail.cast, detail.directors) {
        detail.cast + detail.directors.map { CastMember(name = it, character = "Direção") }
    }
    val hasCrew = crew.isNotEmpty()
    val hasRecommendations = recommendations.isNotEmpty()
    val episodesHeaderIndex = 2 + (if (hasCrew) 1 else 0) + (if (hasRecommendations) 1 else 0)
    val seasonEpisodes = if (selectedSeason == null) {
        detail.episodes
    } else {
        detail.episodes
            .filter { it.seasonNumber == selectedSeason }
            .ifEmpty { detail.episodes }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 126.dp)
        ) {
            item(key = "header") {
                DetailHeader(
                    item = item,
                    isFavorite = isFavorite,
                    onToggleFavorite = { isFavorite = !isFavorite },
                    onBack = onBack
                )
            }

            item(key = "info") {
                DetailInfo(detail = detail)
            }

            if (hasCrew) {
                item(key = "cast") {
                    CastSection(crew = crew)
                }
            }

            if (hasRecommendations) {
                item(key = "recommendations") {
                    RecommendationsSection(
                        items = recommendations,
                        onItemClick = onItemClick,
                        onSeeAllClick = onSeeAllRecommendations
                    )
                }
            }

            if (detail.episodes.isNotEmpty()) {
                item(key = "episodes-header") {
                    SeasonsHeader(
                        seasons = detail.seasons,
                        selectedSeason = selectedSeason,
                        onSelectSeason = { selectedSeason = it }
                    )
                }
                itemsIndexed(
                    items = seasonEpisodes,
                    key = { index, episode -> "ep-${episode.id}-$index" }
                ) { _, episode ->
                    EpisodeListCard(
                        item = episode,
                        onClick = onPlayClick
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.35f to Color.Black.copy(alpha = 0.86f),
                        1f to Color.Black
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                    .clickable {
                        if (detail.episodes.isNotEmpty()) {
                            scope.launch { listState.animateScrollToItem(episodesHeaderIndex) }
                        } else {
                            onPlayClick()
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (detail.episodes.isNotEmpty()) "Ver temporadas" else "Assistir",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = XfRed,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            DetailCircleAction(
                icon = Icons.Rounded.Download,
                description = "Descarregar",
                onClick = {
                    Toast.makeText(context, "Download em breve.", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun DetailCircleAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    GlassIconButton(
        icon = icon,
        description = description,
        onClick = onClick,
        tint = tint,
        size = 52.dp
    )
}

@Composable
private fun DetailHeader(
    item: MediaItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    ) {
        val backdrop = item.backdropUrl
        if (!backdrop.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(backdrop)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                error = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) }
            )
        } else {
            ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.30f to Color.Transparent,
                        0.62f to Color.Black.copy(alpha = 0.36f),
                        0.86f to Color.Black.copy(alpha = 0.88f),
                        1.0f to Color.Black
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DetailBackButton(onClick = onBack)
            GlassIconButton(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                description = "Favorito",
                tint = if (isFavorite) XfRed else Color.White,
                onClick = onToggleFavorite
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                letterSpacing = (-0.5).sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun DetailInfo(detail: MediaDetail) {
    val overview = detail.item.overview
    if (overview.isBlank()) return
    Text(
        text = overview,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 14.5.sp,
            lineHeight = 21.sp
        ),
        color = Color.White.copy(alpha = 0.84f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(top = 4.dp)
    )
}

@Composable
private fun RecommendationsSection(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recomendados",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier.clickable(onClick = onSeeAllClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ver tudo",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.slug ?: it.id }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun CastSection(crew: List<CastMember>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Text(
            text = "Cast & Crew",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(crew) { member ->
                CastCard(member)
            }
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    Column(modifier = Modifier.width(112.dp)) {
        val shape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(shape)
                .background(XfSurface)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
            contentAlignment = Alignment.Center
        ) {
            val profile = member.profilePath
            if (!profile.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data("https://image.tmdb.org/t/p/w185$profile")
                        .crossfade(true)
                        .build(),
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                    error = { CastPlaceholder() }
                )
            } else {
                CastPlaceholder()
            }
        }
        Text(
            text = member.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (!member.character.isNullOrBlank()) {
            Text(
                text = member.character,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                color = XfMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun CastPlaceholder() {
    Icon(
        imageVector = Icons.Rounded.Person,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.38f),
        modifier = Modifier.size(42.dp)
    )
}

@Composable
private fun SeasonsHeader(
    seasons: List<com.xcreenflix.app.data.SeasonInfo>,
    selectedSeason: Int?,
    onSelectSeason: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 6.dp)
    ) {
        Text(
            text = "Temporadas e episódios",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        if (seasons.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                seasons.forEach { season ->
                    val selected = season.number == selectedSeason
                    val shape = RoundedCornerShape(50)
                    Text(
                        text = season.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) XfRed else Color(0xFF1D1D21))
                            .border(
                                1.dp,
                                if (selected) XfRed else Color.White.copy(alpha = 0.12f),
                                shape
                            )
                            .clickable { onSelectSeason(season.number) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeListCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(shape)
            .background(Color(0xFF141417))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(132.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(XfSurface)
        ) {
            val still = item.episodeStillUrl ?: item.posterUrl
            if (!still.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(still)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.episodeLabel ?: item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                    error = { ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) }
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.episodeLabel ?: item.episodeCode?.let { "EP $it" } ?: "Episódio",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = XfRed,
                maxLines = 1
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (item.overview.isNotBlank()) {
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = XfMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            if (item.audios.isNotEmpty()) {
                AudioPills(
                    audios = item.audios,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp)
        )
    }
}
