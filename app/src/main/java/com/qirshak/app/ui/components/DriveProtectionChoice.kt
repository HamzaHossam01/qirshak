package com.qirshak.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.worker.DriveBackupWorker

/**
 * نوع حماية النسخة اللي على درايف. الاتنين مكتوبين بتكلفتهم في نفس السطر، وبيستخدموا في
 * أول تشغيل وفي الإعدادات — نفس المكوّن، نفس الكلام.
 */
@Composable
fun DriveProtectionChoice(
    selected: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        DriveBackupWorker.MODE_PASSWORD to (R.string.onb_protect_password to R.string.onb_protect_password_cost),
        DriveBackupWorker.MODE_GOOGLE to (R.string.onb_protect_google to R.string.onb_protect_google_cost),
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (mode, strings) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(mode) }
                    .testTag("protect_" + mode),
                colors = CardDefaults.cardColors(),
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(
                        text = stringResource(strings.first) + if (selected == mode) " ✓" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(strings.second),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}
