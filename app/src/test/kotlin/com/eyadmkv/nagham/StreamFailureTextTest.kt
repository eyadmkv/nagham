package com.eyadmkv.nagham

import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.ui.streamFailureRes
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Every failure branch says which one it is, and says it with a resource that exists.
 *
 * The text used to be resolved through `LocalContext.current.getString(...)` inside composition,
 * which lint flags as `LocalContextGetResourceValueCall`: a lookup that re-reads the configuration
 * on every recomposition instead of asking for the string resource. The lookup is a resource id
 * now, resolved by `stringResource`. These tests hold the branches to their ids, so a new
 * [StreamFailure] cannot ship wearing someone else's sentence.
 */
class StreamFailureTextTest {

    @Test
    fun aMissingConnectionSaysConnection() {
        assertThat(streamFailureRes(StreamFailure.Offline())).isEqualTo(R.string.t_stream_offline)
    }

    @Test
    fun aBrokenRequestIsNotASignInAndNotAConnection() {
        assertThat(streamFailureRes(StreamFailure.RequestFailed("HTTP 500"))).isEqualTo(R.string.t_stream_request)
    }

    @Test
    fun aTokenProblemAsksForASignIn() {
        assertThat(streamFailureRes(StreamFailure.TokenRequired())).isEqualTo(R.string.t_stream_token)
        assertThat(streamFailureRes(StreamFailure.TokenRejected())).isEqualTo(R.string.t_stream_token)
    }

    @Test
    fun eachRestrictionSaysItsOwnReason() {
        assertThat(streamFailureRes(StreamFailure.Restricted("age"))).isEqualTo(R.string.t_stream_age)
        assertThat(streamFailureRes(StreamFailure.Restricted("explicit"))).isEqualTo(R.string.t_stream_explicit)
        assertThat(streamFailureRes(StreamFailure.Restricted("rate limited"))).isEqualTo(R.string.t_stream_busy)
        assertThat(streamFailureRes(StreamFailure.Restricted("region"))).isEqualTo(R.string.t_stream_unavailable)
    }

    @Test
    fun aRemovalIsItsOwnSentence() {
        assertThat(streamFailureRes(StreamFailure.Gone())).isEqualTo(R.string.t_stream_gone)
    }

    @Test
    fun nothingPlayableAndARefusedClientBothMeanNoAudio() {
        assertThat(streamFailureRes(StreamFailure.NoPlayableStream())).isEqualTo(R.string.t_stream_no_audio)
        assertThat(streamFailureRes(StreamFailure.ClientRejected("WEB_REMIX"))).isEqualTo(R.string.t_stream_no_audio)
    }

    @Test
    fun exhaustionReportsWhatTheLastAttemptSaid() {
        assertThat(streamFailureRes(StreamFailure.Exhausted(StreamFailure.Offline())))
            .isEqualTo(R.string.t_stream_offline)
        assertThat(streamFailureRes(StreamFailure.Exhausted(StreamFailure.Gone())))
            .isEqualTo(R.string.t_stream_gone)
        assertThat(streamFailureRes(StreamFailure.Exhausted(null))).isEqualTo(R.string.t_stream_no_audio)
    }
}
