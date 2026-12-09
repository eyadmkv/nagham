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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.nagham.ui.arabicDigits
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * About — عن التطبيق. The wordmark and its two lines, then the developer, the app and the
 * licence as inset grouped rows. Strings from COPY.md; render mockups/screens/33-about.png.
 */
@Composable
fun AboutScreen(
    versionName: String,
    versionCode: Int,
    crashLogPresent: Boolean,
    onBack: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenLicence: () -> Unit,
    onOpenCredits: () -> Unit,
    creditCount: Int = 19,
    onOpenCrashLog: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = topInset),
    ) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Ic(Ic.chevronRight, 22.dp, MaterialTheme.colorScheme.onSurface)
            }
            Text(
                "عن التطبيق",
                style = NaghamType.aboutTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "نغم",
                style = NaghamType.screenTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "مشغّل موسيقى لملفاتك",
                style = NaghamType.summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 7.dp),
            )
            Text(
                "صنع في ملوي المنيا",
                style = NaghamType.cardArtist.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        AboutGroupLabel("المطوّر")
        AboutGroup {
            AboutRow("اياد محمد", onClick = {}) { Ic(Ic.arrowUpRight, 17.dp, MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        AboutGroupLabel("التطبيق")
        AboutGroup {
            AboutRow("الإصدار", value = "${arabicDigits(versionName)} · بنية ${arabicDigits(versionCode.toString())}")
            AboutRow(
                "سجل الانهيار",
                value = if (crashLogPresent) null else "لا يوجد",
                onClick = onOpenCrashLog,
                trailing = if (crashLogPresent) null else {
                    { Ic(Ic.chevronLeft, 15.dp, MaterialTheme.colorScheme.outline) }
                },
            )
        }

        AboutGroupLabel("الترخيص")
        AboutGroup {
            AboutRow(
                "رخصة GPL-3.0",
                onClick = onOpenLicence,
                trailing = { Ic(Ic.chevronLeft, 15.dp, MaterialTheme.colorScheme.outline) },
            )
            AboutRow("الشيفرة المصدرية", onClick = onOpenSource) {
                Ic(Ic.arrowUpRight, 17.dp, MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        AboutGroupLabel("التراخيص")
        AboutGroup {
            AboutRow(
                "شكر وتقدير",
                value = arabicDigits(creditCount.toString()),
                onClick = onOpenCredits,
                trailing = { Ic(Ic.chevronLeft, 15.dp, MaterialTheme.colorScheme.outline) },
            )
        }

        Spacer(Modifier.height(bottomPadding))
    }
}

@Composable
private fun AboutGroupLabel(text: String) {
    Text(
        text,
        style = NaghamType.groupLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 22.dp, bottom = 6.dp),
    )
}

@Composable
private fun AboutGroup(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { content() }
}

@Composable
private fun AboutRow(
    label: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            label,
            style = NaghamType.settingsRow,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (value != null) {
            Text(
                value,
                style = NaghamType.settingsValue,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        icon?.invoke()
        trailing?.invoke()
    }
}
