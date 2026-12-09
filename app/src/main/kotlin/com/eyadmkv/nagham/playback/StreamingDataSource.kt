package com.eyadmkv.nagham.playback

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import com.eyadmkv.nagham.data.streaming.StreamingRepository

/**
 * Lets the player open a stream without ever holding a signed URL.
 *
 * A queued MediaItem carries `nagham-stream://video/<id>`, and the URL is resolved here, at the
 * moment the player opens it. Two things fall out of that: a URL that expired while the track sat
 * in the queue is re-resolved instead of failing, and the queue itself never contains anything
 * sensitive or long-lived.
 *
 * Anything that is not our scheme (a local file, an artwork request) is passed through untouched,
 * so this replaces nothing that already worked.
 */
class StreamingDataSourceFactory(
    private val repository: StreamingRepository,
    private val upstream: DataSource.Factory = DefaultHttpDataSource.Factory()
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(20_000)
        .setAllowCrossProtocolRedirects(true),
) : DataSource.Factory {

    override fun createDataSource(): DataSource =
        ResolvingDataSource(upstream.createDataSource()) { dataSpec: DataSpec ->
            val videoId = repository.videoIdOf(dataSpec.uri)
            if (videoId == null) {
                dataSpec
            } else {
                val audio = repository.audioFor(videoId)
                dataSpec.buildUpon()
                    .setUri(Uri.parse(audio.url))
                    .setHttpRequestHeaders(audio.headers)
                    .build()
            }
        }
}
