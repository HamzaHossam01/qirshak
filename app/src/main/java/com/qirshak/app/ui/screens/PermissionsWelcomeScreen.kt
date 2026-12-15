package com.qirshak.app.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.qirshak.app.core.util.NumberFormatter
import androidx.compose.ui.unit.dp
import org.koin.core.component.inject
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.qirshak.app.R
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashListRow
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.DashPrimaryButton
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSectionHeader
import com.qirshak.app.ui.theme.LocalDashColors

/**
 * One welcome screen that asks for every permission the app uses, instead of each
 * feature asking when it is first used. Nothing here blocks the app: skipping leaves
 * every screen reachable, only the assisted features stay off.
 */
@Composable
fun PermissionsWelcomeScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dash = LocalDashColors.current
    var tick by remember { mutableIntStateOf(0) }

    val notifListenerOn = remember(tick) {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }
    val postNotificationsOn = remember(tick) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) true
        else ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }
    val calendarOn = remember(tick) {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.WRITE_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
    }
    val exactAlarmsOn = remember(tick) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) true
        else runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        }.getOrDefault(false)
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { tick++ }
    val postNotificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { tick++ }

    fun askNotificationAccess() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        tick++
    }

    fun askExactAlarms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
        tick++
    }

    // باك أب اختياري على درايف: تسجيل دخول ظاهر، والتطبيق يكمّل عادي لو المستخدم ما سجلش.
    val prefsRepo = remember { DriveDeps.preferences }
    var driveEmail by remember { mutableStateOf("") }
    var driveBusy by remember { mutableStateOf(false) }
    var drivePasswordSet by remember { mutableStateOf(false) }
    var driveMode by remember { mutableStateOf("") }
    var driveAuto by remember { mutableStateOf(false) }
    var showDrivePasswordDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        driveEmail = prefsRepo.getSnapshot().driveBackupEmail
        drivePasswordSet = prefsRepo.getSnapshot().driveBackupPasswordSet
        driveMode = prefsRepo.getSnapshot().driveBackupMode
        driveAuto = prefsRepo.getSnapshot().driveBackupEnabled
    }
    val driveSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val account = runCatching {
            com.google.android.gms.auth.api.signin.GoogleSignIn
                .getSignedInAccountFromIntent(result.data)
                .result
        }.getOrNull()
        driveBusy = false
        if (account?.email != null) {
            driveEmail = account.email!!
            scope.launch {
                prefsRepo.setDriveBackupAccount(account.email)
                com.qirshak.app.worker.DriveBackupWorker.schedule(context)
            }
        }
    }

    val steps = listOf(
        Triple(notifListenerOn, R.string.perm_bank_notifications, R.string.perm_bank_notifications_why),
        Triple(postNotificationsOn, R.string.perm_post_notifications, R.string.perm_post_notifications_why),
        Triple(calendarOn, R.string.perm_calendar, R.string.perm_calendar_why),
        Triple(exactAlarmsOn, R.string.perm_exact_alarms, R.string.perm_exact_alarms_why),
    )
    val allowedCount = steps.count { it.first }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(dash.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        DashHeader(
            wordmark = stringResource(R.string.app_name),
            date = stringResource(
                R.string.perm_allowed_count,
                NumberFormatter.formatInt(allowedCount, true),
                NumberFormatter.formatInt(steps.size, true),
            ),
        ) {
            Text(
                text = stringResource(R.string.perm_skip),
                style = com.qirshak.app.ui.theme.DashType.sectionAction,
                color = dash.accent,
                modifier = Modifier
                    .clickable { onDone() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.padding(horizontal = 6.dp))
        }

        Text(
            text = stringResource(R.string.perm_title),
            style = com.qirshak.app.ui.theme.DashType.cellValue,
            color = dash.ink,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.perm_intro),
            style = com.qirshak.app.ui.theme.DashType.note,
            color = dash.ink3,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        )

        DashSectionHeader(title = stringResource(R.string.perm_section))
        steps.forEach { (granted, titleRes, whyRes) ->
            Column(Modifier.fillMaxWidth()) {
                DashRule()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            style = com.qirshak.app.ui.theme.DashType.rowTitle,
                            color = dash.ink,
                        )
                        Text(
                            text = stringResource(whyRes),
                            style = com.qirshak.app.ui.theme.DashType.rowSubtitle,
                            color = dash.ink3,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    Spacer(Modifier.padding(horizontal = 8.dp))
                    Text(
                        text = stringResource(if (granted) R.string.perm_state_on else R.string.perm_state_off),
                        style = com.qirshak.app.ui.theme.DashType.sectionAction,
                        color = if (granted) dash.accent else dash.ink3,
                    )
                }
            }
        }
        DashRule()

        DashNote(text = stringResource(R.string.perm_skip_note))

        // بطاقة الباك أب الاختياري
        Column(Modifier.fillMaxWidth()) {
            DashRule()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.drive_backup_title),
                    style = com.qirshak.app.ui.theme.DashType.rowTitle,
                    color = dash.ink,
                )
                Text(
                    text = stringResource(R.string.drive_backup_subtitle),
                    style = com.qirshak.app.ui.theme.DashType.rowSubtitle,
                    color = dash.ink3,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = if (driveEmail.isBlank()) {
                        stringResource(R.string.drive_backup_not_connected)
                    } else {
                        stringResource(R.string.drive_backup_connected_as, driveEmail)
                    },
                    style = com.qirshak.app.ui.theme.DashType.sectionAction,
                    color = if (driveEmail.isBlank()) dash.ink3 else dash.accent,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (driveEmail.isBlank()) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            if (!driveBusy) {
                                driveBusy = true
                                runCatching {
                                    driveSignInLauncher.launch(
                                        com.qirshak.app.data.backup.GoogleDriveAuth.client(context).signInIntent,
                                    )
                                }.onFailure { driveBusy = false }
                            }
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.testTag("welcome_drive_sign_in"),
                    ) {
                        Text(
                            text = stringResource(R.string.drive_backup_sign_in),
                            style = com.qirshak.app.ui.theme.DashType.sectionAction,
                            color = dash.accent,
                        )
                    }
                } else {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            scope.launch {
                                runCatching { com.qirshak.app.data.backup.GoogleDriveAuth.client(context).signOut() }
                                prefsRepo.setDriveBackupAccount(null)
                                com.qirshak.app.worker.DriveBackupWorker.cancel(context)
                                driveEmail = ""
                            }
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.testTag("welcome_drive_sign_out"),
                    ) {
                        Text(
                            text = stringResource(R.string.drive_backup_sign_out),
                            style = com.qirshak.app.ui.theme.DashType.sectionAction,
                            color = dash.ink3,
                        )
                    }
                }

                // كلمة السر هي اللي بتخلي النسخة تفتح على موبايل تاني.
                Text(
                    text = if (drivePasswordSet) {
                        stringResource(R.string.drive_pass_is_set)
                    } else {
                        stringResource(R.string.drive_pass_not_set)
                    },
                    style = com.qirshak.app.ui.theme.DashType.rowSubtitle,
                    color = if (drivePasswordSet) dash.accent else dash.ink3,
                    modifier = Modifier.padding(top = 6.dp).testTag("welcome_drive_password_state"),
                )
                Text(
                    text = stringResource(R.string.onb_drive_protection_title),
                    style = com.qirshak.app.ui.theme.DashType.rowTitle,
                    modifier = Modifier.padding(top = 10.dp),
                )
                com.qirshak.app.ui.components.DriveProtectionChoice(
                    selected = driveMode,
                    onPick = { mode ->
                        driveMode = mode
                        scope.launch {
                            prefsRepo.setDriveBackupMode(mode)
                            if (driveAuto) com.qirshak.app.worker.DriveBackupWorker.runNow(context)
                        }
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onb_drive_auto_title),
                        style = com.qirshak.app.ui.theme.DashType.rowTitle,
                        modifier = Modifier.weight(1f),
                    )
                    androidx.compose.material3.Switch(
                        checked = driveAuto,
                        onCheckedChange = { on ->
                            driveAuto = on
                            scope.launch {
                                prefsRepo.setDriveBackupEnabled(on)
                                if (on) {
                                    com.qirshak.app.worker.DriveBackupWorker.schedule(context)
                                    com.qirshak.app.worker.DriveBackupWorker.runNow(context)
                                } else {
                                    com.qirshak.app.worker.DriveBackupWorker.cancel(context)
                                }
                            }
                        },
                        modifier = Modifier.testTag("settings_drive_auto"),
                    )
                }
                Text(
                    text = stringResource(
                        if (driveAuto) R.string.onb_drive_auto_on_note else R.string.onb_drive_auto_off_note,
                    ),
                    style = com.qirshak.app.ui.theme.DashType.rowSubtitle,
                    color = dash.ink3,
                    modifier = Modifier.padding(top = 2.dp),
                )
                androidx.compose.material3.TextButton(
                    onClick = { showDrivePasswordDialog = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier.testTag("welcome_drive_password_set"),
                ) {
                    Text(
                        text = stringResource(
                            if (drivePasswordSet) R.string.drive_pass_change_btn else R.string.drive_pass_set_btn,
                        ),
                        style = com.qirshak.app.ui.theme.DashType.sectionAction,
                        color = dash.accent,
                    )
                }

                if (showDrivePasswordDialog) {
                    DrivePasswordDialog(
                        onDismiss = { showDrivePasswordDialog = false },
                        onSave = { pw ->
                            val wrapped = com.qirshak.app.data.backup.BackupPasswordStore.wrap(pw)
                            if (wrapped != null) {
                                scope.launch {
                                    prefsRepo.setWrappedDriveBackupPassword(wrapped)
                                    drivePasswordSet = true
                                    showDrivePasswordDialog = false
                                    com.qirshak.app.worker.DriveBackupWorker.schedule(context)
                                }
                            }
                            // لو الـKeystore مش شغال، مبنقولش إن الكلمة اتحفظت ولا بنقفل الشاشة.
                        },
                    )
                }
            }
        }
        DashRule()

        DashPrimaryButton(
            text = if (allowedCount == steps.size) {
                stringResource(R.string.perm_done)
            } else {
                stringResource(R.string.perm_continue)
            },
            onClick = {
                when {
                    !notifListenerOn -> askNotificationAccess()
                    !postNotificationsOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    !calendarOn -> calendarLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                    !exactAlarmsOn -> askExactAlarms()
                    else -> onDone()
                }
            },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.perm_enter_app),
                style = com.qirshak.app.ui.theme.DashType.sectionAction,
                color = dash.ink3,
                modifier = Modifier
                    .clickable { onDone() }
                    .padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** وصول لريبو التفضيلات من غير ما نمرر باراميترات لكل شاشة. */
