package com.eyadmkv.nagham.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.eyadmkv.nagham.BuildConfig
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.ui.components.Destination
import com.eyadmkv.nagham.ui.components.NaghamScaffold
import com.eyadmkv.nagham.ui.screens.AboutScreen
import com.eyadmkv.nagham.ui.screens.CreditsScreen
import com.eyadmkv.nagham.ui.screens.AlbumScreen
import com.eyadmkv.nagham.ui.screens.AccountScreen
import com.eyadmkv.nagham.ui.screens.ArtistScreen
import com.eyadmkv.nagham.ui.screens.DownloadsScreen
import com.eyadmkv.nagham.ui.screens.RadioScreen
import com.eyadmkv.nagham.ui.screens.RadioStation
import com.eyadmkv.nagham.ui.screens.FirstRunScreen
import com.eyadmkv.nagham.ui.screens.FolderContentsScreen
import com.eyadmkv.nagham.ui.screens.FoldersScreen
import com.eyadmkv.nagham.ui.screens.LyricsScreen
import com.eyadmkv.nagham.ui.screens.HomeScreen
import com.eyadmkv.nagham.ui.screens.LibraryScreen
import com.eyadmkv.nagham.data.player.SongAdapter
import com.eyadmkv.nagham.ui.player.PlayerScreen
import com.eyadmkv.nagham.ui.player.installNaghamPlayerHost
import com.eyadmkv.nagham.ui.player.playerScreenState
import com.eyadmkv.nagham.ui.screens.PaletteCustomScreen
import com.eyadmkv.nagham.ui.screens.PaletteScreen
import com.eyadmkv.nagham.ui.screens.PlaylistScreen
import com.eyadmkv.nagham.ui.screens.QueueScreen
import com.eyadmkv.nagham.data.streaming.BrowseKind
import com.eyadmkv.nagham.ui.screens.BrowseScreen
import com.eyadmkv.nagham.ui.screens.SearchScreen
import com.eyadmkv.nagham.ui.screens.SettingsScreen
import com.eyadmkv.nagham.ui.screens.sheets.AddToPlaylistSheet
import com.eyadmkv.nagham.ui.screens.sheets.LyricsSheetEmpty
import com.eyadmkv.nagham.ui.screens.sheets.NewPlaylistSheet
import com.eyadmkv.nagham.ui.screens.sheets.RowSheet
import com.eyadmkv.nagham.ui.screens.sheets.RowTarget
import com.eyadmkv.nagham.ui.screens.sheets.PlaylistChoice
import com.eyadmkv.nagham.ui.screens.sheets.SleepTimerSheet
import com.eyadmkv.nagham.ui.screens.sheets.TimerChoice
import com.eyadmkv.nagham.ui.theme.currentThemeArtwork
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.eyadmkv.nagham.ui.theme.Palettes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NaghamRoot()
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
    installNaghamPlayerHost(app)
    installNaghamAppUi()
    val prefs by vm.prefs.collectAsState()
    val player by vm.playback.collectAsState()
    val update by vm.update.collectAsState()
    val updateChecked by vm.updateChecked.collectAsState()
    val updateProgress by vm.updateProgress.collectAsState()
    val updateError by vm.updateError.collectAsState()
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val playlists by vm.playlists.collectAsState()
    val playlistCounts by vm.playlistCounts.collectAsState()
    val words by vm.lyrics.collectAsState()
    val wordsLookup by vm.lyricsLookup.collectAsState()
    // The artist lookup behind a credit line is a request; the player is closed before it runs, so
    // this scope outlives the tap and the answer still opens the page.
    val navScope = androidx.compose.runtime.rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setPermission(granted)
    }

    // Android 8 and 9 need the write permission as well, because a download is published by
    // writing it into the public Music folder there. Its answer does not change what the library
    // can read, so it is asked through its own launcher and only where it is needed.
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
        vm.setPermission(granted)
        if (!granted) launcher.launch(audioPermission())
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val canWrite = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            if (!canWrite) writeLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        app.playback.connect()
        vm.checkForUpdate()
    }

    if (Localized.locale != prefs.locale) Localized.locale = prefs.locale
    val nav = rememberNavController()
    // The screen the player is on, resolved once for the favourite toggle.
    var downloadsFilter by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0) }
    // The row whose overflow sheet is open. Held here rather than in the screen so the sheet can
    // cover the whole window, the way every other sheet in the app does.
    var rowTarget by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<RowTarget?>(null) }
    // Which source another screen asked the search tab for, and the screen's acknowledgement.
    var searchSourceRequest by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var playerSharedAxis by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // The track that is playing, found by the id the player itself holds rather than by its
    // title: two files can share a name, and matching on the title showed the wrong artist,
    // artwork and favourite star for the second one. A stream's id is a video id and matches no
    // library row, so it falls back to nothing rather than to a same-titled file.
    val currentTrack = player.mediaId?.let { id ->
        state.library.tracks.firstOrNull { it.id.toString() == id }
    }
    val currentTrackId = currentTrack?.id
    val cycleSort: () -> Unit = {
        vm.setSortOrder(when (prefs.sortOrder) { "title" -> "artist"; "artist" -> "recent"; else -> "title" })
    }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val active = when (route) {
        "library" -> Destination.Library
        "search" -> Destination.Search
        "settings" -> Destination.Settings
        else -> Destination.Listen
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    NaghamTheme(
        palette = prefs.palette,
        customAccent = prefs.customAccent,
        playingArtwork = currentThemeArtwork(prefs.followArtwork, player.artUri, currentTrack?.artUri),
        reduceArtworkMotion = prefs.reduceMotion,
    ) {
    NaghamScaffold(
        active = active,
        player = player,
        onSelect = { destination -> nav.navigate(destination.route) { launchSingleTop = true } },
        onTogglePlay = { vm.playbackConnection().toggle() },
        onNext = { vm.playbackConnection().next() },
        onOpenPlayer = {
            // An album sleeve slides the player in on the shared X axis; the capsule morphs instead.
            playerSharedAxis =
                com.eyadmkv.nagham.ui.components.ContainerOrigin.kind ==
                    com.eyadmkv.nagham.ui.components.ContainerOrigin.Kind.Sleeve &&
                    com.eyadmkv.nagham.ui.components.ContainerOrigin.rect != null
            nav.navigate("player") { launchSingleTop = true }
        },
        showBar = route != "player" && route != "about" && route?.startsWith("sheet/") != true,
        bottomInset = bottomInset,
        reduceMotion = prefs.reduceMotion,
    ) {
        // One rule for every destination: pushes slide in the direction of travel and pops mirror
        // them; tabs, which are siblings, cross-fade; reduce motion snaps. The player keeps its own
        // sleeve transition below.
        val navRtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
            androidx.compose.ui.unit.LayoutDirection.Rtl
        NavHost(
            navController = nav,
            startDestination = "home",
            // The host paints the surface itself. A destination that is fading in while another
            // fades out used to leave a hole down to the window, and the window is black, which is
            // the flash on collapse. With an opaque surface behind them there is nothing to see.
            modifier = androidx.compose.ui.Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            enterTransition = {
                com.eyadmkv.nagham.ui.components.NavMotion.enter(
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(initialState.destination.route),
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(targetState.destination.route),
                    prefs.reduceMotion,
                    navRtl,
                )
            },
            exitTransition = {
                com.eyadmkv.nagham.ui.components.NavMotion.exit(
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(initialState.destination.route),
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(targetState.destination.route),
                    prefs.reduceMotion,
                    navRtl,
                )
            },
            popEnterTransition = {
                com.eyadmkv.nagham.ui.components.NavMotion.enter(
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(initialState.destination.route),
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(targetState.destination.route),
                    prefs.reduceMotion,
                    navRtl,
                )
            },
            popExitTransition = {
                com.eyadmkv.nagham.ui.components.NavMotion.exit(
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(initialState.destination.route),
                    com.eyadmkv.nagham.ui.components.NavMotion.depth(targetState.destination.route),
                    prefs.reduceMotion,
                    navRtl,
                )
            },
        ) {
            composable("home") {
                HomeScreen(
                    state = state,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onPlayAlbum = { album ->
                        val tracks = state.library.tracks.filter { it.albumId == album.id }
                        if (tracks.isNotEmpty()) vm.play(tracks, 0)
                    },
                    onOpenLibrary = { nav.navigate("library") { launchSingleTop = true } },
                    onOpenAlbum = { album -> nav.navigate("album/${album.id}") },
                    onRequestPermission = { launcher.launch(audioPermission()) },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("library") {
                LibraryScreen(
                    state = state,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    sortOrder = prefs.sortOrder,
                    onCycleSort = cycleSort,
                    onMore = { nav.navigate("sheet/more") },
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onRequestPermission = { launcher.launch(audioPermission()) },
                    onOpenAlbum = { album -> nav.navigate("album/${album.id}") },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("search") {
                SearchScreen(
                    state = state,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    streamingEnabled = prefs.streaming,
                    onPlayLocal = { tracks, index -> vm.play(tracks, index) },
                    onPlayStream = { songs, index ->
                        // A file on the phone always wins over a stream.
                        val song = songs[index]
                        val local = com.eyadmkv.nagham.data.streaming.LocalFirst.match(song, state.library.tracks)
                        if (local != null) {
                            app.playback.play(state.library.tracks, state.library.tracks.indexOf(local))
                        } else {
                            app.playback.playStream(songs, index)
                        }
                    },
                    onDownload = { song -> vm.download(song) },
                    onOpenAlbum = { album -> nav.navigate("album/${album.id}") },
                    // A YouTube album, artist or playlist row opens its page instead of
                    // searching its own name again, which is what it did on 1.1.0.
                    onOpenBrowse = { row -> nav.navigate(browseRoute(row)) },
                    onMore = { target ->
                        rowTarget = target
                        nav.navigate("sheet/row")
                    },
                    requestedSource = searchSourceRequest,
                    onRequestHandled = { searchSourceRequest = "" },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("folders") {
                FoldersScreen(
                    state = state,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onOpenFolder = { name ->
                        if (name.isNotBlank()) nav.navigate("folder/" + android.net.Uri.encode(name))
                    },
                    onRescan = { vm.refresh() },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("settings") {
                SettingsScreen(
                    versionLabel = S.t_version_label(if (prefs.arabicIndicDigits) com.eyadmkv.nagham.ui.arabicDigits(com.eyadmkv.nagham.BuildConfig.VERSION_NAME) else com.eyadmkv.nagham.BuildConfig.VERSION_NAME),
                    updateLabel = when {
                        updateProgress != null -> S.t_downloading_pct(com.eyadmkv.nagham.ui.formatCount(updateProgress!!, prefs.arabicIndicDigits))
                        updateError != null -> updateError!!
                        update != null -> S.t_install(update!!.versionName)
                        updateChecked -> S.s053
                        else -> S.s147
                    },
                    updateAvailable = update != null,
                    onCheckUpdate = { vm.checkForUpdate() },
                    onInstallUpdate = { vm.installUpdate(appContext) },
                    prefs = prefs,
                    state = state,
                    onBack = { nav.popBackStack() },
                    onRescan = { vm.refresh() },
                    onOpenAbout = { nav.navigate("about") },
                    onOpenFolders = { nav.navigate("folders") { launchSingleTop = true } },
                    onOpenDownloads = { nav.navigate("downloads") { launchSingleTop = true } },
                    arabicDigits = prefs.arabicIndicDigits,
                    digitsLabel = when (prefs.digits) { "arab" -> S.t_digits_arab; "latn" -> S.t_digits_latn; else -> S.t_digits_auto },
                    onToggleDigits = { vm.setDigits(when (prefs.digits) { "auto" -> "arab"; "arab" -> "latn"; else -> "auto" }) },
                    qualityLabel = if (prefs.audioQuality == "auto") S.t_quality_auto else S.t_quality_high,
                    onCycleQuality = { vm.setAudioQuality(if (prefs.audioQuality == "auto") "high" else "auto") },
                    onOpenStreamSearch = {
                        searchSourceRequest = "yt"
                        nav.navigate("search") { launchSingleTop = true }
                    },
                    languageLabel = Locales.native(prefs.locale),
                    onOpenLanguage = { nav.navigate("sheet/language") },
                    sortLabel = when (prefs.sortOrder) { "artist" -> S.t_sort_artist; "recent" -> S.t_sort_recent; else -> S.s087 },
                    onCycleSort = { vm.setSortOrder(when (prefs.sortOrder) { "title" -> "artist"; "artist" -> "recent"; else -> "title" }) },
                    paletteLabel = Palettes.label(prefs.palette),
                    onOpenPalette = { nav.navigate("palette") },
                    onFollowArtworkChange = vm::setFollowArtwork,
                    onResumeChange = { vm.setResume(it) },
                    reduceMotion = prefs.reduceMotion,
                    onReduceMotionChange = { vm.setReduceMotion(it) },
                    onlineLyrics = prefs.onlineLyrics,
                    onOnlineLyricsChange = { vm.setOnlineLyrics(it) },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("album/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull()
                val album = state.library.albums.firstOrNull { it.id == id }
                if (album != null) {
                    AlbumScreen(
                        album = album,
                        tracks = state.library.tracks.filter { it.albumId == album.id },
                        player = player,
                        arabicDigits = prefs.arabicIndicDigits,
                        onPlay = { tracks, index -> vm.play(tracks, index) },
                        onBack = { nav.popBackStack() },
                        onAddToPlaylist = { trackId ->
                            nav.navigate("sheet/albumplaylist/" + album.id + "/" + trackId)
                        },
                        onOpenArtist = { name ->
                            // One path argument, so "AC/DC" cannot break the artist route.
                            if (name.isNotBlank()) nav.navigate("artist/" + android.net.Uri.encode(name))
                        },
                        topInset = topInset,
                        bottomPadding = 152.dp + bottomInset,
                    )
                }
            }
            // The page a YouTube search row opens: BitChord's release page shape read from the
            // provider by browse id. The header rides in the route so a page restored after
            // process death still has its title and sleeve while the request is in flight.
            composable(
                "browse/{id}?title={title}&sub={sub}&art={art}&kind={kind}",
                arguments = listOf(
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("sub") { type = NavType.StringType; defaultValue = "" },
                    navArgument("art") { type = NavType.StringType; defaultValue = "" },
                    navArgument("kind") { type = NavType.StringType; defaultValue = "OTHER" },
                ),
            ) { entry ->
                val args = entry.arguments
                val browseId = args?.getString("id").orEmpty()
                BrowseScreen(
                    browseId = browseId,
                    kind = BrowseKind.entries.firstOrNull { it.name == args?.getString("kind") }
                        ?: BrowseKind.OTHER,
                    title = args?.getString("title").orEmpty(),
                    subtitle = args?.getString("sub").orEmpty(),
                    artwork = args?.getString("art")?.takeIf { it.isNotBlank() },
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    load = { id, token -> app.streaming.browse(id, token) },
                    onPlayStream = { songs, index ->
                        // A file on the phone always wins over a stream, the same rule search
                        // uses: the stream is the fallback, not the first answer.
                        val song = songs[index]
                        val local = com.eyadmkv.nagham.data.streaming.LocalFirst.match(song, state.library.tracks)
                        if (local != null) {
                            app.playback.play(state.library.tracks, state.library.tracks.indexOf(local))
                        } else {
                            app.playback.playStream(songs, index)
                        }
                    },
                    onOpenBrowse = { row -> nav.navigate(browseRoute(row)) },
                    onMore = { target ->
                        rowTarget = target
                        nav.navigate("sheet/row")
                    },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("artist/{name}") { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                val artistTracks = state.library.tracks.filter { it.artist == name }
                ArtistScreen(
                    name = name,
                    albums = state.library.albums.filter { it.artist == name },
                    tracks = artistTracks,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { tracks, index -> vm.play(tracks, index) },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("palette") {
                PaletteScreen(
                    selected = prefs.palette,
                    onSelect = { vm.setPalette(it) },
                    onOpenCustom = { nav.navigate("palette/custom") },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("palette/custom") {
                PaletteCustomScreen(
                    initialAccent = androidx.compose.ui.graphics.Color(prefs.customAccent),
                    player = player,
                    onSave = { colour ->
                        vm.setCustomAccent(colour.toArgb())
                        vm.setPalette(Palettes.CUSTOM)
                        nav.popBackStack("palette", true)
                    },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomInset = bottomInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("about") {
                AboutScreen(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    crashLogPresent = com.eyadmkv.nagham.data.crash.CrashLog.exists(context),
                    onBack = { nav.popBackStack() },
                    onOpenSource = { openUrl(context, "https://github.com/eyadmkv/nagham") },
                    onOpenLicence = { openUrl(context, "https://www.gnu.org/licenses/gpl-3.0.html") },
                    onOpenCredits = { nav.navigate("credits") },
                    creditCount = com.eyadmkv.nagham.data.Credits.count,
                    onOpenAuthor = { openUrl(context, "https://github.com/eyadmkv") },
                    onOpenCrashLog = {
                        context.startActivity(
                            android.content.Intent(context, CrashActivity::class.java),
                        )
                    },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("credits") {
                CreditsScreen(
                    groups = com.eyadmkv.nagham.data.Credits.groups,
                    onOpen = { openUrl(context, if (it.startsWith("http")) it else "https://$it") },
                    onBack = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("playlist/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: -1L
                val stored by vm.playlistTracks(id).collectAsState(initial = emptyList())
                val playlist = playlists.firstOrNull { it.id == id }
                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(com.eyadmkv.nagham.data.m3u.M3u.write(stored).toByteArray())
                            }
                        }
                    }
                }
                val importLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) {
                        val text = runCatching {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        }.getOrNull().orEmpty()
                        val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.').orEmpty()
                        vm.importPlaylist(
                            name = name,
                            entries = com.eyadmkv.nagham.data.m3u.M3u.readWithTitles(text),
                            intoPlaylistId = playlist?.id,
                        )
                    }
                }
                PlaylistScreen(
                    title = playlist?.name.orEmpty(),
                    artUri = stored.firstOrNull()?.artUri,
                    tracks = stored,
                    isLocal = true,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { list, index -> vm.play(list, index) },
                    onBack = { nav.popBackStack() },
                    onExport = { exportLauncher.launch((playlist?.name ?: "nagham") + ".m3u8") },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onDelete = {
                        vm.deletePlaylist(id)
                        nav.popBackStack()
                    },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("downloads") {
                val tasks by vm.downloadTasks.collectAsState()
                val progress by vm.downloadProgress.collectAsState()
                DownloadsScreen(
                    downloaded = tasks.filter {
                        it.state == com.eyadmkv.nagham.download.DownloadState.Done
                    },
                    downloading = tasks
                        .filter {
                            it.state == com.eyadmkv.nagham.download.DownloadState.Queued ||
                                it.state == com.eyadmkv.nagham.download.DownloadState.Running ||
                                it.state == com.eyadmkv.nagham.download.DownloadState.Failed
                        }
                        .map { it to (progress[it.id] ?: 0f) },
                    usedBytes = state.library.totalBytes,
                    totalBytes = 4_294_967_296L,
                    thumbBytes = 0L,
                    filter = downloadsFilter,
                    arabicDigits = prefs.arabicIndicDigits,
                    onFilter = { downloadsFilter = it },
                    onCancel = { vm.cancelDownload(it) },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("account") {
                AccountScreen(
                    connected = false,
                    accountName = "",
                    foldersSummary = com.eyadmkv.nagham.ui.folders(state.library.folders.size, prefs.arabicIndicDigits) +
                        " · " + com.eyadmkv.nagham.ui.songs(state.library.trackCount, prefs.arabicIndicDigits),
                    thumbnailBytes = S.s266,
                    lastBackup = S.s209,
                    arabicDigits = prefs.arabicIndicDigits,
                    onConnect = {},
                    onSignOut = {},
                    onFolders = { nav.navigate("folders") },
                    onStorage = {},
                    onDeleteAll = {},
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            // Radio is not in this build. Its screen (mockups/screens/49-radio.png) needs the
            // streaming phase: a "radio" built from local files is a shuffled queue, and the two
            // switches on it (autoplay queue, mix with YouTube) cannot work without it. The route
            // was unreachable and its Start button and station rows had no handlers, so it goes
            // until streaming lands rather than sitting there doing nothing.
            composable("lyrics") {
                val current = state.library.tracks.playingTrack(player)
                androidx.compose.runtime.LaunchedEffect(current?.id, player.mediaId, player.isStream) {
                    // A stream is not a library row: its media id is a video id, so the lookup is
                    // built from the player instead of from a Track. Handing loadLyrics null left
                    // the pane on its placeholder for the whole track.
                    when {
                        current != null -> vm.loadLyrics(current)
                        player.isStream -> vm.loadLyricsForStream(player)
                        else -> vm.loadLyrics(null)
                    }
                }
                LyricsScreen(
                    title = player.title,
                    artist = player.artist,
                    album = current?.album.orEmpty(),
                    artUri = player.artUri,
                    lyrics = words,
                    positionMs = player.positionMs,
                    durationMs = player.durationMs,
                    arabicDigits = prefs.arabicIndicDigits,
                    onSeek = { vm.playbackConnection().seekToFraction(it) },
                    onBack = { nav.popBackStack() },
                    favourite = currentTrackId?.let { prefs.favourites.contains(it.toString()) } == true,
                    onFavourite = { currentTrackId?.let { vm.toggleFavourite(it) } },
                    onMore = { nav.navigate("sheet/more") },
                    onOpenSource = { openUrl(context, if (it.startsWith("http")) it else "https://$it") },
                    topInset = topInset,
                )
            }
            composable("folder/{name}") { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                val folderTracks = state.library.tracks.filter { it.folder == name }
                FolderContentsScreen(
                    crumbs = listOf(S.s092, name),
                    folderName = name,
                    tracks = folderTracks,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onPlay = { list, index -> vm.play(list, index) },
                    onBack = { nav.popBackStack() },
                    onPlayAll = { if (folderTracks.isNotEmpty()) vm.play(folderTracks, 0) },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable("queue", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                QueueScreen(
                    queue = player.queue,
                    queueIndex = player.queueIndex,
                    player = player,
                    arabicDigits = prefs.arabicIndicDigits,
                    onJump = { vm.playbackConnection().jumpToQueueIndex(it) },
                    onClear = { vm.playbackConnection().clearQueue() },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                    bottomPadding = 152.dp + bottomInset,
                )
            }
            composable(
                "sheet/newplaylist?ids={ids}",
                arguments = listOf(navArgument("ids") { type = NavType.StringType; defaultValue = "" }),
                enterTransition = { sheetIn(prefs.reduceMotion) },
                popExitTransition = { sheetOut(prefs.reduceMotion) },
                exitTransition = { androidx.compose.animation.ExitTransition.None },
            ) { entry ->
                var newName by remember { mutableStateOf("") }
                // Whatever the caller asked for is what gets seeded, and nothing else: an empty
                // selection makes an empty playlist instead of quietly picking up whatever the
                // player happens to hold.
                val asked = remember(entry) {
                    entry.arguments?.getString("ids").orEmpty()
                        .split(',').mapNotNull { it.trim().toLongOrNull() }
                }
                // The ids are checked against a library that has finished scanning, so a track
                // the scan retired is never stored and counted but unshowable. A request that
                // arrives mid-scan waits for the scan instead of being thrown away.
                var waitingForScan by remember { mutableStateOf(false) }
                var waitedFromAttempt by remember { mutableStateOf(0) }
                // state.loading alone cannot tell a finished scan from one that never ran or
                // failed; state.scanned is only set by a scan that succeeded.
                val commit: () -> Unit = {
                    val known = state.library.tracks
                    val seeds = asked.filter { id -> known.any { it.id == id } }
                    vm.createPlaylist(newName, seeds) { id ->
                        newName = ""
                        nav.popBackStack()
                        nav.navigate("playlist/$id")
                    }
                }
                // Watched by state, not by a transition: a scan that fails quickly can go from
                // loading to not loading between two frames, and a transition effect would never
                // restart, leaving the request waiting on a scan that already gave up.
                LaunchedEffect(state.scanned, state.scanAttempts, waitingForScan) {
                    if (!waitingForScan) return@LaunchedEffect
                    when (scanWait(state.scanAttempts - waitedFromAttempt, state.scanned)) {
                        ScanWait.Wait -> Unit
                        ScanWait.Create -> {
                            waitingForScan = false
                            commit()
                        }
                        // The attempt this request waited on did not settle as a success, or it
                        // cannot be told apart from later ones: let the button answer again and
                        // the next tap retries.
                        ScanWait.Retry -> waitingForScan = false
                    }
                }
                NewPlaylistSheet(
                    name = newName,
                    onNameChange = { newName = it },
                    onCreate = {
                        if (asked.isNotEmpty() && !state.scanned) {
                            // Ask for a scan and let the effect above create once it succeeds.
                            waitedFromAttempt = state.scanAttempts
                            waitingForScan = true
                            if (!state.loading) vm.refresh()
                        } else {
                            commit()
                        }
                    },
                    onCancel = { nav.popBackStack() },
                    topInset = topInset,
                    background = {
                        NaghamScaffold(
                            active = Destination.Library,
                            player = player,
                            onSelect = { dest -> nav.navigate(dest.route) },
                            onTogglePlay = { vm.playbackConnection().toggle() },
                            onNext = { vm.playbackConnection().next() },
                            onOpenPlayer = { nav.navigate("player") },
                            bottomInset = bottomInset,
                        ) {
                            LibraryScreen(
                                state = state,
                                player = player,
                                arabicDigits = prefs.arabicIndicDigits,
                                onPlay = { list, index -> vm.play(list, index) },
                                onRequestPermission = {},
                                topInset = topInset,
                                bottomPadding = 152.dp + bottomInset,
                            )
                        }
                    },
                )
            }
            // The album page's add button and each row's own menu land here: a track id, or 0
            // for every track on the release.
            composable("sheet/albumplaylist/{albumId}/{trackId}", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) { entry ->
                val albumId = entry.arguments?.getString("albumId")?.toLongOrNull() ?: 0L
                val trackId = entry.arguments?.getString("trackId")?.toLongOrNull() ?: 0L
                val release = state.library.albums.firstOrNull { it.id == albumId }
                // Appended in the sleeve's own running order, not the library's title order.
                val chosen = state.library.tracks.filter {
                    it.albumId == albumId && (trackId == 0L || it.id == trackId)
                }.sortedWith(
                    compareBy(
                        { it.discNumber },
                        { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                        { it.title.lowercase() },
                    ),
                )
                val line = if (trackId == 0L) {
                    if (release == null) "" else if (release.artist.isBlank()) release.title else release.title + " · " + release.artist
                } else {
                    chosen.firstOrNull()?.let { if (it.artist.isBlank()) it.title else it.title + " · " + it.artist }.orEmpty()
                }
                AddToPlaylistSheet(
                    player = player,
                    trackLine = line,
                    playlists = playlists.map { playlist ->
                        PlaylistChoice(
                            id = playlist.id,
                            name = playlist.name,
                            songCount = com.eyadmkv.nagham.ui.songs(
                                playlistCounts[playlist.id] ?: 0,
                                prefs.arabicIndicDigits,
                            ),
                            holds = false,
                        )
                    },
                    onToggle = { choice ->
                        vm.addTracksToPlaylist(choice.id, chosen.map { it.id })
                        nav.popBackStack()
                    },
                    // The selection travels with the request, so a new playlist is seeded with
                    // this album or track and never with whatever the player happens to hold.
                    onNew = { nav.navigate("sheet/newplaylist?ids=" + chosen.joinToString(",") { it.id.toString() }) },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                )
            }
            composable(
                "sheet/playlist?trackId={trackId}",
                arguments = listOf(navArgument("trackId") { type = NavType.LongType; defaultValue = 0L }),
                enterTransition = { sheetIn(prefs.reduceMotion) },
                popExitTransition = { sheetOut(prefs.reduceMotion) },
                exitTransition = { androidx.compose.animation.ExitTransition.None },
            ) { entry ->
                // The song the sheet acts on: the one the caller named, or the one playing when it
                // named none. A row sheet names its own track, so the sheet can never add a
                // different song to the playlist than the one it was opened on.
                val asked = entry.arguments?.getLong("trackId") ?: 0L
                val subject = if (asked != 0L) {
                    state.library.tracks.firstOrNull { it.id == asked }
                } else {
                    state.library.tracks.playingTrack(player)
                }
                AddToPlaylistSheet(
                    player = player,
                    trackLine = subject?.let {
                        if (it.artist.isBlank()) it.title else it.title + " · " + it.artist
                    }.orEmpty(),
                    playlists = playlists.map { playlist ->
                        PlaylistChoice(
                            id = playlist.id,
                            name = playlist.name,
                            songCount = com.eyadmkv.nagham.ui.songs(
                                playlistCounts[playlist.id] ?: 0,
                                prefs.arabicIndicDigits,
                            ),
                            holds = false,
                        )
                    },
                    onToggle = { choice ->
                        subject?.let { vm.addTracksToPlaylist(choice.id, listOf(it.id)) }
                        nav.popBackStack()
                    },
                    onNew = {
                        nav.navigate("sheet/newplaylist?ids=" + (subject?.id?.toString() ?: ""))
                    },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                )
            }
            composable("sheet/more", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                val cur = state.library.tracks.playingTrack(player)
                // What the More sheet offers on the item that is playing. A stream can be kept
                // offline from here, with the same task the search row queues; the player's own
                // state carries the video id, so nothing is guessed from the title.
                val tasks by vm.downloadTasks.collectAsState()
                val playingId = player.mediaId?.takeIf { player.isStream && it.isNotBlank() }
                val playingDownloaded = playingId != null && tasks.any {
                    it.id == playingId && it.state == com.eyadmkv.nagham.download.DownloadState.Done
                }
                val playingDownloading = playingId != null && tasks.any {
                    it.id == playingId && it.state != com.eyadmkv.nagham.download.DownloadState.Done
                }
                com.eyadmkv.nagham.ui.screens.sheets.MoreSheet(
                    player = player,
                    onShare = {
                        val text = if (player.artist.isBlank()) player.title else player.title + " · " + player.artist
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(android.content.Intent.createChooser(send, S.t_share))
                    },
                    onOpenAlbum = cur?.let { track -> { nav.navigate("album/${track.albumId}") } },
                    // A stream has no library track to add, so cur is what decides this row.
                    onAddToPlaylist = cur?.let { track ->
                        { nav.navigate("sheet/playlist?trackId=${track.id}") }
                    },
                    // Already down, or on its way: the sheet offers the way back out instead, and
                    // nothing at all while the task is still running.
                    onDownload = playingId?.takeIf { !playingDownloaded && !playingDownloading }?.let { id ->
                        { vm.download(id, player.title, player.artist) }
                    },
                    onRemoveDownload = playingId?.takeIf { playingDownloaded }?.let { id ->
                        { vm.removeDownload(id) }
                    },
                    onOpenTimer = { nav.navigate("sheet/timer") },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                )
            }
            composable("sheet/row", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                val target = rowTarget
                val tasks by vm.downloadTasks.collectAsState()
                if (target == null) {
                    androidx.compose.runtime.LaunchedEffect(Unit) { nav.popBackStack() }
                } else {
                    // Only what this app can actually do to a row: a song can be kept offline
                    // or shared, and a row that belongs to an album can open it.
                    val song = target.song
                    val downloaded = song != null && tasks.any {
                        it.id == song.videoId &&
                            it.state == com.eyadmkv.nagham.download.DownloadState.Done
                    }
                    // Every action closes the sheet first: the sheet is a route, so an action
                    // that navigates has to leave it before it pushes anything. The target is
                    // left as it is: clearing it here recomposes the sheet with nothing to show
                    // while it animates out, and its own effect pops a second time.
                    val closeSheet: () -> Unit = { nav.popBackStack() }
                    val actions = buildList<Pair<String, () -> Unit>> {
                        if (song != null && !downloaded) {
                            add(S.t_download_song() to { closeSheet(); vm.download(song) })
                        }
                        if (song != null && downloaded) {
                            add(S.t_search_remove_download to { closeSheet(); vm.removeDownload(song.videoId) })
                        }
                        add(
                            S.t_share to {
                                closeSheet()
                                val text = if (target.subtitle.isBlank()) target.title
                                else target.title + " · " + target.subtitle
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(android.content.Intent.createChooser(send, S.t_share))
                            },
                        )
                        if (target.trackId != 0L) {
                            add(
                                S.t_add_to_playlist to {
                                    closeSheet()
                                    nav.navigate("sheet/playlist?trackId=${target.trackId}")
                                },
                            )
                        }
                        if (target.albumId != 0L) {
                            add(
                                S.t_go_album to {
                                    // Out of the sheet first, then into the album: the other way
                                    // round, closing the sheet would pop the album.
                                    closeSheet()
                                    nav.navigate("album/${target.albumId}")
                                },
                            )
                        }
                    }
                    RowSheet(
                        target = target,
                        actions = actions,
                        onClose = { nav.popBackStack() },
                        topInset = topInset,
                    )
                }
            }
            composable("sheet/lyrics", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                LyricsSheetEmpty(player = player, onClose = { nav.popBackStack() }, topInset = topInset)
            }
            composable("sheet/language", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                com.eyadmkv.nagham.ui.screens.sheets.LanguageSheet(
                    player = player,
                    selected = prefs.locale,
                    onSelect = { vm.setLocale(it) },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                )
            }
            composable("sheet/timer", enterTransition = { sheetIn(prefs.reduceMotion) }, popExitTransition = { sheetOut(prefs.reduceMotion) }, exitTransition = { androidx.compose.animation.ExitTransition.None }) {
                val sleepChoice by vm.playbackConnection().sleep.collectAsState()
                SleepTimerSheet(
                    player = player,
                    choices = buildList {
                        add(TimerChoice("15", S.s062))
                        add(TimerChoice("30", S.s063))
                        add(TimerChoice("45", S.s064))
                        // End of album needs an album. A streamed track has none, so the choice is
                        // absent rather than a row that cannot end anything.
                        if (player.album?.isNotBlank() == true) add(TimerChoice("album", S.s255))
                        add(TimerChoice("off", S.s061))
                    }.map { it.copy(selected = sleepChoice == it.id) },
                    onSelect = { choice ->
                        vm.playbackConnection().setSleep(if (choice.id == "off" || sleepChoice == choice.id) null else choice.id)
                        nav.popBackStack()
                    },
                    onClose = { nav.popBackStack() },
                    topInset = topInset,
                )
            }
            composable(
                "player",
                enterTransition = {
                    if (playerSharedAxis && !prefs.reduceMotion) {
                        androidx.compose.animation.slideInHorizontally(
                            androidx.compose.animation.core.tween(300),
                        ) { it / 12 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300))
                    } else if (prefs.reduceMotion) {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120))
                    } else {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 30))
                    }
                },
                // The new player does not run an exit of its own yet (the container transform is
                // still to come), so the host fades it out. Left at None it would vanish instantly.
                popExitTransition = {
                    androidx.compose.animation.fadeOut(
                        androidx.compose.animation.core.tween(if (prefs.reduceMotion) 120 else 180),
                    )
                },
            ) {
                // The strip under the artist reads the words for this song, and the player is the
                // first place they are seen; until now only the lyrics screen asked for them.
                androidx.compose.runtime.LaunchedEffect(currentTrack?.id, player.mediaId, player.isStream) {
                    // The same rule as the lyrics screen: a stream's words are asked for with the
                    // player's own title, artist, album and length, because no library row matches
                    // a video id.
                    when {
                        currentTrack != null -> vm.loadLyrics(currentTrack)
                        player.isStream -> vm.loadLyricsForStream(player)
                        else -> vm.loadLyrics(null)
                    }
                }
                PlayerScreen(
                    state = playerScreenState(
                        player = player,
                        song = currentTrack?.let { SongAdapter.fromTrack(it) },
                        // Nagham's own message, and only while it has nothing to play, which is
                        // when the old screen showed it.
                        failureText = player.failure
                            ?.takeIf { player.durationMs <= 0L }
                            ?.let { com.eyadmkv.nagham.ui.streamFailureText(it) },
                    ),
                    arabicDigits = prefs.arabicIndicDigits,
                    onClose = { nav.popBackStack() },
                    onToggle = { vm.playbackConnection().toggle() },
                    onNext = { vm.playbackConnection().next() },
                    onPrevious = { vm.playbackConnection().previous() },
                    onSeek = { vm.playbackConnection().seekToFraction(it) },
                    onShuffle = { vm.playbackConnection().toggleShuffle() },
                    onRepeat = { vm.playbackConnection().cycleRepeat() },
                    onLyrics = { nav.navigate("sheet/lyrics") },
                    // The lifted queue panel acts on the session's queue by index: a row plays
                    // that entry, a remove or a move edits the queue the session is holding, and
                    // clear stops playback and leaves nothing to resume.
                    onJumpToQueue = { vm.playbackConnection().jumpToQueueIndex(it) },
                    onRemoveFromQueue = { vm.playbackConnection().removeFromQueue(it) },
                    onMoveInQueue = { from, to -> vm.playbackConnection().moveInQueue(from, to) },
                    onClearQueue = { vm.playbackConnection().clearQueue() },
                    // Nagham has no audio-output screen: the session's output follows the phone's
                    // own routing, and nothing in the app picks a device. The chip is drawn and
                    // does nothing until there is somewhere for it to go.
                    onAudioOutput = {},
                    favourite = currentTrackId?.let { prefs.favourites.contains(it.toString()) } == true,
                    onFavourite = { currentTrackId?.let { vm.toggleFavourite(it) } },
                    onMore = { nav.navigate("sheet/more") },
                    // BitChord's player closes first and then opens the release, so the page is
                    // pushed over whatever was under the player and back returns there. A file's
                    // album id is MediaStore's and opens Nagham's own album screen; a stream's is
                    // YouTube's browse id and opens the same browse page a search row opens.
                    onOpenAlbum = { id ->
                        nav.popBackStack()
                        val localAlbum = id.toLongOrNull()
                        if (localAlbum != null) {
                            nav.navigate("album/" + localAlbum)
                        } else {
                            nav.navigate(
                                browseRouteOf(
                                    id = id,
                                    title = player.album ?: player.title,
                                    sub = player.artist,
                                    art = player.artUri,
                                    kind = com.eyadmkv.nagham.data.streaming.BrowseKind.ALBUM,
                                ),
                            )
                        }
                    },
                    // A credit with a channel id opens that page straight away. The rest go by
                    // name, the way BitChord's do: a lookup that opens a page only when the answer
                    // is that name exactly, and a toast when it is not - a wrong artist's page is
                    // worse than none. A file on the phone goes to Nagham's own artist screen
                    // instead, because that is the page the library already has for it.
                    onOpenArtist = { id, name ->
                        nav.popBackStack()
                        if (id != null) {
                            nav.navigate(
                                browseRouteOf(
                                    id = id,
                                    title = name,
                                    sub = "",
                                    art = null,
                                    kind = com.eyadmkv.nagham.data.streaming.BrowseKind.ARTIST,
                                ),
                            )
                        } else if (!player.isStream && name.isNotBlank()) {
                            nav.navigate("artist/" + android.net.Uri.encode(name))
                        } else if (name.isNotBlank()) {
                            navScope.launch {
                                val found = app.streaming.findArtistPageId(name).getOrNull()
                                if (found != null) {
                                    nav.navigate(
                                        browseRouteOf(
                                            id = found,
                                            title = name,
                                            sub = "",
                                            art = null,
                                            kind = com.eyadmkv.nagham.data.streaming.BrowseKind.ARTIST,
                                        ),
                                    )
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        S.s211,
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                    lyrics = words,
                    // The pane ends on a finding when the chain comes back with nothing; without
                    // this it waits on the placeholder forever, because a null [words] is also
                    // what it sees while the lookup is still running.
                    lyricsUnavailable = wordsLookup == LyricsProviderState.NOT_FOUND,
                    topInset = topInset,
                    bottomInset = bottomInset,
                )
                // The sleeve the player grew out of is consumed either way, so the next open does
                // not animate from a rectangle that belongs to a screen that is long gone.
                // Remembered, so it runs once per open rather than on every pass. Lint wants a
                // remember block to return something other than Unit; the origin it hands back is
                // that value, unused because consuming it is the whole point.
                @Suppress("UNUSED_VARIABLE")
                val sleeveOrigin = androidx.compose.runtime.remember {
                    com.eyadmkv.nagham.ui.components.ContainerOrigin.take()
                    com.eyadmkv.nagham.ui.components.ContainerOrigin.takeStartProgress()
                }
            }
        }
    }
    }
}

/** Opens a page outside the app: the credit lines, the source and the licence all land here. */
private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
        )
    }
}


/** Sheets and the queue rise on a spring (damping 0.85, stiffness 500) and leave the same way (DESIGN.md §9.2). */
private fun sheetIn(reduce: Boolean) =
    if (reduce) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120))
    else androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(0.85f, 500f, androidx.compose.ui.unit.IntOffset(1, 1))) { it } +
        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200))

private fun sheetOut(reduce: Boolean) =
    if (reduce) androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
    else androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.spring(0.85f, 500f, androidx.compose.ui.unit.IntOffset(1, 1))) { it } +
        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))

/**
 * The route for one browse page. Every part of the header is encoded, so an Arabic title, a
 * slash in a name or a long artwork url cannot break the path or the query.
 */
private fun browseRoute(row: com.eyadmkv.nagham.data.streaming.RemoteBrowse): String =
    browseRouteOf(row.id, row.title, row.subtitle, row.thumbnailUrl, row.kind)

/**
 * The same route from parts, for a page the player opens: it holds an id and the names it is
 * already drawing, not a search row.
 */
private fun browseRouteOf(
    id: String,
    title: String,
    sub: String,
    art: String?,
    kind: com.eyadmkv.nagham.data.streaming.BrowseKind,
): String =
    "browse/" + android.net.Uri.encode(id) +
        "?title=" + android.net.Uri.encode(title) +
        "&sub=" + android.net.Uri.encode(sub) +
        "&art=" + android.net.Uri.encode(art.orEmpty()) +
        "&kind=" + kind.name
