package com.xcreenflix.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class JogosTeam(
    val id: Long = 0,
    val name: String = "",
    val logo: String = ""
)

data class JogosLeague(
    val id: Long = 0,
    val name: String = "",
    val logo: String = ""
)

data class JogosMatch(
    val id: Long = 0,
    val sportType: Int = 1,
    val date: Long = 0,
    val status: Int = 0,
    val statusLabel: String = "",
    val statusClass: String = "",
    val live: Boolean = false,
    val hasStream: Boolean = false,
    val name: String = "",
    val league: JogosLeague? = null,
    val home: JogosTeam? = null,
    val away: JogosTeam? = null,
    val homeScore: Int? = null,
    val awayScore: Int? = null
)

data class JogosStream(
    val streamId: Long = 0,
    val matchId: Long = 0,
    val sportType: Int = 1,
    val name: String = "",
    val status: Int = 0,
    val siteType: Int = 0
)

data class JogosListResponse(
    val matches: List<JogosMatch> = emptyList()
)

data class JogosPlayer(
    val id: Long = 0,
    val name: String = "",
    val logo: String = ""
)

data class JogosEvent(
    val matchId: Long = 0,
    val teamId: Long = 0,
    val type: Int = 0,
    val typeLabel: String = "",
    val minute: String = "",
    val score: String = "",
    val description: String = "",
    val teamSide: Int = 0,
    val playerRole: String = "",
    val player: JogosPlayer? = null
)

data class JogosStat(
    val statType: Int = 0,
    val label: String = "",
    val statRange: Int = 0,
    val home: Int = 0,
    val away: Int = 0,
    val homeTotal: Int = 0,
    val awayTotal: Int = 0
)

data class JogosTrendPoint(
    val minute: String = "",
    val value: Float = 0f
)

data class JogosTrendEvent(
    val minute: String = "",
    val type: Int = 0,
    val typeLabel: String = "",
    val teamSide: Int = 0,
    val main: Boolean = false
)

data class JogosTrend(
    val periods: List<List<JogosTrendPoint>> = emptyList(),
    val events: List<JogosTrendEvent> = emptyList()
)

data class JogosLineupItem(
    val player: JogosPlayer? = null,
    val position: Int = 0,
    val positionLabel: String = "",
    val positionOrder: Int = 0,
    val appearance: Int = 0,
    val number: String = ""
)

data class JogosLineups(
    val home: List<JogosLineupItem> = emptyList(),
    val away: List<JogosLineupItem> = emptyList()
)

data class JogosAnalysis(
    val h2h: List<JogosMatch> = emptyList(),
    val homeLatest: List<JogosMatch> = emptyList(),
    val awayLatest: List<JogosMatch> = emptyList(),
    val homeNext: List<JogosMatch> = emptyList(),
    val awayNext: List<JogosMatch> = emptyList()
)

data class JogosDetail(
    val match: JogosMatch = JogosMatch(),
    val streams: List<JogosStream> = emptyList(),
    val event: List<JogosEvent> = emptyList(),
    val stats: List<JogosStat> = emptyList(),
    val trend: JogosTrend = JogosTrend(),
    val lineups: JogosLineups = JogosLineups(),
    val analysis: JogosAnalysis = JogosAnalysis()
)

data class JogosStreamInfo(
    val url: String = "",
    val backupDomains: List<String> = emptyList(),
    val pageUrl: String = "",
    val headers: Map<String, String> = emptyMap()
)

private object JogosClient {
    private const val BASE = "https://xcreen-flix-api.vercel.app/api/jogos"
    private val http = OkHttpClient.Builder().build()
    private val gson = Gson()

    private suspend fun getJson(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}: ${body.take(120)}")
            body
        }
    }

    suspend fun list(sportType: Int): JogosListResponse =
        gson.fromJson(getJson("$BASE?sportType=$sportType"), JogosListResponse::class.java)

    suspend fun detail(sportType: Int, matchId: Long): JogosDetail =
        gson.fromJson(
            getJson("$BASE?action=detail&sportType=$sportType&matchId=$matchId"),
            JogosDetail::class.java
        )

    suspend fun stream(sportType: Int, matchId: Long, streamId: Long, siteType: Int): JogosStreamInfo =
        gson.fromJson(
            getJson("$BASE?action=stream&sportType=$sportType&matchId=$matchId&streamId=$streamId&siteType=$siteType"),
            JogosStreamInfo::class.java
        )
}

private fun JogosMatch.dateLabel(): String {
    if (date <= 0) return ""
    return SimpleDateFormat("dd/MM HH:mm", Locale("pt", "PT")).format(Date(date))
}

