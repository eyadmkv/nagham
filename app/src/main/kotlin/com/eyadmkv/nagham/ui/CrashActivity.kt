package com.eyadmkv.nagham.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.crash.CrashLog
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.eyadmkv.nagham.ui.theme.NaghamType

/** Shows the last crash report kept on the device, and lets it be copied or cleared. */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = CrashLog.read(this)
        setContent {
            NaghamTheme(dynamic = false) {
                CrashReport(
                    report = report,
                    onClose = { finish() },
                    onClear = {
                        CrashLog.clear(this)
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun CrashReport(report: String, onClose: () -> Unit, onClear: () -> Unit) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconBtn(Ic.chevronRight, "رجوع", onClick = onClose, tint = MaterialTheme.colorScheme.onSurface)
                Text("تقرير العطل", style = NaghamType.headline, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                "هذا آخر عطل حدث في نغم. التقرير على جهازك فقط، ولا يُرسَل إلى أي مكان.",
                style = NaghamType.summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Text(
                    report.ifBlank { "لا يوجد تقرير محفوظ." },
                    style = NaghamType.listSub,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("nagham crash", report))
                            copied = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (copied) "تم النسخ" else "انسخ التقرير",
                        style = NaghamType.buttonLabel,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("احذف التقرير", style = NaghamType.buttonLabel, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
