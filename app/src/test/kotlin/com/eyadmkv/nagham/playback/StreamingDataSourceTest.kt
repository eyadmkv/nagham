/*
 * Written for Nagham on 2026-12-10. Covers the player's data source (playback/StreamingDataSource.kt).
 *
 * A local track is a `content://media/external/audio/media/<id>` item, and the player opens every
 * item through this one factory. When the factory's upstream was a plain http source, nothing on
 * the phone could be opened at all: the http source builds a URL from the uri, and a content uri
 * has no protocol. The item never prepared, so the screen sat at 0:00 with the control spinning.
 *
 * These two tests open the same local uri through both upstreams, which is the difference without
 * a device: the one the player installs now returns the file's bytes, and the one the shipped build
 * used fails to open it.
 */
package com.eyadmkv.nagham.playback

import android.content.ContentProvider
import android.content.ContentValues
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreamingDataSourceTest {

    @get:Rule
    val temp = TemporaryFolder()

    /**
     * A repository that knows no stream for any uri, the way one behaves for a file on the phone.
     * Left relaxed it answers `videoIdOf` with an empty string, which is not null, so the switching
     * source takes the local file for a stream, asks for its audio, and pulls from a mocked
     * transport until the heap runs out.
     */
    private fun fileOnlyRepository(): StreamingRepository =
        mockk<StreamingRepository>(relaxed = true) { every { videoIdOf(any()) } returns null }

    /** The one uri a local track is played from. */
    private val localUri = Uri.parse("content://nagham.test/audio/1")

    private fun localFile(): File = temp.newFile("track.m4a").apply {
        writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
    }

    /*
     * Both cases carry a timeout. A fixture that lies should fail in a minute rather than pull
     * from a mocked transport until the heap runs out: the OOM that cost two CI runs and left a
     * worker wedged for 25 minutes started here, and nothing in the harness noticed.
     */
    @Test(timeout = 60_000)
    fun aLocalFileOpensThroughTheUpstreamThePlayerInstalls() {
        val file = localFile()
        Robolectric.setupContentProvider(LocalAudioProvider::class.java, "nagham.test")
        LocalAudioProvider.served = file

        val source = StreamingDataSourceFactory(fileOnlyRepository())
            .createDataSource()
        try {
            val length = source.open(DataSpec(localUri))
            assertThat(length).isEqualTo(file.length())
            val buffer = ByteArray(file.length().toInt())
            assertThat(source.read(buffer, 0, buffer.size)).isEqualTo(buffer.size)
            assertThat(buffer.toList().map { it.toInt() })
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8).inOrder()
        } finally {
            source.close()
        }
    }

    @Test(timeout = 60_000)
    fun theHttpOnlyUpstreamTheShippedBuildUsedCannotOpenOne() {
        val file = localFile()
        Robolectric.setupContentProvider(LocalAudioProvider::class.java, "nagham.test")
        LocalAudioProvider.served = file

        val shipped = StreamingDataSourceFactory(
            fileOnlyRepository(),
            DefaultHttpDataSource.Factory(),
        ).createDataSource()
        val error = runCatching { shipped.open(DataSpec(localUri)) }.exceptionOrNull()
        shipped.close()

        assertThat(error).isInstanceOf(IOException::class.java)
    }

    /** Serves one file for the whole test, the way MediaStore serves a track. */
    class LocalAudioProvider : ContentProvider() {

        override fun onCreate(): Boolean = true

        override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? {
            val file = served ?: return null
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            return AssetFileDescriptor(fd, 0, file.length())
        }

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?,
        ): Cursor? = null

        override fun getType(uri: Uri): String = "audio/mp4"

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?,
        ): Int = 0

        companion object {
            var served: File? = null
        }
    }
}