private object DriveDeps : org.koin.core.component.KoinComponent {
    val preferences: com.qirshak.app.data.preferences.PreferencesRepository by inject()
}

/**
 * كلمة سر نسخة درايف: بتشفّر الملف اللي بيروح درايف، فالملف بيفتح على أي موبايل.
 * التطبيق مش بيحتفظ بالكلمة زي ما هي — بيحتفظ بنسخة منها مشفّرة بمفتاح الجهاز عشان الرفع
 * اليومي يشتغل من غير ما يسأله كل يوم.
 */
@Composable
private fun DrivePasswordDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.drive_pass_dialog_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.drive_pass_dialog_body),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text(stringResource(R.string.drive_pass_field)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("drive_pass_input"),
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text(stringResource(R.string.drive_pass_confirm)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("drive_pass_confirm_input"),
                )
                error?.let {
                    Text(
                        text = it,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    error = when {
                        password.length < com.qirshak.app.data.backup.BackupPasswordStore.MIN_LENGTH ->
                            context.getString(R.string.drive_pass_short)
                        password != confirm -> context.getString(R.string.drive_pass_mismatch)
                        else -> null
                    }
                    if (error == null) onSave(password)
                },
                modifier = Modifier.testTag("drive_pass_save"),
            ) { Text(stringResource(R.string.drive_pass_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_intro_ok)) }
        },
    )
}
