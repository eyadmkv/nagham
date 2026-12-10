package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.isThePlayingTrack
import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.prefs.SearchEntry
import com.eyadmkv.nagham.data.prefs.SearchEntryKind
import com.eyadmkv.nagham.data.prefs.SearchSource
import com.eyadmkv.nagham.data.streaming.BrowseKind
import com.eyadmkv.nagham.data.streaming.RemoteBrowse
import com.eyadmkv.nagham.data.streaming.RemotePage
import com.eyadmkv.nagham.data.streaming.LocalFirst
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.data.streaming.SearchFilter
import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.data.streaming.toStreamFailure
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.PillSegmentedControl
import com.eyadmkv.nagham.ui.components.RecentSearchRow
import com.eyadmkv.nagham.ui.components.SearchField
import com.eyadmkv.nagham.ui.components.SearchGutter
import com.eyadmkv.nagham.ui.components.SearchMessage
import com.eyadmkv.nagham.ui.components.SearchResultRow
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.screens.sheets.RowTarget
import com.eyadmkv.nagham.ui.streamFailureText
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlinx.coroutines.launch

/** Which side of the search a query is sent to. */
private enum class Source { YOUTUBE, LIBRARY }

/**
 * Search — البحث. One field, a source switch while the field is empty, the five filters while it
 * is not, the recent searches, and the results as rows.
 *
 * The structure and the metrics are the reference build's (BitChord, GPL-3.0: `SearchScreen`,
 * `SearchField`, `PillSegmentedControl`, `SongRow`), which is what the owner asked for. What is
 * Nagham's: four tabs and no avatar, the mini player in flow rather than over the list, no
 * top-result card, Cairo and its weights, M3 roles, the 6dp artwork radius, and Arabic-Indic
 * numerals. Render: mockups/screens/55-search-recents.png, 56-search-results.png.
 *
 * Both sources land in the same rows. YouTube answers with a page of songs plus the artist,
 * album and playlist rows the same response carried; the library answers instantly from what is
 * on the phone. A file on the phone still wins over a stream when a row is played: that rule
 * lives in the caller, which matches before it queues.
 */
