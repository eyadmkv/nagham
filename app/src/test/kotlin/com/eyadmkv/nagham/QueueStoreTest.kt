package com.eyadmkv.nagham

import com.eyadmkv.nagham.playback.FileQueueStore
import com.eyadmkv.nagham.playback.QueueCheckpoint
import com.eyadmkv.nagham.playback.QueueItem
import com.eyadmkv.nagham.playback.QueueSnapshot
import com.eyadmkv.nagham.playback.ShuffleRestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueStoreTest {

    private fun item(id: String) = QueueItem(mediaId = id, uri = "u/$id", title = id)

    @Test
    fun aCheckpointIsDueEveryFiveSeconds() {
        assertFalse(QueueCheckpoint.due(lastSavedMs = 10_000L, currentMs = 14_999L))
        assertTrue(QueueCheckpoint.due(lastSavedMs = 10_000L, currentMs = 15_000L))
        assertTrue(QueueCheckpoint.due(lastSavedMs = 10_000L, currentMs = 5_000L))
    }

    @Test
    fun aForcedCheckpointIsAlwaysDue() {
        assertTrue(QueueCheckpoint.due(lastSavedMs = 10_000L, currentMs = 10_100L, force = true))
    }

    @Test
    fun theFirstCheckpointIsAlwaysDue() {
        assertTrue(QueueCheckpoint.due(lastSavedMs = -1L, currentMs = 0L))
    }

    @Test
    fun unShufflingPutsTheSavedOrderBack() {
        val items = listOf(item("c"), item("a"), item("b"))
        val restored = ShuffleRestore.restore(listOf("a", "b", "c"), items)
        assertEquals(listOf("a", "b", "c"), restored?.map { it.mediaId })
    }

    @Test
    fun aChangedQueueIsNotGuessedAt() {
        val items = listOf(item("a"), item("b"))
        assertNull(ShuffleRestore.restore(listOf("a", "b", "c"), items))
        assertNull(ShuffleRestore.restore(listOf("a", "z"), items))
        assertNull(ShuffleRestore.restore(emptyList(), items))
    }

    @Test
    fun aClearedQueueCannotBeLoadedBack() {
        val file = java.io.File.createTempFile("queue", ".json")
        val store = FileQueueStore(file)
        assertTrue(store.save(QueueSnapshot(items = listOf(item("a"), item("b")), index = 1, positionMs = 5_000L)))
        assertEquals(2, store.load()?.items?.size)
        // A write cut off mid-rename leaves its staging file holding the same queue.
        val staging = java.io.File(file.path + ".tmp")
        staging.writeText("""{"items":[{"mediaId":"a","uri":"u/a"}]}""")
        store.clear()
        assertNull(store.load())
        assertFalse(staging.exists())
        file.delete()
    }

    @Test
    fun aSnapshotKeepsOnePositionPerOccurrence() {
        val snapshot = QueueSnapshot(
            items = listOf(item("a"), item("b"), item("a")),
            index = 2,
            positionMs = 42_000L,
            shuffle = true,
            repeatMode = 1,
        )
        assertEquals(3, snapshot.items.size)
        assertEquals("a", snapshot.items[snapshot.index].mediaId)
        assertEquals(42_000L, snapshot.positionMs)
        assertFalse(snapshot.isEmpty)
    }
}
