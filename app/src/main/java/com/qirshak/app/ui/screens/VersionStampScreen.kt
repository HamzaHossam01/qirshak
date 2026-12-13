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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.qirshak.app.R

/**
 * The first thing this build draws, before the database, before any library that could fail:
 * the exact version that is installed. If this screen appears, the app started; if the phone
 * still says it keeps stopping, the fault is below this point.
 */
@Composable
fun VersionStampScreen(
    versionCode: Int,
    versionName: String,
    onContinue: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.version_stamp_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "$versionName ($versionCode)",
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = stringResource(R.string.version_stamp_status),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.version_stamp_continue))
            }
        }
    }
}
