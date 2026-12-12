package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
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
                            text = "• قارئ الإشعارات (Notification Access): عند موافقتك وتفعيل الصلاحية، يقرأ التطبيق إشعارات تطبيقات البنوك والمحافظ المصرية التي فعّلتها في القائمة البيضاء فقط على جهازك. أي تطبيق آخر يتم تجاهله فورًا قبل قراءة نصه. لا يطلب التطبيق أي صلاحيات رسائل (SMS) ولا يرسل أي إشعار أو نص لأي خادم.\n" +
                                "• رموز التحقق والإشعارات غير المالية: لا يتم تخزين رمز OTP أبدًا، ولا يتم تخزين نص الإشعار الخام إذا لم يكن عملية مالية.\n" +
                                "• الصوت: التحويل يتم عبر محرك النظام (ar-EG) بوضع الأوفلاين المفضل ولا يتم تخزين أي تسجيل صوتي.\n" +
                                "• الكاميرا والفواتير: قراءة النص (ML Kit) بتتم محليًا 100٪ على الجهاز.\n" +
                                "• الإنترنت: لا يوجد أي رفع لبياناتك، ولا تحليلات (Analytics) ولا تقارير أعطال. الاستثناء الوحيد هو طلب سعر الذهب وسعر الصرف العام ولا يحمل أي بيانات شخصية.",
                            style = MaterialTheme.typography.bodySmall,
                        )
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
                                Text("قفل التطبيق بالبصمة / رمز الجهاز", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "يطلب فتح القفل عند تشغيل التطبيق",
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
                                Text("منع لقطات الشاشة (FLAG_SECURE)", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "يمنع تصوير شاشات التطبيق أو ظهورها في مبدل التطبيقات",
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
                                    text = "جاري تشفير/فك تشفير ومعالجة النسخة الاحتياطية…",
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
                                    Text("إخفاء")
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
                                Column {
                                    Text(
                                        text = "نسخة احتياطية مشفرة (.qirshak)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "تشفير AES-256-GCM محلي بكلمة سر بدون رفع لأي سيرفر",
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
                                Text("تصدير نسخة مشفرة (.qirshak)")
                            }

                            OutlinedButton(
                                onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("restore_qirshak_btn"),
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("استعادة من نسخة احتياطية (.qirshak)")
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
                                text = "تصدير واستيراد ملفات CSV",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Button(
                                onClick = { exportCsvAllLauncher.launch("qirshak_all.csv") },
                                modifier = Modifier.fillMaxWidth().testTag("export_csv_all_btn"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تصدير كل العمليات إلى CSV")
                            }
                            OutlinedButton(
                                onClick = { exportCsvMonthLauncher.launch("qirshak_month.csv") },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("تصدير الشهر المالي الحالي إلى CSV")
                            }
                            OutlinedButton(
                                onClick = { exportExcelAllLauncher.launch("qirshak_all.xlsx") },
                                modifier = Modifier.fillMaxWidth().testTag("export_excel_all_btn"),
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تصدير كل العمليات إلى Excel (بنفس أعمدة الاستيراد)")
                            }
                            OutlinedButton(
                                onClick = { exportExcelMonthLauncher.launch("qirshak_month.xlsx") },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("تصدير الشهر المالي الحالي إلى Excel")
                            }
                            OutlinedButton(
                                onClick = { exportPdfLauncher.launch("qirshak_report.pdf") },
                                modifier = Modifier.fillMaxWidth().testTag("export_pdf_btn"),
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تقرير PDF عربي للشهر المالي الحالي")
                            }
                            OutlinedButton(
                                onClick = { importCsvLauncher.launch(arrayOf("text/*", "text/csv")) },
                                modifier = Modifier.fillMaxWidth().testTag("import_csv_btn"),
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("استيراد من ملف CSV")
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
                                    Text("نسخة تلقائية أسبوعية", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (prefs.autoBackupTreeUri != null) "مجلد الحفظ محدد" else "اختار مجلد للحفظ التلقائي",
                                        style = MaterialTheme.typography.bodySmall,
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
                                Text("اختيار مجلد النسخ التلقائي")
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
            onDismissRequest = { showExportPasswordDialog = false },
            title = { Text("إنشاء نسخة مشفرة (.qirshak)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اختر كلمة سر لحماية نسختك (على الأقل ٨ خانات). لن يتم حفظ كلمة السر على الجهاز أبدًا.",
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
                        label = { Text("تأكيد كلمة السر") },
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
                                exportPasswordError = "كلمة السر يجب ألا تقل عن ٨ خانات"
                            }
                            exportPassword != exportPasswordConfirm -> {
                                exportPasswordError = "كلمتا السر غير متطابقتين"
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
                ) { Text("متابعة للحفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showExportPasswordDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    // Restore Password Dialog
    if (showRestorePasswordDialog && pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = {
                showRestorePasswordDialog = false
                pendingRestoreUri = null
            },
            title = { Text("فك تشفير النسخة الاحتياطية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل كلمة السر الخاصة بهذه النسخة لقراءتها ومعاينة محتواها:",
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
                ) { Text("معاينة النسخة") }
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
            title = { Text("معاينة محتوى النسخة الاحتياطية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("• عدد العمليات: ${NumberFormatter.formatInt(backupPreview.summary.transactionsCount, prefs.useArabicDigits)}")
                            Text("• عدد قواعد التصنيف: ${NumberFormatter.formatInt(backupPreview.summary.rulesCount, prefs.useArabicDigits)}")
                            Text("• عدد الميزانيات: ${NumberFormatter.formatInt(backupPreview.summary.budgetsCount, prefs.useArabicDigits)}")
                            Text("• عدد الأقساط: ${NumberFormatter.formatInt(backupPreview.summary.installmentsCount, prefs.useArabicDigits)}")
                            Text("• عدد أهداف التوفير: ${NumberFormatter.formatInt(backupPreview.summary.savingsGoalsCount, prefs.useArabicDigits)}")
                            Text("• تاريخ التصدير: ${FiscalDateUtils.formatArabicDate(backupPreview.summary.exportedAt, prefs.useArabicDigits)}")
                        }
                    }

                    Text("طريقة الاستعادة:", fontWeight = FontWeight.Bold)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.MERGE,
                            onClick = { selectedRestoreMode = RestoreMode.MERGE },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("دمج مع البيانات الحالية (افتراضي)", fontWeight = FontWeight.Medium)
                            Text("إضافة الحركات والقواعد الجديدة وتخطي المكرر تلقائيًا", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.REPLACE,
                            onClick = { selectedRestoreMode = RestoreMode.REPLACE },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("استبدال بالكامل", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                            Text("مسح البيانات الحالية واستبدالها بمحتوى النسخة", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onConfirmRestoreBackup(selectedRestoreMode) },
                    modifier = Modifier.testTag("confirm_restore_backup_btn"),
                ) { Text("بدء الاستعادة") }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupPreview) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (csvPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissCsvPreview,
            title = { Text("معاينة استيراد CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("عمليات صالحة للاستيراد: ${NumberFormatter.formatInt(csvPreview.validRows.size, prefs.useArabicDigits)}")
                    Text("مكرر (سيتم تخطيه): ${NumberFormatter.formatInt(csvPreview.duplicateCount, prefs.useArabicDigits)}")
                    if (csvPreview.errors.isNotEmpty()) {
                        val errCountStr = NumberFormatter.formatInt(csvPreview.errors.size, prefs.useArabicDigits)
                        Text(
                            text = "أخطاء ($errCountStr):\n" + csvPreview.errors.take(4).joinToString("\n"),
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
                ) { Text("استيراد") }
            },
            dismissButton = {
                TextButton(onClick = onDismissCsvPreview) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

