package com.xcreenflix.app.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class DownloadEntry(
    val id: String,
    val item: MediaItem,
    val title: String,
    val displayTitle: String,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val artworkUrl: String? = null,
    val sourceUrl: String,
    val serverLabel: String? = null,
    val qualityLabel: String? = null,
    val formatLabel: String? = null,
    val audioLabel: String? = null,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val localPath: String? = null,
    val error: String? = null,
    val playbackPositionMs: Long = 0L,
    val playbackDurationMs: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val progress: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val episodeLabel: String?
        get() = if (seasonNumber != null && episodeNumber != null) {
            "${seasonNumber}T Episódio $episodeNumber"
        } else {
            null
        }

    val localFile: File?
        get() = localPath?.takeIf { it.isNotBlank() }?.let(::File)
}

object DownloadStore {
    private const val PREFS = "xcreen_downloads"
    private const val KEY = "entries"

    private val gson = Gson()
    private val type = object : TypeToken<List<DownloadEntry>>() {}.type
    private val _entries = MutableStateFlow<List<DownloadEntry>>(emptyList())
    private val flow: StateFlow<List<DownloadEntry>> = _entries.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        val raw = prefs(context).getString(KEY, null)
        _entries.value = runCatching {
            gson.fromJson<List<DownloadEntry>>(raw, type)
        }.getOrNull()
            .orEmpty()
            .filter { it.id.isNotBlank() && it.sourceUrl.isNotBlank() }
            .sortedByDescending { it.updatedAt }
        loaded = true
    }

    private fun persist(context: Context) {
        runCatching {
            prefs(context).edit().putString(KEY, gson.toJson(_entries.value)).apply()
        }
    }

    private fun replaceLocked(context: Context, entry: DownloadEntry) {
        _entries.value = (listOf(entry) + _entries.value.filterNot { it.id == entry.id })
            .sortedByDescending { it.updatedAt }
        persist(context)
    }

    @Synchronized
    fun entries(context: Context): StateFlow<List<DownloadEntry>> {
        ensureLoaded(context)
        return flow
    }

    @Synchronized
    fun list(context: Context): List<DownloadEntry> {
        ensureLoaded(context)
        return _entries.value
    }

    @Synchronized
    fun find(context: Context, id: String): DownloadEntry? {
        ensureLoaded(context)
        return _entries.value.firstOrNull { it.id == id }
    }

    @Synchronized
    fun enqueue(
        context: Context,
        item: MediaItem,
        season: Int?,
        episode: Int?,
        displayTitle: String,
        artworkUrl: String?,
        source: PlaySource
    ): DownloadEntry {
        ensureLoaded(context)
        val now = System.currentTimeMillis()
        val id = idFor(item, season, episode)
        val existing = _entries.value.firstOrNull { it.id == id }
        val file = existing?.localPath?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(downloadsDir(context), fileNameFor(item, season, episode, id, source))
        if (existing?.status == DownloadStatus.COMPLETED && file.exists()) {
            return existing
        }
        val partial = File(file.absolutePath + ".part")
        val partialBytes = if (partial.exists()) partial.length() else 0L
        val entry = DownloadEntry(
            id = id,
            item = item,
            title = item.title.takeIf { it.isNotBlank() } ?: displayTitle,
            displayTitle = displayTitle.takeIf { it.isNotBlank() } ?: item.title,
            seasonNumber = season,
            episodeNumber = episode,
            artworkUrl = artworkUrl?.takeIf { it.isNotBlank() }
                ?: item.episodeStillUrl
                ?: item.backdropUrl
                ?: item.posterUrl,
            sourceUrl = source.externalUrl?.takeIf { it.startsWith("http") } ?: source.url,
            serverLabel = source.server?.takeIf { it.isNotBlank() }
                ?: "Servidor ${source.serverIndex + 1}",
            qualityLabel = source.quality?.takeIf { it.isNotBlank() },
            formatLabel = source.format?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT) ?: "MP4",
            audioLabel = (source.audioLabel ?: source.audio)?.takeIf { it.isNotBlank() },
            totalBytes = 0L,
            downloadedBytes = partialBytes,
            status = DownloadStatus.QUEUED,
            localPath = file.absolutePath,
            error = null,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        replaceLocked(context, entry)
        return entry
    }

    @Synchronized
    fun markDownloading(
        context: Context,
        id: String,
        totalBytes: Long,
        downloadedBytes: Long
    ): Boolean {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return false
        if (current.status != DownloadStatus.QUEUED && current.status != DownloadStatus.DOWNLOADING) {
            return false
        }
        val total = when {
            totalBytes > 0L -> totalBytes
            current.totalBytes > 0L -> current.totalBytes
            else -> 0L
        }
        replaceLocked(
            context,
            current.copy(
                status = DownloadStatus.DOWNLOADING,
                totalBytes = total,
                downloadedBytes = downloadedBytes.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis()
            )
        )
        return true
    }

    @Synchronized
    fun progress(
        context: Context,
        id: String,
        downloadedBytes: Long,
        totalBytes: Long
    ): Boolean {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return false
        if (current.status != DownloadStatus.QUEUED && current.status != DownloadStatus.DOWNLOADING) {
            return false
        }
        val total = when {
            totalBytes > 0L -> totalBytes
            current.totalBytes > 0L -> current.totalBytes
            else -> downloadedBytes.coerceAtLeast(0L)
        }
        replaceLocked(
            context,
            current.copy(
                downloadedBytes = downloadedBytes.coerceAtLeast(0L),
                totalBytes = total,
                updatedAt = System.currentTimeMillis()
            )
        )
        return true
    }

    @Synchronized
    fun updatePlaybackProgress(
        context: Context,
        id: String,
        positionMs: Long,
        durationMs: Long
    ) {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        val position = positionMs.coerceAtLeast(0L)
        val duration = durationMs.coerceAtLeast(0L)
        if (current.playbackPositionMs == position && current.playbackDurationMs == duration) {
            return
        }
        replaceLocked(
            context,
            current.copy(
                playbackPositionMs = position,
                playbackDurationMs = duration
            )
        )
    }

    @Synchronized
    fun updateSourceUrl(context: Context, id: String, url: String) {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        replaceLocked(context, current.copy(sourceUrl = url, updatedAt = System.currentTimeMillis()))
    }

    @Synchronized
    fun complete(
        context: Context,
        id: String,
        localPath: String,
        downloadedBytes: Long,
        totalBytes: Long
    ): DownloadEntry? {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return null
        val total = when {
            totalBytes > 0L -> totalBytes
            current.totalBytes > 0L -> current.totalBytes
            else -> downloadedBytes
        }
        val entry = current.copy(
            status = DownloadStatus.COMPLETED,
            localPath = localPath,
            downloadedBytes = downloadedBytes.coerceAtLeast(0L),
            totalBytes = total.coerceAtLeast(downloadedBytes),
            error = null,
            updatedAt = System.currentTimeMillis()
        )
        replaceLocked(context, entry)
        return entry
    }

    @Synchronized
    fun setStatus(
        context: Context,
        id: String,
        status: DownloadStatus,
        error: String? = null
    ): DownloadEntry? {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return null
        val entry = current.copy(
            status = status,
            error = error,
            updatedAt = System.currentTimeMillis()
        )
        replaceLocked(context, entry)
        return entry
    }

    @Synchronized
    fun remove(context: Context, id: String): DownloadEntry? {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return null
        current.localPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
            runCatching { File("$path.part").delete() }
        }
        _entries.value = _entries.value.filterNot { it.id == id }
        persist(context)
        return current
    }

    @Synchronized
    fun clearCompleted(context: Context) {
        ensureLoaded(context)
        val completed = _entries.value.filter { it.status == DownloadStatus.COMPLETED }
        completed.forEach { entry ->
            entry.localPath?.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { File(path).delete() }
                runCatching { File("$path.part").delete() }
            }
        }
        _entries.value = _entries.value.filterNot { it.status == DownloadStatus.COMPLETED }
        persist(context)
    }

    private fun idFor(item: MediaItem, season: Int?, episode: Int?): String {
        val base = item.slug?.takeIf { it.isNotBlank() } ?: item.id.toString()
        return "${base.lowercase(Locale.ROOT)}|${season ?: -1}|${episode ?: -1}"
    }

    private fun downloadsDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        return File(base, "xcreenflix").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun fileNameFor(
        item: MediaItem,
        season: Int?,
        episode: Int?,
        id: String,
        source: PlaySource
    ): String {
        val base = safePart(item.slug ?: item.title)
        val suffix = if (season != null && episode != null) "_s${season}e${episode}" else ""
        val hash = Integer.toHexString(id.hashCode()).take(6)
        return "${base}${suffix}_$hash.${extensionFor(source)}"
    }

    private fun safePart(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        val cleaned = normalized.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return cleaned.take(42).ifEmpty { "xcreenflix" }
    }

    private fun extensionFor(source: PlaySource): String {
        val format = source.format?.lowercase(Locale.ROOT).orEmpty()
        val path = runCatching { Uri.parse(source.externalUrl ?: source.url).path }.getOrNull().orEmpty()
        return when {
            format.contains("webm") || path.endsWith(".webm", true) -> "webm"
            format.contains("mkv") || path.endsWith(".mkv", true) -> "mkv"
            format.contains("m3u8") || format.contains("hls") || path.endsWith(".m3u8", true) -> "m3u8"
            else -> "mp4"
        }
    }
}
