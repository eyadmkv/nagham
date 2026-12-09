package com.eyadmkv.nagham.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.eyadmkv.nagham.R
import com.eyadmkv.nagham.data.streaming.StreamFailure

/**
 * Why a track did not play, in the language the app is in.
 *
 * A blocked track, an age gate, a removal, a missing connection and a playback check that needs
 * another try are different things to a person holding the phone, and "unavailable" for all of
 * them is the answer that makes the app look broken. Every branch here says which one it is.
 */
@StringRes
fun streamFailureRes(failure: StreamFailure): Int = when (failure) {
    is StreamFailure.Offline -> R.string.t_stream_offline
    is StreamFailure.RequestFailed -> R.string.t_stream_request
    is StreamFailure.TokenRequired, is StreamFailure.TokenRejected -> R.string.t_stream_token
    is StreamFailure.Restricted -> when (failure.reason) {
        "age" -> R.string.t_stream_age
        "explicit" -> R.string.t_stream_explicit
        "rate limited" -> R.string.t_stream_busy
        else -> R.string.t_stream_unavailable
    }
    is StreamFailure.Gone -> R.string.t_stream_gone
    is StreamFailure.NoPlayableStream, is StreamFailure.ClientRejected -> R.string.t_stream_no_audio
    is StreamFailure.Exhausted -> failure.last?.let(::streamFailureRes) ?: R.string.t_stream_no_audio
}

@Composable
fun streamFailureText(failure: StreamFailure): String =
    LocalContext.current.getString(streamFailureRes(failure))
