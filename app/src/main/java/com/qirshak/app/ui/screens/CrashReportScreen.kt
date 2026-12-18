package com.qirshak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qirshak.app.R

/**
 * بيتعرض مرة واحدة بعد ما التطبيق يقفل لوحده.
 *
 * الكلام هنا مطمّن وقصير: بيانات المستخدم زي ما هي، والتفاصيل الفنية متسجلة في ملف جوه
 * التطبيق ومش بتتعرض على الشاشة.
 */
@Composable
fun CrashReportScreen(
    onDismiss: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.crash_report_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.crash_report_desc),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.crash_report_continue))
            }
        }
    }
}
