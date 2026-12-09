package com.eyadmkv.nagham

import com.eyadmkv.nagham.download.DownloadQueue
import com.eyadmkv.nagham.download.DownloadState
import com.eyadmkv.nagham.download.DownloadStore
import com.eyadmkv.nagham.download.DownloadTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadQueueTest {

    private class MemoryStore : DownloadStore {
        var saved: List<DownloadTask> = emptyList()
        var writes = 0
        override fun load(): List<DownloadTask> = saved
        override fun save(tasks: List<DownloadTask>) {
            saved = tasks
            writes++
        }
    }

    private fun task(id: String) = DownloadTask(id = id, title = "t$id", artist = "a", targetPath = "/music/$id.m4a")

    @Test
    fun enqueueIsOnDiskBeforeItReturns() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        assertEquals(1, store.saved.count { it.id == "1" })
        assertTrue(store.writes >= 2)
    }

    @Test
    fun aTaskThatWasRunningWhenTheProcessDiedGoesBackInLine() {
        val store = MemoryStore()
        store.saved = listOf(task("1").copy(state = DownloadState.Running, bytes = 900L))
        val queue = DownloadQueue(store)
        queue.restore()
        assertEquals(DownloadState.Queued, queue.task("1")?.state)
        assertEquals(0L, queue.task("1")?.bytes)
    }

    @Test
    fun threeAttemptsThenFailed() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        assertTrue(queue.onFailure("1", "http 403"))
        assertEquals(DownloadState.Queued, queue.task("1")?.state)
        queue.next()
        assertTrue(queue.onFailure("1", "http 403"))
        queue.next()
        assertFalse(queue.onFailure("1", "http 403"))
        assertEquals(DownloadState.Failed, queue.task("1")?.state)
        assertEquals(1, queue.failed.size)
    }

    @Test
    fun anUnvalidatedFileIsAFailureNotADownload() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        queue.onComplete("1", validated = false)
        assertEquals(DownloadState.Queued, queue.task("1")?.state)
        assertTrue(queue.visible.none { it.state == DownloadState.Done })
    }

    @Test
    fun aValidatedFileIsDone() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        queue.onComplete("1", validated = true)
        assertEquals(DownloadState.Done, queue.task("1")?.state)
    }

    @Test
    fun aMetadataFailureKeepsTheFinishedAudio() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        queue.onComplete("1", validated = true)
        queue.onMetadataFailure("1")
        assertEquals(DownloadState.Done, queue.task("1")?.state)
        assertEquals("metadata not written", queue.task("1")?.error)
    }

    @Test
    fun theTemporaryFileIsNeverInTheVisibleList() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        assertTrue(queue.visible.none { it.targetPath.endsWith(DownloadTask.TEMP_SUFFIX) })
        assertTrue(queue.task("1")!!.tempPath.endsWith(DownloadTask.TEMP_SUFFIX))
    }

    @Test
    fun progressDoesNotRewriteTheQueueOnEveryTick() {
        val store = MemoryStore()
        val queue = DownloadQueue(store)
        queue.restore()
        queue.enqueue(task("1"))
        queue.next()
        val writes = store.writes
        repeat(50) { queue.onProgress("1", it * 1000L, 500_000L) }
        assertEquals(writes, store.writes)
        assertEquals(49_000L, queue.task("1")?.bytes)
    }
}
