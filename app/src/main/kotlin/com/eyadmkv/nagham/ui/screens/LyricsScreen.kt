package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType

/** One line of the words, and how far it sits from the one being sung. */
data class LyricLine(val text: String, val distance: Int)

/**
 * Lyrics. The sleeve becomes the room, the words run right-aligned with the sung line carrying
 * the weight, and the scrubber is the only control. Render: mockups/screens/46-lyrics.png.
 */
@Composable
fun LyricsScreen(
    title: String,
    artist: String,
    album: String,
    artUri: String?,
    lines: List<LyricLine>,
    provider: String,
    positionMs: Long,
    durationMs: Long,
    arabicDigits: Boolean,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    onFavourite: () -> Unit,
    onMore: () -> Unit,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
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
                    ) { IconBtn(Ic.heart, "أضف إلى المفضلة", onFavourite, size = 33.dp, glyph = 17.dp, tint = Color.White) }
                    Box(
                        Modifier.size(33.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) { IconBtn(Ic.ellipsis, "خيارات أخرى", onMore, size = 33.dp, glyph = 17.dp, tint = Color.White) }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 30.dp, end = 30.dp, top = 10.dp, bottom = 118.dp),
            ) {
                lines.forEach { line ->
                    val active = line.distance == 0
                    val alpha = when (line.distance) {
                        0 -> 1f
                        1 -> 0.55f
                        2 -> 0.37f
                        else -> 0.22f
                    }
                    Text(
                        line.text,
                        fontSize = if (active) 34.sp else 26.sp,
                        lineHeight = if (active) 45.sp else 37.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = Color.White.copy(alpha = alpha),
                        modifier = Modifier.padding(bottom = if (active) 30.dp else 24.dp),
                    )
                }
            }

            Column(Modifier.fillMaxWidth().padding(start = 30.dp, end = 30.dp, bottom = 34.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("الكلمات من", style = NaghamType.listSub, color = Color.White.copy(alpha = 0.62f))
                    Text(
                        provider,
                        style = NaghamType.listSub,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Ic(Ic.chevronLeft, 12.dp, Color.White.copy(alpha = 0.7f))
                }
                Spacer(Modifier.height(11.dp))
                val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.26f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.94f)),
                    )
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
