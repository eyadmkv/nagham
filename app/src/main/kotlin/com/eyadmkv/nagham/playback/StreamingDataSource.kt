package com.eyadmkv.nagham.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import java.io.IOException

/**
 * Lets the player open a stream without ever holding a signed url.
 *
 * A queued MediaItem carries `nagham-stream://video/<id>`, and the audio is resolved here, at the
 * moment the player opens it. Two things fall out of that: a url that expired while the track sat
 * in the queue is re-resolved instead of failing, and the queue itself never contains anything
 * sensitive or long-lived.
 *
 * Which transport is decided per open. When the resolution carries a SABR session the bytes come
 * from [SabrAudioDataSource]; when it carries a url the plain http source opens that. Anything
 * that is not our scheme (a local file, an artwork request) is passed through untouched, so this
 * replaces nothing that already worked.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class StreamingDataSourceFactory(
    private val repository: StreamingRepository,
    /**
     * The upstream everything that is not ours is handed to.
     *
     * It has to be a [DefaultDataSource], not a plain http one: a local track is played from a
     * `content://media/...` uri, which [DefaultHttpDataSource] cannot open at all — it builds a
     * URL from the uri and a content scheme has no protocol. With the http source here, every
     * file on the phone failed to open with an IO error the moment the player asked for it, which
     * is the loading arc that never becomes a pause button. [DefaultDataSource] resolves
     * content, file and asset uris itself and hands http to the same tuned http source as before.
     */
    private val upstream: DataSource.Factory = DefaultDataSource.Factory(
        NaghamApp.instance,
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true),
    ),
) : DataSource.Factory {

    override fun createDataSource(): DataSource = SwitchingDataSource(repository, upstream)
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private class SwitchingDataSource(
    private val repository: StreamingRepository,
    private val upstream: DataSource.Factory,
) : DataSource {

    private val listeners = ArrayList<TransferListener>(2)
    private var delegate: DataSource? = null

    override fun addTransferListener(listener: TransferListener) {
        listeners.add(listener)
        delegate?.addTransferListener(listener)
    }

    override fun open(dataSpec: DataSpec): Long {
        delegate?.close()
        delegate = null

        val videoId = repository.videoIdOf(dataSpec.uri)
        if (videoId == null) return open(upstream.createDataSource(), dataSpec)

        val audio = try {
            repository.audioFor(videoId)
        } catch (error: Throwable) {
            throw error as? IOException ?: IOException(error.message, error)
        }

        val sabr = audio.sabr
        if (sabr != null) {
            return try {
                open(SabrAudioDataSource(sabr), dataSpec)
            } catch (failure: SabrPlaybackException) {
                // Remembered in this process only: the next attempt for this id goes to a url
                // instead of repeating a transport that just failed.
                repository.noteSabrFailed(videoId)
                throw failure
            }
        }

        val rewritten = dataSpec
            .withUri(Uri.parse(audio.url))
            .withRequestHeaders(audio.headers)
        return open(upstream.createDataSource(), rewritten)
    }

    private fun open(source: DataSource, dataSpec: DataSpec): Long {
        listeners.forEach(source::addTransferListener)
        delegate = source
        return source.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        delegate?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

    override fun getUri(): Uri? = delegate?.uri

    override fun close() {
        delegate?.close()
        delegate = null
    }
}