@Composable
fun JogosRoute(onBack: () -> Unit) {
    var matches by remember { mutableStateOf<List<JogosMatch>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var selectedMatch by remember { mutableStateOf<JogosMatch?>(null) }
    var detail by remember { mutableStateOf<JogosDetail?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var streamLoading by remember { mutableStateOf(false) }
    var streamError by remember { mutableStateOf<String?>(null) }
    var activeStream by remember { mutableStateOf<JogosStreamInfo?>(null) }
    var activeTitle by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        loading = true
        error = null
        runCatching { JogosClient.list(1) }
            .onSuccess { matches = it.matches }
            .onFailure { error = it.message ?: "Falha ao carregar jogos" }
        loading = false
    }

    fun openMatch(match: JogosMatch) {
        selectedMatch = match
        detail = null
        detailError = null
        streamError = null
        detailLoading = true
        scope.launch {
            runCatching { JogosClient.detail(match.sportType, match.id) }
                .onSuccess { detail = it }
                .onFailure { detailError = it.message ?: "Falha ao carregar detalhes" }
            detailLoading = false
        }
    }

    fun playStream(stream: JogosStream, label: String) {
        streamError = null
        streamLoading = true
        scope.launch {
            runCatching {
                JogosClient.stream(stream.sportType, stream.matchId, stream.streamId, stream.siteType)
            }.onSuccess {
                activeTitle = label
                activeStream = it
            }.onFailure {
                streamError = it.message ?: "Stream indisponível"
            }
            streamLoading = false
        }
    }

    BackHandler {
        when {
            activeStream != null -> activeStream = null
            detail != null || detailLoading -> {
                selectedMatch = null
                detail = null
                detailLoading = false
                detailError = null
            }
            else -> onBack()
        }
    }

    val streamInfo = activeStream
    if (streamInfo != null) {
        JogosPlayerScreen(
            title = activeTitle,
            stream = streamInfo,
            onClose = { activeStream = null }
        )
        return
    }

    val currentDetail = detail
    val match = selectedMatch
    if (match != null) {
        JogosDetailScreen(
            match = currentDetail?.match ?: match,
            detail = currentDetail,
            loading = detailLoading,
            error = detailError,
            streamLoading = streamLoading,
            streamError = streamError,
            onBack = {
                selectedMatch = null
                detail = null
                detailError = null
                streamError = null
            },
            onPlay = { stream -> playStream(stream, match.name) }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
            }
            Text("Jogos", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { reload++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Atualizar", tint = Color.White)
            }
        }
        when {
            loading && matches.isEmpty() -> JogosLoading()
            error != null -> JogosError(error!!) { reload++ }
            matches.isEmpty() -> Text(
                "Sem jogos disponíveis.",
                color = Color(0xFFA1A1AA),
                modifier = Modifier.padding(20.dp)
            )
            else -> LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val live = matches.filter { it.live }
                val rest = matches.filterNot { it.live }
                if (live.isNotEmpty()) {
                    item { JogosSectionTitle("AO VIVO") }
                    items(live, key = { "live-${it.id}" }) { JogosMatchCard(it) { openMatch(it) } }
                }
                if (rest.isNotEmpty()) {
                    item { JogosSectionTitle("JOGOS") }
                    items(rest, key = { "all-${it.id}" }) { JogosMatchCard(it) { openMatch(it) } }
                }
            }
        }
    }
}

@Composable
private fun JogosLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color(0xFF22C55E))
    }
}

@Composable
private fun JogosError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = Color(0xFFA1A1AA))
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
        ) {
            Text("Tentar novamente", color = Color.Black)
        }
    }
}

@Composable
private fun JogosSectionTitle(title: String) {
    Text(
        title,
        color = Color(0xFF9CA3AF),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun JogosTeamLogo(url: String, size: Int = 26) {
    if (url.startsWith("http")) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.size(size.dp)
        )
    } else {
        Box(
            Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF27272A))
        )
    }
}

@Composable
private fun JogosMatchCard(match: JogosMatch, onClick: () -> Unit) {
    val accent = if (match.live) Color(0xFF22C55E) else Color(0xFF3F3F46)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF18181B))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                match.league?.name ?: "Liga",
                color = Color(0xFFA1A1AA),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (match.live) "AO VIVO" else (match.dateLabel().ifBlank { match.statusLabel }),
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            JogosTeamLogo(match.home?.logo.orEmpty())
            Spacer(Modifier.width(8.dp))
            Text(
                match.home?.name ?: "Time 1",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val hs = match.homeScore
            val asScore = match.awayScore
            Text(
                if (hs != null || asScore != null) "${hs ?: 0} - ${asScore ?: 0}" else match.dateLabel().ifBlank { "-" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                match.away?.name ?: "Time 2",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            JogosTeamLogo(match.away?.logo.orEmpty())
        }
        if (match.hasStream) {
            Spacer(Modifier.height(6.dp))
            Text("Transmissão disponível", color = Color(0xFF22C55E), fontSize = 11.sp)
        }
    }
}

