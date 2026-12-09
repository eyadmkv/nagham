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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.SettingRow
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Account. The YouTube Music connection sits first and says the local library works without it,
 * then what lives on this device. Render: mockups/screens/48-account.png.
 */
@Composable
fun AccountScreen(
    connected: Boolean,
    accountName: String,
    foldersSummary: String,
    thumbnailBytes: String,
    lastBackup: String,
    arabicDigits: Boolean,
    onConnect: () -> Unit,
    onSignOut: () -> Unit,
    onFolders: () -> Unit,
    onStorage: () -> Unit,
    onDeleteAll: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Text(
                "الحساب",
                style = NaghamType.headline,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
            )

            Row(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onConnect)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Ic(Ic.user, 20.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (connected) accountName else "غير متصل بيوتيوب ميوزيك",
                        style = NaghamType.listTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        if (connected) "المكتبة المحلية تعمل كاملة معه" else "مكتبتك المحلية تعمل كاملة بدونه",
                        style = NaghamType.listSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
                Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }

            SectionHead(title = "الحساب")
            GroupedList {
                SettingRow(
                    title = "نسخة احتياطية للقوائم",
                    value = "آخر نسخة: $lastBackup",
                    trailing = { Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    onClick = {},
                )
                Box(
                    Modifier.padding(start = 16.dp, end = 16.dp).fillMaxWidth().height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                )
                SettingRow(
                    title = "تسجيل الخروج",
                    trailing = { Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    onClick = onSignOut,
                )
            }

            SectionHead(title = "البيانات على هذا الجهاز")
            GroupedList {
                SettingRow(
                    title = "المجلدات المفحوصة",
                    value = foldersSummary,
                    trailing = { Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    onClick = onFolders,
                )
                Box(
                    Modifier.padding(start = 16.dp, end = 16.dp).fillMaxWidth().height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                )
                SettingRow(
                    title = "مساحة التخزين",
                    value = "صور مصغّرة $thumbnailBytes",
                    trailing = { Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    onClick = onStorage,
                )
                Box(
                    Modifier.padding(start = 16.dp, end = 16.dp).fillMaxWidth().height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                )
                SettingRow(
                    title = "حذف كل البيانات",
                    value = "القوائم وسجل التشغيل على هذا الجهاز",
                    trailing = { Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    onClick = onDeleteAll,
                )
            }

            Spacer(Modifier.height(bottomPadding))
        }
    }
}
