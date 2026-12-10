package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.prefs.Prefs
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.NaghamSwitch
import com.eyadmkv.nagham.ui.formatClock
import com.eyadmkv.nagham.ui.folders
import com.eyadmkv.nagham.ui.theme.NaghamType
import java.util.Calendar

/**
 * Card, row and divider metrics. The structure is BitChord's settings — a large title, inset
 * cards of rows with a header above each, one row anatomy for every kind of setting, and a
 * divider that starts at the text rather than at the card's edge — set in Nagham's dp and
 * Nagham's roles. Sizes are Nagham's own scale: 46-52dp rows, not BitChord's.
 */
private val CardInset = 16.dp
private val RowInset = 16.dp
private val GlyphSize = 20.dp
private val GlyphGap = 14.dp
private val ChevronSize = 15.dp

/** Dividers start where the text starts, so a row reads as one line of text. */
private val TextInset = RowInset + GlyphSize + GlyphGap

/**
 * Settings — الإعدادات. One large title, then inset cards: المظهر, المكتبة, YouTube Music and
 * التحديثات, with the version line at the foot. Every row here is a setting the app reads:
 * see docs/screens/08-settings.md for the ones that were removed and why.
 */
@Composable
fun SettingsScreen(
    prefs: Prefs,
    state: LibraryState,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    /** Handed in by the screenshot test so the foot of the screen can be drawn, not guessed at. */
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    onResumeChange: (Boolean) -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    /** The downloads list. Reachable from here because it is the one place a person looks for
     * something the app kept for them, and nothing else in the app pointed at the screen. */
    onOpenDownloads: () -> Unit = {},
    arabicDigits: Boolean = true,
    onToggleDigits: () -> Unit = {},
    digitsLabel: String = S.t_digits_auto,
    languageLabel: String = S.s111,
    onOpenLanguage: () -> Unit = {},
    sortLabel: String = S.s087,
    onCycleSort: () -> Unit = {},
    versionLabel: String = S.s249,
    updateLabel: String = S.s147,
    updateAvailable: Boolean = false,
    reduceMotion: Boolean = false,
    onReduceMotionChange: (Boolean) -> Unit = {},
    paletteLabel: String = S.s161,
    onlineLyrics: Boolean = false,
    onOnlineLyricsChange: (Boolean) -> Unit = {},
    qualityLabel: String = S.t_quality_high,
    onCycleQuality: () -> Unit = {},
    onOpenStreamSearch: () -> Unit = {},
    onOpenPalette: () -> Unit = {},
    onFollowArtworkChange: (Boolean) -> Unit = {},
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
            .verticalScroll(scrollState)
            .padding(top = topInset),
    ) {
        Text(
            S.s086,
            style = NaghamType.screenTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
        )

        SettingsGroup(S.s126) {
            SettingsRow(Ic.globe, S.s119, value = languageLabel, onClick = onOpenLanguage)
            RowDivider()
            SettingsRow(Ic.sliders, S.s220, value = paletteLabel, onClick = onOpenPalette)
            RowDivider()
            SwitchRow(
                icon = Ic.disc,
                title = com.eyadmkv.nagham.ui.Localized.str(com.eyadmkv.nagham.R.string.artwork_theme_title),
                subtitle = com.eyadmkv.nagham.ui.Localized.str(com.eyadmkv.nagham.R.string.artwork_theme_note),
                checked = prefs.followArtwork,
                onChange = onFollowArtworkChange,
            )
            RowDivider()
            SettingsRow(Ic.fileText, S.s077, value = digitsLabel, onClick = onToggleDigits)
            RowDivider()
            SwitchRow(
                icon = Ic.smartphone,
                title = S.s159,
                subtitle = S.t_reduce_motion_note,
                checked = reduceMotion,
                onChange = onReduceMotionChange,
            )
            RowDivider()
            SwitchRow(
                icon = Ic.cloud,
                title = S.s205,
                subtitle = S.t_lyrics_online_note,
                checked = onlineLyrics,
                onChange = onOnlineLyricsChange,
            )
        }

        SettingsGroup(S.s128) {
            SettingsRow(
                Ic.folder,
                S.s227,
                value = folders(state.library.folders.size, arabicDigits),
                onClick = onOpenFolders,
            )
            RowDivider()
            SettingsRow(Ic.download, S.s097, onClick = onOpenDownloads)
            RowDivider()
            SettingsRow(Ic.arrowUpDown, S.s150, value = sortLabel, onClick = onCycleSort)
            RowDivider()
            SettingsRow(Ic.rotateCcw, S.s057, value = scannedAt, onClick = onRescan)
            RowDivider()
            SwitchRow(
                icon = Ic.clock,
                title = S.s070,
                subtitle = S.t_resume_note,
                checked = resume,
                onChange = {
                    resume = it
                    onResumeChange(it)
                },
            )
        }

        SettingsGroup(S.t_settings_ytmusic) {
            SettingsRow(Ic.search, S.t_stream_search, onClick = onOpenStreamSearch)
            RowDivider()
            // The quality belongs to the source above it rather than to a row of its own: no
            // glyph, indented to the text, the way BitChord draws a setting that hangs off the
            // one before it.
            SettingsSubRow(S.t_audio_quality, value = qualityLabel, onClick = onCycleQuality)
        }

        SettingsGroup(S.s091) {
            SettingsRow(
                Ic.download,
                S.s037,
                value = updateLabel,
                onClick = { if (updateAvailable) onInstallUpdate() else onCheckUpdate() },
            )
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

/**
 * One inset card of rows, with a small header above it. The header is a name, not a sentence,
 * so it is not upper-cased: Arabic has no case, and the label size already separates it.
 */
@Composable
private fun SettingsGroup(header: String, content: @Composable () -> Unit) {
    Text(
        header,
        style = NaghamType.groupLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = CardInset + 4.dp, end = CardInset, top = 26.dp, bottom = 8.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = CardInset)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { content() }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = TextInset)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    )
}

/**
 * The one row anatomy: a glyph, the name, an optional line under it saying what the setting
 * does, and on the trailing edge either a control or the current value and a chevron.
 */
@Composable
private fun SettingsRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    /** Set for a switch row: the row then reports itself as a switch with that state. */
    checked: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                when {
                    checked != null && onClick != null ->
                        Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = { onClick() })
                    onClick != null -> Modifier.clickable(onClick = onClick)
                    else -> Modifier
                }
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = RowInset, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ic(icon, GlyphSize, MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(GlyphGap))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = NaghamType.settingsRow,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = NaghamType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else {
            if (value != null) {
                Text(
                    value,
                    style = NaghamType.settingsValue,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
            }
            Ic(Ic.chevronLeft, ChevronSize, MaterialTheme.colorScheme.outline)
        }
    }
}

/** A row that belongs to the row above it: no glyph, aligned to the text, no divider. */
@Composable
private fun SettingsSubRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(start = TextInset, end = RowInset, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = NaghamType.settingsRow,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = NaghamType.settingsValue,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.width(4.dp))
        Ic(Ic.chevronLeft, ChevronSize, MaterialTheme.colorScheme.outline)
    }
}

/**
 * A switch row. The whole row toggles, not just the switch: the switch is 44dp wide and the
 * row is the thing the thumb lands on.
 */
@Composable
private fun SwitchRow(
    icon: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingsRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = { onChange(!checked) },
        checked = checked,
        // Visual only: the row is the switch, so there is one target and one announced state.
        trailing = { NaghamSwitch(checked = checked, onChange = null) },
    )
}
