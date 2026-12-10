/*
 * Written for Nagham on 2026-12-10.
 */
package com.eyadmkv.nagham.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Puts a finished download where the library can see it.
 *
 * The library is built from a MediaStore query and from nothing else, so a file written into the
 * app's own folder is invisible to the app that downloaded it: the row said "done" and the song
 * never appeared. This is the step that was missing between the two.
 *
 * On Android 10 and later the file goes into the media collection itself, which needs no storage
 * permission and gives the app the uri of the row it created. On 8 and 9 there is no scoped
 * storage to insert into, so the file is written into the public Music folder and the media
 * scanner is asked to index it; that needs the write permission, and when it is missing the file
 * stays where it was and the caller is told, rather than the app claiming a download nobody can
 * find.
 */
class DownloadPublisher(private val context: Context) {

    /** The media collection's uri for the published file, or null when it could not be published. */
    fun publish(task: DownloadTask, file: File): String? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishToCollection(file)
        } else {
            publishToPublicMusic(file)
        }
    }.getOrNull()

    private fun publishToCollection(file: File): String? {
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Audio.Media.MIME_TYPE, MIME)
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/" + FOLDER)
            // Pending until the bytes are there, so a half-copied file never shows up in anyone's
            // library, this app's included.
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return null
        return try {
            val out = resolver.openOutputStream(uri) ?: error("no stream for $uri")
            out.use { sink -> file.inputStream().use { source -> source.copyTo(sink) } }
            val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            uri.toString()
        } catch (error: Throwable) {
            // A row with no bytes behind it is worse than no row: it lists a song that will not
            // play. Take it back out and let the caller keep the file it already has.
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    private fun publishToPublicMusic(file: File): String? {
        val music = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val folder = File(music, FOLDER)
        if (!folder.exists() && !folder.mkdirs()) return null
        val target = File(folder, file.name)
        file.inputStream().use { source -> target.outputStream().use { source.copyTo(it) } }
        MediaScannerConnection.scanFile(context, arrayOf(target.path), arrayOf(MIME), null)
        return Uri.fromFile(target).toString()
    }

    companion object {
        /** The folder the downloads land in, inside Music. */
        const val FOLDER = "Nagham"

        /** What the stream resolver hands back is fragmented MP4 audio. */
        const val MIME = "audio/mp4"
    }
}
