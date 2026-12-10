package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.eyadmkv.nagham.data.lyrics.LyricLine
import com.eyadmkv.nagham.data.lyrics.Lyrics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Lyrics. The sleeve becomes the room, the words run right-aligned with the sung line carrying
 * the weight, and the scrubber is the only control. Render: mockups/screens/46-lyrics.png.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LyricsScreen(
    title: String,
    artist: String,
    album: String,
    artUri: String?,
    lyrics: Lyrics?,
    positionMs: Long,
    durationMs: Long,
    arabicDigits: Boolean,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    favourite: Boolean = false,
    onFavourite: () -> Unit,
    onMore: () -> Unit,
    onOpenSource: (String) -> Unit = {},
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val active = lyrics?.lineAt(positionMs) ?: -1
    val activeWord = if (active >= 0) lyrics?.wordAt(positionMs, active) ?: -1 else -1
    val sung = if (active >= 0 && activeWord >= 0) lyrics?.wordProgress(positionMs, active, activeWord) ?: 0f else 0f
    val scroller = rememberScrollState()
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(active) {
        if (active >= 0) runCatching { requester.bringIntoView() }
    }
    Box(modifier.fillMaxSize().background(Color(0xFF100E0C))) {
        if (artUri != null) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.62f,
                modifier = Modifier.fillMaxSize().blur(58.dp),
            )
        }
        Box(Modifier.fillMaxSize().background(Color(0xA6100E0C)))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xB3100E0C),
                    0.15f to Color(0x9E100E0C),
                    0.42f to Color(0x8F100E0C),
                    0.78f to Color(0xB3100E0C),
                    1f to Color(0xF2100E0C),
                ),
            ),
        )

        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 30.dp, end = 30.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                Artwork(uri = artUri, size = 60.dp, corner = 9.dp, placeholderGlyph = 20.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = NaghamType.aboutTitle,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (artist.isBlank()) album else "$album · $artist",
                        style = NaghamType.body,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(
                        Modifier.size(33.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) { IconBtn(if (favourite) Ic.heartSolid else Ic.heart, if (favourite) S.s046 else S.s055, onFavourite, size = 33.dp, glyph = 17.dp, tint = if (favourite) MaterialTheme.colorScheme.primary else Color.White) }
                    Box(
                        Modifier.size(33.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) { IconBtn(Ic.ellipsis, S.s173, onMore, size = 33.dp, glyph = 17.dp, tint = Color.White) }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(scroller)
                    .padding(start = 30.dp, end = 30.dp, top = 10.dp, bottom = 118.dp),
            ) {
                val shown = lyrics?.lines.orEmpty()
                if (shown.isEmpty()) {
                    Text(
                        S.s214,
                        style = NaghamType.sectionHead,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
                shown.forEachIndexed { index, line ->
                    val distance = if (active < 0) index + 3 else kotlin.math.abs(index - active)
                    val current = index == active
                    val targetAlpha = when (distance) {
                        0 -> 1f
                        1 -> 0.55f
                        2 -> 0.37f
                        else -> 0.22f
                    }
                    val alpha by androidx.compose.animation.core.animateFloatAsState(
                        targetAlpha,
                        if (com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current) androidx.compose.animation.core.snap()
                        else androidx.compose.animation.core.tween(300),
                        label = "lyric-line",
                    )
                    val mark = if (current) Modifier.bringIntoViewRequester(requester) else Modifier
                    if (current && line.wordSynced) {
                        Text(
                            marked(line, activeWord, sung, MaterialTheme.colorScheme.primary),
                            fontSize = 34.sp,
                            lineHeight = 45.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = mark.padding(bottom = 30.dp),
                        )
                    } else {
                        Text(
                            line.text,
                            fontSize = if (current) 34.sp else 26.sp,
                            lineHeight = if (current) 45.sp else 37.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                            color = Color.White.copy(alpha = alpha),
                            modifier = mark.padding(bottom = if (current) 30.dp else 24.dp),
                        )
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(start = 30.dp, end = 30.dp, bottom = 34.dp)) {
                // The badge names the source and opens its page, which is where the credit is met.
                val creditUrl = lyrics?.pageUrl ?: lyrics?.source?.creditUrl?.let { "https://$it" }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (creditUrl != null) Modifier.clickable { onOpenSource(creditUrl) } else Modifier),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(S.s118, style = NaghamType.listSub, color = Color.White.copy(alpha = 0.62f))
                    Text(
                        lyrics?.source?.label.orEmpty(),
                        style = NaghamType.listSub,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    if (creditUrl != null) Ic(Ic.chevronLeft, 12.dp, Color.White.copy(alpha = 0.7f))
                }
                Spacer(Modifier.height(11.dp))
                val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                var scrubbed by remember { mutableStateOf<Float?>(null) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .seekable(onScrub = { scrubbed = it }, onCommit = { scrubbed?.let(onSeek); scrubbed = null }),
                    contentAlignment = Alignment.Center,
                ) {
                  Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.26f)),
                  ) {
                    Box(
                        Modifier
                            .fillMaxWidth(scrubbed ?: fraction)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.94f)),
                    )
                  }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        formatDuration(positionMs, arabicDigits),
                        style = NaghamType.seekTime,
                        color = Color.White.copy(alpha = 0.66f),
                    )
                    Text(
                        formatDuration(durationMs, arabicDigits),
                        style = NaghamType.seekTime,
                        color = Color.White.copy(alpha = 0.66f),
                    )
                }
            }
        }
    }
}

/** The sung words in white, the word being sung in the accent, the rest still dim. */
private fun marked(line: LyricLine, sung: Int, progress: Float, accent: Color): AnnotatedString =
    buildAnnotatedString {
        line.words.forEachIndexed { index, word ->
            val style = when {
                index < sung -> SpanStyle(color = Color.White)
                index == sung -> SpanStyle(
                    color = accent.copy(alpha = 0.6f + 0.4f * progress.coerceIn(0f, 1f)),
                    fontWeight = FontWeight.Bold,
                )
                else -> SpanStyle(color = Color.White.copy(alpha = 0.42f))
            }
            withStyle(style) { append(word.text) }
            if (index != line.words.lastIndex) append(" ")
        }
    }
