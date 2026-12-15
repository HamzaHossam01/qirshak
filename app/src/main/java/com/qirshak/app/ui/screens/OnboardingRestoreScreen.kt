package com.qirshak.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.QirshakLogoImage
import com.qirshak.app.ui.viewmodel.BackupPreviewUiState
import kotlinx.coroutines.launch

@Composable
fun OnboardingRestoreScreen(
    prefs: UserPreferences,
    backupPreview: BackupPreviewUiState?,
    isBackupBusy: Boolean,
    backupError: String?,
    onStartFresh: () -> Unit,
    onPreviewBackup: (Uri, String?) -> Unit,
    onConfirmRestoreBackup: (RestoreMode) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onDismissBackupError: () -> Unit,
    onOpenLanguage: () -> Unit = {},
    driveBackups: com.qirshak.app.ui.viewmodel.DriveBackupsUiState = com.qirshak.app.ui.viewmodel.DriveBackupsUiState(),
    onLoadDriveBackups: () -> Unit = {},
    onRestoreDriveBackup: (fileId: String, password: String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val isAr = LocaleController.isArabicUi()
    val useDigitsAr = prefs.useArabicDigits && isAr

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restorePassword by remember { mutableStateOf("") }

    // نسخة درايف: بنسأل مرة واحدة عند أول فتح، وبنعرض أحدث نسخة مع تاريخها وحجمها.
    val driveContext = LocalContext.current
    val drivePrefs = remember { com.qirshak.app.data.preferences.PreferencesRepository(driveContext) }
    val scope = rememberCoroutineScope()
    var drivePassword by remember { mutableStateOf("") }
    var restoreDrivePassword by remember { mutableStateOf("") }
    var driveMode by remember { mutableStateOf(prefs.driveBackupMode) }
    var driveAuto by remember { mutableStateOf(prefs.driveBackupEnabled) }
    var driveAsked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!driveAsked) {
            driveAsked = true
            onLoadDriveBackups()
        }
    }
    val driveSignIn = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val account = runCatching {
            com.google.android.gms.auth.api.signin.GoogleSignIn
                .getSignedInAccountFromIntent(result.data)
                .result
        }.getOrNull()
        if (account?.email != null) {
            onLoadDriveBackups()
        }
    }
    val newestBackup = driveBackups.items.firstOrNull()
    val driveWhenText = remember(newestBackup?.createdAtMillis) {
        newestBackup?.let {
            java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(it.createdAtMillis))
        }.orEmpty()
    }
    val driveSizeText = remember(newestBackup?.sizeBytes) {
        newestBackup?.let { android.text.format.Formatter.formatShortFileSize(driveContext, it.sizeBytes) }.orEmpty()
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            restorePassword = ""
        }
    }

    Scaffold(
        modifier = modifier.testTag("onboarding_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // نسخة على درايف: تسجيل دخول، ونوع الحماية، والرفع التلقائي — كلهم هنا
                // في خطوة واحدة، وكلهم بيتغيروا بعد كده من الإعدادات.
                Column(Modifier.fillMaxWidth().testTag("onboarding_drive_step")) {
                    if (driveBackups.signedInEmail == null) {
                        Button(
                            onClick = {
                                runCatching {
                                    driveSignIn.launch(
                                        com.qirshak.app.data.backup.GoogleDriveAuth.client(driveContext).signInIntent,
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_drive_sign_in"),
                        ) {
                            Text(stringResource(R.string.onb_drive_sign_in), textAlign = TextAlign.Center)
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.onb_drive_signed_in, driveBackups.signedInEmail.orEmpty()),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        Text(
                            text = stringResource(R.string.onb_drive_protection_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        ProtectionChoice(
                            selected = driveMode,
                            onPick = { mode ->
                                driveMode = mode
                                scope.launch {
                                    drivePrefs.setDriveBackupMode(mode)
                                    if (mode == com.qirshak.app.worker.DriveBackupWorker.MODE_GOOGLE) {
                                        com.qirshak.app.worker.DriveBackupWorker.schedule(driveContext)
                                    }
                                }
                            },
                        )
                        if (driveMode == com.qirshak.app.worker.DriveBackupWorker.MODE_PASSWORD) {
                            OutlinedTextField(
                                value = drivePassword,
                                onValueChange = { drivePassword = it },
                                label = { Text(stringResource(R.string.drive_pass_field)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                    .testTag("onboarding_drive_password"),
                            )
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        drivePrefs.setWrappedDriveBackupPassword(
                                            com.qirshak.app.data.backup.BackupPasswordStore.wrap(drivePassword),
                                        )
                                        com.qirshak.app.worker.DriveBackupWorker.schedule(driveContext)
                                    }
                                },
                                enabled = drivePassword.length >= com.qirshak.app.data.backup.BackupPasswordStore.MIN_LENGTH,
                                modifier = Modifier.testTag("onboarding_drive_password_save"),
                            ) {
                                Text(stringResource(R.string.drive_pass_save))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.onb_drive_auto_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = driveAuto,
                                onCheckedChange = { on ->
                                    driveAuto = on
                                    scope.launch {
                                        drivePrefs.setDriveBackupEnabled(on)
                                        if (on) {
                                            com.qirshak.app.worker.DriveBackupWorker.schedule(driveContext)
                                        } else {
                                            com.qirshak.app.worker.DriveBackupWorker.cancel(driveContext)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("onboarding_drive_auto"),
                            )
                        }
                        Text(
                            text = stringResource(
                                if (driveAuto) R.string.onb_drive_auto_on_note else R.string.onb_drive_auto_off_note,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                if (driveBackups.signedInEmail != null && newestBackup != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_drive_offer"),
                        colors = CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.onb_drive_found_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(
                                    R.string.onb_drive_found_line,
                                    newestBackup.name,
                                    driveWhenText,
                                    driveSizeText,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Text(
                                text = stringResource(R.string.onb_drive_password_note),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            OutlinedTextField(
                                value = restoreDrivePassword,
                                onValueChange = { restoreDrivePassword = it },
                                label = { Text(stringResource(R.string.drive_pass_field)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                    .testTag("onboarding_drive_restore_password"),
                            )
                            driveBackups.error?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            Button(
                                onClick = {
                                    onRestoreDriveBackup(newestBackup.id, restoreDrivePassword.ifBlank { null })
                                },
                                enabled = !isBackupBusy && !driveBackups.isPreparing,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                    .testTag("onboarding_drive_restore"),
                            ) {
                                Text(stringResource(R.string.onb_drive_restore_btn))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = onOpenLanguage,
                        modifier = Modifier.testTag("onboarding_language_btn"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.onboarding_switch_language))
                    }
                }

                QirshakLogoImage(
                    appIcon = prefs.appIcon,
                    size = 76.dp,
                    cornerRadius = 20.dp,
                    contentDescription = stringResource(R.string.app_name),
                )

                Text(
                    text = stringResource(R.string.onboarding_welcome_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.onboarding_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_privacy_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = stringResource(R.string.onboarding_privacy_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.backup_drive_saf_notice_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!backupError.isNullOrBlank()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_backup_error_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = backupError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            TextButton(onClick = onDismissBackupError) {
                                Text(stringResource(R.string.ok_label))
                            }
                        }
                    }
                }

                if (isBackupBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.backup_reading_file),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Button(
                    onClick = onStartFresh,
                    enabled = !isBackupBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_start_fresh_btn"),
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_start_fresh_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = {
                        openBackupLauncher.launch(arrayOf("*/*"))
                    },
                    enabled = !isBackupBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_restore_btn"),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_restore_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(stringResource(R.string.backup_restore_password_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.backup_restore_password_hint))
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        label = { Text(stringResource(R.string.backup_password_optional_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_restore_password_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pwd = restorePassword.takeIf { it.isNotBlank() }
                        pendingRestoreUri = null
                        onPreviewBackup(uri, pwd)
                    },
                    modifier = Modifier.testTag("onboarding_restore_open_btn"),
                ) {
                    Text(stringResource(R.string.backup_open_file_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    backupPreview?.let { preview ->
        val summary = preview.summary
        val createdDate = FiscalDateUtils.formatArabicDate(
            epochMillis = summary.createdAt,
            useArabicDigits = useDigitsAr,
            isArabic = isAr,
        )
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text(stringResource(R.string.backup_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.backup_preview_version_line,
                            NumberFormatter.formatInt(summary.formatVersion, useDigitsAr, isAr),
                            NumberFormatter.formatInt(summary.schemaVersion, useDigitsAr, isAr),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.backup_preview_created_at, createdDate),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.backup_preview_tx_count,
                                    NumberFormatter.formatInt(summary.transactionsCount, useDigitsAr, isAr),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(
                                    R.string.backup_preview_accounts_count,
                                    NumberFormatter.formatInt(summary.accountsCount, useDigitsAr, isAr),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(
                                    R.string.backup_preview_other_counts,
                                    NumberFormatter.formatInt(summary.budgetsCount, useDigitsAr, isAr),
                                    NumberFormatter.formatInt(summary.installmentsCount, useDigitsAr, isAr),
                                    NumberFormatter.formatInt(summary.savingsGoalsCount, useDigitsAr, isAr),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.backup_restore_mode_question),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { onConfirmRestoreBackup(RestoreMode.MERGE) },
                        modifier = Modifier.testTag("onboarding_restore_merge_btn"),
                    ) {
                        Text(stringResource(R.string.backup_restore_merge_btn))
                    }
                    Button(
                        onClick = { onConfirmRestoreBackup(RestoreMode.REPLACE) },
                        modifier = Modifier.testTag("onboarding_restore_replace_btn"),
                    ) {
                        Text(stringResource(R.string.backup_restore_replace_btn))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupPreview) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

/** اختيار نوع الحماية: الاتنين مكتوبين بتكلفتهم في نفس السطر. */
@Composable
private fun ProtectionChoice(
    selected: String,
    onPick: (String) -> Unit,
) {
    val password = com.qirshak.app.worker.DriveBackupWorker.MODE_PASSWORD
    val google = com.qirshak.app.worker.DriveBackupWorker.MODE_GOOGLE
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            password to (R.string.onb_protect_password to R.string.onb_protect_password_cost),
            google to (R.string.onb_protect_google to R.string.onb_protect_google_cost),
        ).forEach { (mode, strings) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(mode) }
                    .testTag("onb_protect_" + mode),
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
