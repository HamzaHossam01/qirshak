package com.qirshak.app.ui.screens

import com.qirshak.app.ui.theme.LocalDashColors

import com.qirshak.app.ui.theme.DashType

import com.qirshak.app.ui.components.DashRule

import com.qirshak.app.ui.components.DashTopAppBar
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.ocr.TesseractArabicReader
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.ocr.OcrTextQuality
import com.qirshak.app.domain.parser.ReceiptParseResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptOcrScreen(
    prefs: UserPreferences,
    categories: List<CategoryEntity>,
    onParseOcrText: (String) -> ReceiptParseResult,
    onProceedToConfirm: (ReceiptParseResult, savedImagePath: String?) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isProcessing by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var parseResult by remember { mutableStateOf<ReceiptParseResult?>(null) }
    var savedPath by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember { ImageCapture.Builder().build() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val tesseractReader = remember { TesseractArabicReader(context) }
    val scope = rememberCoroutineScope()
    val arabicUi = LocaleController.isArabicUi()

    fun finishWithText(text: String?, failure: String? = null) {
        isProcessing = false
        if (!OcrTextQuality.hasEnoughText(text)) {
            parseResult = null
            ocrError = failure
                ?: "لم يتم العثور على نص واضح في الصورة. تأكد من الإضاءة أو جرّب صورة أوضح، أو اكتب الأصناف بإيدك."
        } else {
            ocrError = null
            parseResult = onParseOcrText(text!!)
        }
    }

    /** One Latin pass through ML Kit; null means the engine could not read it. */
    fun readWithMlKit(bitmap: Bitmap, onDone: (String?) -> Unit) {
        textRecognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { visionText -> onDone(visionText.text) }
            .addOnFailureListener { onDone(null) }
    }

    fun processBitmap(bitmap: Bitmap) {
        isProcessing = true
        ocrError = null
        parseResult = null
        val path = if (prefs.keepReceiptImages) saveCompressedReceipt(context, bitmap) else null
        savedPath = path

        // Arabic receipts go through the bundled Arabic model first, Latin ones
        // through ML Kit first. Whichever engine reads too little text, the other
        // gets a turn before the screen reports a failure.
        if (arabicUi) {
            scope.launch {
                val arabicText = tesseractReader.read(bitmap)
                if (OcrTextQuality.hasEnoughText(arabicText)) {
                    finishWithText(arabicText)
                } else {
                    readWithMlKit(bitmap) { latinText ->
                        finishWithText(
                            if (OcrTextQuality.hasEnoughText(latinText)) latinText else arabicText,
                        )
                    }
                }
            }
        } else {
            readWithMlKit(bitmap) { latinText ->
                if (OcrTextQuality.hasEnoughText(latinText)) {
                    finishWithText(latinText)
                } else {
                    scope.launch {
                        val arabicText = tesseractReader.read(bitmap)
                        finishWithText(if (OcrTextQuality.hasEnoughText(arabicText)) arabicText else latinText)
                    }
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeScaledBitmap(context, uri)
            if (bmp != null) processBitmap(bmp)
            else {
                parseResult = null
                ocrError = "تعذر فتح الصورة المختارة."
            }
        }
    }

    val catMap = remember(categories) { categories.associateBy { it.id } }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_receipt)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("receipt_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                ) {
                    DashRule()
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ocr_latin_notice),
                            style = DashType.rowSubtitle,
                        )
                    }
                }

                // Zero-permission Photo Picker always available
                OutlinedButton(
                    shape = RoundedCornerShape(3.dp),
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pick_receipt_gallery_btn"),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pick_from_gallery))
                }

                if (!hasCameraPermission) {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.camera_rationale_title),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.camera_rationale_body),
                                style = DashType.rowTitle,
                            )
                            Button(
                                shape = RoundedCornerShape(3.dp),
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.fillMaxWidth().testTag("grant_camera_btn"),
                            ) {
                                Text("السماح بالكاميرا")
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                    cameraProviderFuture.addListener({
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(surfaceProvider)
                                        }
                                        runCatching {
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageCapture,
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Button(
                        shape = RoundedCornerShape(3.dp),
                        onClick = {
                            isProcessing = true
                            val outDir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val tempFile = File(outDir, "capture_${System.currentTimeMillis()}.jpg")
                            val outputOpts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            imageCapture.takePicture(
                                outputOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        val bmp = BitmapFactory.decodeFile(tempFile.absolutePath)
                                        if (bmp != null) processBitmap(bmp)
                                        else {
                                            isProcessing = false
                                            ocrError = "تعذر قراءة الصورة الملتقطة."
                                        }
                                    }
                                    override fun onError(exception: ImageCaptureException) {
                                        isProcessing = false
                                        ocrError = "فشل التصوير: ${exception.localizedMessage}"
                                    }
                                },
                            )
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth().testTag("capture_receipt_btn"),
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.take_photo))
                    }
                }

                if (isProcessing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("جاري قراءة الفاتورة محليًا…")
                    }
                }

                if (ocrError != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = ocrError.orEmpty(),
                                color = LocalDashColors.current.ink,
                                style = DashType.rowTitle,
                            )
                            OutlinedButton(
                                shape = RoundedCornerShape(3.dp),
                                onClick = {
                                    ocrError = null
                                    parseResult = null
                                },
                                modifier = Modifier.testTag("retry_receipt_ocr_btn"),
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }

                val res = parseResult
                if (res != null) {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "نتيجة قراءة الفاتورة",
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            val amtText = res.amountMinor?.let {
                                NumberFormatter.formatMinorAmount(it, "EGP", prefs.useArabicDigits)
                            } ?: "غير واضح — عدّله في الخطوة التالية"
                            Text("المحل: ${res.merchant}")
                            Text("الإجمالي المستخرج: $amtText")
                            Text("التصنيف المقترح: ${catMap[res.suggestedCategoryId]?.name ?: "أخرى"}")
                            Button(
                                shape = RoundedCornerShape(3.dp),
                                onClick = { onProceedToConfirm(res, savedPath) },
                                modifier = Modifier.fillMaxWidth().testTag("ocr_confirm_btn"),
                            ) {
                                Text("مراجعة وتأكيد الحفظ")
                            }
                        }
                    }
                } else if (!isProcessing && ocrError == null) {
                    com.qirshak.app.ui.components.EmptyStateCard(
                        title = "لم يتم مسح أي فاتورة بعد",
                        subtitle = "صوّر الفاتورة بالكاميرا أو اختر صورة من المعرض لاستخراج الإجمالي والتاجر محليًا.",
                    )
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    val stream = context.contentResolver.openInputStream(uri) ?: return null
    val original = BitmapFactory.decodeStream(stream)
    stream.close()
    if (original == null) return null
    val maxDim = 1600
    val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
    return if (scale < 1f) {
        original.scale(
            (original.width * scale).toInt(),
            (original.height * scale).toInt(),
        )
    } else {
        original
    }
}

private fun saveCompressedReceipt(context: Context, bitmap: Bitmap): String? {
    return runCatching {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val file = File(dir, "rcpt_${System.currentTimeMillis()}.jpg")
        val maxDim = 1024
        val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val scaled = if (scale < 1f) {
            bitmap.scale(
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
            )
        } else {
            bitmap
        }
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        }
        file.absolutePath
    }.getOrNull()
}
