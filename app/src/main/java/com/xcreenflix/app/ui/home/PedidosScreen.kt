package com.xcreenflix.app.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.Crossfade
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.xcreenflix.app.data.CastMember
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.PedidoAvailabilityDto
import com.xcreenflix.app.data.PedidoHistoryDto
import com.xcreenflix.app.data.PedidoMessage
import com.xcreenflix.app.data.PedidoThread
import com.xcreenflix.app.data.PedidosRepository
import com.xcreenflix.app.data.PedidosStore
import com.xcreenflix.app.ui.theme.XfMuted
import com.xcreenflix.app.ui.theme.XfRed
import com.xcreenflix.app.ui.theme.XfSurface
import com.xcreenflix.app.ui.theme.XfSurfaceElevated
import com.xcreenflix.app.ui.theme.XfText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

private val PedidosBg = Color.Black
private val PedidosAccent = Color.White
private val PedidosInputBg = Color(0xFF0B0B0D)
private val PedidosUserBubble = Color(0xFF1C1C20)
private val PedidosSheetBg = Color.Black
private val PedidosCardBg = Color(0xFF0B0B0D)
private val PedidosGreen = Color(0xFF63D68D)

@Composable
fun PedidosRoute(
    onBack: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var threads by remember { mutableStateOf(PedidosStore.load(context)) }
    var activeId by rememberSaveable { mutableStateOf(threads.firstOrNull()?.id) }
    var input by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var loadingMoreId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val repository = remember { HomeRepository() }
    var selectedPerson by remember { mutableStateOf<CastMember?>(null) }
    var personItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var personLoading by remember { mutableStateOf(false) }
    var personError by remember { mutableStateOf(false) }
    var personRetry by remember { mutableIntStateOf(0) }
    var personPhoto by remember { mutableStateOf<String?>(null) }
    var personDisplayName by remember { mutableStateOf<String?>(null) }
    var selectedMedia by remember { mutableStateOf<MediaItem?>(null) }

    val activeThread = threads.firstOrNull { it.id == activeId }
    val messages = activeThread?.messages.orEmpty()
    val listState = rememberLazyListState()

    BackHandler(enabled = !showHistory && !showClearConfirm && selectedPerson == null && selectedMedia == null) { onBack() }
    BackHandler(enabled = selectedPerson != null) { selectedPerson = null }
    BackHandler(enabled = selectedMedia != null) { selectedMedia = null }

    LaunchedEffect(selectedPerson, personRetry) {
        val person = selectedPerson ?: return@LaunchedEffect
        personLoading = true
        personError = false
        personItems = emptyList()
        personDisplayName = person.name
        personPhoto = person.profilePath
        try {
            val credits = repository.loadPersonCredits(person)
            personItems = credits.items
            personDisplayName = credits.name ?: person.name
            personPhoto = credits.photo ?: person.profilePath
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            personError = true
        } finally {
            personLoading = false
        }
    }

    val extraCount = (if (sending) 1 else 0) + (if (error != null) 1 else 0)
    LaunchedEffect(activeId, messages.size, sending, error) {
        if (messages.isNotEmpty() || extraCount > 0) {
            val target = messages.size + extraCount - 1
            if (target >= 0) listState.animateScrollToItem(target)
        }
    }

    fun persist() {
        PedidosStore.save(context, threads)
    }

    fun launchRequest(threadId: String, userText: String, history: List<PedidoMessage>) {
        if (sending) return
        error = null
        sending = true
        scope.launch {
            try {
                val response = PedidosRepository.ask(
                    message = userText,
                    history = history.takeLast(8).map { PedidoHistoryDto(it.role, historyLine(it)) },
                    limit = 6
                )
                val reply = response.reply?.trim().orEmpty().ifBlank {
                    "Não consegui gerar uma resposta agora. Tenta novamente."
                }
                val items = response.items.mapNotNull { it.toMediaItem() }
                val people = response.people.mapNotNull { it.toCastMember() }
                val assistant = PedidoMessage(
                    role = "assistant",
                    content = reply,
                    items = items,
                    people = people,
                    hasMore = response.hasMore
                )
                val current = threads.firstOrNull { it.id == threadId } ?: return@launch
                val updated = current.copy(
                    messages = current.messages + assistant,
                    updatedAt = assistant.createdAt
                )
                threads = listOf(updated) + threads.filterNot { it.id == threadId }
                persist()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeId == threadId) error = friendlyPedidoError(e)
            } finally {
                sending = false
            }
        }
    }

    fun loadMore(messageId: String) {
        if (sending || loadingMoreId != null) return
        val thread = activeThread ?: return
        val messageIndex = thread.messages.indexOfFirst { it.id == messageId }
        if (messageIndex <= 0) return
        val message = thread.messages.getOrNull(messageIndex) ?: return
        if (message.items.isEmpty() || !message.hasMore) return
        val userIndex = (messageIndex - 1 downTo 0).firstOrNull { thread.messages[it].role == "user" } ?: return
        val userText = thread.messages[userIndex].content
        if (userText.isBlank()) return
        val history = thread.messages.take(userIndex)
        val threadId = thread.id
        loadingMoreId = messageId
        error = null
        scope.launch {
            try {
                val response = PedidosRepository.ask(
                    message = userText,
                    history = history.takeLast(8).map { PedidoHistoryDto(it.role, historyLine(it)) },
                    limit = 6,
                    offset = message.items.size,
                    skipReply = true
                )
                val incoming = response.items.mapNotNull { it.toMediaItem() }
                val currentThread = threads.firstOrNull { it.id == threadId } ?: return@launch
                val currentMessage = currentThread.messages.firstOrNull { it.id == messageId } ?: return@launch
                val existing = currentMessage.items.map { "${it.id}-${it.tmdbId ?: it.title}" }.toSet()
                val added = incoming.filter { "${it.id}-${it.tmdbId ?: it.title}" !in existing }
                val merged = currentMessage.items + added
                val updatedMessages = currentThread.messages.map { entry ->
                    if (entry.id == messageId) {
                        entry.copy(items = merged, hasMore = response.hasMore && added.isNotEmpty())
                    } else {
                        entry
                    }
                }
                threads = threads.map { item ->
                    if (item.id == threadId) {
                        item.copy(messages = updatedMessages, updatedAt = System.currentTimeMillis())
                    } else {
                        item
                    }
                }
                persist()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeId == threadId) error = friendlyPedidoError(e)
            } finally {
                loadingMoreId = null
            }
        }
    }

    fun submit(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || sending) return
        error = null
        val now = System.currentTimeMillis()
        val existing = threads.firstOrNull { it.id == activeId }
        val threadId = existing?.id ?: UUID.randomUUID().toString()
        val base = existing ?: PedidoThread(
            id = threadId,
            title = PedidosStore.titleFrom(text),
            createdAt = now,
            updatedAt = now
        )
        val history = base.messages
        val userMessage = PedidoMessage(role = "user", content = text, createdAt = now)
        val updated = base.copy(
            title = if (base.messages.isEmpty()) PedidosStore.titleFrom(text) else base.title,
            updatedAt = now,
            messages = base.messages + userMessage
        )
        threads = listOf(updated) + threads.filterNot { it.id == threadId }
        activeId = threadId
        input = ""
        persist()
        launchRequest(threadId, text, history)
    }

    fun retryLast() {
        val thread = activeThread ?: return
        val index = thread.messages.indexOfLast { it.role == "user" }
        if (index < 0 || sending) return
        launchRequest(thread.id, thread.messages[index].content, thread.messages.take(index))
    }

    fun deleteThread(id: String) {
        if (sending) return
        threads = threads.filterNot { it.id == id }
        if (activeId == id) activeId = threads.firstOrNull()?.id
        error = null
        persist()
    }

    fun newChat() {
        if (sending) return
        activeId = null
        error = null
        input = ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PedidosBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Box(modifier = appear()) {
                PedidosTopBar(
                    canStartNew = !sending,
                    onBack = onBack,
                    onHistory = { showHistory = true },
                    onNewChat = { newChat() }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Crossfade(
                    targetState = messages.isEmpty() && !sending && error == null,
                    animationSpec = tween(320),
                    label = "pedidos-content"
                ) { showEmpty ->
                if (showEmpty) {
                    EmptyPedidos(
                        modifier = Modifier.fillMaxSize(),
                        onSuggestion = { suggestion -> submit(suggestion) }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            Box(modifier = appear()) {
                                if (message.role == "user") {
                                    UserBubble(message)
                                } else {
                                    AssistantBubble(
                                        message = message,
                                        onItemClick = { selectedMedia = it },
                                        onPersonClick = { selectedPerson = it },
                                        onLoadMore = { loadMore(it.id) },
                                        loadingMore = loadingMoreId == message.id
                                    )
                                }
                            }
                        }
                        if (sending) {
                            item(key = "typing") { Box(modifier = appear()) { TypingBubble() } }
                        }
                        if (error != null) {
                            item(key = "error") {
                                Box(modifier = appear()) {
                                PedidoErrorBubble(
                                    message = error.orEmpty(),
                                    canRetry = messages.lastOrNull()?.role == "user",
                                    onRetry = { retryLast() },
                                    onDismiss = { error = null }
                                )
                                }
                            }
                        }
                    }
                }
                }
            }

            Box(modifier = appear(150)) {
                PedidosInputBar(
                    value = input,
                    onValueChange = { if (it.length <= 700) input = it },
                    sending = sending,
                    onSend = { submit(input) }
                )
            }
        }

        selectedPerson?.let { person ->
            Box(
                modifier = appear()
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                PersonCreditsOverlay(
                    person = person,
                    displayName = personDisplayName ?: person.name,
                    photoUrl = personPhoto ?: person.profilePath,
                    items = personItems,
                    loading = personLoading,
                    error = personError,
                    onRetry = { personRetry += 1 },
                    onClose = { selectedPerson = null },
                    onItemClick = { media ->
                        selectedPerson = null
                        selectedMedia = media
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        selectedMedia?.let { media ->
            PedidoDetailSheet(
                media = media,
                onDismiss = { selectedMedia = null },
                onOpenDetails = { item ->
                    selectedMedia = null
                    onItemClick(item)
                },
                onCastClick = { person ->
                    selectedMedia = null
                    selectedPerson = person
                }
            )
        }
    }

    if (showHistory) {
        HistorySheet(
            threads = threads,
            activeId = activeId,
            onDismiss = { showHistory = false },
            onSelect = { id ->
                activeId = id
                error = null
                showHistory = false
            },
            onDelete = { id -> deleteThread(id) },
            onClearAll = {
                showHistory = false
                showClearConfirm = true
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color.Black,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp)),
            title = {
                Text(
                    text = "Limpar todas as conversas?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                    color = XfText
                )
            },
            text = {
                Text(
                    text = "O histórico de pedidos será apagado deste dispositivo e não pode ser recuperado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = XfMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        threads = emptyList()
                        activeId = null
                        error = null
                        input = ""
                        PedidosStore.clear(context)
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = XfRed)
                ) {
                    Text("Limpar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = XfMuted)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun PedidosTopBar(
    canStartNew: Boolean,
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onNewChat: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PedidosIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = "Voltar",
            onClick = onBack
        )
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Pedidos",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = XfText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PedidosAccent)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Assistente de filmes e séries",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = XfMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        PedidosIconButton(
            icon = Icons.Rounded.History,
            description = "Histórico de conversas",
            onClick = onHistory
        )
        Spacer(Modifier.width(2.dp))
        PedidosIconButton(
            icon = Icons.Rounded.Add,
            description = "Novo pedido",
            onClick = { if (canStartNew) onNewChat() },
            highlighted = canStartNew
        )
    }
}

@Composable
private fun PedidosIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    highlighted: Boolean = false
) {
    val shape = CircleShape
    Box(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .size(42.dp)
            .clip(shape)
            .background(if (highlighted) Color.White.copy(alpha = 0.08f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = XfText,
            modifier = Modifier.size(23.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyPedidos(
    modifier: Modifier = Modifier,
    onSuggestion: (String) -> Unit
) {
    val suggestions = listOf(
        "Recomenda-me bons filmes",
        "Quero uma série de comédia",
        "Filmes de ação para hoje",
        "Fala-me sobre Interestelar"
    )
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse-scale"
    )
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = appear(0)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            PedidosAccent.copy(alpha = 0.26f),
                            PedidosAccent.copy(alpha = 0.08f)
                        )
                    )
                )
                .border(1.dp, PedidosAccent.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = PedidosAccent,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Em que posso ajudar?",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 29.sp
            ),
            color = XfText,
            textAlign = TextAlign.Center,
            modifier = appear(120)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Pede recomendações, tira dúvidas sobre filmes e séries ou descreve o que te apetece ver.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
            color = XfMuted,
            textAlign = TextAlign.Center,
            modifier = appear(220).widthIn(max = 310.dp)
        )
        Spacer(Modifier.height(24.dp))
        FlowRow(
            modifier = appear(320).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                val shape = RoundedCornerShape(15.dp)
                Box(
                    modifier = Modifier
                        .bounceClick { onSuggestion(suggestion) }
                        .clip(shape)
                        .background(Color(0xFF0E0E10))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        ),
                        color = XfText.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun UserBubble(message: PedidoMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(TailBubbleShape())
                .background(PedidosUserBubble)
                // o fim leva a folga da ponta do balão (8 dp)
                .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                ),
                color = XfText
            )
        }
    }
}

