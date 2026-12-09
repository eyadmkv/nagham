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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.eyadmkv.nagham.data.lyrics.LyricLine
import com.eyadmkv.nagham.data.lyrics.Lyrics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlinx.coroutines.launch

/**
 * Lyrics: the sleeve as the room, the words centred, the playing line lit and the rest
 * receding, the source named under the words, the scrubber, and the transport.
 *
 * The composition is the one the owner sent from YouTube Music; the type and the falloff are
 * BitChord's (sharedUi/.../player/PlayerLyrics.kt), copied as metrics rather than as code: one
 * size for every line at 34/41 ExtraBold, the stack at 98% with the playing line at 100%, alpha
 * 1 / .74 / .6 / .48 / .4 / .34 by distance, blur 0 / 1 / 1 / 1.7 / 2.4dp, unsung words at .45,
 * a 10dp halo inset, 30dp gutters. Render: mockups/screens/56-lyrics-player-centered.png.
 *
 * States, all in the same room: the words ([lyrics]), the first fetch ([loading]), and a track
 * that has none (one line, and the credit says so and opens the sources).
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
    loading: Boolean = false,
    isPlaying: Boolean = true,
    onToggle: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onOpenSource: (String) -> Unit = {},
    onOpenSources: () -> Unit = {},
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val active = lyrics?.lineAt(positionMs) ?: -1
    val activeWord = if (active >= 0) lyrics?.wordAt(positionMs, active) ?: -1 else -1
    val sung = if (active >= 0 && activeWord >= 0) lyrics?.wordProgress(positionMs, active, activeWord) ?: 0f else 0f
    val scroller = rememberScrollState()
    val scope = rememberCoroutineScope()
    val lineTops = remember { mutableStateMapOf<Int, Float>() }
    var viewportPx by remember { mutableStateOf(0) }
    var anchored by remember { mutableStateOf(false) }
    // The playing line sits above the middle of the room, the way the mockup frames it, so the
    // words ahead of it stay visible and the ones behind it fade off the top.
    // Read during composition so the effect re-runs once the lines have been measured; a map
    // read inside the effect would not re-trigger it.
    val anchorTop = lineTops[active]
    LaunchedEffect(anchorTop, viewportPx) {
        val top = anchorTop
        if (active >= 0 && top != null && viewportPx > 0) {
            val wanted = (top - viewportPx * LINE_ANCHOR).toInt()
            val max = scroller.maxValue
            val target = if (max > 0) wanted.coerceIn(0, max) else wanted.coerceAtLeast(0)
            scope.launch {
                // First frame lands where it belongs instead of travelling there; after that the
                // stack follows the song.
                if (anchored) scroller.animateScrollTo(target) else scroller.scrollTo(target)
                anchored = true
            }
        }
    }
    Box(modifier.fillMaxSize().background(Color(0xFF100E0C))) {
        if (artUri != null) {
            // The room is the sleeve, but only as weather: the cover decoded at a twenty-fourth
            // of the screen and drawn back up through bilinear filtering, which is the same soft
            // wash a large blur gives and renders everywhere, software renderers included.
            val context = LocalContext.current
            val wash = remember(artUri) {
                ImageRequest.Builder(context).data(artUri).size(WASH_PX).allowHardware(false).build()
            }
            AsyncImage(
                model = wash,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 1f,
                filterQuality = FilterQuality.Medium,
                colorFilter = ColorFilter.colorMatrix(washMatrix()),
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Two layers of the same warm brown, the cover's own colour neutralised underneath so
        // nothing red survives into the wash. The stops are the mockup's, measured off it.
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    0.30f to Color.Transparent,
                    1f to VEIL_DARK.copy(alpha = 0.34f),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to VEIL_DARK.copy(alpha = 0.62f),
                    0.15f to VEIL_DARK.copy(alpha = 0.50f),
                    0.42f to VEIL_DARK.copy(alpha = 0.44f),
                    0.78f to VEIL_DARK.copy(alpha = 0.58f),
                    0.96f to VEIL_DARK.copy(alpha = 0.86f),
                    1f to VEIL_DARK.copy(alpha = 0.94f),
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

            // Room below the last line so any line, the last one included, can reach the anchor.
            val tailRoom = with(androidx.compose.ui.platform.LocalDensity.current) {
                (viewportPx * (1f - LINE_ANCHOR)).toDp().coerceAtLeast(24.dp)
            }
            val shown = lyrics?.lines.orEmpty()
            if (shown.isNotEmpty()) {
                Column(
                    Modifier
                        .weight(1f)
                        .onSizeChanged { viewportPx = it.height }
                        .verticalScroll(scroller)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.05f to Color.Black,
                                    0.62f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .padding(start = 30.dp, end = 30.dp, top = 96.dp, bottom = tailRoom),
                ) {
                    shown.forEachIndexed { index, line ->
                        val distance = if (active < 0) index + 3 else kotlin.math.abs(index - active)
                        val current = index == active
                        val alphaStep = distance.coerceAtMost(LINE_ALPHA.lastIndex)
                        val blurStep = distance.coerceAtMost(LINE_BLUR.lastIndex)
                        val targetAlpha = if (current) 1f else LINE_ALPHA[alphaStep]
                        val targetBlur = if (current || distance == 0) 0.dp else LINE_BLUR[blurStep]
                        val alpha by androidx.compose.animation.core.animateFloatAsState(
                            targetAlpha,
                            if (com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current) androidx.compose.animation.core.snap()
                            else androidx.compose.animation.core.tween(400, easing = LINE_EASING),
                            label = "lyric-line",
                        )
                        val blurDp by androidx.compose.animation.core.animateDpAsState(
                            targetBlur,
                            if (com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current) androidx.compose.animation.core.snap()
                            else androidx.compose.animation.core.tween(400, easing = LINE_EASING),
                            label = "lyric-blur",
                        )
                        val scale by androidx.compose.animation.core.animateFloatAsState(
                            if (current) 1f else 0.98f,
                            if (com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current) androidx.compose.animation.core.snap()
                            else androidx.compose.animation.core.tween(400, easing = LINE_EASING),
                            label = "lyric-scale",
                        )
                        val mark = Modifier.onGloballyPositioned { lineTops[index] = it.positionInParent().y }
                        val base = mark
                            .fillMaxWidth()
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                            .clickable(enabled = line.startMs > 0 && durationMs > 0) {
                                onSeek((line.startMs.toFloat() / durationMs).coerceIn(0f, 1f))
                            }
                            .padding(bottom = 10.dp)
                        if (current && line.wordSynced) {
                            Text(
                                marked(line, activeWord, sung, Color.White),
                                fontSize = 34.sp,
                                lineHeight = 41.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                style = TextStyleGlow,
                                modifier = base,
                            )
                        } else {
                            Text(
                                line.text,
                                fontSize = 34.sp,
                                lineHeight = 41.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = Color.White.copy(alpha = alpha),
                                style = if (current) TextStyleGlow else androidx.compose.ui.text.TextStyle.Default,
                                modifier = base,
                            )
                        }
                    }
                }
            } else {
                // The room stays. One ring while the first fetch runs, one line when the chain
                // came back with nothing, and never a spinner that resolves to nothing.
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 30.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            Modifier.size(40.dp),
                            color = Color.White.copy(alpha = 0.72f),
                            strokeWidth = 3.dp,
                        )
                    } else {
                        Text(
                            S.s210,
                            fontSize = 26.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(start = 30.dp, end = 30.dp, bottom = 10.dp)) {
                // The credit names the source and opens its page, which is where the licence is
                // met. With no words at all it says so, and opens the list of sources instead.
                val creditUrl = lyrics?.pageUrl ?: lyrics?.source?.creditUrl?.let { "https://$it" }
                val noWords = lyrics == null && !loading
                if (lyrics != null || noWords) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .then(
                                when {
                                    creditUrl != null -> Modifier.clickable { onOpenSource(creditUrl) }
                                    noWords -> Modifier.clickable { onOpenSources() }
                                    else -> Modifier
                                },
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (lyrics != null) {
                            Text(S.s118, style = NaghamType.listSub, color = Color.White.copy(alpha = 0.62f))
                        }
                        Text(
                            if (lyrics != null) lyrics.source.label else S.s269,
                            style = NaghamType.listSub,
                            color = Color.White.copy(alpha = 0.8f),
                            textDecoration = if (noWords) null else TextDecoration.Underline,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        if (creditUrl != null || noWords) Ic(Ic.chevronLeft, 12.dp, Color.White.copy(alpha = 0.7f))
                    }
                }
                Spacer(Modifier.height(12.dp))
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
                    // Elapsed at the reading start, remaining at the other end, and the two
                    // always sum to the length.
                    Text(
                        formatDuration(positionMs, arabicDigits),
                        style = NaghamType.seekTime,
                        color = Color.White.copy(alpha = 0.66f),
                    )
                    Text(
                        "-" + formatDuration((durationMs - positionMs).coerceAtLeast(0L), arabicDigits),
                        style = NaghamType.seekTime,
                        color = Color.White.copy(alpha = 0.66f),
                    )
                }
                // In RTL the row already puts next on the left, but the glyphs still point the LTR
                // way, which reads as reversed in Arabic. Mirror the two skips so the icon and the
                // button agree; the hit target moves with the button.
                val mirror = Modifier.drawWithContent {
                    scale(scaleX = -1f, scaleY = 1f, pivot = center) { this@drawWithContent.drawContent() }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.weight(1f))
                    IconBtn(Ic.skipForward, S.s090, onNext, modifier = mirror, size = 44.dp, glyph = 30.dp, tint = Color.White)
                    Spacer(Modifier.weight(1f))
                    IconBtn(if (isPlaying) Ic.pause else Ic.play, if (isPlaying) S.s065 else S.s152, onToggle, size = 52.dp, glyph = 36.dp, tint = Color.White)
                    Spacer(Modifier.weight(1f))
                    IconBtn(Ic.skipBack, S.s108, onPrevious, modifier = mirror, size = 44.dp, glyph = 30.dp, tint = Color.White)
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** BitChord's phone falloff: the playing line, then 0.74, 0.6, 0.48, 0.4, 0.34 and a floor. */
private const val LINE_ANCHOR = 0.36f
private val VEIL_DARK = Color(0xFF0A0908)

