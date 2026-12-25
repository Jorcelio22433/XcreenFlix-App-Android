package com.xcreenflix.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

data class PedidoMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String = "user",
    val content: String = "",
    val items: List<MediaItem> = emptyList(),
    val people: List<CastMember>? = null,
    val hasMore: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class PedidoThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Novo pedido",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<PedidoMessage> = emptyList()
)

object PedidosStore {
    private const val PREFS = "xcreen_pedidos"
    private const val KEY = "threads"
    private const val MAX_THREADS = 30
    private const val MAX_MESSAGES = 80
    private val gson = Gson()
    private val type = object : TypeToken<List<PedidoThread>>() {}.type

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<PedidoThread> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyList()
        return runCatching { gson.fromJson<List<PedidoThread>>(raw, type) }
            .getOrNull()
            .orEmpty()
            .sortedByDescending { it.updatedAt }
    }

    fun save(context: Context, threads: List<PedidoThread>) {
        val trimmed = threads
            .sortedByDescending { it.updatedAt }
            .take(MAX_THREADS)
            .map { thread ->
                if (thread.messages.size > MAX_MESSAGES) {
                    thread.copy(messages = thread.messages.takeLast(MAX_MESSAGES))
                } else {
                    thread
                }
            }
        prefs(context).edit().putString(KEY, gson.toJson(trimmed)).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    fun titleFrom(message: String): String {
        val clean = message.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= 38) return clean
        return clean.take(37).trimEnd() + "…"
    }
}
