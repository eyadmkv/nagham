package com.eyadmkv.nagham.data.streaming

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TokenServiceTest {

    private var now = 1_000_000L

    private class FakeMinter : PoTokenMinter {
        var mints = 0
        var invalidations = 0
        var failWith: Throwable? = null

        override suspend fun mint(videoId: String, visitorData: String): RawPoToken {
            mints++
            failWith?.let { throw it }
            return RawPoToken("req-$mints", "stream-$mints", visitorData)
        }

        override suspend fun invalidateAttestation() {
            invalidations++
        }

        override suspend fun close() = Unit
    }

    @Test
    fun `one mint is shared by concurrent callers`() = runTest {
        val minter = FakeMinter()
        val service = TokenService(minter, this, clock = { now })

        val tokens = (1..4).map { async { service.token("abc", "visitor") } }.awaitAll()

        assertThat(minter.mints).isEqualTo(1)
        assertThat(tokens.all { it.getOrNull()?.streamingDataToken == "stream-1" }).isTrue()
    }

    @Test
    fun `a token is kept until it nears the end of its life`() = runTest {
        val minter = FakeMinter()
        val service = TokenService(
            minter,
            this,
            clock = { now },
            tokenLifetimeMs = 6 * 60 * 60 * 1000L,
            renewalSkewMs = 5 * 60 * 1000L,
        )

        service.token("abc", "visitor")
        now += 5 * 60 * 60 * 1000L
        service.token("abc", "visitor")
        assertThat(minter.mints).isEqualTo(1)

        now += 70 * 60 * 1000L
        service.token("abc", "visitor")
        assertThat(minter.mints).isEqualTo(2)
    }

    @Test
    fun `a failed mint is not retried in a loop`() = runTest {
        val minter = FakeMinter().apply { failWith = IllegalStateException("botguard died") }
        val service = TokenService(minter, this, clock = { now }, failureCooldownMs = 60_000L)

        val first = service.token("abc", "visitor")
        val second = service.token("abc", "visitor")
        now += 61_000L
        val third = service.token("abc", "visitor")

        assertThat(first.exceptionOrNull()).isInstanceOf(StreamFailure.TokenRequired::class.java)
        assertThat(second.exceptionOrNull()).isInstanceOf(StreamFailure.TokenRequired::class.java)
        assertThat(minter.mints).isEqualTo(2)
        assertThat(third.isFailure).isTrue()
    }

    @Test
    fun `invalidating drops every token so the next ask mints again`() = runTest {
        val minter = FakeMinter()
        val service = TokenService(minter, this, clock = { now })

        service.token("abc", "visitor")
        service.invalidate()
        service.token("abc", "visitor")

        assertThat(minter.invalidations).isEqualTo(1)
        assertThat(minter.mints).isEqualTo(2)
    }

    @Test
    fun `an empty token counts as a failed mint`() = runTest {
        val minter = object : PoTokenMinter {
            override suspend fun mint(videoId: String, visitorData: String) = RawPoToken("", "", visitorData)
            override suspend fun invalidateAttestation() = Unit
            override suspend fun close() = Unit
        }
        val service = TokenService(minter, this, clock = { now })

        val result = service.token("abc", "visitor")

        assertThat(result.exceptionOrNull()).isInstanceOf(StreamFailure.TokenRequired::class.java)
    }
}
