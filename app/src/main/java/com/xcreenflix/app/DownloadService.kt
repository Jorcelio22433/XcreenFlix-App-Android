package com.xcreenflix.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.xcreenflix.app.data.DownloadArtwork
import com.xcreenflix.app.data.DownloadEntry
import com.xcreenflix.app.data.DownloadStatus
import com.xcreenflix.app.data.DownloadStore
import com.xcreenflix.app.data.HomeRepository
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

private class DownloadAborted : Exception()

class DownloadService : Service() {
    companion object {
        const val ACTION_START = "com.xcreenflix.app.download.START"
        const val ACTION_RESUME = "com.xcreenflix.app.download.RESUME"
        const val ACTION_RETRY = "com.xcreenflix.app.download.RETRY"
        const val ACTION_PAUSE = "com.xcreenflix.app.download.PAUSE"
        const val ACTION_REMOVE = "com.xcreenflix.app.download.REMOVE"
        private const val EXTRA_ID = "download_id"
        private const val CHANNEL_ID = "xcreenflix_downloads"
        private const val NOTIFICATION_ID = 7100
        private const val RESULT_NOTIFICATION_ID = 7101

        fun start(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_ID, id)
            ContextCompat.startForegroundService(context, intent)
        }

        fun resume(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_RESUME)
                .putExtra(EXTRA_ID, id)
            ContextCompat.startForegroundService(context, intent)
        }

        fun retry(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_RETRY)
                .putExtra(EXTRA_ID, id)
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_PAUSE)
                .putExtra(EXTRA_ID, id)
            context.startService(intent)
        }

        fun remove(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_REMOVE)
                .putExtra(EXTRA_ID, id)
            context.startService(intent)
        }

        fun resumePending(context: Context) {
            val pending = DownloadStore.list(context).firstOrNull {
                it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
            } ?: return
            start(context, pending.id)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var worker: Job? = null

    @Volatile
    private var activeCall: Call? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val id = intent?.getStringExtra(EXTRA_ID)
        when (action) {
            ACTION_START -> {
                if (id != null) {
                    val entry = DownloadStore.find(this, id)
                    if (entry != null) promoteForeground(entry)
                    ensureWorker()
                } else {
                    stopSelf()
                }
            }

            ACTION_RESUME, ACTION_RETRY -> {
                if (id != null) {
                    val entry = DownloadStore.setStatus(this, id, DownloadStatus.QUEUED, null)
                    if (entry != null) {
                        promoteForeground(entry)
                        ensureWorker()
                    } else {
                        stopSelf()
                    }
                } else {
                    stopSelf()
                }
            }

            ACTION_PAUSE -> {
                if (id != null) {
                    activeCall?.cancel()
                    DownloadStore.setStatus(this, id, DownloadStatus.PAUSED, null)
                    stopIfIdle()
                }
            }

            ACTION_REMOVE -> {
                if (id != null) {
                    activeCall?.cancel()
                    DownloadStore.remove(this, id)
                    NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
                    stopIfIdle()
                }
            }

            null -> {
                val pending = DownloadStore.list(this).firstOrNull {
                    it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
                }
                if (pending != null) {
                    promoteForeground(pending)
                    ensureWorker()
                } else {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        activeCall?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureWorker() {
        if (worker?.isActive == true) return
        worker = scope.launch {
            runWorker()
        }
    }

    private suspend fun runWorker() {
        try {
            while (currentCoroutineContext().isActive) {
                val next = DownloadStore.list(this).firstOrNull {
                    it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
                } ?: break
                promoteForeground(next)
                try {
                    download(next)
                } catch (_: DownloadAborted) {
                    // pausa ou remoção: mantém o ficheiro parcial para retomar
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val current = DownloadStore.find(this, next.id)
                    if (current != null &&
                        (current.status == DownloadStatus.QUEUED || current.status == DownloadStatus.DOWNLOADING)
                    ) {
                        val failed = DownloadStore.setStatus(
                            this,
                            next.id,
                            DownloadStatus.FAILED,
                            "Não foi possível baixar este vídeo."
                        )
                        if (failed != null) showResultNotification(failed, completed = false)
                    }
                }
            }
        } finally {
            worker = null
            val entries = DownloadStore.list(this)
            val hasPending = entries.any {
                it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
            }
            if (hasPending) {
                ensureWorker()
            } else {
                val paused = entries
                    .filter { it.status == DownloadStatus.PAUSED }
                    .maxByOrNull { it.updatedAt }
                if (paused != null) {
                    runCatching {
                        stopForeground(STOP_FOREGROUND_DETACH)
                        notifySafely(NOTIFICATION_ID, buildProgressNotification(paused, paused = true))
                    }.onFailure {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    }
                } else {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                }
                stopSelf()
            }
        }
    }

    private fun stopIfIdle() {
        if (worker?.isActive == true) return
        val entries = DownloadStore.list(this)
        val active = entries.any {
            it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
        }
        if (!active) {
            val paused = entries.filter { it.status == DownloadStatus.PAUSED }.maxByOrNull { it.updatedAt }
            if (paused != null && !isForegroundRunning()) {
                notifySafely(NOTIFICATION_ID, buildProgressNotification(paused, paused = true))
            } else if (paused == null) {
                NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
            stopSelf()
        }
    }

    private var foreground = false

    private fun isForegroundRunning(): Boolean = foreground

    private suspend fun download(entry: DownloadEntry) {
        var current = DownloadStore.find(this, entry.id) ?: return
        val finalFile = current.localPath?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        finalFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        try {
            DownloadArtwork.ensure(this, current)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        val part = File(finalFile.absolutePath + ".part")
        var url = current.sourceUrl
        var refreshed = false
        try {
            while (true) {
                var existing = if (part.exists()) part.length() else 0L
                val builder = Request.Builder()
                    .url(url)
                    .header("Accept", "*/*")
                    .header("User-Agent", "XcreenFlix/Android")
                if (existing > 0L) builder.header("Range", "bytes=$existing-")
                val call = client.newCall(builder.build())
                activeCall = call
                val response = try {
                    call.execute()
                } catch (e: IOException) {
                    activeCall = null
                    throw e
                }

                if ((response.code == 401 || response.code == 403) && !refreshed) {
                    response.close()
                    activeCall = null
                    refreshed = true
                    val fresh = runCatching {
                        withContext(Dispatchers.IO) {
                            HomeRepository().loadSources(
                                item = current.item,
                                season = current.seasonNumber,
                                episode = current.episodeNumber
                            )
                        }
                    }.getOrNull()
                    val picked = fresh?.firstOrNull { it.server == current.serverLabel }
                        ?: fresh?.firstOrNull { !it.format.equals("iframe", ignoreCase = true) }
                    val newUrl = picked?.externalUrl?.takeIf { it.startsWith("http") } ?: picked?.url
                    if (!newUrl.isNullOrBlank() && newUrl != url) {
                        url = newUrl
                        DownloadStore.updateSourceUrl(this, current.id, url)
                        current = current.copy(sourceUrl = url)
                        continue
                    }
                }

                response.use { resp ->
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    val body = resp.body ?: throw IOException("Sem dados")
                    val contentLength = body.contentLength()
                    var append = false
                    var total: Long
                    if (resp.code == 206 && existing > 0L) {
                        append = true
                        total = if (contentLength >= 0L) existing + contentLength else 0L
                    } else {
                        existing = 0L
                        append = false
                        total = if (contentLength >= 0L) contentLength else 0L
                        if (part.exists()) part.delete()
                    }

                    if (!DownloadStore.markDownloading(this, current.id, total, existing)) {
                        throw DownloadAborted()
                    }
                    val downloading = current.copy(
                        status = DownloadStatus.DOWNLOADING,
                        downloadedBytes = existing,
                        totalBytes = total
                    )
                    notifySafely(NOTIFICATION_ID, buildProgressNotification(downloading, paused = false))

                    var written = existing
                    var lastPersist = 0L
                    var lastNotify = 0L
                    FileOutputStream(part, append).use { out ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                if (!currentCoroutineContext().isActive) {
                                    throw CancellationException()
                                }
                                val read = input.read(buffer)
                                if (read < 0) break
                                out.write(buffer, 0, read)
                                written += read
                                val now = System.currentTimeMillis()
                                if (now - lastPersist >= 300L) {
                                    lastPersist = now
                                    if (!DownloadStore.progress(this, current.id, written, total)) {
                                        throw DownloadAborted()
                                    }
                                    if (now - lastNotify >= 600L) {
                                        lastNotify = now
                                        notifySafely(
                                            NOTIFICATION_ID,
                                            buildProgressNotification(
                                                current.copy(
                                                    status = DownloadStatus.DOWNLOADING,
                                                    downloadedBytes = written,
                                                    totalBytes = if (total > 0L) total else written
                                                ),
                                                paused = false
                                            )
                                        )
                                    }
                                }
                            }
                            out.flush()
                        }
                    }

                    val latest = DownloadStore.find(this, current.id) ?: throw DownloadAborted()
                    if (latest.status != DownloadStatus.DOWNLOADING &&
                        latest.status != DownloadStatus.QUEUED
                    ) {
                        throw DownloadAborted()
                    }
                    val finalTotal = if (total > 0L) total else written
                    if (finalFile.exists()) finalFile.delete()
                    if (!part.renameTo(finalFile)) {
                        part.copyTo(finalFile, overwrite = true)
                        part.delete()
                    }
                    val done = DownloadStore.complete(
                        this,
                        current.id,
                        finalFile.absolutePath,
                        written,
                        finalTotal
                    )
                    if (done != null) {
                        try {
                            DownloadArtwork.ensure(this, done)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                        runCatching {
                            withContext(Dispatchers.IO) {
                                DownloadStore.exportToPublicStorage(this@DownloadService, done)
                            }
                        }
                        showResultNotification(done, completed = true)
                    }
                    return
                }
            }
        } finally {
            activeCall = null
        }
    }

    private fun startForegroundInternal(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        foreground = true
    }

    private fun promoteForeground(entry: DownloadEntry) {
        runCatching {
            startForegroundInternal(
                buildProgressNotification(
                    entry.copy(status = DownloadStatus.DOWNLOADING),
                    paused = false
                )
            )
        }
    }

    private fun notifySafely(id: Int, notification: Notification) {
        runCatching {
            NotificationManagerCompat.from(this).notify(id, notification)
        }
    }

    private fun notifyProgress(entry: DownloadEntry) {
        notifySafely(NOTIFICATION_ID, buildProgressNotification(entry, paused = false))
    }

    private fun buildProgressNotification(entry: DownloadEntry, paused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val total = entry.totalBytes
        val downloaded = entry.downloadedBytes.coerceAtLeast(0L)
        val percent = if (total > 0L) {
            ((downloaded.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val statusLine = when {
            paused -> "Pausado • $percent%"
            total > 0L -> "$percent% • ${formatBytes(downloaded)} de ${formatBytes(total)}"
            downloaded > 0L -> "${formatBytes(downloaded)} baixados"
            else -> "A preparar download..."
        }
        val actionIntent = PendingIntent.getService(
            this,
            if (paused) 11 else 12,
            Intent(this, DownloadService::class.java)
                .setAction(if (paused) ACTION_RESUME else ACTION_PAUSE)
                .putExtra(EXTRA_ID, entry.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val removeIntent = PendingIntent.getService(
            this,
            13,
            Intent(this, DownloadService::class.java)
                .setAction(ACTION_REMOVE)
                .putExtra(EXTRA_ID, entry.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = entry.title.takeIf { it.isNotBlank() } ?: entry.displayTitle
        val sub = if (entry.displayTitle.isNotBlank() && entry.displayTitle != title) {
            "${entry.displayTitle} • $statusLine"
        } else {
            statusLine
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_xcreen)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.app_icon))
            .setContentTitle(title)
            .setContentText(sub)
            .setSubText("XcreenFlix")
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(!paused)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(
                0,
                if (paused) "Retomar" else "Pausar",
                actionIntent
            )
            .addAction(0, "Remover", removeIntent)
        if (!paused && total > 0L) {
            builder.setProgress(100, percent, false)
        } else if (!paused) {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    private fun showResultNotification(entry: DownloadEntry, completed: Boolean) {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_xcreen)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.app_icon))
            .setContentTitle(entry.title)
            .setContentText(
                if (completed) "Download concluído • ${formatBytes(entry.totalBytes)}"
                else "Download interrompido. Toca para tentar novamente."
            )
            .setSubText("XcreenFlix")
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
        if (!completed) {
            val retryRawIntent = Intent(this, DownloadService::class.java)
                .setAction(ACTION_RETRY)
                .putExtra(EXTRA_ID, entry.id)
            val retryFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val retryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(this, 14, retryRawIntent, retryFlags)
            } else {
                PendingIntent.getService(this, 14, retryRawIntent, retryFlags)
            }
            builder.addAction(0, "Tentar novamente", retryIntent)
        }
        notifySafely(RESULT_NOTIFICATION_ID, builder.build())
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progresso dos downloads do XcreenFlix"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun formatBytes(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L).toDouble()
        val mb = value / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(java.util.Locale.getDefault(), "%.1f GB", mb / 1024.0)
        } else if (mb >= 1.0) {
            String.format(java.util.Locale.getDefault(), "%.1f MB", mb)
        } else {
            String.format(java.util.Locale.getDefault(), "%.0f KB", value / 1024.0)
        }
    }
}
