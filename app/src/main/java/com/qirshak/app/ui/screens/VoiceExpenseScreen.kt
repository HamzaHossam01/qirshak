package com.qirshak.app.ui.screens

import com.qirshak.app.ui.theme.LocalQirshakColors

import com.qirshak.app.ui.theme.LocalDashColors

import com.qirshak.app.ui.theme.DashType

import com.qirshak.app.ui.components.DashRule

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
            errorMsg = context.getString(R.string.voice_err_mic_denied)
        }
    }

    fun startListening() {
        val sr = speechRecognizer
        if (!onDeviceSupported || sr == null) {
            errorMsg = context.getString(R.string.voice_err_offline_unavailable)
            return
        }
        if (arEgInstalledOnDevice == false) {
            errorMsg = context.getString(R.string.voice_err_lang_pack_missing)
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
                        context.getString(R.string.voice_err_lang_pack_missing2)
                    SpeechRecognizer.ERROR_NO_MATCH -> context.getString(R.string.voice_err_no_match)
                    else -> context.getString(R.string.voice_err_recognizer, error)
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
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
                Column(
                ) {
                    DashRule()
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.voice_offline_note),
                                style = DashType.rowSubtitle,
                            )
                        }
                        OutlinedButton(
                            shape = RoundedCornerShape(3.dp),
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
                            text = stringResource(R.string.voice_checking_pack),
                            style = DashType.rowSubtitle,
                            color = LocalDashColors.current.ink3,
                        )
                    }
                }

                if (onDeviceBlocked) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (!onDeviceSupported || speechRecognizer == null) {
                                    stringResource(R.string.voice_unavailable_title)
                                } else {
                                    stringResource(R.string.voice_pack_missing_title)
                                },
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                                color = LocalDashColors.current.ink,
                            )
                            Text(
                                text = if (!onDeviceSupported || speechRecognizer == null) {
                                    stringResource(R.string.voice_privacy_note)
                                } else {
                                    stringResource(R.string.voice_pack_hint)
                                },
                                style = DashType.rowSubtitle,
                                color = LocalDashColors.current.ink,
                            )
                            Button(
                                shape = RoundedCornerShape(3.dp),
                                onClick = onOpenManualEntry,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_manual_fallback_btn"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.voice_go_manual))
                            }
                        }
                    }
                } else if (!hasMicPermission) {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.voice_rationale_title),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.voice_rationale_body),
                                style = DashType.rowTitle,
                            )
                            Button(
                                shape = RoundedCornerShape(3.dp),
                                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                modifier = Modifier.fillMaxWidth().testTag("grant_mic_btn"),
                            ) {
                                Text(stringResource(R.string.voice_allow_mic))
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
                            containerColor = if (isListening) LocalQirshakColors.current.expense else LocalDashColors.current.accent,
                        ),
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("voice_mic_btn"),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.voice_recording_cd),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Text(
                        text = if (isListening) stringResource(R.string.voice_listening)
                        else stringResource(R.string.voice_tap_to_speak),
                        style = DashType.rowTitle,
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = DashType.rowSubtitle,
                        color = LocalQirshakColors.current.expense,
                    )
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = {
                        transcript = it
                        parsedPreview = if (it.isNotBlank()) onParseTranscript(it) else null
                    },
                    label = { Text(stringResource(R.string.voice_text_label)) },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_transcript_input"),
                )

                FilledTonalButton(
                    shape = RoundedCornerShape(3.dp),
                    onClick = { if (transcript.isNotBlank()) parsedPreview = onParseTranscript(transcript) },
                    enabled = transcript.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.voice_analyze))
                }

                val preview = parsedPreview
                if (preview != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.voice_result_title),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            val amountDisplay = preview.amountMinor?.let {
                                NumberFormatter.formatMinorAmount(it, "EGP", prefs.useArabicDigits)
                            } ?: stringResource(R.string.label_unspecified)
                            Text(stringResource(R.string.voice_amount, amountDisplay))
                            Text(stringResource(R.string.voice_description, preview.merchantOrDescription))
Text(stringResource(R.string.voice_suggested_category, catMap[preview.suggestedCategoryId]?.name ?: stringResource(R.string.label_other)))
Text(stringResource(R.string.voice_date, FiscalDateUtils.formatArabicDate(preview.timestampMillis, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())))
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                shape = RoundedCornerShape(3.dp),
                                onClick = { onProceedToConfirm(preview) },
                                modifier = Modifier.fillMaxWidth().testTag("voice_confirm_btn"),
                            ) {
                                Text(stringResource(R.string.title_review_and_save))
                            }
                        }
                    }
                } else if (transcript.isBlank() && errorMsg == null) {
                    EmptyStateCard(
                        title = stringResource(R.string.voice_no_text_title),
                        subtitle = stringResource(R.string.voice_no_text_sub),
                    )
                }
            }
        }
    }
}
