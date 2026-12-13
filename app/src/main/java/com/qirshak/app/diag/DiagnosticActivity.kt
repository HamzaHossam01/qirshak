package com.qirshak.app.diag

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.qirshak.app.BuildConfig
import com.qirshak.app.core.util.StartupLog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * The only screen in the diagnostic build: it says the app started, prints the trail so far, and
 * shows where the full log is on the phone. Nothing here touches the database, Koin, the theme or
 * any worker.
 */
class DiagnosticActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StartupLog.line("DiagnosticActivity.onCreate start")
        val tailAtStart = StartupLog.tail()
        val path = StartupLog.filePath()
        val publicPath = StartupLog.publicPath()
        setContent {
            DiagnosticScreen(tailAtStart, path, publicPath, onFrame = {
                StartupLog.line("first frame drawn")
            })
        }
        StartupLog.line("DiagnosticActivity.onCreate end")
    }
}

@Composable
private fun DiagnosticScreen(
    initialTail: String,
    path: String,
    publicPath: String,
    onFrame: () -> Unit,
) {
    val context = LocalContext.current
    val tail = remember { mutableStateOf(initialTail) }
    LaunchedEffect(Unit) {
        onFrame()
        tail.value = StartupLog.tail()
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Qirshak " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "التطبيق فتح ودي نسخة التشخيص. الملف اللي فيه السجل:",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(path, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            Text(
                text = "ونسخة تانية في مجلد التنزيلات:",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(publicPath, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            Button(
                onClick = {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText("qirshak-startup", StartupLog.tail(200)),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("انسخ السجل")
            }
            Text(
                text = tail.value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
