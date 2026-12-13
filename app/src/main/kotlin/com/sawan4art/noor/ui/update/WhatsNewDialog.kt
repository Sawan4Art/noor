package com.sawan4art.noor.ui.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.data.WhatsNew
import com.sawan4art.noor.ui.theme.CairoFontFamily
import kotlinx.coroutines.launch

/**
 * **v2.1.7 — بوابة «ما الجديد» المضمّنة** — تُعرض مرةً واحدةً عند أول
 * إقلاعٍ بعد تثبيت نسخةٍ جديدة، بنصٍ يسافر داخل APK نفسه
 * ([WhatsNew]) فلا بياناتٍ قديمةٍ ولا شبكة — بلاغ المالك:
 * «تعرض بيانات قديمة دائماً خليها متفاعلة مع كل تحديث بحيث تظهر فقط
 * ما الجديد في كل تحديث».
 */
@Composable
fun WhatsNewGate() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entry by remember { mutableStateOf<WhatsNew.Entry?>(null) }

    LaunchedEffect(Unit) {
        entry = WhatsNew.pending(context)
    }

    entry?.let { e ->
        AlertDialog(
            onDismissRequest = {
                scope.launch { WhatsNew.markSeen(context) }
                entry = null
            },
            title = {
                Text(
                    text = "ما الجديد في النسخة ${e.versionName}",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                )
            },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = e.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = CairoFontFamily,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { WhatsNew.markSeen(context) }
                    entry = null
                }) {
                    Text("رائع، لنبدأ", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
