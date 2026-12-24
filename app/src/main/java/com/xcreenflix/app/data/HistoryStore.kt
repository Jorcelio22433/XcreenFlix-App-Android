package com.xcreenflix.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.Normalizer
import java.util.Locale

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
            .distinctBy(::keyOf)
    }

    fun keyOf(item: MediaItem): String {
        val title = Normalizer.normalize(item.title, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
        val group = if (item.kind == MediaKind.MOVIE) "movie" else "series"
        return "$title|${item.year.orEmpty().trim()}|$group"
    }

    fun add(context: Context, item: MediaItem) {
        val current = load(context).toMutableList()
        val key = keyOf(item)
        current.removeAll { existing -> keyOf(existing) == key }
        current.add(0, item)
        save(context, current.take(LIMIT))
    }

    fun remove(context: Context, item: MediaItem) {
        val key = keyOf(item)
        val filtered = load(context).filterNot { existing -> keyOf(existing) == key }
        save(context, filtered)
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    private fun save(context: Context, items: List<MediaItem>) {
        prefs(context).edit().putString(KEY, gson.toJson(items)).apply()
    }
}
