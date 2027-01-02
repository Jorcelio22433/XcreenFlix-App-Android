package com.xcreenflix.app.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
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

enum class DownloadExportResult {
    SAVED,
    EXISTS,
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
    val artworkPath: String? = null,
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

    val localArtworkFile: File?
        get() = artworkPath?.takeIf { it.isNotBlank() }?.let(::File)
            ?.takeIf { it.exists() && it.length() > 0L }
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
        val stored = runCatching {
            gson.fromJson<List<DownloadEntry>>(raw, type)
        }.getOrNull()
            .orEmpty()
            .filter { it.id.isNotBlank() && it.sourceUrl.isNotBlank() }
            .sortedByDescending { it.updatedAt }
        val migrated = stored.map { migrateEntry(context, it) }
        _entries.value = migrated
        if (migrated != stored) persist(context)
        loaded = true
    }

    private fun migrateEntry(context: Context, entry: DownloadEntry): DownloadEntry {
        if (entry.status != DownloadStatus.COMPLETED) return entry
        val oldFile = entry.localFile ?: return entry
        if (!oldFile.exists()) return entry
        val targetDir = seasonDir(context, entry.item, entry.seasonNumber)
        if (oldFile.parentFile?.absolutePath == targetDir.absolutePath) return entry
        val extension = oldFile.extension.ifBlank { "mp4" }
        val target = File(
            targetDir,
            fileNameFor(entry.item, entry.seasonNumber, entry.episodeNumber, entry.id, extension)
        )
        if (target.exists()) return entry
        targetDir.mkdirs()
        val moved = runCatching {
            if (!oldFile.renameTo(target)) {
                oldFile.copyTo(target, overwrite = true)
                oldFile.delete()
            }
        }.isSuccess
        if (!moved || !target.exists()) return entry
        val oldArtwork = entry.artworkPath?.takeIf { it.isNotBlank() }?.let(::File)
            ?.takeIf { it.exists() }
        val newArtworkPath = if (oldArtwork != null) {
            val dest = File(targetDir, artworkNameFor(target))
            val artworkMoved = runCatching {
                if (dest.exists()) dest.delete()
                if (!oldArtwork.renameTo(dest)) {
                    oldArtwork.copyTo(dest, overwrite = true)
                    oldArtwork.delete()
                }
            }.isSuccess
            if (artworkMoved && dest.exists()) dest.absolutePath else oldArtwork.absolutePath
        } else {
            entry.artworkPath
        }
        oldFile.parentFile?.let { dir ->
            if (dir.listFiles()?.isEmpty() == true) runCatching { dir.delete() }
        }
        return entry.copy(
            localPath = target.absolutePath,
            artworkPath = newArtworkPath
        )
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
        val targetDir = seasonDir(context, item, season)
        val file = existing?.localPath?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(targetDir, fileNameFor(item, season, episode, id, extensionFor(source)))
        if (existing?.status == DownloadStatus.COMPLETED && file.exists()) {
            return existing
        }
        val artworkFile = existing?.artworkPath?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(targetDir, artworkNameFor(file))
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
            artworkPath = artworkFile.absolutePath,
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
    fun updateArtworkPath(context: Context, id: String, path: String): DownloadEntry? {
        ensureLoaded(context)
        val current = _entries.value.firstOrNull { it.id == id } ?: return null
        if (current.artworkPath == path) return current
        val entry = current.copy(artworkPath = path)
        replaceLocked(context, entry)
        return entry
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
        current.artworkPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
            runCatching { File("$path.tmp").delete() }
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
            entry.artworkPath?.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { File(path).delete() }
                runCatching { File("$path.tmp").delete() }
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

    private fun seriesDir(context: Context, item: MediaItem): File {
        val title = item.title.ifBlank { item.slug ?: "XcreenFlix" }
        return File(downloadsDir(context), safeFolderName(title))
    }

    private fun seasonDir(context: Context, item: MediaItem, season: Int?): File {
        val series = seriesDir(context, item)
        return if (season != null) File(series, "${season}T") else series
    }

    private fun fileNameFor(
        item: MediaItem,
        season: Int?,
        episode: Int?,
        id: String,
        extension: String
    ): String {
        val base = safeFolderName(item.title.ifBlank { item.slug ?: "XcreenFlix" })
        val suffix = when {
            season != null && episode != null -> " - ${season}T Episódio $episode"
            episode != null -> " - Episódio $episode"
            season != null -> " - ${season}T"
            else -> ""
        }
        return "$base$suffix.$extension"
    }

    private fun artworkNameFor(file: File): String = "${file.nameWithoutExtension}.jpg"

    private fun safeFolderName(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        val cleaned = normalized
            .replace(Regex("[\\\\/:*?\"<>|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
        return cleaned.take(64).ifEmpty { "XcreenFlix" }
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

    fun exportToPublicStorage(context: Context, entry: DownloadEntry): DownloadExportResult {
        val source = entry.localFile?.takeIf { it.isFile && it.length() > 0L }
            ?: return DownloadExportResult.FAILED
        val appContext = context.applicationContext
        val isMovie = entry.item.kind == MediaKind.MOVIE ||
            (entry.seasonNumber == null && entry.episodeNumber == null)
        val segments = mutableListOf("XcreenFlix")
        if (isMovie) {
            segments += "Filmes"
        } else {
            segments += safeFolderName(entry.item.title.ifBlank { entry.item.slug ?: "XcreenFlix" })
            entry.seasonNumber?.let { segments += "${it}T" }
        }
        val extension = source.extension.ifBlank { "mp4" }
        val videoName = fileNameFor(
            item = entry.item,
            season = entry.seasonNumber,
            episode = entry.episodeNumber,
            id = entry.id,
            extension = extension
        )
        val artworkName = "${videoName.substringBeforeLast('.')}.jpg"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val directory = Environment.DIRECTORY_DOWNLOADS + "/" +
                segments.joinToString("/")
            deleteMediaStoreFile(appContext, directory, artworkName)
            if (mediaStoreFileExists(appContext, directory, videoName)) {
                return DownloadExportResult.EXISTS
            }
            val videoOk = writeMediaStoreFile(
                context = appContext,
                source = source,
                relativeDir = directory,
                displayName = videoName,
                mimeType = mimeTypeFor(extension)
            )
            return if (videoOk) {
                DownloadExportResult.SAVED
            } else {
                DownloadExportResult.FAILED
            }
        }
        if (appContext.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return DownloadExportResult.FAILED
        }
        val directory = legacyExportDir(segments)
        runCatching { File(directory, artworkName).delete() }
        val target = File(directory, videoName)
        if (target.isFile && target.length() > 0L) {
            return DownloadExportResult.EXISTS
        }
        val videoOk = writeLegacyFile(source, target)
        if (videoOk) {
            runCatching {
                MediaScannerConnection.scanFile(
                    appContext,
                    arrayOf(target.absolutePath),
                    arrayOf(mimeTypeFor(extension)),
                    null
                )
            }
        }
        return if (videoOk) {
            DownloadExportResult.SAVED
        } else {
            DownloadExportResult.FAILED
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun deleteMediaStoreFile(
        context: Context,
        relativeDir: String,
        displayName: String
    ) {
        runCatching {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            resolver.query(
                collection,
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.RELATIVE_PATH
                ),
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                arrayOf(displayName),
                null
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val pathIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.RELATIVE_PATH
                )
                while (cursor.moveToNext()) {
                    val storedPath = cursor.getString(pathIndex)
                        .orEmpty()
                        .trimEnd('/')
                    if (storedPath.equals(relativeDir.trimEnd('/'), ignoreCase = true)) {
                        val id = cursor.getLong(idIndex)
                        runCatching {
                            resolver.delete(
                                collection,
                                "${MediaStore.MediaColumns._ID}=?",
                                arrayOf(id.toString())
                            )
                        }
                    }
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun mediaStoreFileExists(
        context: Context,
        relativeDir: String,
        displayName: String
    ): Boolean {
        var exists = false
        runCatching {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.RELATIVE_PATH
                ),
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                arrayOf(displayName),
                null
            )?.use { cursor ->
                val pathIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.RELATIVE_PATH
                )
                while (cursor.moveToNext()) {
                    val storedPath = cursor.getString(pathIndex)
                        .orEmpty()
                        .trimEnd('/')
                    if (storedPath.equals(relativeDir.trimEnd('/'), ignoreCase = true)) {
                        exists = true
                        break
                    }
                }
            }
        }
        return exists
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeMediaStoreFile(
        context: Context,
        source: File,
        relativeDir: String,
        displayName: String,
        mimeType: String
    ): Boolean {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        runCatching {
            resolver.query(
                collection,
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.RELATIVE_PATH
                ),
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                arrayOf(displayName),
                null
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val pathIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                while (cursor.moveToNext()) {
                    val storedPath = cursor.getString(pathIndex)
                        .orEmpty()
                        .trimEnd('/')
                    if (storedPath.equals(relativeDir.trimEnd('/'), ignoreCase = true)) {
                        val id = cursor.getLong(idIndex)
                        runCatching {
                            resolver.delete(
                                collection,
                                "${MediaStore.MediaColumns._ID}=?",
                                arrayOf(id.toString())
                            )
                        }
                    }
                }
            }
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(collection, values)
        }.getOrNull() ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { input ->
                    input.copyTo(out, 64 * 1024)
                }
            } ?: error("Sem stream de saída")
            val done = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
            true
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun legacyExportDir(segments: List<String>): File {
        val downloads = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS
        )
        val directory = File(downloads, segments.joinToString(File.separator))
        if (!directory.exists()) directory.mkdirs()
        return directory
    }

    private fun writeLegacyFile(source: File, target: File): Boolean {
        return runCatching {
            target.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val part = File(target.absolutePath + ".part")
            source.inputStream().use { input ->
                FileOutputStream(part).use { output ->
                    input.copyTo(output, 64 * 1024)
                }
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target.exists()
        }.getOrDefault(false)
    }

    private fun mimeTypeFor(extension: String): String {
        return when (extension.lowercase(Locale.ROOT)) {
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "m3u8" -> "application/vnd.apple.mpegurl"
            else -> "video/mp4"
        }
    }
}
