package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.components.dialogTestTags
import com.qirshak.app.ui.components.inputSafeDialogProperties
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.backup.CsvImportPreview
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.viewmodel.BackupPreviewUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    prefs: UserPreferences,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
    onBack: () -> Unit,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_privacy)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_btn")) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.privacy_summary_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.privacy_points),
                            
                        )
                        Text(stringResource(R.string.updater_network_disclosure))
                        Text(stringResource(R.string.updater_permission_disclosure))
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.privacy_biometric_title), fontWeight = FontWeight.SemiBold)
                                Text(
                                    stringResource(R.string.privacy_biometric_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = prefs.biometricLockEnabled,
                                onCheckedChange = onToggleBiometric,
                                modifier = Modifier.testTag("switch_biometric"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.privacy_secure_title), fontWeight = FontWeight.SemiBold)
                                Text(
                                    stringResource(R.string.privacy_secure_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = prefs.flagSecureEnabled,
                                onCheckedChange = onToggleFlagSecure,
                                modifier = Modifier.testTag("switch_flag_secure"),
                            )
                        }
                    }
                }

                Button(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("delete_all_data_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.privacy_delete_all))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            // نافذة الحذف شجرة وصول منفصلة، فالـids جواها مش بتظهر للأدوات
            // (ولا لقارئ الشاشة) غير لما النافذة نفسها تعلن testTagsAsResourceId.
            modifier = Modifier.dialogTestTags(),
            title = { Text(stringResource(R.string.privacy_delete_all)) },
            text = { Text(stringResource(R.string.privacy_delete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    modifier = Modifier.testTag("confirm_delete_all_btn"),
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupCsvScreen(
    prefs: UserPreferences,
    csvPreview: CsvImportPreview?,
    backupPreview: BackupPreviewUiState?,
    isBackupBusy: Boolean = false,
    backupError: String? = null,
    onDismissBackupError: () -> Unit = {},
    onExportCsvAll: (Uri) -> Unit,
    onExportCsvMonth: (Uri, Long, Long) -> Unit,
    onExportExcelAll: (Uri) -> Unit = {},
    onExportExcelMonth: (Uri, Long, Long) -> Unit = { _, _, _ -> },
    onExportPdfMonth: (Uri, Long, Long) -> Unit = { _, _, _ -> },
    onPreviewCsvImport: (Uri) -> Unit,
    onConfirmCsvImport: () -> Unit,
    onDismissCsvPreview: () -> Unit,
    onExportBackup: (Uri, String) -> Unit,
    onPreviewBackup: (Uri, String?) -> Unit,
    onConfirmRestoreBackup: (RestoreMode) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onSetAutoBackup: (Boolean, String?) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showExportPasswordDialog by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPasswordConfirm by remember { mutableStateOf("") }
    var exportPasswordError by remember { mutableStateOf<String?>(null) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }

    var showRestorePasswordDialog by remember { mutableStateOf(false) }
    var restorePassword by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    var selectedRestoreMode by remember { mutableStateOf(RestoreMode.MERGE) }

    val exportCsvAllLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsvAll(uri) }

    val exportExcelAllLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> if (uri != null) onExportExcelAll(uri) }

    val exportExcelMonthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
            onExportExcelMonth(uri, period.startMillis, period.endMillis)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
            onExportPdfMonth(uri, period.startMillis, period.endMillis)
        }
    }

    val exportCsvMonthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
            onExportCsvMonth(uri, period.startMillis, period.endMillis)
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPreviewCsvImport(uri) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && !pass.isNullOrBlank()) {
            onExportBackup(uri, pass)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            restorePassword = ""
            showRestorePasswordDialog = true
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            onSetAutoBackup(true, uri.toString())
        }
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_backup)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back_btn")) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isBackupBusy) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.width(24.dp).height(24.dp))
                                Text(
                                    text = stringResource(R.string.backup_working),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }

                if (backupError != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = backupError,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                TextButton(onClick = onDismissBackupError) {
                                    Text(stringResource(R.string.privacy_hide))
                                }
                            }
                        }
                    }
                }

                // Encrypted Backup (.qirshak) Section
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Weight keeps the title and the hint inside the card: without it the
                                // header row measured the column at one clipped line.
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.backup_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.backup_card_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    exportPassword = ""
                                    exportPasswordConfirm = ""
                                    exportPasswordError = null
                                    showExportPasswordDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_qirshak_btn"),
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_export_btn))
                            }

                            OutlinedButton(
                                onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("restore_qirshak_btn"),
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_restore_btn))
                            }
                        }
                    }
                }

                // CSV Section
                item {
                    com.qirshak.app.ui.components.FeatureIntroDialog(
                        com.qirshak.app.ui.components.FeatureIntros.EXPORT,
                    )
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.export_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Button(
                                onClick = { exportCsvAllLauncher.launch("qirshak_all.csv") },
                                modifier = Modifier.fillMaxWidth().testTag("export_csv_all_btn"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.export_csv_all))
                            }
                            OutlinedButton(
                                onClick = { exportCsvMonthLauncher.launch("qirshak_month.csv") },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.export_csv_month))
                            }
                            OutlinedButton(
                                onClick = { exportExcelAllLauncher.launch("qirshak_all.xlsx") },
                                modifier = Modifier.fillMaxWidth().testTag("export_excel_all_btn"),
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.export_excel_all))
                            }
                            OutlinedButton(
                                onClick = { exportExcelMonthLauncher.launch("qirshak_month.xlsx") },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.export_excel_month))
                            }
                            OutlinedButton(
                                onClick = { exportPdfLauncher.launch("qirshak_report.pdf") },
                                modifier = Modifier.fillMaxWidth().testTag("export_pdf_btn"),
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.export_pdf_month))
                            }
                            OutlinedButton(
                                onClick = {
                                    // Excel files carry the spreadsheet MIME type, not text/*; without it
                                    // the picker greys every .xlsx out and the import looks missing.
                                    importCsvLauncher.launch(
                                        arrayOf(
                                            "text/*",
                                            "text/csv",
                                            "image/*",
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "application/vnd.ms-excel",
                                            "application/octet-stream",
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("import_csv_btn"),
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.import_csv_btn))
                            }
                        }
                    }
                }

                // Weekly Auto Backup
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.backup_auto_title), fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (prefs.autoBackupTreeUri != null) {
                                            stringResource(R.string.backup_folder_set)
                                        } else {
                                            stringResource(R.string.backup_folder_pick_hint)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.backup_auto_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = prefs.autoBackupEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled && prefs.autoBackupTreeUri == null) {
                                            folderPickerLauncher.launch(null)
                                        } else {
                                            onSetAutoBackup(enabled, prefs.autoBackupTreeUri)
                                        }
                                    },
                                )
                            }
                            OutlinedButton(
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_folder_pick))
                            }
                        }
                    }
                }
            }
        }
    }

    // Export Password Dialog (Required twice, min 8 chars)
    if (showExportPasswordDialog) {
        AlertDialog(
            properties = inputSafeDialogProperties(exportPassword.isNotBlank() || exportPasswordConfirm.isNotBlank()),
            onDismissRequest = { showExportPasswordDialog = false },
            title = { Text(stringResource(R.string.backup_export_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.backup_password_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = exportPassword,
                        onValueChange = {
                            exportPassword = it
                            exportPasswordError = null
                        },
                        label = { Text(stringResource(R.string.label_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("export_password_input"),
                    )
                    OutlinedTextField(
                        value = exportPasswordConfirm,
                        onValueChange = {
                            exportPasswordConfirm = it
                            exportPasswordError = null
                        },
                        label = { Text(stringResource(R.string.backup_password_confirm)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("export_password_confirm_input"),
                    )
                    if (exportPasswordError != null) {
                        Text(
                            text = exportPasswordError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            exportPassword.length < 8 -> {
                                exportPasswordError = context.getString(R.string.backup_password_too_short)
                            }
                            exportPassword != exportPasswordConfirm -> {
                                exportPasswordError = context.getString(R.string.backup_password_mismatch)
                            }
                            else -> {
                                showExportPasswordDialog = false
                                pendingExportPassword = exportPassword
                                val dateStr = java.time.LocalDate.now().toString()
                                exportBackupLauncher.launch("qirshak_backup_$dateStr.qirshak")
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_export_password_btn"),
                ) { Text(stringResource(R.string.backup_continue_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showExportPasswordDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    // Restore Password Dialog
    if (showRestorePasswordDialog && pendingRestoreUri != null) {
        AlertDialog(
            properties = inputSafeDialogProperties(restorePassword.isNotBlank()),
            onDismissRequest = {
                showRestorePasswordDialog = false
                pendingRestoreUri = null
            },
            title = { Text(stringResource(R.string.backup_decrypt_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.backup_decrypt_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        label = { Text(stringResource(R.string.label_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("restore_password_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = pendingRestoreUri
                        showRestorePasswordDialog = false
                        if (uri != null) {
                            onPreviewBackup(uri, restorePassword)
                        }
                    },
                    modifier = Modifier.testTag("preview_restore_btn"),
                ) { Text(stringResource(R.string.backup_preview_btn)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRestorePasswordDialog = false
                        pendingRestoreUri = null
                    }
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    // Backup Preview Summary Dialog (with Merge or Replace choice)
    if (backupPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text(stringResource(R.string.backup_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.backup_count_transactions, NumberFormatter.formatInt(backupPreview.summary.transactionsCount, prefs.useArabicDigits)))
                            Text(stringResource(R.string.backup_count_rules, NumberFormatter.formatInt(backupPreview.summary.rulesCount, prefs.useArabicDigits)))
                            Text(stringResource(R.string.backup_count_budgets, NumberFormatter.formatInt(backupPreview.summary.budgetsCount, prefs.useArabicDigits)))
                            Text(stringResource(R.string.backup_count_installments, NumberFormatter.formatInt(backupPreview.summary.installmentsCount, prefs.useArabicDigits)))
                            Text(stringResource(R.string.backup_count_goals, NumberFormatter.formatInt(backupPreview.summary.savingsGoalsCount, prefs.useArabicDigits)))
                            Text(stringResource(R.string.backup_exported_at, FiscalDateUtils.formatArabicDate(backupPreview.summary.exportedAt, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())))
                        }
                    }

                    Text(stringResource(R.string.backup_restore_mode_title), fontWeight = FontWeight.Bold)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.MERGE,
                            onClick = { selectedRestoreMode = RestoreMode.MERGE },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(stringResource(R.string.backup_mode_merge), fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.backup_mode_merge_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.REPLACE,
                            onClick = { selectedRestoreMode = RestoreMode.REPLACE },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(stringResource(R.string.backup_mode_replace), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                            Text(stringResource(R.string.backup_mode_replace_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onConfirmRestoreBackup(selectedRestoreMode) },
                    modifier = Modifier.testTag("confirm_restore_backup_btn"),
                ) { Text(stringResource(R.string.backup_start_restore)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupPreview) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (csvPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissCsvPreview,
            title = { Text(stringResource(R.string.csv_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.csv_valid_rows, NumberFormatter.formatInt(csvPreview.validRows.size, prefs.useArabicDigits)))
                    Text(stringResource(R.string.csv_duplicates, NumberFormatter.formatInt(csvPreview.duplicateCount, prefs.useArabicDigits)))
                    if (csvPreview.errors.isNotEmpty()) {
                        val errCountStr = NumberFormatter.formatInt(csvPreview.errors.size, prefs.useArabicDigits)
                        Text(
                            text = stringResource(R.string.csv_errors, errCountStr) + "\n" +
                                csvPreview.errors.take(4).joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmCsvImport,
                    enabled = csvPreview.validRows.isNotEmpty(),
                ) { Text(stringResource(R.string.csv_import_btn)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissCsvPreview) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

