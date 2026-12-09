package com.eyadmkv.nagham

import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.data.streaming.toStreamFailure
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * "This needs a connection" has one meaning: the device has no network.
 *
 * It shipped meaning "something went wrong", because every throwable that was not already a
 * [StreamFailure] was mapped to [StreamFailure.Offline]. A search on a phone with full signal then
 * said the phone was offline. These tests hold the line.
 */
class StreamFailureMappingTest {

    @Test
    fun aGenericFailureIsNotOffline() {
        val mapped = IllegalStateException("HTTP 403 from youtubei").toStreamFailure()
        assertThat(mapped).isInstanceOf(StreamFailure.RequestFailed::class.java)
        assertThat(mapped).isNotInstanceOf(StreamFailure.Offline::class.java)
    }

    @Test
    fun aParseFailureIsNotOffline() {
        val mapped = IllegalArgumentException("Unexpected char at 12").toStreamFailure()
        assertThat(mapped).isInstanceOf(StreamFailure.RequestFailed::class.java)
    }

    @Test
    fun anAlreadyClassifiedFailureKeepsItsBranch() {
        val offline = StreamFailure.Offline()
        assertThat(offline.toStreamFailure()).isSameInstanceAs(offline)
        val token = StreamFailure.TokenRequired()
        assertThat(token.toStreamFailure()).isSameInstanceAs(token)
    }

    @Test
    fun aFailedRequestIsWorthRetryingAndIsNotTheTracksFault() {
        val failed = StreamFailure.RequestFailed("http 500")
        assertThat(failed.retryable).isTrue()
        assertThat(failed.tokenProblem).isFalse()
        assertThat(failed.forgetsQuickly).isFalse()
    }

    @Test
    fun theFailedRequestBranchCarriesWhy() {
        val cause = java.io.IOException("broken pipe")
        val failed = StreamFailure.RequestFailed("IOException", cause)
        assertThat(failed.reason).isEqualTo("IOException")
        assertThat(failed.cause).isSameInstanceAs(cause)
        assertThat(failed.message).contains("request failed")
    }
}
