package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eyadmkv.nagham.data.streaming.BrowseKind
import com.eyadmkv.nagham.data.canvas.AppleCatalogue
import com.eyadmkv.nagham.data.canvas.AppleArtistArtRepository
import com.eyadmkv.nagham.data.streaming.RemoteBrowse
import com.eyadmkv.nagham.data.streaming.RemotePage
import com.eyadmkv.nagham.data.streaming.RemoteSection
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.data.streaming.toStreamFailure
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.CircleActionBtn
import com.eyadmkv.nagham.ui.components.FilledButton
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.SearchResultRow
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.providerDigits
import com.eyadmkv.nagham.ui.formatSpan
import com.eyadmkv.nagham.ui.screens.sheets.RowTarget
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.streamFailureText
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * The page a search row opens: the row that was tapped as the header, the page's own songs
 * under it, and the page's albums and playlists as rows below those.
 *
 * The shape is BitChord's release page (DetailScreen.kt at 06b6585): sleeve, title, the credit
 * line under it, the facts line, then shuffle and play, then the songs. Its own page also
 * carries a save-to-library circle; Nagham has no YouTube library to save into, so that control
 * is not drawn rather than drawn dead, which is the arrangement BitChord itself uses on a page
 * it cannot save.
 *
 * A tap on a song plays the page from that row, and a tap on a row inside the page opens that
 * page, which is what BitChord does with both. The songs are drawn with the same row component
 * the search screen uses, so a row looks the same wherever it is found.
 */