/**
 * The cover neutralised, then tinted warm: saturation is pulled out first so the painting's own
 * red cannot become a hotspot, and the colour is put back as one warm brown by scaling the rows
 * of the saturation matrix. D * S, so the rows are what the tint multiplies.
 */
private fun washMatrix(
    saturation: Float = 0.12f,
    red: Float = 0.82f,
    green: Float = 0.68f,
    blue: Float = 0.52f,
): ColorMatrix {
    // Luminance-preserving saturation, then the tint as a scale on each colour row (D * S).
    val s = saturation
    val inverse = 1f - s
    val rows = floatArrayOf(
        0.213f + 0.787f * s, 0.715f - 0.715f * s, 0.072f - 0.072f * s, 0f, 0f,
        0.213f - 0.213f * s, 0.715f + 0.285f * s, 0.072f - 0.072f * s, 0f, 0f,
        0.213f - 0.213f * s, 0.715f - 0.715f * s, 0.072f + 0.928f * s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
    val scale = floatArrayOf(red, green, blue)
    for (row in 0..2) for (column in 0..3) rows[row * 5 + column] *= scale[row]
    check(inverse >= 0f)
    return ColorMatrix(rows)
}
private const val WASH_PX = 24

private val LINE_ALPHA = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
private val LINE_BLUR = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp)
private val LINE_EASING = androidx.compose.animation.core.CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)

/** The soft halo the playing line carries so it holds over a light sleeve. */
private val TextStyleGlow = androidx.compose.ui.text.TextStyle(
    shadow = Shadow(Color.White.copy(alpha = 0.30f), blurRadius = 22f),
)

/** The sung words in white, the word being sung in the accent, the rest still dim. */
private fun marked(line: LyricLine, sung: Int, progress: Float, accent: Color): AnnotatedString =
    buildAnnotatedString {
        line.words.forEachIndexed { index, word ->
            val style = when {
                index < sung -> SpanStyle(color = Color.White)
                index == sung -> SpanStyle(color = accent)
                else -> SpanStyle(color = Color.White.copy(alpha = 0.45f))
            }
            withStyle(style) { append(word.text) }
            if (index != line.words.lastIndex) append(" ")
        }
    }
