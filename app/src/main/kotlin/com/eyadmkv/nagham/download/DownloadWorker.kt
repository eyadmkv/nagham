package com.eyadmkv.nagham.download

import java.io.File

/**
 * Drains the queue: fetch, write to a temporary file, validate, then publish.
 *
 * The order matters and it is the whole point of the class. Bytes land in `targetPath + .part`,
 * which nothing lists; only a file that passes [validate] is renamed onto the real path, and only
 * then does the task become done. A download that is interrupted leaves a temporary file and a
 * queued task, not a track in the library that plays half a song.
 *
 * [fetch] writes the bytes into the temporary file it is handed and [validate] decides whether they
 * are audio; both are injected so this can be tested without a network, and so the resolver can
 * supply the url for a task.
 */
class DownloadWorker(
    private val queue: DownloadQueue,
    private val fetch: suspend (DownloadTask, File) -> Unit,
    private val validate: (DownloadTask, File) -> Boolean = { _, file -> defaultValidate(file) },
    /**
     * Puts the finished file where the library reads, and answers with its uri there.
     *
     * Injected like [fetch] because it needs a Context and this class is tested without one. A
     * null answer means the file could not be published; the task says so instead of reporting a
     * download the library will never list.
     */
    private val publish: (DownloadTask, File) -> String? = { _, _ -> null },
) {

    /** Runs the queue until it is empty or [maxTasks] are done. */
    fun drain(maxTasks: Int = Int.MAX_VALUE): List<Outcome> {
        val outcomes = mutableListOf<Outcome>()
        val attempted = mutableSetOf<String>()
        var processed = 0
        while (processed < maxTasks) {
            // One attempt per task per pass: a failed task is back in line, and retrying it
            // immediately in the same pass would spend all three attempts before anything else ran.
            val task = queue.next(except = attempted) ?: break
            attempted += task.id
            processed++
            outcomes += runOne(task)
        }
        return outcomes
    }

    private fun runOne(task: DownloadTask): Outcome {
        val target = File(task.targetPath)
        val temp = File(task.tempPath)
        return try {
            target.parentFile?.mkdirs()
            kotlinx.coroutines.runBlocking { fetch(task, temp) }
            if (!validate(task, temp)) {
                temp.delete()
                queue.onComplete(task.id, validated = false)
                Outcome.Failed(task.id, "did not validate")
            } else {
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    target.writeBytes(temp.readBytes())
                    temp.delete()
                }
                val published = publish(task, target)
                queue.onComplete(task.id, validated = true)
                if (published != null) {
                    queue.onPublished(task.id, published)
                    // The private copy was only the staging file: the collection owns it now.
                    target.delete()
                } else {
                    queue.onNotInLibrary(task.id)
                }
                Outcome.Done(task.id)
            }
        } catch (error: Throwable) {
            temp.delete()
            val retrying = queue.onFailure(task.id, error.message ?: error::class.java.simpleName)
            Outcome.Failed(task.id, error.message ?: "failed", retrying)
        }
    }

    sealed class Outcome {
        data class Done(val id: String) : Outcome()
        data class Failed(val id: String, val reason: String, val retrying: Boolean = false) : Outcome()
    }

    companion object {
        /**
         * A cheap structural check: the file has bytes and starts like audio this app can play.
         * Not a decoder run - that would decode every file twice - but it catches the two things
         * that actually happen: an empty body, and an HTML error page saved with an audio name.
         */
        fun defaultValidate(file: File): Boolean {
            if (!file.exists() || file.length() < 1024L) return false
            val head = ByteArray(4)
            file.inputStream().use { it.read(head) }
            val mp4 = head[0] == 'f'.code.toByte() && head[1] == 't'.code.toByte() &&
                head[2] == 'y'.code.toByte() && head[3] == 'p'.code.toByte()
            val webm = head[0] == 0x1A.toByte() && head[1] == 0x45.toByte() &&
                head[2] == 0xDF.toByte() && head[3] == 0xA3.toByte()
            val ogg = head[0] == 'O'.code.toByte() && head[1] == 'g'.code.toByte() &&
                head[2] == 'g'.code.toByte() && head[3] == 'S'.code.toByte()
            val id3 = head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte()
            return mp4 || webm || ogg || id3
        }
    }
}