@Composable
fun BrowseScreen(
    browseId: String,
    kind: BrowseKind,
    title: String,
    subtitle: String,
    artwork: String?,
    player: PlayerUiState,
    arabicDigits: Boolean,
    load: suspend (String, String?) -> Result<RemotePage>,
    onPlayStream: (List<RemoteSong>, Int) -> Unit,
    onOpenBrowse: (RemoteBrowse) -> Unit,
    onMore: (RowTarget) -> Unit,
    onBack: () -> Unit,
    topInset: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    /**
     * A page the caller already holds. The screenshot harness passes one so a render never waits
     * on a request; the app passes nothing and the page is read from [load].
     */
    /**
     * The artist's looping clip, when there is one. BitChord's artist header plays Apple Music's
     * own artist clip over the artwork; this is where that comes from, and it is a parameter so a
     * render can be handed "no clip" instead of reaching for the network.
     *
     * Nothing on the page waits on it: the artwork is already drawn, and the clip only replaces it
     * once it is playing.
     */
    clip: suspend (String, List<String>) -> String? = { name, titles ->
        AppleArtistArtRepository.clip(name) { titles }
    },
    initialPage: RemotePage? = null,
    /**
     * The page's scroll position. Remembered here by default; a caller can hand one in to open the
     * page part-way down, which is what a render of the block below the songs needs.
     */
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    var songList by remember(browseId) { mutableStateOf(initialPage?.songs.orEmpty()) }
    var rowList by remember(browseId) { mutableStateOf(initialPage?.browse.orEmpty()) }
    var sectionList by remember(browseId) { mutableStateOf(initialPage?.sections.orEmpty()) }
    var clipUrl by remember(browseId) { mutableStateOf<String?>(null) }
    // An artist page's numbers and its own words, off the page header. Kept apart from the page
    // itself because a continuation carries rows and nothing else, so a later page must not wipe
    // what the first one said.
    var aboutText by remember(browseId) { mutableStateOf(initialPage?.description) }
    var subscriberText by remember(browseId) { mutableStateOf(initialPage?.subscriberText) }
    var listenersText by remember(browseId) { mutableStateOf(initialPage?.listenersText) }
    // The artist the page itself credits. An album page states it once, in the header, and never on
    // a row, so a row with no artist of its own is drawn with this one. Kept apart from the page
    // for the same reason as the artist's numbers above: a continuation carries rows and nothing
    // else, and a later page must not wipe what the first one said.
    var pageArtist by remember(browseId) { mutableStateOf(initialPage?.pageArtist) }

    // Only an artist page has the motion header, and only once the page has titles to prove a
    // same-named Apple artist against. A release page never asks.
    LaunchedEffect(browseId, kind, sectionList.size, songList.size) {
        if (kind != BrowseKind.ARTIST || clipUrl != null) return@LaunchedEffect
        if (title.isBlank() || (sectionList.isEmpty() && songList.isEmpty())) return@LaunchedEffect
        val titles = AppleCatalogue.titlesOf(RemotePage(songList, null, rowList, sectionList))
        clipUrl = clip(title, titles)
    }
    var continuation by remember(browseId) { mutableStateOf(initialPage?.continuation) }
    var busy by remember(browseId) { mutableStateOf(initialPage == null) }
    var loadingMore by remember(browseId) { mutableStateOf(false) }
    var failure by remember(browseId) { mutableStateOf<StreamFailure?>(null) }
    var generation by remember(browseId) { mutableStateOf(0) }

    LaunchedEffect(browseId) {
        if (initialPage != null) return@LaunchedEffect
        busy = true
        failure = null
        val mine = ++generation
        val outcome = load(browseId, null)
        // A newer page owns the screen now: this answer is not the one being read.
        if (mine != generation) return@LaunchedEffect
        busy = false
        outcome
            .onSuccess { page ->
                songList = page.songs
                rowList = page.browse
                sectionList = page.sections
                continuation = page.continuation
                aboutText = page.description ?: aboutText
                subscriberText = page.subscriberText ?: subscriberText
                listenersText = page.listenersText ?: listenersText
                pageArtist = page.pageArtist ?: pageArtist
            }
            .onFailure { failure = it.toStreamFailure() }
    }

    // BitChord's artist page leads with the newest release in the page's own shelves: the MPRE row
    // with the greatest year in its second line, and the later row when two agree.
    val topRelease = if (kind == BrowseKind.ARTIST) sectionList.topRelease() else null
    val totalMs = songList.sumOf { it.durationMs }
    val facts = buildList {
        if (songList.isNotEmpty()) {
            add(songs(songList.size, arabicDigits))
            if (totalMs > 0) add(formatSpan(totalMs, arabicDigits))
        }
    }.joinToString(" · ")

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item(key = "toolbar") {
            Row(
                Modifier.fillMaxWidth().padding(top = topInset).height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Ic(Ic.chevronRight, 22.dp, MaterialTheme.colorScheme.onSurface, S.s178)
                }
            }
        }

        item(key = "header") {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MotionArtwork(
                    uri = artwork,
                    clipUrl = clipUrl,
                    size = 224.dp,
                    corner = 8.dp,
                )
                Text(
                    title,
                    style = NaghamType.albumHeroTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        // The page's own line: "ألبوم • 2026" comes back from YouTube with Latin
                        // digits in an Arabic response, and the interface rule is no Latin digits,
                        // so the numerals are converted here the same way the shelves' are. The
                        // words stay the provider's.
                        providerDigits(subtitle, arabicDigits),
                        style = NaghamType.albumArtistLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp)
                            // The same placement the album page uses: Cairo's line box is taller
                            // than the reference's gaps, and a lineHeight below it does not move
                            // the glyph, so the credit and facts lines are placed explicitly.
                            .offset(y = (-9).dp),
                    )
                }
                if (facts.isNotBlank()) {
                    Text(
                        facts,
                        style = NaghamType.albumMetaLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp).offset(y = (-10).dp),
                    )
                }

                if (songList.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircleActionBtn(
                            Ic.shuffle,
                            S.s188,
                            onClick = { onPlayStream(songsWithPageArtist(songList.shuffled(), pageArtist), 0) },
                        )
                        FilledButton(
                            label = S.s152,
                            glyph = Ic.play,
                            onClick = { onPlayStream(songsWithPageArtist(songList, pageArtist), 0) },
                            height = 52.dp,
                            glyphSize = 20.dp,
                            modifier = Modifier.weight(1f),
                        )
                        // BitChord draws its save control greyed rather than leaving a hole when
                        // there is nowhere to save to. Nagham has no YouTube library, so it is
                        // drawn and disabled. It has no spoken label yet: the wording for "add to
                        // library" is not one the owner has chosen, and inventing Arabic here is
                        // the one thing this port does not do.
                        // BitChord's artist page carries a subscribe control where a release
                        // carries save. Nagham has no YouTube library to write to, so it is drawn
                        // in the same disabled style rather than left out: the page keeps
                        // BitChord's shape without faking an action.
                        CircleActionBtn(
                            if (kind == BrowseKind.ARTIST) Ic.user else Ic.plus,
                            "",
                            onClick = {},
                            enabled = false,
                        )
                    }
                }
            }
        }

        if (topRelease != null) {
            item(key = "top-release") {
                TopReleaseCard(
                    item = topRelease,
                    arabicDigits = arabicDigits,
                    onClick = { onOpenBrowse(topRelease) },
                )
            }
        }

        if (busy) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        }

        failure?.let { problem ->
            item(key = "failure") {
                Text(
                    streamFailureText(problem),
                    style = NaghamType.body,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
                )
            }
        }

        if (!busy && failure == null && songList.isEmpty() && rowList.isEmpty()) {
            item(key = "empty") {
                Text(
                    S.s211,
                    style = NaghamType.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            }
        }

        // An artist page is mostly shelves: BitChord puts them above the song strip, so they come
        // first here too. A release or a playlist has none.
        if (kind == BrowseKind.ARTIST && sectionList.isNotEmpty()) {
            shelfItems(sectionList, arabicDigits, onOpenBrowse)
        }

        if (songList.isNotEmpty()) {
            itemsIndexed(songList, key = { _, song -> "s${song.videoId}" }) { index, song ->
                val playing = player.title == song.title && player.title.isNotEmpty()
                SearchResultRow(
                    title = song.title,
                    subtitle = listOfNotNull(
                        song.artist.takeIf { it.isNotBlank() } ?: pageArtist, song.album,
                    ).joinToString(" · "),
                    artwork = song.thumbnailUrl ?: artwork,
                    duration = if (song.durationMs > 0) formatDuration(song.durationMs, arabicDigits) else null,
                    playing = playing && player.isPlaying,
                    showDivider = index != songList.lastIndex,
                    // An album page numbers its rows, as BitChord does: the sleeve is already the
                    // largest thing on the page, so the row carries the track's place instead.
                    number = if (kind == BrowseKind.ALBUM) formatCount(index + 1, arabicDigits) else null,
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
                    onClick = { onPlayStream(songsWithPageArtist(songList, pageArtist), index) },
                )
            }
        }

        if (kind == BrowseKind.ARTIST &&
            (!aboutText.isNullOrBlank() || !subscriberText.isNullOrBlank() || !listenersText.isNullOrBlank())
        ) {
            item(key = "about") {
                AboutBlock(
                    text = aboutText,
                    subscriberText = subscriberText,
                    listenersText = listenersText,
                    arabicDigits = arabicDigits,
                )
            }
        }

        if (kind != BrowseKind.ARTIST && sectionList.isNotEmpty()) {
            shelfItems(sectionList, arabicDigits, onOpenBrowse)
        }

        if (rowList.isNotEmpty()) {
            item(key = "rows-head") {
                Column {
                    Spacer(Modifier.height(12.dp))
                    SectionHead(if (kind == BrowseKind.ARTIST) S.s052 else S.t_search_playlists)
                }
            }
            itemsIndexed(rowList, key = { _, row -> "b${row.id}" }) { index, row ->
                SearchResultRow(
                    title = row.title,
                    subtitle = row.subtitle,
                    artwork = row.thumbnailUrl,
                    duration = null,
                    playing = false,
                    showDivider = index != rowList.lastIndex,
                    onMore = {
                        onMore(RowTarget(title = row.title, subtitle = row.subtitle, artwork = row.thumbnailUrl))
                    },
                    onClick = { onOpenBrowse(row) },
                )
            }
        }

        val token = continuation
        if (token != null && !busy) {
            item(key = "more") {
                LaunchedEffect(token) {
                    loadingMore = true
                    val mine = generation
                    val outcome = load(browseId, token)
                    loadingMore = false
                    if (mine != generation) return@LaunchedEffect
                    outcome.onSuccess { page ->
                        songList = songList + page.songs.filterNot { next -> songList.any { it.videoId == next.videoId } }
                        rowList = rowList + page.browse.filterNot { next -> rowList.any { it.id == next.id } }
                        sectionList = sectionList + page.sections.filterNot { next -> sectionList.any { it.title == next.title } }
                        continuation = page.continuation
                    }
                }
                Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                    if (loadingMore) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

/**
 * A page's shelves, in page order, each under YouTube's own title for it.
 *
 * The rows are carousels rather than list rows because that is how BitChord draws a page's
 * albums and singles, and a shelf is a sideways glance rather than a list to read.
 */
private fun androidx.compose.foundation.lazy.LazyListScope.shelfItems(
    sections: List<RemoteSection>,
    arabicDigits: Boolean,
    onOpen: (RemoteBrowse) -> Unit,
) {
    sections.forEach { section ->
        item(key = "sh-${section.title}") {
            Column {
                Spacer(Modifier.height(12.dp))
                SectionHead(section.title)
                LazyRow(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(section.items.size, key = { "${section.title}-${section.items[it].id}" }) { index ->
                        val item = section.items[index]
                        Column(
                            Modifier
                                .width(132.dp)
                                .clickable { onOpen(item) },
                        ) {
                            Artwork(uri = item.thumbnailUrl, size = 132.dp, corner = 8.dp)
                            Text(
                                item.title,
                                style = NaghamType.rowTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    providerDigits(item.subtitle, arabicDigits),
                                    style = NaghamType.searchRowSub,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The artist's artwork, with the looping clip over it once the clip is actually playing.
 *
 * BitChord's artist header is Apple's artist video behind a still that shows until the video has a
 * frame. This is the same arrangement without the Canvas machinery: the still is drawn first and
 * stays underneath, the video fades in on its first rendered frame, and a clip that never loads, or
 * fails, or is not there at all leaves exactly the still the page already had.
 */
@Composable
private fun MotionArtwork(uri: String?, clipUrl: String?, size: Dp, corner: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(corner))) {
        Artwork(uri = uri, size = size, corner = corner, placeholderGlyph = 48.dp)
        if (clipUrl != null) {
            ArtistClip(url = clipUrl, modifier = Modifier.matchParentSize())
        }
    }
}

/**
 * Apple's artist clip, muted and looping.
 *
 * The platform player rather than the app's own ExoPlayer: the clip is an HLS playlist, ExoPlayer
 * needs its HLS module for that, and a second player for one silent square is not worth a
 * dependency. Its volume is pinned to zero before it starts, so it can never be heard over the
 * music, and it is released with the view.
 */
@Composable
private fun ArtistClip(url: String, modifier: Modifier) {
    var started by remember(url) { mutableStateOf(false) }
    AndroidView(
        factory = { context ->
            android.widget.VideoView(context).apply {
                setOnPreparedListener { player ->
                    player.isLooping = true
                    player.setVolume(0f, 0f)
                    start()
                }
                setOnInfoListener { _, what, _ ->
                    if (what == android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) started = true
                    false
                }
                setVideoURI(android.net.Uri.parse(url))
            }
        },
        modifier = modifier.alpha(if (started) 1f else 0f),
    )
}

/** "2019" out of a shelf row's second line ("Album · 2019"). */
private val RELEASE_YEAR = Regex("""\b(19|20)\d{2}\b""")

/**
 * The release an artist page leads with: the newest album in the page's own shelves. BitChord reads
 * it the same way, year first and the later row when two agree, so a page without years falls back
 * to the last album rather than to nothing.
 */
private fun List<RemoteSection>.topRelease(): RemoteBrowse? =
    asSequence()
        .flatMap { it.items.asSequence() }
        .filter { it.id.startsWith("MPRE") }
        .withIndex()
        .maxWithOrNull(
            compareBy<IndexedValue<RemoteBrowse>> {
                RELEASE_YEAR.find(it.value.subtitle)?.value?.toIntOrNull() ?: 0
            }.thenByDescending { it.index },
        )?.value

/**
 * BitChord's artist page card for that release: the sleeve, the shelf's own line above the title,
 * and a chevron. Tapping it opens the release's page.
 */
@Composable
private fun TopReleaseCard(item: RemoteBrowse, arabicDigits: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(uri = item.thumbnailUrl, size = 88.dp, corner = 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (item.subtitle.isNotBlank()) {
                Text(
                    providerDigits(item.subtitle, arabicDigits),
                    style = NaghamType.albumMetaLine,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                item.title,
                style = NaghamType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Ic(Ic.chevronRight, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant, "")
    }
}

/**
 * The artist's own words, and the numbers the page header states for them.
 *
 * BitChord heads this block "About the artist"; Nagham has no such word in its own strings and this
 * port does not invent Arabic, so the block is drawn without a heading rather than with a made-up
 * one. The text and both numbers come from YouTube in the language the request asked for.
 */
@Composable
private fun AboutBlock(
    text: String?,
    subscriberText: String?,
    listenersText: String?,
    arabicDigits: Boolean,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
        if (!text.isNullOrBlank()) {
            Text(
                providerDigits(text, arabicDigits),
                style = NaghamType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
            )
        }
        if (!subscriberText.isNullOrBlank() || !listenersText.isNullOrBlank()) {
            Row(
                Modifier.padding(top = if (text.isNullOrBlank()) 0.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (!subscriberText.isNullOrBlank()) {
                    Text(
                        providerDigits(subscriberText, arabicDigits),
                        style = NaghamType.albumMetaLine,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!listenersText.isNullOrBlank()) {
                    Text(
                        providerDigits(listenersText, arabicDigits),
                        style = NaghamType.albumMetaLine,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * The list as the player should receive it.
 *
 * The capsule's second line is the player's own artist field, not a row's subtitle, so the
 * fallback has to travel with the song: an album page sends no per-track artist, and once the
 * play count stops taking the artist's place those tracks have nothing there. Without this the
 * row shows the album's artist and the capsule goes blank on the same track.
 */
internal fun songsWithPageArtist(list: List<RemoteSong>, pageArtist: String?): List<RemoteSong> {
    if (pageArtist.isNullOrBlank()) return list
    return list.map { if (it.artist.isNotBlank()) it else it.copy(artist = pageArtist) }
}
