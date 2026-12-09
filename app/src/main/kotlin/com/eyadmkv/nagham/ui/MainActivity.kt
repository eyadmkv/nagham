package com.eyadmkv.nagham.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.screens.FoldersScreen
import com.eyadmkv.nagham.ui.screens.HomeScreen
import com.eyadmkv.nagham.ui.screens.LibraryScreen
import com.eyadmkv.nagham.ui.screens.NowPlayingScreen
import com.eyadmkv.nagham.ui.screens.SearchScreen
import com.eyadmkv.nagham.ui.screens.SettingsScreen
import com.eyadmkv.nagham.ui.theme.NaghamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NaghamTheme {
                NaghamRoot()
            }
        }
    }
}

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
private fun NaghamRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as NaghamApp
    val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory(app))
    val state by vm.state.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val player by vm.playback.collectAsState()

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setPermission(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
        vm.setPermission(granted)
        if (!granted) launcher.launch(audioPermission())
        app.playback.connect()
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                if (player.title.isNotEmpty()) {
                    MiniPlayer(
                        title = player.title,
                        artist = player.artist,
                        artUri = player.artUri,
                        progress = player.progress,
                        isPlaying = player.isPlaying,
                        onToggle = { vm.playbackConnection().toggle() },
                        onClick = { nav.navigate("player") },
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    NavigationBarItem(
                        selected = route == "home",
                        onClick = { nav.navigate("home") { launchSingleTop = true } },
                        icon = { Icon(Icons.Rounded.Headphones, contentDescription = null) },
                        label = { Text("استمع") },
                    )
                    NavigationBarItem(
                        selected = route == "library",
                        onClick = { nav.navigate("library") { launchSingleTop = true } },
                        icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null) },
                        label = { Text("المكتبة") },
                    )
                    NavigationBarItem(
                        selected = route == "search",
                        onClick = { nav.navigate("search") { launchSingleTop = true } },
                        icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text("البحث") },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    state = state,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onOpenLibrary = { nav.navigate("library") { launchSingleTop = true } },
                    onOpenFolders = { nav.navigate("folders") },
                    onOpenSettings = { nav.navigate("settings") },
                    onRequestPermission = { launcher.launch(audioPermission()) },
                )
            }
            composable("library") {
                LibraryScreen(
                    state = state,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onRequestPermission = { launcher.launch(audioPermission()) },
                )
            }
            composable("search") {
                SearchScreen(
                    state = state,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                )
            }
            composable("folders") {
                FoldersScreen(
                    state = state,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onRescan = { vm.refresh() },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("settings") {
                SettingsScreen(
                    prefs = prefs,
                    state = state,
                    onBack = { nav.popBackStack() },
                    onRescan = { vm.refresh() },
                )
            }
            composable("player") {
                NowPlayingScreen(
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onBack = { nav.popBackStack() },
                    onToggle = { vm.playbackConnection().toggle() },
                    onNext = { vm.playbackConnection().next() },
                    onPrevious = { vm.playbackConnection().previous() },
                    onSeek = { vm.playbackConnection().seekToFraction(it) },
                    onShuffle = { vm.playbackConnection().toggleShuffle() },
                    onRepeat = { vm.playbackConnection().cycleRepeat() },
                )
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    title: String,
    artist: String,
    artUri: String?,
    progress: Float,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Artwork(uri = artUri, size = 44.dp, corner = 4.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
