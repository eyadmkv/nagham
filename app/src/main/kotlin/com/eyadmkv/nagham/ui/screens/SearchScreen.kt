package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.EmptyState
import com.eyadmkv.nagham.ui.components.TrackRow

@Composable
fun SearchScreen(
    state: LibraryState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, state.library) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else state.library.tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "البحث",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("اسم أغنية، فنان، أو ألبوم") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        if (query.isBlank()) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "دوّر في مكتبتك",
                body = "النتائج بتظهر أثناء الكتابة، من غير إنترنت.",
            )
        } else if (results.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "مفيش نتيجة",
                body = "جرّب كلمة أقصر أو اسم الفنان.",
            )
        } else {
            LazyColumn(Modifier.padding(top = 8.dp)) {
                itemsIndexed(results) { index, track ->
                    TrackRow(
                        track = track,
                        index = null,
                        isCurrent = false,
                        isPlaying = false,
                        arabicDigits = arabicDigits,
                        onClick = { onPlay(results, index) },
                    )
                }
            }
        }
    }
}
