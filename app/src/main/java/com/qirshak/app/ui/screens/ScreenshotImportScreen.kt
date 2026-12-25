package com.qirshak.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.ocr.TesseractArabicReader
import com.qirshak.app.domain.ocr.OcrTextQuality
import com.qirshak.app.domain.parser.ScreenshotBlock
import com.qirshak.app.domain.parser.ScreenshotTransactionsSplitter
import com.qirshak.app.domain.parser.SmsParseOutcome
import com.qirshak.app.domain.parser.SmsTransactionParser
import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import kotlinx.coroutines.launch

private data class PreviewRow(val block: ScreenshotBlock, val outcome: SmsParseOutcome)

/**
 * Reads one screenshot of several bank messages, on the device, and turns every transaction in
 * it into its own entry. Nothing leaves the phone: Tesseract ships inside the app and the parser
 * is plain Kotlin.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ScreenshotImportScreen(
    onSaveBlocks: (List<ScreenshotBlock>, (saved: Int, duplicates: Int, ignored: Int) -> Unit) -> Unit,
    onBack: () -> Unit,
    initialImagePaths: List<String> = emptyList(),
    onInitialImagesConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reader = remember { TesseractArabicReader(context) }
    val parser = remember { SmsTransactionParser() }

    var reading by remember { mutableStateOf(false) }
    var readingLabel by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<PreviewRow>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    // قراءة صورة واحدة: نفس الطريق سواء اختارها المستخدم من المعرض أو جت من «مشاركة»
    // في تطبيق تاني، عشان النتيجة تبقى واحدة في الحالتين.
    fun readImages(bitmaps: List<Bitmap>) {
        if (bitmaps.isEmpty()) {
            message = context.getString(R.string.ocr_err_open_failed)
            return
        }
        reading = true
        rows = null
        message = null
        scope.launch {
            val blocks = mutableListOf<ScreenshotBlock>()
            var unreadable = 0
            bitmaps.forEachIndexed { index, bitmap ->
                readingLabel = if (bitmaps.size > 1) {
                    context.getString(R.string.screenshot_reading_multi, index + 1, bitmaps.size)
                } else {
                    null
                }
                val text = runCatching { reader.read(bitmap) }.getOrNull()
                if (text == null || !OcrTextQuality.hasEnoughText(text)) {
                    unreadable++
                    return@forEachIndexed
                }
                blocks += ScreenshotTransactionsSplitter.split(text)
            }
            reading = false
            readingLabel = null
            if (blocks.isEmpty()) {
                message = context.getString(R.string.screenshot_none)
                return@launch
            }
            rows = blocks.map { block ->
                PreviewRow(block, parser.parse(block.text, block.bankName.orEmpty()))
            }
            if (unreadable > 0) {
                message = context.getString(R.string.screenshot_partly_unreadable, unreadable)
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        readImages(listOfNotNull(decodeScaledBitmapForImport(context, uri)))
    }

    LaunchedEffect(initialImagePaths) {
        if (initialImagePaths.isEmpty()) return@LaunchedEffect
        onInitialImagesConsumed()
        readImages(initialImagePaths.mapNotNull { decodeScaledBitmapForImport(java.io.File(it)) })
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_screenshot_import)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("screenshot_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.screenshot_hint),
                style = DashType.rowSubtitle,
                color = LocalDashColors.current.ink3,
            )
            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().testTag("screenshot_pick_btn"),
            ) {
                Text(stringResource(R.string.screenshot_pick))
            }
            if (reading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                    Text(readingLabel ?: stringResource(R.string.screenshot_reading), style = DashType.rowSubtitle)
                }
            }
            message?.let {
                Text(it, style = DashType.rowSubtitle, color = LocalDashColors.current.ink3)
            }
            val list = rows.orEmpty()
            if (list.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.screenshot_detected),
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.Bold,
                )
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list) { row ->
                        val parsed = row.outcome as? SmsParseOutcome.Parsed
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = parsed?.let {
                                    NumberFormatter.formatMinorAmount(it.amountMinor, it.currency)
                                } ?: stringResource(R.string.screenshot_ignored_row),
                                style = DashType.rowTitle,
                            )
                            val detail = listOfNotNull(
                                row.block.bankName,
                                parsed?.merchant?.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")
                            if (detail.isNotEmpty()) {
                                Text(detail, style = DashType.rowSubtitle, color = LocalDashColors.current.ink3)
                            }
                        }
                    }
                }
                val savable = list.filter { it.outcome is SmsParseOutcome.Parsed }
                if (savable.isEmpty()) {
                    Text(stringResource(R.string.screenshot_nothing_to_save), style = DashType.rowSubtitle)
                } else if (saving) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    Button(
                        onClick = {
                            saving = true
                            onSaveBlocks(savable.map { it.block }) { saved, duplicates, ignored ->
                                saving = false
                                message = context.getString(R.string.screenshot_saved_summary, saved, duplicates, ignored)
                                rows = emptyList()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("screenshot_save_btn"),
                    ) {
                        Text(stringResource(R.string.screenshot_save, savable.size))
                    }
                }
            }
        }
    }
}

private fun decodeScaledBitmapForImport(file: java.io.File): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    file.inputStream().use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    while (longest / sample > 2600) sample *= 2
    file.inputStream().use { stream ->
        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}.getOrNull()

private fun decodeScaledBitmapForImport(context: Context, uri: Uri): Bitmap? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(stream, null, bounds)
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > 2600) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { second ->
            BitmapFactory.decodeStream(second, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
}.getOrNull()
