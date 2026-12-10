package com.eyadmkv.nagham

import com.eyadmkv.nagham.download.DownloadQueue
import com.eyadmkv.nagham.download.DownloadState
import com.eyadmkv.nagham.download.DownloadStore
import com.eyadmkv.nagham.download.DownloadTask
import com.eyadmkv.nagham.download.DownloadWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadWorkerTest {

    @get:Rule val folder = TemporaryFolder()

    private class MemoryStore : DownloadStore {
        var saved: List<DownloadTask> = emptyList()
        override fun load(): List<DownloadTask> = saved
        override fun save(tasks: List<DownloadTask>) { saved = tasks }
    }

    private fun ftyp(): ByteArray = byteArrayOf(
        'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
    ) + ByteArray(2048)

    private fun queueWith(id: String = "1"): Pair<DownloadQueue, DownloadTask> {
        val queue = DownloadQueue(MemoryStore())
        queue.restore()
        val task = DownloadTask(id, "t", "a", File(folder.root, "$id.m4a").path)
        queue.enqueue(task)
        return queue to task
    }

    @Test
    fun aGoodDownloadIsPublishedAndTheTemporaryFileIsGone() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(queue, fetch = { _, file -> file.writeBytes(ftyp()) })
        val outcomes = worker.drain()
        assertEquals(1, outcomes.size)
        assertTrue(outcomes[0] is DownloadWorker.Outcome.Done)
        assertTrue(File(task.targetPath).exists())
        assertFalse(File(task.tempPath).exists())
        assertEquals(DownloadState.Done, queue.task(task.id)?.state)
    }

    @Test
    fun aBodyThatIsNotAudioIsNotPublished() {
        val (queue, task) = queueWith()
        val html = "<!doctype html><html><body>denied</body></html>".toByteArray() + ByteArray(2048)
        val worker = DownloadWorker(queue, fetch = { _, file -> file.writeBytes(html) })
        val outcome = worker.drain().single()
        assertTrue(outcome is DownloadWorker.Outcome.Failed)
        assertFalse(File(task.targetPath).exists())
        assertFalse(File(task.tempPath).exists())
        assertEquals(DownloadState.Queued, queue.task(task.id)?.state)
    }

    @Test
    fun aThrownFetchCountsAsOneAttempt() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(queue, fetch = { _, _ -> error("http 403") })
        val outcome = worker.drain().single()
        assertTrue(outcome is DownloadWorker.Outcome.Failed)
        assertTrue((outcome as DownloadWorker.Outcome.Failed).retrying)
        assertEquals(1, queue.task(task.id)?.attempts)
        assertFalse(File(task.tempPath).exists())
    }

    @Test
    fun itGivesUpAfterThreeAttempts() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(queue, fetch = { _, _ -> error("http 403") })
        repeat(3) { worker.drain() }
        assertEquals(DownloadState.Failed, queue.task(task.id)?.state)
        assertEquals(3, queue.task(task.id)?.attempts)
    }

    @Test
    fun aPublishedDownloadKeepsItsUriAndLetsGoOfThePrivateCopy() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(
            queue,
            fetch = { _, file -> file.writeBytes(ftyp()) },
            publish = { _, _ -> "content://media/external/audio/media/42" },
        )
        assertTrue(worker.drain().single() is DownloadWorker.Outcome.Done)
        assertEquals(
            "content://media/external/audio/media/42",
            queue.task(task.id)?.publishedUri,
        )
        // The bytes live in the media collection now; a second private copy would be a second
        // file the library does not know about and removal would not delete.
        assertFalse(File(task.targetPath).exists())
        assertEquals(DownloadState.Done, queue.task(task.id)?.state)
        assertEquals(null, queue.task(task.id)?.error)
    }

    @Test
    fun aDownloadThatCannotBePublishedSaysSoAndKeepsItsFile() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(queue, fetch = { _, file -> file.writeBytes(ftyp()) })
        assertTrue(worker.drain().single() is DownloadWorker.Outcome.Done)
        assertTrue(File(task.targetPath).exists())
        assertEquals(null, queue.task(task.id)?.publishedUri)
        // Done but honest: the song is on the device and the library will not list it.
        assertTrue(queue.task(task.id)?.error?.isNotBlank() == true)
    }

    @Test
    fun anEmptyBodyIsNotAudio() {
        val (queue, task) = queueWith()
        val worker = DownloadWorker(queue, fetch = { _, file -> file.writeBytes(ByteArray(0)) })
        worker.drain()
        assertFalse(File(task.targetPath).exists())
        assertTrue(queue.task(task.id)?.state != DownloadState.Done)
    }
}