@Composable
fun SearchScreen(
    state: LibraryState,
    player: PlayerUiState,
    arabicDigits: Boolean,
    streamingEnabled: Boolean,
    onPlayLocal: (List<Track>, Int) -> Unit,
    onPlayStream: (List<RemoteSong>, Int) -> Unit,
    onDownload: (RemoteSong) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    /** A YouTube album, artist or playlist row: its own page, not the same search again. */
    onOpenBrowse: (RemoteBrowse) -> Unit,
    onMore: (RowTarget) -> Unit,
    /** "yt" or "lib" when another screen asked for a particular source, else empty. */
    requestedSource: String = "",
    onRequestHandled: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    initialQuery: String = "",
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    // The streaming client is reached through NaghamApp.instance where it is used, never held in
    // a val here. Building it costs a WebView and a token store, and this screen is drawn whether
    // or not anything is searched; the screenshot harness also cannot load it at all, because the
    // vendored client is compiled for a newer Java than the test JVM runs.

    val history = remember { NaghamApp.instance.searchHistory }
    val recent by history.recent.collectAsState()

    var source by rememberSaveable { mutableStateOf(if (streamingEnabled) Source.YOUTUBE else Source.LIBRARY) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    // The text the results on screen belong to. The field can be edited without throwing them
    // away, so a typo does not cost the page that is already loaded.
    var submitted by rememberSaveable { mutableStateOf(if (initialQuery.isBlank()) "" else initialQuery) }
    var filter by rememberSaveable { mutableStateOf(SearchFilter.ALL.name) }
    var page by remember { mutableStateOf<RemotePage?>(null) }
    var busy by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<StreamFailure?>(null) }
    // A row that is resolving says so on itself: a stream that will not open fails on the row
    // that was tapped, not in a toast or in the player.
    var pendingId by remember { mutableStateOf<String?>(null) }
    var rowFailure by remember { mutableStateOf<Pair<String, StreamFailure>?>(null) }
    // Every submit starts a new search generation. A reply from an older one is dropped: the
    // field can hold B while A is still in the air, and A must not land on top of B.
    var generation by remember { mutableStateOf(0) }
    // The same idea for playback: a stream that takes a second to resolve must not start on
    // top of whatever the person played in the meantime.
    var playGeneration by remember { mutableStateOf(0) }

    // The preference wins over the saved selection: with streaming off there is no YouTube
    // source to search, whatever this screen was last left on.
    val activeSource = if (streamingEnabled) source else Source.LIBRARY

    // Settings' "Search YouTube Music" row still means YouTube, whatever this screen was last
    // left on: it asks for the source rather than the screen assuming the default.
    LaunchedEffect(requestedSource) {
        if (requestedSource.isNotBlank()) {
            source = if (requestedSource == "lib") Source.LIBRARY else Source.YOUTUBE
            query = ""
            submitted = ""
            page = null
            failure = null
            filter = SearchFilter.ALL.name
            onRequestHandled()
        }
    }

    // Streaming turned off while this screen is open: the source goes back to the phone and
    // whatever YouTube request was in the air is dropped with it.
    LaunchedEffect(streamingEnabled) {
        if (!streamingEnabled) {
            source = Source.LIBRARY
            generation += 1
            busy = false
            loadingMore = false
            page = null
            failure = null
        }
    }

    val currentFilter = SearchFilter.values().firstOrNull { it.name == filter } ?: SearchFilter.ALL

    fun loadMore(continuation: String) {
        if (loadingMore) return
        // The page two rows belong to the search that asked for them, not to whatever the field
        // holds when they arrive.
        val mine = generation
        val text = submitted
        val params = currentFilter.params
        loadingMore = true
        scope.launch {
            val outcome = NaghamApp.instance.streaming.search(text, params, continuation)
            if (mine != generation) return@launch
            loadingMore = false
            outcome.onSuccess { next ->
                val previous = page
                page = RemotePage(
                    songs = previous?.songs.orEmpty() + next.songs,
                    continuation = next.continuation,
                    browse = previous?.browse.orEmpty() + next.browse,
                )
            }
            outcome.onFailure { failure = it.toStreamFailure() }
        }
    }

    fun run(text: String, next: SearchFilter = currentFilter, on: Source = activeSource) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        keyboard?.hide()
        submitted = trimmed
        filter = next.name
        failure = null
        rowFailure = null
        generation += 1
        val mine = generation
        loadingMore = false
        if (on == Source.LIBRARY) {
            busy = false
            page = null
            return
        }
        busy = true
        page = null
        scope.launch {
            val outcome = NaghamApp.instance.streaming.search(trimmed, next.params)
            // A newer submit owns the screen now: this answer, its spinner and its error are
            // not the person's search any more.
            if (mine != generation) return@launch
            busy = false
            page = outcome.getOrNull()
            failure = outcome.exceptionOrNull()?.toStreamFailure()
        }
    }

    /**
     * A YouTube album, artist or playlist row: kept as a recent search, then opened. The recent
     * entry is what BitChord remembers for these rows, and the page is what the row is for.
     */
    fun openBrowse(item: RemoteBrowse) {
        history.record(
            SearchEntry(
                id = item.id,
                kind = when (item.kind) {
                    BrowseKind.ARTIST -> SearchEntryKind.ARTIST
                    BrowseKind.ALBUM -> SearchEntryKind.ALBUM
                    else -> SearchEntryKind.PLAYLIST
                },
                source = SearchSource.YOUTUBE,
                title = item.title,
                subtitle = item.subtitle,
                artwork = item.thumbnailUrl,
            ),
        )
        onOpenBrowse(item)
    }

    fun reopen(entry: SearchEntry) {
        history.record(entry)
        // The field shows what was tapped, and the entry is replayed on the side it came from:
        // a YouTube row found on YouTube, a library row from the phone.
        query = entry.title
        val on = if (!streamingEnabled) Source.LIBRARY
        else if (entry.source == SearchSource.YOUTUBE) Source.YOUTUBE else Source.LIBRARY
        source = on
        // `source` changes for the next frame; this call has to be told, because the value the
        // composition is holding is still the one the tap started on.
        run(entry.title, currentFilter, on)
    }

    // Coming back to a screen the system rebuilt: the field and the filter survive in the saved
    // state, the page behind them does not. Ask once for the pair that is already on screen.
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!restored) {
            restored = true
            if (activeSource == Source.YOUTUBE && submitted.isNotBlank() && page == null) {
                run(submitted, currentFilter)
            }
        }
    }

    val library = state.library
    // The library answers per keystroke: it is a filter over what is already on the phone, and
    // waiting for a submit would make it slower than the search it replaced. YouTube answers on
    // submit, because every keystroke would otherwise be a request.
    val q = if (activeSource == Source.LIBRARY) query.trim() else submitted.trim()
    val localTracks = remember(q, library) {
        if (q.isEmpty()) emptyList() else library.tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
    val localAlbums = remember(q, library) {
        if (q.isEmpty()) emptyList() else library.albums.filter {
            it.title.contains(q, true) || it.artist.contains(q, true)
        }
    }
    val localArtists = remember(q, library) {
        if (q.isEmpty()) emptyList() else library.artists.filter { it.name.contains(q, true) }
    }

    val songs = page?.songs.orEmpty()
    val browse = page?.browse.orEmpty()
    val albums = browse.filter { it.kind == BrowseKind.ALBUM }
    val artists = browse.filter { it.kind == BrowseKind.ARTIST }
    val playlists = browse.filter { it.kind == BrowseKind.PLAYLIST || it.kind == BrowseKind.OTHER }

    // What the current filter actually puts on screen, per source.
    val showSongs = activeSource == Source.YOUTUBE &&
        (currentFilter == SearchFilter.ALL || currentFilter == SearchFilter.SONGS || currentFilter == SearchFilter.VIDEOS)
    val showAlbums = activeSource == Source.YOUTUBE &&
        (currentFilter == SearchFilter.ALL || currentFilter == SearchFilter.ALBUMS)
    val showArtists = activeSource == Source.YOUTUBE &&
        (currentFilter == SearchFilter.ALL || currentFilter == SearchFilter.ARTISTS)

    // What the filter actually put on screen: "no results" has to be true of the rows the
    // person can see, not of rows the filter is hiding, and it is only final once the page has
    // no continuation left to ask for.
    val shownRows = (showSongs && songs.isNotEmpty()) ||
        (showAlbums && albums.isNotEmpty()) ||
        (showArtists && artists.isNotEmpty()) ||
        (playlists.isNotEmpty() && currentFilter == SearchFilter.ALL)
    val empty = q.isNotEmpty() && !busy && failure == null && (
        if (activeSource == Source.LIBRARY) {
            localTracks.isEmpty() && localAlbums.isEmpty() && localArtists.isEmpty()
        } else {
            page != null && page?.continuation == null && !shownRows
        }
        )

    Column(modifier.fillMaxSize().padding(top = topInset)) {
        Box(Modifier.fillMaxWidth().padding(start = SearchGutter, end = SearchGutter, top = 8.dp)) {
            SearchField(
                query = query,
                onQueryChange = { text ->
                    query = text
                    if (text.isBlank()) {
                        submitted = ""
                        page = null
                        failure = null
                        rowFailure = null
                        filter = SearchFilter.ALL.name
                        // Nothing is being asked for any more: a reply from the old search must
                        // not put its spinner or its error over the recents list.
                        generation += 1
                        busy = false
                        loadingMore = false
                    }
                },
                onSubmit = { run(query) },
                placeholder = S.t_search_hint,
                submitLabel = S.t_search_submit,
            )
        }

        // Empty field: which side the search goes to. Filled: how the results are narrowed. The
        // two never share the screen, which is the reference's rule and the reason a result list
        // never has to make room for a source switch above it.
        val showSource = query.isBlank() && streamingEnabled
        if (showSource) {
            Box(Modifier.fillMaxWidth().padding(start = SearchGutter, end = SearchGutter, top = 4.dp)) {
                PillSegmentedControl(
                    options = listOf(S.t_search_source_yt, S.t_search_source_lib),
                    selected = if (source == Source.YOUTUBE) 0 else 1,
                    onSelect = { index ->
                        source = if (index == 0) Source.YOUTUBE else Source.LIBRARY
                        page = null
                        failure = null
                        submitted = ""
                        generation += 1
                        busy = false
                        loadingMore = false
                    },
                )
            }
        } else if (q.isNotEmpty() && activeSource == Source.YOUTUBE) {
            Box(Modifier.fillMaxWidth().padding(start = SearchGutter, end = SearchGutter, top = 4.dp)) {
                PillSegmentedControl(
                    options = listOf(
                        S.t_search_all,
                        S.s048,
                        S.t_search_videos,
                        S.s052,
                        S.t_search_artists,
                    ),
                    selected = currentFilter.ordinal,
                    onSelect = { index ->
                        val next = SearchFilter.values()[index]
                        if (next != currentFilter) run(submitted, next)
                    },
                )
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (q.isEmpty()) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = SearchGutter, end = SearchGutter, top = 18.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            S.t_search_recents,
                            style = NaghamType.searchRecentHead,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (recent.isNotEmpty()) {
                            Text(
                                S.t_search_clear,
                                style = NaghamType.searchClear,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { history.clear() }
                                    .padding(vertical = 6.dp),
                            )
                        }
                    }
                }
                items(recent.size, key = { "${recent[it].source}:${recent[it].id}" }) { index ->
                    val entry = recent[index]
                    RecentSearchRow(
                        title = entry.title,
                        subtitle = entry.subtitle,
                        artwork = entry.artwork,
                        removeLabel = S.t_search_remove,
                        onRemove = { history.remove(entry.id, entry.source) },
                        onClick = { reopen(entry) },
                    )
                }
            }

            if (busy && page == null) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            }

            failure?.let { problem ->
                item { SearchMessage(streamFailureText(problem)) }
            }

            if (empty) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Ic(Ic.search, 24.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            S.s211,
                            style = NaghamType.rowTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        Text(
                            S.s166,
                            style = NaghamType.body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            if (activeSource == Source.LIBRARY) {
                if (q.isNotEmpty() && localTracks.isNotEmpty()) {
                    item { SectionHead(S.s048) }
                    items(localTracks.size, key = { "lt${localTracks[it].id}" }) { index ->
                        val track = localTracks[index]
                        val playing = track.isThePlayingTrack(player)
                        SearchResultRow(
                            title = track.title,
                            subtitle = listOf(track.artist, track.album)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            artwork = track.artUri,
                            duration = formatDuration(track.durationMs, arabicDigits),
                            playing = playing && player.isPlaying,
                            showDivider = index != localTracks.lastIndex,
                            onMore = {
                                onMore(
                                    RowTarget(
                                        title = track.title,
                                        subtitle = track.artist,
                                        artwork = track.artUri,
                                        trackId = track.id,
                                        albumId = track.albumId,
                                    ),
                                )
                            },
                            onClick = {
                                history.record(
                                    SearchEntry(
                                        id = "t:${track.id}",
                                        kind = SearchEntryKind.TRACK,
                                        source = SearchSource.LIBRARY,
                                        title = track.title,
                                        subtitle = track.artist,
                                        artwork = track.artUri,
                                        albumId = track.albumId,
                                    ),
                                )
                                playGeneration += 1
                                onPlayLocal(localTracks, index)
                            },
                        )
                    }
                }
                if (q.isNotEmpty() && localAlbums.isNotEmpty()) {
                    item { SectionHead(S.s052) }
                    items(localAlbums.size, key = { "la${localAlbums[it].id}" }) { index ->
                        val album = localAlbums[index]
                        SearchResultRow(
                            title = album.title,
                            subtitle = album.artist,
                            artwork = album.artUri,
                            duration = null,
                            playing = false,
                            showDivider = index != localAlbums.lastIndex,
                            onMore = {
                                onMore(
                                    RowTarget(
                                        title = album.title,
                                        subtitle = album.artist,
                                        artwork = album.artUri,
                                        albumId = album.id,
                                    ),
                                )
                            },
                            onClick = {
                                history.record(
                                    SearchEntry(
                                        id = "a:${album.id}",
                                        kind = SearchEntryKind.ALBUM,
                                        source = SearchSource.LIBRARY,
                                        title = album.title,
                                        subtitle = album.artist,
                                        artwork = album.artUri,
                                        albumId = album.id,
                                    ),
                                )
                                onOpenAlbum(album)
                            },
                        )
                    }
                }
                if (q.isNotEmpty() && localArtists.isNotEmpty()) {
                    item { SectionHead(S.t_search_artists) }
                    items(localArtists.size, key = { "lr${localArtists[it].name}" }) { index ->
                        val artist = localArtists[index]
                        val albumsLine = com.eyadmkv.nagham.ui.albums(artist.albumCount, arabicDigits)
                        SearchResultRow(
                            title = artist.name,
                            subtitle = albumsLine,
                            artwork = null,
                            duration = null,
                            playing = false,
                            showDivider = index != localArtists.lastIndex,
                            onMore = {
                                onMore(
                                    RowTarget(
                                        title = artist.name,
                                        subtitle = albumsLine,
                                        artwork = null,
                                    ),
                                )
                            },
                            onClick = {
                                history.record(
                                    SearchEntry(
                                        id = "r:${artist.name}",
                                        kind = SearchEntryKind.ARTIST,
                                        source = SearchSource.LIBRARY,
                                        title = artist.name,
                                        subtitle = "",
                                    ),
                                )
                                run(artist.name)
                            },
                        )
                    }
                }
            }

            if (activeSource == Source.YOUTUBE && q.isNotEmpty()) {
                if (showSongs && songs.isNotEmpty()) {
                    item {
                        SectionHead(
                            if (currentFilter == SearchFilter.VIDEOS) S.t_search_videos else S.s048,
                        )
                    }
                    items(songs.size, key = { "ys${songs[it].videoId}" }) { index ->
                        val song = songs[index]
                        val problem = rowFailure?.takeIf { it.first == song.videoId }?.second
                        val playing = player.title == song.title && player.title.isNotEmpty()
                        SearchResultRow(
                            title = song.title,
                            subtitle = problem?.let { streamFailureText(it) }
                                ?: listOfNotNull(song.artist.takeIf { it.isNotBlank() }, song.album)
                                    .joinToString(" · "),
                            artwork = song.thumbnailUrl,
                            duration = if (song.durationMs > 0) formatDuration(song.durationMs, arabicDigits) else null,
                            playing = playing && player.isPlaying,
                            showDivider = index != songs.lastIndex,
                            failed = problem != null,
                            pending = pendingId == song.videoId,
                            onMore = {
                                onMore(
                                    RowTarget(
                                        title = song.title,
                                        subtitle = song.artist,
                                        artwork = song.thumbnailUrl,
                                        song = song,
                                    ),
                                )
                            },
                            onClick = {
                                // The tap resolves first, so a track that will not play says why on
                                // its own row instead of failing silently inside the player. The
                                // player's open then hits the resolver's cache, not a second request.
                                if (pendingId == null) {
                                    playGeneration += 1
                                    val mine = playGeneration
                                    // A song the phone already has plays from the phone: a stream
                                    // is the fallback, not the first answer. The match is
                                    // LocalFirst's, the same one the player makes, so the two
                                    // cannot disagree about which file a result is.
                                    val local = LocalFirst.match(song, library.tracks)
                                    if (local != null) {
                                        history.record(
                                            SearchEntry(
                                                id = song.videoId,
                                                kind = SearchEntryKind.TRACK,
                                                source = SearchSource.YOUTUBE,
                                                title = song.title,
                                                subtitle = song.artist,
                                                artwork = song.thumbnailUrl,
                                            ),
                                        )
                                        // The library stays the queue: the file that was picked
                                        // is played where it sits in it, not on its own.
                                        onPlayLocal(
                                            library.tracks,
                                            library.tracks.indexOf(local).coerceAtLeast(0),
                                        )
                                        return@SearchResultRow
                                    }
                                    pendingId = song.videoId
                                    rowFailure = null
                                    scope.launch {
                                        val outcome = NaghamApp.instance.streaming.resolve(song.videoId)
                                        pendingId = null
                                        // Something else was played while this was resolving: the
                                        // resolve is stale and the queue is not its to replace.
                                        if (mine != playGeneration) return@launch
                                        val trouble = outcome.exceptionOrNull()
                                        if (trouble == null) {
                                            history.record(
                                                SearchEntry(
                                                    id = song.videoId,
                                                    kind = SearchEntryKind.TRACK,
                                                    source = SearchSource.YOUTUBE,
                                                    title = song.title,
                                                    subtitle = song.artist,
                                                    artwork = song.thumbnailUrl,
                                                ),
                                            )
                                            onPlayStream(songs, index)
                                        } else {
                                            rowFailure = song.videoId to trouble.toStreamFailure()
                                        }
                                    }
                                }
                            },
                        )
                    }
                }

                if (showAlbums && albums.isNotEmpty()) {
                    item { SectionHead(S.s052) }
                    items(albums.size, key = { "ya${albums[it].id}" }) { index ->
                        BrowseRow(
                            item = albums[index],
                            showDivider = index != albums.lastIndex,
                            onMore = onMore,
                            onClick = { openBrowse(it) },
                        )
                    }
                }

                if (showArtists && artists.isNotEmpty()) {
                    item { SectionHead(S.t_search_artists) }
                    items(artists.size, key = { "yr${artists[it].id}" }) { index ->
                        BrowseRow(
                            item = artists[index],
                            showDivider = index != artists.lastIndex,
                            onMore = onMore,
                            onClick = { openBrowse(it) },
                        )
                    }
                }

                if (currentFilter == SearchFilter.ALL && playlists.isNotEmpty()) {
                    item { SectionHead(S.t_search_playlists) }
                    items(playlists.size, key = { "yp${playlists[it].id}" }) { index ->
                        BrowseRow(
                            item = playlists[index],
                            showDivider = index != playlists.lastIndex,
                            onMore = onMore,
                            onClick = { openBrowse(it) },
                        )
                    }
                }

                val continuation = page?.continuation
                if (continuation != null && !busy && failure == null) {
                    item {
                        // Composed only when the list reaches it, so the page is asked for when
                        // the owner scrolls to the end rather than on the first frame.
                        LaunchedEffect(continuation) { loadMore(continuation) }
                        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(bottomPadding)) }
        }
    }
}

/**
 * An artist, album or playlist row from YouTube: the same 52dp row as a song, without a
 * duration, because there is nothing to play from here.
 *
 * A tap opens the row's own page. It used to search the name again, which is what shipped in
 * 1.1.0 and what the person who reported it called a dead row.
 */
@Composable
private fun BrowseRow(
    item: RemoteBrowse,
    showDivider: Boolean,
    onMore: (RowTarget) -> Unit,
    onClick: (RemoteBrowse) -> Unit,
) {
    SearchResultRow(
        title = item.title,
        subtitle = item.subtitle,
        artwork = item.thumbnailUrl,
        duration = null,
        playing = false,
        showDivider = showDivider,
        onMore = {
            onMore(
                RowTarget(
                    title = item.title,
                    subtitle = item.subtitle,
                    artwork = item.thumbnailUrl,
                ),
            )
        },
        onClick = { onClick(item) },
    )
}

@Composable
private fun SectionHead(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = NaghamType.searchSectionHead,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SearchGutter, end = SearchGutter, top = 16.dp, bottom = 6.dp),
    )
}
