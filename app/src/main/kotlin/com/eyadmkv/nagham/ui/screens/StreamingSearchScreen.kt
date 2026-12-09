package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.streaming.RemotePage
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlinx.coroutines.launch

/**
 * Streaming search: one field, the songs YouTube Music returns, and nothing else.
 *
 * It owns its state on purpose. The library screen keeps answering for local files, and a failed
 * search says why (offline, needs a fresh token, unavailable) instead of looking like "no results".
 * Render: needs a mockup before this ships (AGENTS.md, mockup parity).
 */
@Composable
fun StreamingSearchScreen(
    onPlay: (List<RemoteSong>, Int) -> Unit,
    onBack: () -> Unit,
    arabicDigits: Boolean = true,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val streaming = remember { NaghamApp.instance.streaming }

    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<RemoteSong>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun run(text: String) {
        if (text.isBlank() || busy) return
        busy = true
        message = null
        keyboard?.hide()
        scope.launch {
            val outcome = streaming.search(text)
            busy = false
            results = outcome.getOrDefault(RemotePage(emptyList())).songs
            message = outcome.exceptionOrNull()?.let { failureText(it) }
                ?: if (results.isEmpty()) S.t_stream_empty else null
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        LazyColumn(Modifier.fillMaxSize().padding(top = topInset)) {
            item {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconBtn(Ic.chevronRight, S.s178, onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }
            item {
                Text(
                    S.t_stream_search,
                    style = NaghamType.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                )
            }
            item {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(S.t_stream_hint, style = NaghamType.listSub) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { run(query) }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            message?.let { text ->
                item {
                    Text(
                        text,
                        style = NaghamType.listSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            }
            itemsIndexed(results, key = { _, song -> song.videoId }) { index, song ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(results, index) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(uri = song.thumbnailUrl, size = 44.dp)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(
                            song.title,
                            style = NaghamType.listTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(song.artist.takeIf { it.isNotBlank() }, song.album)
                                .joinToString(" · "),
                            style = NaghamType.listSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (song.durationMs > 0) {
                        Text(
                            formatDuration(song.durationMs, arabicDigits),
                            style = NaghamType.listSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Box(Modifier.height(bottomPadding)) }
        }
    }
}

/**
 * A failure in words a person can act on. A token problem is ours and says so; a removed track is
 * the track's; no network is no network.
 */
private fun failureText(error: Throwable): String = when (error) {
    is StreamFailure.Offline -> S.t_stream_offline
    is StreamFailure.TokenRequired, is StreamFailure.TokenRejected -> S.t_stream_token
    is StreamFailure.Restricted, is StreamFailure.Gone -> S.t_stream_empty
    else -> S.t_stream_token
}
