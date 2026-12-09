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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.theme.NaghamType

/** One credited work: name, what it gave us, its licence, and where it lives. */
data class Credit(
    val name: String,
    val note: String,
    val licence: String,
    val url: String? = null,
    val dimmed: Boolean = false,
)

/** A titled group of credits. */
data class CreditGroup(val title: String, val items: List<Credit>)

/**
 * Credits. Everything Nagham stands on, each line carrying the licence it is used under.
 * Render: mockups/screens/34-credits.png.
 */
@Composable
fun CreditsScreen(
    groups: List<CreditGroup>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconBtn(Ic.chevronRight, "رجوع", onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                Text("شكر وتقدير", style = NaghamType.aboutTitle, color = MaterialTheme.colorScheme.onSurface)
            }

            Text(
                "نغم مبني على عمل أشخاص آخرين. كل بند هنا مستخدم تحت رخصته، والرخصة مكتوبة بجانبه.",
                style = NaghamType.summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 2.dp),
            )

            groups.forEach { group ->
                SectionHead(title = group.title)
                GroupedList {
                    group.items.forEachIndexed { index, credit ->
                        val fg = if (credit.dimmed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.onSurface
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .then(
                                    if (credit.url != null) Modifier.clickable { onOpen(credit.url) } else Modifier,
                                ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().height(if (credit.note.isBlank()) 48.dp else 58.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        credit.name,
                                        style = NaghamType.listTitle,
                                        color = fg,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (credit.note.isNotBlank()) {
                                        Text(
                                            credit.note,
                                            style = NaghamType.listSub,
                                            color = if (credit.dimmed) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 1.dp),
                                        )
                                    }
                                }
                                Text(
                                    credit.licence,
                                    style = NaghamType.listSub,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (credit.url != null) {
                                    Ic(
                                        Ic.arrowUpRight,
                                        14.dp,
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                            }
                            if (index != group.items.lastIndex) {
                                Box(
                                    Modifier.padding(start = 14.dp, end = 14.dp).fillMaxWidth().height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(bottomPadding))
        }
    }
}