/** Balão com cantos arredondados e a "ponta" no canto superior direito. */
private class TailBubbleShape(
    private val radius: Dp = 14.dp,
    private val tail: Dp = 8.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { radius.toPx() }
        val t = with(density) { tail.toPx() }
        val w = size.width
        val h = size.height
        val body = w - t
        val path = Path().apply {
            moveTo(r, 0f)
            lineTo(w, 0f)                                  // aresta de cima até a ponta
            quadraticBezierTo(body, 0f, body, t * 1.4f)    // curva da ponta para a lateral
            lineTo(body, h - r)
            arcTo(Rect(body - 2 * r, h - 2 * r, body, h), 0f, 90f, false)
            lineTo(r, h)
            arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
            lineTo(0f, r)
            arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun AssistantBubble(
    message: PedidoMessage,
    onItemClick: (MediaItem) -> Unit,
    onPersonClick: (CastMember) -> Unit,
    onLoadMore: (PedidoMessage) -> Unit,
    loadingMore: Boolean
) {
    val people = message.people.orEmpty()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        AssistantAvatar()
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                color = XfText
            )
            if (people.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Autores e elenco",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = PedidosAccent
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(
                        items = people,
                        key = { "${it.id ?: it.name}-${it.character ?: ""}" }
                    ) { person ->
                        PedidoPersonCard(person = person, onClick = { onPersonClick(person) })
                    }
                }
            }
            if (message.items.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                if (message.hasMore || loadingMore) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (loadingMore) "A carregar..." else "Ver mais",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = if (loadingMore) XfMuted else PedidosAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !loadingMore) { onLoadMore(message) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(
                        items = message.items,
                        key = { "${it.id}-${it.tmdbId ?: it.title}" }
                    ) { item ->
                        PosterCard(item = item, onClick = { onItemClick(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PedidoPersonCard(
    person: CastMember,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .width(84.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PedidoPersonPhoto(
            person = person,
            modifier = Modifier.size(68.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = person.name,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = XfText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val role = person.character?.trim()?.takeIf { it.isNotBlank() }
        if (role != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                color = XfMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PedidoPersonPhoto(
    person: CastMember,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(XfSurface)
            .border(1.dp, PedidosAccent.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        val url = person.profilePath?.takeIf { it.isNotBlank() }
        if (url == null) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = XfMuted,
                modifier = Modifier.size(28.dp)
            )
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = person.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(XfSurface)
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
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = XfMuted,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            )
        }
    }
}

private fun historyLine(message: PedidoMessage): String {
    val extras = buildList {
        if (message.items.isNotEmpty()) {
            add(
                "Títulos TMDB: " + message.items.joinToString(" | ") { item ->
                    item.title + (item.year?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "")
                }
            )
        }
        val people = message.people.orEmpty()
        if (people.isNotEmpty()) {
            add("Pessoas: " + people.joinToString(" | ") { it.name })
        }
    }
    if (extras.isEmpty()) return message.content
    return message.content + "\n\n[" + extras.joinToString("; ") + "]"
}

@Composable
private fun AssistantAvatar() {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFCFCFD4))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TypingBubble() {
    val transition = rememberInfiniteTransition(label = "pedidos-typing")
    val alpha1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 0), RepeatMode.Reverse),
        label = "dot-1"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 160), RepeatMode.Reverse),
        label = "dot-2"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 320), RepeatMode.Reverse),
        label = "dot-3"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        AssistantAvatar()
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E0E10))
                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(alpha1, alpha2, alpha3).forEach { alphaValue ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PedidosAccent.copy(alpha = alphaValue))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PedidoDetailSheet(
    media: MediaItem,
    onDismiss: () -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onCastClick: (CastMember) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val repository = remember { HomeRepository() }
    var detailed by remember(media) { mutableStateOf(media) }
    var cast by remember(media) { mutableStateOf<List<CastMember>>(emptyList()) }
    var loadingCast by remember(media) { mutableStateOf(true) }
    var availability by remember(media) { mutableStateOf<PedidoAvailabilityDto?>(null) }
    var availabilityLoading by remember(media) { mutableStateOf(true) }
    var availabilityFailed by remember(media) { mutableStateOf(false) }

    LaunchedEffect(media.id, media.tmdbId, media.title) {
        loadingCast = true
        try {
            val result = repository.loadPedidoDetails(media)
            detailed = result.item
            cast = result.cast
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            loadingCast = false
        }
    }

    LaunchedEffect(media.id, media.tmdbId, media.title, media.kind, media.year) {
        availabilityLoading = true
        availabilityFailed = false
        try {
            availability = PedidosRepository.availability(media)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            availabilityFailed = true
        } finally {
            availabilityLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Black,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 4.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item(key = "detail-header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(detailed.backdropHighUrl ?: detailed.posterUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = detailed.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0C)))
                        },
                        error = {
                            Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0C)))
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.35f),
                                    0.45f to Color.Black.copy(alpha = 0.10f),
                                    1.0f to Color.Black
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 14.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF0B1B12))
                                .border(1.dp, PedidosGreen.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = detailed.kind.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = PedidosGreen
                            )
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(
                            text = detailed.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item(key = "detail-meta") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(top = 14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        detailed.year?.takeIf { it.isNotBlank() }?.let { year ->
                            PedidoMetaPill(text = year)
                        }
                        if (detailed.rating > 0.0) {
                            PedidoMetaPill(
                                text = detailed.ratingLabel,
                                icon = Icons.Rounded.Star,
                                tint = Color.White
                            )
                        }
                        PedidoAvailabilityPill(
                            loading = availabilityLoading,
                            available = availability?.available == true,
                            failed = availabilityFailed
                        )
                    }
                }
            }

            item(key = "detail-synopsis") {
                PedidoSynopsisCard(
                    text = detailed.overview.ifBlank { "Sinopse não disponível." },
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .padding(top = 14.dp)
                )
            }

            if (loadingCast || cast.isNotEmpty()) {
                item(key = "detail-cast") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                    ) {
                        Text(
                            text = "ELENCO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White.copy(alpha = 0.64f),
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        if (loadingCast && cast.isEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(5) {
                                    Column(
                                        modifier = Modifier.width(72.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF141416))
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(width = 56.dp, height = 8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFF141416))
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(
                                    items = cast,
                                    key = { "${it.id ?: it.name}-${it.character ?: ""}" }
                                ) { member ->
                                    PedidoCastCard(
                                        person = member,
                                        onClick = { onCastClick(member) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!availabilityLoading && !availabilityFailed && availability?.available == true) {
                item(key = "detail-action") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(top = 20.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PedidosCardBg)
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp))
                            .bounceClick { onOpenDetails(detailed) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Abrir informações",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                ),
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PedidoSynopsisCard(
    text: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    var full by rememberSaveable(text) { mutableStateOf(false) }
    var cut by remember(text) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PedidosCardBg)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .animateContentSize()
            .padding(16.dp)
    ) {
        Text(
            text = "SINOPSE",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 1.2.sp
            ),
            color = Color.White.copy(alpha = 0.64f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
            color = Color.White.copy(alpha = 0.86f),
            maxLines = if (full) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!full) cut = it.hasVisualOverflow }
        )
        if (cut || full) {
            Text(
                text = if (full) "Ver menos" else "Ver mais",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = PedidosAccent,
                modifier = Modifier
                    .clickable { full = !full }
                    .padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun PedidoMetaPill(
    text: String,
    icon: ImageVector? = null,
    tint: Color = Color.White
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(PedidosCardBg)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = Color.White
        )
    }
}

@Composable
private fun PedidoAvailabilityPill(
    loading: Boolean,
    available: Boolean,
    failed: Boolean
) {
    val color = when {
        loading || failed -> Color.White.copy(alpha = 0.68f)
        available -> PedidosGreen
        else -> Color(0xFFD0D4DC)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(PedidosCardBg)
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.5.dp,
                color = Color.White.copy(alpha = 0.68f)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                loading -> "A verificar"
                failed -> "Sem confirmação"
                available -> "Disponível"
                else -> "Indisponível"
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = color
        )
    }
}

@Composable
private fun PedidoCastCard(
    person: CastMember,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .width(84.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PedidoPersonPhoto(
            person = person,
            modifier = Modifier.size(68.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = person.name,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = XfText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val role = person.character?.trim()?.takeIf { it.isNotBlank() }
        if (role != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                color = XfMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PedidoErrorBubble(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(XfRed.copy(alpha = 0.15f))
                .border(1.dp, XfRed.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = XfRed,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E0A0A))
                .border(1.dp, XfRed.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                color = XfText.copy(alpha = 0.9f)
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canRetry) {
                    Row(
                        modifier = Modifier
                            .bounceClick(onClick = onRetry)
                            .clip(RoundedCornerShape(9.dp))
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = PedidosAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Tentar novamente",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PedidosAccent
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                }
                Text(
                    text = "Dispensar",
                    style = MaterialTheme.typography.labelMedium,
                    color = XfMuted,
                    modifier = Modifier
                        .bounceClick(onClick = onDismiss)
                        .clip(RoundedCornerShape(9.dp))
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PedidosInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    sending: Boolean,
    onSend: () -> Unit
) {
    val enabled = value.isNotBlank() && !sending
    val borderColor by animateColorAsState(
        targetValue = if (enabled || sending) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(250),
        label = "input-border"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, PedidosBg.copy(alpha = 0.92f), PedidosBg)
                )
            )
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(PedidosInputBg)
                .border(
                    width = 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = XfText
                ),
                cursorBrush = SolidColor(PedidosAccent),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 10.dp, bottom = 10.dp, end = 8.dp),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Escreve teu pedido...",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                color = XfMuted.copy(alpha = 0.8f)
                            )
                        }
                        innerTextField()
                    }
                }
            )
            Box(
                modifier = Modifier
                    .bounceClick(enabled = enabled, onClick = onSend)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) {
                            Brush.linearGradient(colors = listOf(Color.White, Color(0xFFCFCFD4)))
                        } else {
                            Brush.linearGradient(colors = listOf(XfSurfaceElevated, XfSurfaceElevated))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        color = PedidosAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = "Enviar pedido",
                        tint = if (enabled) Color.Black else XfMuted.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Só filmes e séries · Histórico guardado neste dispositivo",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
            color = XfMuted.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistorySheet(
    threads: List<PedidoThread>,
    activeId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PedidosSheetBg,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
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
                        .padding(top = 10.dp, bottom = 4.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = PedidosAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Conversas",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    ),
                    color = XfText,
                    modifier = Modifier.weight(1f)
                )
                if (threads.isNotEmpty()) {
                    Text(
                        text = "Limpar tudo",
                        style = MaterialTheme.typography.labelMedium,
                        color = XfMuted,
                        modifier = Modifier
                            .bounceClick(onClick = onClearAll)
                            .clip(RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            if (threads.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF161618)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = XfMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Ainda não há conversas",
                        style = MaterialTheme.typography.titleMedium,
                        color = XfText
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Os teus pedidos aparecem aqui e ficam guardados apenas neste dispositivo.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = XfMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(threads, key = { it.id }) { thread ->
                        Box(modifier = appear(minOf(threads.indexOf(thread), 6) * 45)) {
                            ConversationRow(
                                thread = thread,
                                active = thread.id == activeId,
                                onClick = { onSelect(thread.id) },
                                onDelete = { onDelete(thread.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    thread: PedidoThread,
    active: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) Color(0xFF161618) else Color.Transparent)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(PedidosAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = null,
                tint = PedidosAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = thread.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = XfText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val last = thread.messages.lastOrNull()
            val preview = when {
                last == null -> "Sem mensagens"
                last.role == "user" -> "Tu: ${last.content}"
                else -> last.content
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = XfMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .bounceClick(onClick = onDelete)
                .size(38.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Apagar conversa",
                tint = XfMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun friendlyPedidoError(error: Exception): String = when (error) {
    is HttpException -> when (error.code()) {
        400 -> "O pedido está vazio ou inválido."
        429 -> "Demasiados pedidos. Aguarda alguns segundos e tenta novamente."
        502, 503, 504 -> "O assistente está ocupado neste momento. Tenta novamente."
        else -> "O assistente não conseguiu responder agora (${error.code()})."
    }
    is IOException -> "Sem ligação à internet. Verifica a ligação e tenta novamente."
    else -> error.message?.takeIf { it.isNotBlank() } ?: "Não foi possível enviar o pedido. Tenta novamente."
}

/** Clique com efeito "mola": o item encolhe ao tocar e volta ao soltar. Usar no INÍCIO da cadeia de modifiers. */
private fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "bounce"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/** Surge com fade + subida suave. Corre uma vez por item, mesmo ao rolar a lista. */
@Composable
private fun appear(delayMillis: Int = 0): Modifier {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            progress.animateTo(
                1f,
                tween(450, delayMillis = delayMillis, easing = FastOutSlowInEasing)
            )
            shown = true
        }
    }
    return Modifier.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
        val sc = 0.96f + 0.04f * progress.value
        scaleX = sc
        scaleY = sc
    }
}
