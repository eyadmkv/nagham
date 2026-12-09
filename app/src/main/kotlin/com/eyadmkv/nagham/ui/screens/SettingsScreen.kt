package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.prefs.Prefs
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.formatClock
import com.eyadmkv.nagham.ui.folders
import com.eyadmkv.nagham.ui.theme.NaghamType
import java.util.Calendar

/**
 * Settings — الإعدادات. One large title, then inset grouped lists: المظهر, المكتبة, and the
 * version line at the foot. Render: mockups/screens/32-settings-after.png.
 */
@Composable
fun SettingsScreen(
    prefs: Prefs,
    state: LibraryState,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    onResumeChange: (Boolean) -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    arabicDigits: Boolean = true,
    onToggleDigits: () -> Unit = {},
    versionLabel: String = "نغم",
    updateLabel: String = "تحقق الآن",
    updateAvailable: Boolean = false,
    reduceMotion: Boolean = false,
    onReduceMotionChange: (Boolean) -> Unit = {},
    paletteLabel: String = "تلقائي",
    onlineLyrics: Boolean = false,
    onOnlineLyricsChange: (Boolean) -> Unit = {},
    onOpenPalette: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var resume by remember(prefs.resume) { mutableStateOf(prefs.resume) }
    val scannedAt = remember(state.library.scannedAt) {
        val calendar = Calendar.getInstance().apply { timeInMillis = state.library.scannedAt }
        formatClock(calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE))
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = topInset),
    ) {
        Text(
            "الإعدادات",
            style = NaghamType.screenTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
        )

        GroupLabel("المظهر")
        GroupedRows {
            NavRow(Ic.globe, "اللغة", "العربية (فصحى)") {}
            NavRow(Ic.type, "الخط", "Cairo") {}
            NavRow(Ic.sliders, "لوحة الألوان", paletteLabel) { onOpenPalette() }
            NavRow(Ic.fileText, "الأرقام", if (arabicDigits) "عربية ٠١٢٣" else "غربية 0123") { onToggleDigits() }
            NavRow(Ic.moon, "المظهر", "داكن") {}
            Row(
                Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(Ic.smartphone)
                Spacer(Modifier.width(12.dp))
                Text(
                    "تقليل الحركة",
                    style = NaghamType.settingsRow,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                NaghamSwitch(checked = reduceMotion, onChange = onReduceMotionChange)
            }
            Row(
                Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(Ic.cloud)
                Spacer(Modifier.width(12.dp))
                Text(
                    "كلمات من الشبكة",
                    style = NaghamType.settingsRow,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                NaghamSwitch(checked = onlineLyrics, onChange = onOnlineLyricsChange)
            }
        }

        GroupLabel("المكتبة")
        GroupedRows {
            NavRow(Ic.folder, "مجلدات المكتبة", folders(state.library.folders.size)) { onOpenFolders() }
            NavRow(Ic.arrowUpDown, "ترتيب المكتبة", "الاسم") {}
            NavRow(Ic.rotateCcw, "إعادة مسح المكتبة", scannedAt) { onRescan() }
            Row(
                Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(Ic.clock)
                Spacer(Modifier.width(12.dp))
                Text(
                    "استئناف من حيث توقفت",
                    style = NaghamType.settingsRow,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NaghamSwitch(checked = resume) {
                    resume = it
                    onResumeChange(it)
                }
            }
        }

        GroupLabel("التحديثات")
        GroupedRows {
            NavRow(Ic.download, "آخر إصدار", updateLabel) {
                if (updateAvailable) onInstallUpdate() else onCheckUpdate()
            }
        }

        Text(
            versionLabel,
            style = NaghamType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAbout)
                .padding(top = 20.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(bottomPadding))
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = NaghamType.groupLabel,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun GroupedRows(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) { content() }
}

/** The 34dp tile that makes a row scannable (docs/screens/08-settings.md). */
@Composable
private fun IconTile(icon: Int) {
    Box(
        Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Ic(icon, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NavRow(icon: Int, label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(46.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(icon)
        Text(
            label,
            style = NaghamType.settingsRow,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = NaghamType.settingsValue,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Ic(Ic.chevronLeft, 15.dp, MaterialTheme.colorScheme.outline)
    }
}

/**
 * The switch from the mockup: 44x26, knob at the start when on, a 1.5dp `outline` ring when
 * off. It mirrors in RTL because the knob is positioned from the start edge.
 */
@Composable
fun NaghamSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier
            .width(44.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (checked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            .clickable { onChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (!checked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.0f)),
            )
        }
        Box(
            Modifier
                .padding(horizontal = 3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(
                    if (checked) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.outline,
                ),
        )
    }
}
