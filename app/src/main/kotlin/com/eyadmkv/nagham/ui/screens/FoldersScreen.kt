package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.EmptyState
import com.eyadmkv.nagham.ui.formatBytes
import com.eyadmkv.nagham.ui.formatCount

@Composable
fun FoldersScreen(
    state: LibraryState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
) {
    val library = state.library
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Text("المجلدات", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onRescan) {
                Icon(Icons.Rounded.Refresh, contentDescription = "إعادة مسح المكتبة")
            }
        }
        if (library.folders.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Refresh,
                title = "مفيش مجلدات",
                body = "اعمل إعادة مسح بعد ما تنقل ملفاتك.",
            )
        } else {
            Text(
                "${formatCount(library.folders.size, arabicDigits)} مجلد · ${formatBytes(library.totalBytes, arabicDigits)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            LazyColumn(Modifier.padding(top = 8.dp)) {
                items(library.folders.size) { i ->
                    val folder = library.folders[i]
                    val tracks = library.tracks.filter { it.folder == folder.name }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(tracks, 0) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(folder.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${formatCount(folder.trackCount, arabicDigits)} أغنية · ${formatBytes(folder.size, arabicDigits)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
