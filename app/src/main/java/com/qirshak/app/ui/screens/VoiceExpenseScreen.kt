package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.qirshak.app.ui.components.EmptyStateCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.parser.VoiceParseResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceExpenseScreen(
    prefs: UserPreferences,
    categories: List<CategoryEntity>,
    onParseTranscript: (String) -> VoiceParseResult,
    onProceedToConfirm: (VoiceParseResult) -> Unit,
    onOpenManualEntry: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var parsedPreview by remember { mutableStateOf<VoiceParseResult?>(null) }
    var arEgInstalledOnDevice by remember { mutableStateOf<Boolean?>(null) }

    // Strictly on-device speech recognition ONLY — never fall back to cloud SpeechRecognizer
    val onDeviceSupported = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
                .getOrDefault(false)
    }
    val speechRecognizer = remember(onDeviceSupported) {
        if (onDeviceSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
    }

    LaunchedEffect(speechRecognizer) {
        if (speechRecognizer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val checkIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            }
            runCatching {
                speechRecognizer.checkRecognitionSupport(
                    checkIntent,
                    ContextCompat.getMainExecutor(context),
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            val installed = recognitionSupport.installedOnDeviceLanguages
                            arEgInstalledOnDevice = installed.any {
                                it.equals("ar-EG", ignoreCase = true) ||
                                    it.startsWith("ar", ignoreCase = true)
                            }
                        }

                        override fun onError(error: Int) {
                            arEgInstalledOnDevice = false
                        }
                    },
                )
            }
        }
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            errorMsg = "تم رفض إذن الميكروفون. تقدر تكتب الجملة يدويًا تحت أو تفتح الإدخال اليدوي."
        }
    }

    fun startListening() {
        val sr = speechRecognizer
        if (!onDeviceSupported || sr == null) {
            errorMsg = "التعرف الصوتي الأوفلاين على الجهاز غير متاح على هذا الهاتف. استخدم الإدخال اليدوي."
            return
        }
        if (arEgInstalledOnDevice == false) {
            errorMsg = "حزمة اللغة العربية (ar-EG) غير مثبتة محليًا على الجهاز. نزّلها من الإعدادات أو استخدم الإدخال اليدوي."
            return
        }
        errorMsg = null
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                errorMsg = when (error) {
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "الحزمة الأوفلاين للعربية (ar-EG) غير مثبتة محليًا. نزّلها من الإعدادات أو انتقل للإدخال اليدوي."
                    SpeechRecognizer.ERROR_NO_MATCH -> "مسمعتش كلام واضح؛ جرب تاني أو اكتب الجملة."
                    else -> "تعذر التعرف الصوتي المحلي (رمز $error). تأكد من حزمة اللغة الأوفلاين."
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    transcript = text
                    parsedPreview = onParseTranscript(text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) transcript = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        sr.startListening(intent)
    }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val onDeviceBlocked = !onDeviceSupported || speechRecognizer == null || arEgInstalledOnDevice == false

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_voice)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_btn")) {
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.voice_offline_note),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent("com.android.settings.VOICE_INPUT_SETTINGS").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }.onFailure {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.voice_open_lang_settings))
                        }
                    }
                }

                if (onDeviceSupported && speechRecognizer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && arEgInstalledOnDevice == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Text(
                            text = "جاري التحقق من حزمة العربية الأوفلاين على الجهاز…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (onDeviceBlocked) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (!onDeviceSupported || speechRecognizer == null) {
                                    "التعرف الصوتي المحلي غير متاح على هذا الجهاز"
                                } else {
                                    "حزمة العربية الأوفلاين (ar-EG) غير مثبتة"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = if (!onDeviceSupported || speechRecognizer == null) {
                                    "حرصًا على خصوصيتك، لا يرسل قرشك أي تسجيلات صوتية للسحابة. يتطلب الإدخال الصوتي المباشر أندرويد ١٢+ مع دعم التعرف على الجهاز. يمكنك استخدام الإدخال اليدوي أو كتابة الجملة بالأسفل."
                                } else {
                                    "يرجى تنزيل حزمة العربية (ar-EG) للعمل بدون إنترنت من إعدادات اللغة الأوفلاين، أو متابعة التسجيل عبر الإدخال اليدوي."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Button(
                                onClick = onOpenManualEntry,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_manual_fallback_btn"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("الانتقال للإدخال اليدوي")
                            }
                        }
                    }
                } else if (!hasMicPermission) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.voice_rationale_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.voice_rationale_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                modifier = Modifier.fillMaxWidth().testTag("grant_mic_btn"),
                            ) {
                                Text("السماح بالميكروفون")
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            if (isListening) {
                                speechRecognizer.stopListening()
                                isListening = false
                            } else {
                                startListening()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("voice_mic_btn"),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = "تسجيل صوتي",
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Text(
                        text = if (isListening) stringResource(R.string.voice_listening)
                        else stringResource(R.string.voice_tap_to_speak),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = {
                        transcript = it
                        parsedPreview = if (it.isNotBlank()) onParseTranscript(it) else null
                    },
                    label = { Text("النص (أو اكتب جملة زي: صرفت مية وخمسين على بنزين)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_transcript_input"),
                )

                FilledTonalButton(
                    onClick = { if (transcript.isNotBlank()) parsedPreview = onParseTranscript(transcript) },
                    enabled = transcript.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("تحليل الجملة")
                }

                val preview = parsedPreview
                if (preview != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "النتيجة المستخرجة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            val amountDisplay = preview.amountMinor?.let {
                                NumberFormatter.formatMinorAmount(it, "EGP", prefs.useArabicDigits)
                            } ?: "غير محدد"
                            Text("المبلغ: $amountDisplay")
                            Text("الوصف: ${preview.merchantOrDescription}")
                            Text("التصنيف المقترح: ${catMap[preview.suggestedCategoryId]?.name ?: "أخرى"}")
                            Text("التاريخ: ${FiscalDateUtils.formatArabicDate(preview.timestampMillis, prefs.useArabicDigits)}")
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onProceedToConfirm(preview) },
                                modifier = Modifier.fillMaxWidth().testTag("voice_confirm_btn"),
                            ) {
                                Text("مراجعة وتأكيد الحفظ")
                            }
                        }
                    }
                } else if (transcript.isBlank() && errorMsg == null) {
                    EmptyStateCard(
                        title = "لا يوجد نص مسموع بعد",
                        subtitle = "اضغط زر المايك وتكلم أو اكتب جملة مثل «دفعت ٥٠ جنيه قهوة» لمعاينة التصنيف والمبلغ هنا.",
                    )
                }
            }
        }
    }
}
