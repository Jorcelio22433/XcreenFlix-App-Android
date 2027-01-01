package com.xcreenflix.app.data

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object DownloadArtwork {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    suspend fun ensure(context: Context, entry: DownloadEntry): DownloadEntry? {
        val url = entry.artworkUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
            ?: return null
        val appContext = context.applicationContext
        val current = DownloadStore.find(appContext, entry.id) ?: entry
        val target = artworkTarget(current) ?: return null
        if (target.exists() && target.length() > 0L) {
            return if (current.artworkPath == target.absolutePath) {
                current
            } else {
                DownloadStore.updateArtworkPath(appContext, current.id, target.absolutePath)
            }
        }
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "XcreenFlix/Android")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val body = response.body ?: return@use
                    target.parentFile?.mkdirs()
                    val temp = File(target.absolutePath + ".tmp")
                    temp.outputStream().use { output ->
                        body.byteStream().use { input -> input.copyTo(output) }
                    }
                    if (target.exists()) target.delete()
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                }
            }
        }
        if (!target.exists() || target.length() <= 0L) return null
        return DownloadStore.updateArtworkPath(appContext, current.id, target.absolutePath)
    }

    private fun artworkTarget(entry: DownloadEntry): File? {
        val local = entry.localFile ?: return null
        val parent = local.parentFile ?: return null
        val saved = entry.artworkPath?.takeIf { it.isNotBlank() }?.let(::File)
        return if (saved != null && saved.parentFile?.absolutePath == parent.absolutePath) {
            saved
        } else {
            File(parent, "${local.nameWithoutExtension}.jpg")
        }
    }
}
