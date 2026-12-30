package com.xcreenflix.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private fun entryKeyOf(mediaKey: String, seasonNumber: Int?, episodeNumber: Int?): String =
    if (seasonNumber != null || episodeNumber != null) {
        "$mediaKey|s${seasonNumber ?: -1}|e${episodeNumber ?: -1}"
    } else {
        mediaKey
    }

data class WatchProgressEntry(
    val mediaKey: String,
    val item: MediaItem,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val artworkUrl: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L,
    val completed: Boolean = false
) {
    val entryKey: String
        get() = entryKeyOf(mediaKey, seasonNumber, episodeNumber)

    val progress: Float
        get() = when {
            completed -> 1f
            durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val episodeLabel: String?
        get() = if (seasonNumber != null && episodeNumber != null) {
            "EP ${seasonNumber}x${episodeNumber}"
        } else {
            null
        }

    val playbackTitle: String
        get() = if (seasonNumber != null && episodeNumber != null) {
            "${seasonNumber}T Episódio $episodeNumber"
        } else {
            item.title
        }

    fun matchesEpisode(season: Int?, episode: Int?): Boolean =
        seasonNumber == season && episodeNumber == episode
}

object WatchProgressStore {
    private const val PREFS = "xcreen_watch_progress"
    private const val KEY = "entries"
    private const val LIMIT = 30
    private const val MIN_POSITION_MS = 1000L
    private const val COMPLETION_WINDOW_MS = 5000L

    private val gson = Gson()
    private val type = object : TypeToken<List<WatchProgressEntry>>() {}.type

    private val _entries = MutableStateFlow<List<WatchProgressEntry>>(emptyList())
    val entriesFlow: StateFlow<List<WatchProgressEntry>> = _entries.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun keyOf(item: MediaItem): String {
        val group = if (item.kind == MediaKind.MOVIE) "movie" else "series"
        val slug = item.slug
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotBlank() }
        if (slug != null) return "$group|$slug"

        val title = Normalizer.normalize(item.title, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
        return "$group|$title"
    }

    @Synchronized
    fun entries(context: Context): StateFlow<List<WatchProgressEntry>> {
        ensureLoaded(context)
        return entriesFlow
    }

    @Synchronized
    fun load(context: Context): List<WatchProgressEntry> {
        ensureLoaded(context)
        return _entries.value
    }

    @Synchronized
    private fun ensureLoaded(context: Context) {
        if (loaded) return
        val appContext = context.applicationContext
        val raw = prefs(appContext).getString(KEY, null)
        _entries.value = runCatching {
            gson.fromJson<List<WatchProgressEntry>>(raw, type)
        }.getOrNull()
            .orEmpty()
            .filter { it.mediaKey.isNotBlank() && it.durationMs > 0L }
            .sortedByDescending { it.updatedAt }
        loaded = true
    }

    @Synchronized
    fun record(
        context: Context,
        parent: MediaItem,
        seasonNumber: Int?,
        episodeNumber: Int?,
        artworkUrl: String?,
        positionMs: Long,
        durationMs: Long
    ) {
        ensureLoaded(context)
        if (durationMs <= 0L) return
        val key = keyOf(parent)
        val position = positionMs.coerceIn(0L, durationMs)
        val fraction = position.toFloat() / durationMs.toFloat()
        val completed = position >= durationMs - COMPLETION_WINDOW_MS || fraction >= 0.96f
        if (!completed && position < MIN_POSITION_MS) return

        val existing = _entries.value.firstOrNull {
            it.mediaKey == key && it.matchesEpisode(seasonNumber, episodeNumber)
        }
        val artwork = artworkUrl?.takeIf { it.isNotBlank() }
            ?: existing?.artworkUrl
            ?: parent.episodeStillUrl
            ?: parent.backdropUrl
            ?: parent.posterUrl

        val entry = WatchProgressEntry(
            mediaKey = key,
            item = parent,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            artworkUrl = artwork,
            positionMs = if (completed) durationMs else position,
            durationMs = durationMs,
            updatedAt = System.currentTimeMillis(),
            completed = completed
        )
        _entries.value = (listOf(entry) + _entries.value.filterNot { it.entryKey == entry.entryKey })
            .sortedByDescending { it.updatedAt }
            .take(LIMIT)
        persist(context.applicationContext)
    }

    @Synchronized
    fun remove(context: Context, mediaKey: String) {
        ensureLoaded(context)
        removeLocked(context.applicationContext, mediaKey)
    }

    @Synchronized
    fun remove(context: Context, entry: WatchProgressEntry) {
        ensureLoaded(context)
        removeEntryLocked(context.applicationContext, entry.entryKey)
    }

    @Synchronized
    fun complete(
        context: Context,
        parent: MediaItem,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ) {
        ensureLoaded(context)
        val key = keyOf(parent)
        val existing = _entries.value.firstOrNull {
            it.mediaKey == key && it.matchesEpisode(seasonNumber, episodeNumber)
        }
        val now = System.currentTimeMillis()
        val completedEntry = existing?.copy(
            positionMs = existing.durationMs.coerceAtLeast(1L),
            updatedAt = now,
            completed = true
        ) ?: WatchProgressEntry(
            mediaKey = key,
            item = parent,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            artworkUrl = parent.episodeStillUrl ?: parent.backdropUrl ?: parent.posterUrl,
            positionMs = 1L,
            durationMs = 1L,
            updatedAt = now,
            completed = true
        )
        _entries.value = (listOf(completedEntry) + _entries.value.filterNot {
            it.entryKey == completedEntry.entryKey
        }).sortedByDescending { it.updatedAt }.take(LIMIT)
        persist(context.applicationContext)
    }

    @Synchronized
    fun clear(context: Context) {
        ensureLoaded(context)
        _entries.value = emptyList()
        runCatching { prefs(context.applicationContext).edit().remove(KEY).apply() }
    }

    @Synchronized
    fun resumePositionFor(
        context: Context,
        parent: MediaItem,
        season: Int?,
        episode: Int?
    ): Long {
        ensureLoaded(context)
        val entry = _entries.value.firstOrNull {
            it.mediaKey == keyOf(parent) && it.matchesEpisode(season, episode)
        } ?: return 0L
        val remaining = entry.durationMs - entry.positionMs
        if (entry.completed ||
            entry.positionMs < MIN_POSITION_MS ||
            remaining <= COMPLETION_WINDOW_MS ||
            entry.progress >= 0.96f
        ) {
            return 0L
        }
        return entry.positionMs
    }

    private fun removeLocked(context: Context, mediaKey: String) {
        val current = _entries.value
        val filtered = current.filterNot { it.mediaKey == mediaKey }
        if (filtered.size == current.size) return
        _entries.value = filtered
        persist(context)
    }

    private fun removeEntryLocked(context: Context, entryKey: String) {
        val current = _entries.value
        val filtered = current.filterNot { it.entryKey == entryKey }
        if (filtered.size == current.size) return
        _entries.value = filtered
        persist(context)
    }

    private fun persist(context: Context) {
        runCatching {
            prefs(context).edit()
                .putString(KEY, gson.toJson(_entries.value))
                .apply()
        }
    }
}
