package com.eyadmkv.nagham.playback

import android.net.Uri
import java.io.File
import java.security.MessageDigest

/**
 * Cover art kept on the phone, so the media session stops going back to the network for it.
 *
 * A raw https thumbnail in the metadata means the lockscreen, the notification and a paired car all
 * fetch the same picture again, and show a blank square when the connection is gone. The queue
 * points at a file instead as soon as one exists; the download is best effort and never blocks
 * playback, because a missing cover is a small loss and a stall is not.
 */
class ArtworkCache(private val dir: File) {

    /** The file this url is cached in, whether or not it exists yet. */
    fun fileFor(url: String): File = File(dir, key(url))

    fun cachedFile(url: String): File? = fileFor(url).takeIf { it.exists() && it.length() > 0L }

    /** A local uri when the picture is on disk, the original url when it is not. */
    fun uriFor(url: String?): String? {
        if (url.isNullOrBlank()) return null
        if (!url.startsWith("http", ignoreCase = true)) return url
        val cached = cachedFile(url) ?: return url
        return Uri.fromFile(cached).toString()
    }

    /** Downloads the picture if it is not here yet. Safe to call for every row of a result page. */
    fun prefetch(url: String?) {
        if (url.isNullOrBlank() || !url.startsWith("http", ignoreCase = true)) return
        if (cachedFile(url) != null) return
        val target = fileFor(url)
        Thread {
            runCatching {
                val connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = true
                }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching
                    val bytes = connection.inputStream.use { it.readBytes() }
                    if (bytes.isEmpty()) return@runCatching
                    target.parentFile?.mkdirs()
                    val temp = File(target.path + ".part")
                    temp.writeBytes(bytes)
                    if (!temp.renameTo(target)) {
                        target.writeBytes(bytes)
                        temp.delete()
                    }
                } finally {
                    connection.disconnect()
                }
            }
        }.start()
    }

    /** A stable name per url: the same picture is never downloaded twice under two names. */
    private fun key(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32) + ".img"
    }
}
