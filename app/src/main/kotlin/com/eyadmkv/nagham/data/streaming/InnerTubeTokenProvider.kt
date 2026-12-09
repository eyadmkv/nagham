package com.eyadmkv.nagham.data.streaming

import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind

/**
 * Connects [TokenService] to the library's token contract.
 *
 * The library asks for a token when it needs one and gets null when the mint did not happen; it
 * then reports a login-required response, which the client classifies as [StreamFailure.TokenRequired]
 * rather than as a dead track. That is the whole point of keeping this adapter so small.
 */
class InnerTubeTokenProvider(private val tokens: TokenService) : TokenProvider {

    override val capabilities: TokenProviderCapabilities =
        TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
            usesWebView = true,
        )

    override suspend fun getPoToken(videoId: String, visitorData: String, cookie: String?): PoTokenResult? {
        val minted = tokens.token(videoId, visitorData).getOrNull() ?: return null
        return PoTokenResult(
            playerRequestToken = minted.playerRequestToken,
            streamingDataToken = minted.streamingDataToken,
            visitorData = minted.visitorData,
        )
    }

    override suspend fun prewarm(cookie: String?) = Unit

    override suspend fun invalidateAttestation() = tokens.invalidate()

    override suspend fun close() = tokens.close()
}
