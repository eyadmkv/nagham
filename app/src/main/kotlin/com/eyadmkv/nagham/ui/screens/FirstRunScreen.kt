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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * First run. What Nagham does, that it needs no account or network, and the one permission it
 * asks for. Render: mockups/screens/13-first-run.png.
 */
@Composable
fun FirstRunScreen(
    onAllow: () -> Unit,
    onPickFolders: () -> Unit,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = topInset + 40.dp, bottom = bottomInset + 24.dp),
        ) {
            Text("نغم", style = NaghamType.display, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "موسيقاك، من غير نت.",
                style = NaghamType.editorialTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(34.dp))
            Point("نغم يقرأ الملفات الصوتية الموجودة على جهازك.", "الأغاني والألبومات والقوائم كما هي.")
            Spacer(Modifier.height(20.dp))
            Point("بلا حساب وبلا إنترنت.", "لا تسجيل دخول، ولا يُرسَل شيء إلى أي مكان.")
            Spacer(Modifier.height(20.dp))
            Point("يحتاج صلاحية قراءة الصوتيات فقط.", "ليجد موسيقاك ويشغّلها.")

            Spacer(Modifier.weight(1f))

            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onAllow),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Ic(Ic.check, 18.dp, MaterialTheme.colorScheme.onPrimary)
                Text(
                    "اسمح بالوصول للموسيقى",
                    style = NaghamType.buttonLabel,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onPickFolders),
                contentAlignment = Alignment.Center,
            ) {
                Text("اختيار مجلدات محددة", style = NaghamType.buttonLabel, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                "يمكنك سحب الصلاحية في أي وقت من إعدادات النظام.",
                style = NaghamType.listSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun Point(title: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = NaghamType.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                detail,
                style = NaghamType.listSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}