@Composable
private fun JogosDetailScreen(
    match: JogosMatch,
    detail: JogosDetail?,
    loading: Boolean,
    error: String?,
    streamLoading: Boolean,
    streamError: String?,
    onBack: () -> Unit,
    onPlay: (JogosStream) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Resumo", "Estatísticas", "Eventos", "Lineups", "H2H")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
            }
            Text(
                match.league?.name ?: "Detalhes",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    JogosTeamLogo(match.home?.logo.orEmpty(), 52)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        match.home?.name ?: "Time 1",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val hs = match.homeScore
                    val asScore = match.awayScore
                    Text(
                        if (hs != null || asScore != null) "${hs ?: 0} - ${asScore ?: 0}" else "vs",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    )
                    Text(
                        if (match.live) "AO VIVO" else (match.statusLabel.ifBlank { match.dateLabel() }),
                        color = if (match.live) Color(0xFF22C55E) else Color(0xFFA1A1AA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(match.dateLabel(), color = Color(0xFF71717A), fontSize = 10.sp)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    JogosTeamLogo(match.away?.logo.orEmpty(), 52)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        match.away?.name ?: "Time 2",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tabs.forEachIndexed { index, title ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { tab = index }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        title,
                        color = if (tab == index) Color.White else Color(0xFF71717A),
                        fontSize = 11.sp,
                        fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .height(2.dp)
                            .fillMaxWidth(if (tab == index) 0.75f else 0f)
                            .background(Color(0xFF22C55E), RoundedCornerShape(2.dp))
                    )
                }
            }
        }
        if (loading) {
            JogosLoading()
        } else if (error != null) {
            JogosError(error, onRetry = {})
        } else if (detail != null) {
            if (streamError != null) {
                Text(
                    "Stream: $streamError",
                    color = Color(0xFFF87171),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            if (streamLoading) {
                Text(
                    "A preparar transmissão...",
                    color = Color(0xFF22C55E),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            when (tab) {
                0 -> JogosOverviewTab(detail, onPlay)
                1 -> JogosStatsTab(detail, match)
                2 -> JogosEventsTab(detail)
                3 -> JogosLineupsTab(detail, match)
                else -> JogosH2hTab(detail, match)
            }
        }
    }
}

@Composable
private fun JogosOverviewTab(detail: JogosDetail, onPlay: (JogosStream) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (detail.streams.isNotEmpty()) {
            item { JogosSectionTitle("TRANSMISSÕES") }
            items(detail.streams, key = { it.streamId }) { stream ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF18181B))
                        .clickable { onPlay(stream) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF22C55E))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stream.name.ifBlank { "Stream ${stream.streamId}" },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Stream ${stream.streamId}",
                            color = Color(0xFF71717A),
                            fontSize = 11.sp
                        )
                    }
                    Text("Ver", color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                }
            }
        } else {
            item {
                Text(
                    "Sem transmissão disponível para este jogo.",
                    color = Color(0xFFA1A1AA),
                    fontSize = 13.sp
                )
            }
        }
        if (detail.event.isNotEmpty()) {
            item { JogosSectionTitle("ÚLTIMOS EVENTOS") }
            items(detail.event.takeLast(6).reversed()) { event ->
                JogosEventRow(event)
            }
        }
        if (detail.stats.isNotEmpty()) {
            item { JogosSectionTitle("ESTATÍSTICAS") }
            items(detail.stats.take(6), key = { "ov-${it.statRange}-${it.statType}" }) { stat ->
                JogosStatRow(stat, detail.match)
            }
        }
    }
}

