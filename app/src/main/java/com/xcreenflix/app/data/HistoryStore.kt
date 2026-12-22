package com.xcreenflix.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object HistoryStore {
    private const val PREFS = "xcreen_history"
    private const val KEY = "items"
    private const val LIMIT = 60
    private val gson = Gson()
    private val type = object : TypeToken<List<MediaItem>>() {}.type

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<MediaItem> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyList()
        return runCatching { gson.fromJson<List<MediaItem>>(raw, type) }
            .getOrNull()
            .orEmpty()
    }

    fun add(context: Context, item: MediaItem) {
        val current = load(context).toMutableList()
        val key = item.slug?.takeIf { it.isNotBlank() } ?: item.id
        current.removeAll { existing ->
            (existing.slug?.takeIf { it.isNotBlank() } ?: existing.id) == key
        }
        current.add(0, item)
        save(context, current.take(LIMIT))
    }

    fun remove(context: Context, item: MediaItem) {
        val key = item.slug?.takeIf { it.isNotBlank() } ?: item.id
        val filtered = load(context).filterNot { existing ->
            (existing.slug?.takeIf { it.isNotBlank() } ?: existing.id) == key
        }
        save(context, filtered)
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    private fun save(context: Context, items: List<MediaItem>) {
        prefs(context).edit().putString(KEY, gson.toJson(items)).apply()
    }
}
