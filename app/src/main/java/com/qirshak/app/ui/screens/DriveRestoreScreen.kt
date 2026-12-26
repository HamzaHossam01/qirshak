package com.qirshak.app.ui.screens

import com.qirshak.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.qirshak.app.ui.DriveBackupWording
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.viewmodel.DriveBackupsUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Restore from a backup that قرشك uploaded to Drive: the list, the date and size of
 * each copy, and a pick that opens the same preview and confirmation the local
 * restore uses. Nothing is overwritten before that confirmation.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DriveRestoreScreen(
    state: DriveBackupsUiState,
    onRefresh: () -> Unit,
    onPick: (fileId: String) -> Unit,
    onBackupNow: () -> Unit = {},
    onPickWithPassword: (fileId: String, password: String) -> Unit = { _, _ -> },
    onSetDrivePassword: (String?) -> Unit = {},
    onPasswordDismissed: () -> Unit = {},
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    FeatureIntroDialog(FeatureIntros.BACKUP_RESTORE)
    val colors = LocalDashColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val dateFormat = remember {
        DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.getDefault())
    }

    // كلمة سر اختيارية: لو محددة، الاسترجاع بيسأل عنها. لو مفيش، الملف بيفتح بمفتاح التطبيق.
    var passwordFor by remember { mutableStateOf<String?>(null) }
    var typedPassword by remember { mutableStateOf("") }
    var showPasswordSetup by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var newPasswordAgain by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { onRefresh() }

    // النسخة اللي اتاختارت مقفولة بكلمة سر: السؤال بيفتح لوحده، ومش بنلمس أي حاجة قبل الجواب.
    LaunchedEffect(state.passwordRequiredFor) {
        val file = state.passwordRequiredFor
        if (file != null && passwordFor == null) {
            typedPassword = ""
            passwordFor = file
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DashTopAppBar(
            title = { Text(stringResource(R.string.dr2_title)) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drive_restore_back")) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.dr2_back),
                    )
                }
            },
        )
        if (state.isLoading || state.isPreparing) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.width(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (state.isPreparing) stringResource(R.string.dr2_preparing) else stringResource(R.string.dr2_searching),
                    style = DashType.rowTitle,
                )
            }
        }
        state.error?.let { message ->
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashRule()
                Text(text = message, style = DashType.rowSubtitle, color = colors.ink)
                OutlinedButton(onClick = onDismissError) { Text(stringResource(R.string.feature_intro_ok)) }
            }
        }
        state.safetyCopyPath?.let {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    text = stringResource(R.string.dr2_safety_copy),
                    style = DashType.rowSubtitle,
                    color = colors.ink3,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.dr2_backups_title), style = DashType.sectionTitle, fontWeight = FontWeight.Bold)
                        Text(
                            text = state.signedInEmail?.let { stringResource(R.string.dr2_account, it) } ?: stringResource(R.string.dr2_no_account),
                            style = DashType.cellLabel,
                            color = colors.ink3,
                        )
                    }
                    OutlinedButton(onClick = onRefresh, modifier = Modifier.testTag("drive_restore_refresh")) {
                        Text(stringResource(R.string.dr2_refresh))
                    }
                }
                DashRule()
                // كلمة السر: اختيارية تمامًا، وبتتغير أو تتشال من هنا.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(DriveBackupWording.passwordRow(state.passwordSet)),
                        style = DashType.cellLabel,
                        color = colors.ink3,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            newPassword = ""
                            newPasswordAgain = ""
                            passwordError = null
                            showPasswordSetup = true
                        },
                        modifier = Modifier.testTag("dr2_set_password"),
                    ) {
                        Text(stringResource(R.string.dr2_password_action))
                    }
                }
                // آخر نسخة اترفعت، ورفعة يدوية دلوقتي: اللي بيغيّر موبايل لازم يتأكد إن فيه
                // نسخة جديدة قبل ما يسيب القديم.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.lastUploadAtMillis > 0L) {
                            stringResource(
                                R.string.dr2_last_upload,
                                runCatching {
                                    Instant.ofEpochMilli(state.lastUploadAtMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(dateFormat)
                                }.getOrDefault(""),
                            )
                        } else {
                            stringResource(R.string.dr2_no_upload_yet)
                        },
                        style = DashType.cellLabel,
                        color = colors.ink3,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onBackupNow,
                        modifier = Modifier.testTag("dr2_backup_now"),
                    ) {
                        Text(stringResource(R.string.dr2_upload_now))
                    }
                }
                DashRule()
            }
            items(state.items, key = { it.id }) { item ->
                Column(modifier = Modifier.fillMaxWidth().testTag("drive_backup_${item.id}")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = runCatching {
                                    Instant.ofEpochMilli(item.createdAtMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(dateFormat)
                                }.getOrDefault(item.name),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(sizeLabel(item.sizeBytes, context))
                                    append(" · ")
                                    append(item.name)
                                },
                                style = DashType.cellLabel,
                                color = colors.ink3,
                            )
                        }
                        Button(
                            onClick = { onPick(item.id) },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.testTag("drive_restore_pick_${item.id}"),
                        ) { Text(stringResource(R.string.dr2_restore)) }
                    }
                    DashRule()
                }
            }
            item {
                Text(
                    text = stringResource(R.string.dr2_explain),
                    style = DashType.rowSubtitle,
                    color = colors.ink3,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }

    if (passwordFor != null) {
        AlertDialog(
            properties = inputSafeDialogProperties(typedPassword.isNotBlank()),
            onDismissRequest = { passwordFor = null; onPasswordDismissed() },
            title = { Text(stringResource(R.string.dr2_password_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.dr2_password_body),
                        style = DashType.rowSubtitle,
                        color = colors.ink3,
                    )
                    OutlinedTextField(
                        value = typedPassword,
                        onValueChange = { typedPassword = it },
                        label = { Text(stringResource(R.string.label_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("dr2_password_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val file = passwordFor ?: return@TextButton
                        passwordFor = null
                        onPickWithPassword(file, typedPassword)
                    },
                    modifier = Modifier.testTag("dr2_password_confirm"),
                ) { Text(stringResource(R.string.dr2_restore)) }
            },
            dismissButton = {
                TextButton(onClick = { passwordFor = null; onPasswordDismissed() }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPasswordSetup) {
        AlertDialog(
            properties = inputSafeDialogProperties(newPassword.isNotBlank() || newPasswordAgain.isNotBlank()),
            onDismissRequest = { showPasswordSetup = false },
            title = { Text(stringResource(R.string.dr2_password_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.dr2_password_dialog_body),
                        style = DashType.rowSubtitle,
                        color = colors.ink3,
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; passwordError = null },
                        label = { Text(stringResource(R.string.label_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("dr2_new_password"),
                    )
                    OutlinedTextField(
                        value = newPasswordAgain,
                        onValueChange = { newPasswordAgain = it; passwordError = null },
                        label = { Text(stringResource(R.string.dr2_password_again)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("dr2_new_password_again"),
                    )
                    passwordError?.let {
                        Text(text = it, style = DashType.rowSubtitle, color = colors.ink)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            newPassword.isEmpty() && newPasswordAgain.isEmpty() -> {
                                // شيل الكلمة: النسخة ترجع بمفتاح التطبيق
                                showPasswordSetup = false
                                onSetDrivePassword(null)
                            }
                            newPassword.length < 8 -> passwordError =
                                context.getString(R.string.dr2_password_short)
                            newPassword != newPasswordAgain -> passwordError =
                                context.getString(R.string.dr2_password_mismatch)
                            else -> {
                                showPasswordSetup = false
                                onSetDrivePassword(newPassword)
                            }
                        }
                    },
                    modifier = Modifier.testTag("dr2_save_password"),
                ) { Text(stringResource(R.string.dr2_password_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordSetup = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private fun sizeLabel(bytes: Long, context: android.content.Context): String {
    if (bytes <= 0L) return context.getString(R.string.dr2_size_unknown)
    val kb = bytes / 1024.0
    return if (kb < 1024) {
        String.format(Locale.US, context.getString(R.string.dr2_kb), kb)
    } else {
        String.format(Locale.US, context.getString(R.string.dr2_mb), kb / 1024.0)
    }
}
