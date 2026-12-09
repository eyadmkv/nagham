package com.eyadmkv.nagham.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eyadmkv.nagham.ui.components.FilledButton
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.NaghamSwitch
import com.eyadmkv.nagham.ui.components.NoteLine
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.components.SettingRow
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.theme.NaghamType

/** One station built from the library: a seed artist and how wide its neighbourhood runs. */
data class RadioStation(
    val name: String,
    val subtitle: String,
    val artUri: String,
)

/**
 * Radio. A hero seeded from the current track, the stations the library supports, and the
 * autoplay switches. Render: mockups/screens/49-radio.png.
 */
@Composable
fun RadioScreen(
    seedTitle: String,
    seedArtUri: String?,
    seedLine: String,
    stations: List<RadioStation>,
    autoplayQueue: Boolean,
    mixYoutube: Boolean,
    arabicDigits: Boolean,
    onStart: () -> Unit,
    onStation: (RadioStation) -> Unit,
    onAutoplayQueue: (Boolean) -> Unit,
    onMixYoutube: (Boolean) -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Text(
                "الراديو",
                style = NaghamType.headline,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
            )

            Box(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                    .fillMaxWidth()
                    .height(186.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                if (seedArtUri != null) {
                    AsyncImage(
                        model = seedArtUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                            1f to MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        ),
                    ),
                )
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("راديو من مكتبتك", style = NaghamType.cardLabel, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "من $seedTitle",
                            style = NaghamType.editorialTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Text(
                            seedLine,
                            style = NaghamType.editorialSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    FilledButton(label = "ابدأ الراديو", glyph = Ic.play, onClick = onStart)
                }
            }

            SectionHead(
                title = "محطات مبنية على مكتبتك",
                count = formatCount(stations.size, arabicDigits),
            )
            GroupedList {
                stations.forEachIndexed { index, station ->
                    GroupRow(
                        title = station.name,
                        subtitle = station.subtitle,
                        artUri = station.artUri,
                        height = 58.dp,
                        artSize = 44.dp,
                        showDivider = index != stations.lastIndex,
                        onClick = { onStation(station) },
                        trailing = { Ic(Ic.play, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant) },
                    )
                }
            }

            SectionHead(title = "التشغيل التلقائي")
            GroupedList {
                SettingRow(
                    title = "تابع بعد نهاية القائمة",
                    value = "يبني راديو من آخر أغنية، من مكتبتك",
                    trailing = { NaghamSwitch(checked = autoplayQueue, onToggle = { onAutoplayQueue(!autoplayQueue) }) },
                )
                Box(
                    Modifier.padding(start = 16.dp, end = 16.dp).fillMaxWidth().height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                )
                SettingRow(
                    title = "امزج مصادر يوتيوب ميوزيك",
                    value = "يتطلب حساب يوتيوب ميوزيك متصلًا",
                    trailing = { NaghamSwitch(checked = mixYoutube, onToggle = { onMixYoutube(!mixYoutube) }) },
                )
            }

            NoteLine("الراديو محلي بالكامل: لا يُشغِّل شيئًا لا تملكه، ولا يتصل بأي خدمة.")
            Spacer(Modifier.height(bottomPadding))
        }
    }
}
