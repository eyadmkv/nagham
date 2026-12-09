package com.eyadmkv.nagham

import com.eyadmkv.nagham.download.DownloadState
import com.eyadmkv.nagham.download.DownloadTask
import com.eyadmkv.nagham.download.FileDownloadStore
import com.eyadmkv.nagham.playback.FileQueueStore
import com.eyadmkv.nagham.playback.QueueItem
import com.eyadmkv.nagham.playback.QueueSnapshot
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.nio.file.Files
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Test

/**
 * The models that go through kotlinx.serialization, round-tripped.
 *
 * 1.0.16 crashed on open because the serialization compiler plugin was never applied: the
 * @Serializable annotations were there, no serializer was generated, and the first write of the
 * download queue fell back to a reflective lookup that threw "Serializer for class 'wg0' is not
 * found". These tests fail the same way without the plugin, so the failure is caught here instead
 * of on his phone.
 */
class SerializationRoundTripTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun tempFile(): File =
        File(Files.createTempDirectory("nagham-json").toFile(), "state.json")

    @Test
    fun everyModelHasAGeneratedSerializer() {
        // Named serializers, not a runtime lookup by type. A missing generated serializer shows up
        // here as SerializationException instead of as a crash in the release build.
        assertThat(QueueSnapshot.serializer().descriptor.serialName)
            .isEqualTo("com.eyadmkv.nagham.playback.QueueSnapshot")
        assertThat(QueueItem.serializer().descriptor.serialName)
            .isEqualTo("com.eyadmkv.nagham.playback.QueueItem")
        assertThat(DownloadTask.serializer().descriptor.serialName)
            .isEqualTo("com.eyadmkv.nagham.download.DownloadTask")
        assertThat(DownloadState.serializer().descriptor.serialName)
            .isEqualTo("com.eyadmkv.nagham.download.DownloadState")
        assertThat(ListSerializer(DownloadTask.serializer()).descriptor.serialName)
            .isEqualTo("kotlin.collections.ArrayList")
    }

    @Test
    fun queueSnapshotSurvivesARoundTrip() {
        val snapshot = QueueSnapshot(
            items = listOf(
                QueueItem("a", "file:///one", "أغنية", "فنان", "ألبوم", "file:///art"),
                QueueItem("a", "file:///one", "أغنية", "فنان", "ألبوم", "file:///art"),
                QueueItem("b", "https://example.test/two"),
            ),
            index = 2,
            positionMs = 91_500L,
            shuffle = true,
            repeatMode = 2,
            orderBeforeShuffle = listOf("b", "a", "a"),
        )
        val text = json.encodeToString(QueueSnapshot.serializer(), snapshot)
        val back = json.decodeFromString(QueueSnapshot.serializer(), text)
        assertThat(back).isEqualTo(snapshot)
        // The duplicate occurrence keeps its own identity and the position is per occurrence.
        assertThat(back.items[0]).isEqualTo(back.items[1])
        assertThat(back.items[2].artworkUri).isNull()
    }

    @Test
    fun emptyQueueSnapshotSurvivesARoundTrip() {
        val snapshot = QueueSnapshot()
        val text = json.encodeToString(QueueSnapshot.serializer(), snapshot)
        assertThat(json.decodeFromString(QueueSnapshot.serializer(), text)).isEqualTo(snapshot)
        assertThat(json.decodeFromString(QueueSnapshot.serializer(), text).isEmpty).isTrue()
    }

    @Test
    fun downloadQueueSurvivesARoundTripThroughItsFile() {
        val file = tempFile()
        val store = FileDownloadStore(file)
        val tasks = listOf(
            DownloadTask("q", "قمر", "فنان", "/music/q.m4a"),
            DownloadTask("r", "رد", "فنان", "/music/r.m4a", DownloadState.Running, attempts = 1, bytes = 12),
            DownloadTask("s", "شمس", "فنان", "/music/s.m4a", DownloadState.Done, bytes = 999, totalBytes = 999),
            DownloadTask("t", "تين", "فنان", "/music/t.m4a", DownloadState.Failed, attempts = 3, error = "HTTP 403"),
        )
        store.save(tasks)
        assertThat(store.load()).isEqualTo(tasks)
        assertThat(store.load().map { it.state })
            .containsExactly(DownloadState.Queued, DownloadState.Running, DownloadState.Done, DownloadState.Failed)
    }

    @Test
    fun playbackQueueSurvivesARoundTripThroughItsFile() {
        val file = tempFile()
        val store = FileQueueStore(file)
        val snapshot = QueueSnapshot(
            items = listOf(QueueItem("x", "file:///x", "عنوان")),
            index = 0,
            positionMs = 4_000L,
        )
        store.save(snapshot)
        assertThat(store.load()).isEqualTo(snapshot)
    }

    @Test
    fun aMissingFileIsNotACrash() {
        assertThat(FileDownloadStore(tempFile()).load()).isEmpty()
        assertThat(FileQueueStore(tempFile()).load()).isNull()
    }

    @Test
    fun aCorruptFileIsNotACrash() {
        // A half-written or hand-edited file must leave the app running with an empty queue.
        val file = tempFile()
        file.writeText("{ not json at all")
        assertThat(FileDownloadStore(file).load()).isEmpty()
        assertThat(FileQueueStore(file).load()).isNull()
    }

    @Test
    fun aNewerFileWithUnknownKeysStillLoads() {
        // A build that added a field must not make the next build throw on its own queue.
        val file = tempFile()
        file.writeText(
            """[{"id":"z","title":"ز","artist":"ف","targetPath":"/m/z.m4a","futureField":1}]""",
        )
        val loaded = FileDownloadStore(file).load()
        assertThat(loaded).hasSize(1)
        assertThat(loaded.single().id).isEqualTo("z")
        assertThat(loaded.single().state).isEqualTo(DownloadState.Queued)
    }
}
