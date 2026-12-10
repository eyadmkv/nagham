package com.eyadmkv.nagham.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.theme.NaghamType

/** Filter chip: selected takes the primary tint, the rest sit on the grouped surface. */
@Composable
fun NaghamChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val chipSpec = if (com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current) androidx.compose.animation.core.snap<androidx.compose.ui.graphics.Color>()
    else androidx.compose.animation.core.tween(150)
    val bg by androidx.compose.animation.animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        chipSpec, label = "chip-bg",
    )
    val fg by androidx.compose.animation.animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        chipSpec, label = "chip-fg",
    )
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(label, style = NaghamType.chipLabel, color = fg)
    }
}

/** Test tag on the switch thumb, so a test can prove it actually travels. */
const val SwitchThumbTag = "switch-thumb"

/** Test tag on the switch track, so a test can prove the thumb stays inside it. */
const val SwitchTrackTag = "switch-track"

/**
 * The one switch in the app: 44x26 pill; the thumb travels from the leading to the trailing edge
 * when on. [onChange] is null when the row around it is the control: then this draws the state and
 * takes no input, so the row is one target and TalkBack reads the state from the row.
 */
@Composable
fun NaghamSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val track = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val thumb = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline
    val reduce = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    // The thumb travels by an explicit offset from the centre rather than by padding the leading
    // edge: padding resolves against the layout direction and a wrong resolution leaves the thumb
    // where it started while the track already reads "on", which is what happened on the phone.
    // Centre + offset cannot half-apply: the position is the checked state and nothing else.
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    val sign = if (rtl) -1f else 1f
    val travel = if (checked) 9.dp else (-9.dp)
    val x by animateDpAsState(
        travel * sign,
        animationSpec = if (reduce) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(),
        label = "thumb-x",
    )
    Box(
        modifier
            .size(width = 44.dp, height = 26.dp)
            .testTag(SwitchTrackTag)
            .clip(RoundedCornerShape(13.dp))
            .background(track)
            .then(if (onChange != null) Modifier.clickable { onChange(!checked) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumb)
                .testTag(SwitchThumbTag),
        )
    }
}

/** The two-tone storage bar from Downloads: songs, then thumbnails. */
@Composable
fun StorageBar(songsFraction: Float, thumbsFraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Row(Modifier.fillMaxWidth().height(8.dp)) {
            Box(Modifier.weight(songsFraction.coerceAtLeast(0.01f)).height(8.dp).background(MaterialTheme.colorScheme.primary))
            Box(Modifier.weight(thumbsFraction.coerceAtLeast(0.01f)).height(8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh))
            Box(Modifier.weight((1f - songsFraction - thumbsFraction).coerceAtLeast(0.01f)).height(8.dp))
        }
    }
}

/** The grey explanatory paragraph that closes a settings-style screen. */
@Composable
fun NoteLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = NaghamType.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 14.dp),
    )
}

/** A settings row: title, optional value line, optional trailing content. */
@Composable
fun SettingRow(
    title: String,
    value: String? = null,
    height: Dp = 56.dp,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NaghamType.settingsRow, color = MaterialTheme.colorScheme.onSurface)
            if (value != null) {
                Text(
                    value,
                    style = NaghamType.listSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        trailing?.invoke()
    }
}