@Composable
private fun JogosEventRow(event: JogosEvent) {
    val player = event.player?.name.orEmpty()
    val line = listOf(event.typeLabel, player, event.description).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18181B))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            event.minute.ifBlank { "--" },
            color = Color(0xFF22C55E),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.width(36.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(line.ifBlank { "Evento" }, color = Color.White, fontSize = 13.sp)
            if (event.score.isNotBlank()) {
                Text(event.score, color = Color(0xFFA1A1AA), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun JogosStatRow(stat: JogosStat, match: JogosMatch) {
    val total = (stat.home + stat.away).coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18181B))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${stat.home}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                stat.label,
                color = Color(0xFFA1A1AA),
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text("${stat.away}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().height(5.dp)) {
            Box(
                Modifier
                    .weight(stat.home.toFloat().coerceAtLeast(0.5f))
                    .fillMaxSize()
                    .background(Color(0xFF22C55E), RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
            )
            Box(
                Modifier
                    .weight(stat.away.toFloat().coerceAtLeast(0.5f))
                    .fillMaxSize()
                    .background(Color(0xFF3F3F46), RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
            )
        }
    }
}

@Composable
private fun JogosStatsTab(detail: JogosDetail, match: JogosMatch) {
    if (detail.stats.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sem estatísticas disponíveis.", color = Color(0xFFA1A1AA))
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth()) {
                Text(match.home?.name ?: "Casa", color = Color(0xFF22C55E), fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text(match.away?.name ?: "Fora", color = Color(0xFFA1A1AA), fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
        items(detail.stats, key = { "${it.statRange}-${it.statType}" }) { stat ->
            JogosStatRow(stat, match)
        }
    }
}

@Composable
private fun JogosEventsTab(detail: JogosDetail) {
    if (detail.event.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sem eventos disponíveis.", color = Color(0xFFA1A1AA))
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(detail.event) { event ->
            JogosEventRow(event)
        }
    }
}

@Composable
private fun JogosLineupsTab(detail: JogosDetail, match: JogosMatch) {
    val home = detail.lineups.home.sortedWith(compareBy({ it.appearance }, { it.positionOrder }))
    val away = detail.lineups.away.sortedWith(compareBy({ it.appearance }, { it.positionOrder }))
    if (home.isEmpty() && away.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sem lineups disponíveis.", color = Color(0xFFA1A1AA))
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item { JogosSectionTitle(match.home?.name ?: "Casa") }
        items(home, key = { "h-${it.player?.id}-${it.number}" }) { item -> JogosLineupRow(item) }
        item { JogosSectionTitle(match.away?.name ?: "Fora") }
        items(away, key = { "a-${it.player?.id}-${it.number}" }) { item -> JogosLineupRow(item) }
    }
}

@Composable
private fun JogosLineupRow(item: JogosLineupItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF18181B))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            item.number.ifBlank { "-" },
            color = Color(0xFF22C55E),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.width(28.dp)
        )
        Text(
            item.player?.name ?: "Jogador",
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            item.positionLabel,
            color = Color(0xFFA1A1AA),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun JogosH2hTab(detail: JogosDetail, match: JogosMatch) {
    val analysis = detail.analysis
    val sections = listOf(
        "Confrontos diretos" to analysis.h2h,
        "Últimos jogos de ${match.home?.name ?: "casa"}" to analysis.homeLatest.take(8),
        "Últimos jogos de ${match.away?.name ?: "fora"}" to analysis.awayLatest.take(8),
        "Próximos jogos" to (analysis.homeNext + analysis.awayNext).take(8)
    ).filter { it.second.isNotEmpty() }
    if (sections.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sem histórico disponível.", color = Color(0xFFA1A1AA))
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sections.forEach { (title, list) ->
            item(key = "title-$title") { JogosSectionTitle(title) }
            items(list, key = { "h2h-$title-${it.id}" }) { item -> JogosHistoryRow(item) }
        }
    }
}

@Composable
private fun JogosHistoryRow(match: JogosMatch) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18181B))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                match.name.ifBlank { "${match.home?.name.orEmpty()} vs ${match.away?.name.orEmpty()}" },
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(match.dateLabel(), color = Color(0xFF71717A), fontSize = 10.sp)
        }
        val hs = match.homeScore
        val asScore = match.awayScore
        Text(
            if (hs != null || asScore != null) "${hs ?: 0} - ${asScore ?: 0}" else "-",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}

@Composable
private fun JogosPlayerScreen(title: String, stream: JogosStreamInfo, onClose: () -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }
    LaunchedEffect(stream.url) {
        val headers = stream.headers.toMutableMap()
        if (stream.pageUrl.isNotBlank() && headers.keys.none { it.equals("Referer", true) }) {
            headers["Referer"] = stream.pageUrl
        }
        val factory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(headers)
            .setAllowCrossProtocolRedirects(true)
        val mediaItem = MediaItem.fromUri(stream.url)
        val source = if (stream.url.contains(".m3u8", true)) {
            HlsMediaSource.Factory(factory).createMediaSource(mediaItem)
        } else {
            ProgressiveMediaSource.Factory(factory).createMediaSource(mediaItem)
        }
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = exoPlayer
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Fechar", tint = Color.White)
            }
            Text(
                title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
