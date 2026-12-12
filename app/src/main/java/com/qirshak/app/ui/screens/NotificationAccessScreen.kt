package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.components.DashTopAppBar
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.notification.NotificationWhitelistFilter
import com.qirshak.app.service.NotificationAccessHelper
import com.qirshak.app.ui.components.rememberNotificationPermissionRequester
import com.qirshak.app.ui.theme.LocalQirshakColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationAccessScreen(
    prefs: UserPreferences,
    onAcceptDisclosure: (Boolean) -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onToggleAllDefaults: (Boolean) -> Unit,
    onAddCustomPackage: (String) -> Unit,
    onRemoveCustomPackage: (String) -> Unit,
    onOpenPasteFallback: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val qirshakColors = LocalQirshakColors.current
    val requestNotificationPermission = rememberNotificationPermissionRequester()

    FeatureIntroDialog(FeatureIntros.BANKS)
    var isListenerEnabled by remember {
        mutableStateOf(NotificationAccessHelper.isNotificationAccessEnabled(context))
    }
    var customPackageInput by remember { mutableStateOf("") }
    var customInputError by remember { mutableStateOf<String?>(null) }
    var customInputNote by remember { mutableStateOf<String?>(null) }
    var postingApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var showHowTo by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isListenerEnabled = NotificationAccessHelper.isNotificationAccessEnabled(context)
                postingApps = NotificationAccessHelper.packagesPostingNow(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val enabledCount = prefs.whitelistedNotificationPackages.size
    val customPackagesList = remember(prefs.customNotificationPackages) {
        prefs.customNotificationPackages.sorted()
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_notification_access)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_access_back_btn")) {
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live Permission Status Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isListenerEnabled) {
                                qirshakColors.income.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isListenerEnabled) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (isListenerEnabled) {
                                    qirshakColors.income
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isListenerEnabled) {
                                        stringResource(R.string.notif_status_enabled)
                                    } else {
                                        stringResource(R.string.notif_status_disabled)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isListenerEnabled) {
                                        "المفعّل حاليًا: ${NumberFormatter.formatInt(enabledCount, prefs.useArabicDigits)} تطبيق من القائمة البيضاء فقط"
                                    } else {
                                        "التطبيق بيشتغل بالكامل من غيرها عبر الإدخال اليدوي والصوت والفاتورة واللصق"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Prominent Disclosure Card (Google Play Notification Access Disclosure)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.notif_disclosure_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }

                            Text(
                                text = stringResource(R.string.notif_disclosure_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = prefs.notificationDisclosureAccepted,
                                        onCheckedChange = { accepted ->
                                            onAcceptDisclosure(accepted)
                                            if (accepted) requestNotificationPermission()
                                        },
                                        modifier = Modifier.testTag("notif_disclosure_checkbox"),
                                    )
                                    Text(
                                        text = stringResource(R.string.notif_disclosure_consent_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            // Settings button is shown ONLY after prominent disclosure consent
                            if (prefs.notificationDisclosureAccepted) {
                                Button(
                                    onClick = {
                                        NotificationAccessHelper.openNotificationListenerSettings(context)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("open_notif_listener_settings_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isListenerEnabled) {
                                            stringResource(R.string.notif_manage_settings_btn)
                                        } else {
                                            stringResource(R.string.notif_open_settings_btn)
                                        },
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.notif_consent_required_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }

                // Whitelist Header + Select/Deselect All
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "القائمة البيضاء للبنوك والمحافظ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "التطبيق بيتجاهل أي تطبيق تاني فورًا قبل قراءة نص الإشعار",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            TextButton(onClick = { onToggleAllDefaults(true) }) { Text(stringResource(R.string.label_all)) }
                            TextButton(onClick = { onToggleAllDefaults(false) }) { Text("إيقاف") }
                        }
                    }
                }

                // 12 Default Egyptian Bank & Wallet Apps
                items(BankAppWhitelist.defaultApps, key = { it.packageName }) { bankApp ->
                    val checked = prefs.whitelistedNotificationPackages.contains(bankApp.packageName)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = bankApp.displayNameAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = bankApp.categoryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = bankApp.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = { onTogglePackage(bankApp.packageName, it) },
                                modifier = Modifier.testTag("bank_toggle_${bankApp.id}"),
                            )
                        }
                    }
                }

                // Custom Packages Section
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "إضافة حزمة بنك أو محفظة أخرى",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = customPackageInput,
                                    onValueChange = {
                                        customPackageInput = it
                                        customInputError = null
                                    },
                                    label = { Text("اسم الحزمة (مثال com.bank.egypt)") },
                                    singleLine = true,
                                    isError = customInputError != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_pkg_input"),
                                )
                                Button(
                                    onClick = {
                                        val clean = customPackageInput.trim()
                                        if (NotificationWhitelistFilter.isValidPackageName(clean)) {
                                            val known = BankAppWhitelist.findByPackage(clean) != null
                                            onAddCustomPackage(clean)
                                            customPackageInput = ""
                                            customInputError = null
                                            customInputNote = if (known) {
                                                "اتضاف ومفعّل: $clean"
                                            } else {
                                                "اتضاف ومفعّل: $clean. الحزمة دي مش في القائمة المعروفة عندنا، فمش مضمون إن إشعاراتها فيها المبلغ — جرّب حركة صغيرة وشوف وصلت ولا لأ."
                                            }
                                        } else {
                                            customInputError = "الشكل مش شكل اسم حزمة. لازم نقط وبينها حروف زي com.bank.egypt"
                                        }
                                    },
                                    modifier = Modifier.testTag("add_custom_pkg_btn"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add))
                                }
                            }
                            if (customInputError != null) {
                                Text(
                                    text = customInputError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            if (customInputNote != null) {
                                Text(
                                    text = customInputNote.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("custom_pkg_note"),
                                )
                            }

                            // The easy way to get a real package name: look at what is
                            // posting a notification right now, then tap it.
                            Text(
                                text = "مش عارف اسم الحزمة؟ القائمة دي بتعرض التطبيقات اللي بعتت إشعارات آخر ٧ أيام (اسم الحزمة بس، من غير أي نص إشعار). اعمل تحويل صغير من البنك واضغط تحديث واسمه هيظهر هنا.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        postingApps = NotificationAccessHelper.packagesPostingNow(context)
                                    },
                                    modifier = Modifier.testTag("refresh_posting_apps_btn"),
                                ) { Text("تحديث القائمة (آخر ٧ أيام)") }
                                OutlinedButton(
                                    onClick = { showHowTo = !showHowTo },
                                    modifier = Modifier.testTag("how_to_pkg_btn"),
                                ) { Text(if (showHowTo) "إخفاء الشرح" else "إزاي ألاقي اسم الحزمة؟") }
                            }
                            if (postingApps.isNotEmpty()) {
                                postingApps.forEach { (pkg, label) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                pkg,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onAddCustomPackage(pkg)
                                                customInputNote = "اتضاف ومفعّل: $pkg"
                                            },
                                        ) { Text("إضافة") }
                                    }
                                }
                            }
                            if (showHowTo) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "١) من جوجل بلاي: افتح صفحة التطبيق، اسم الحزمة هو آخر جزء في اللينك بعد id= (مثال play.google.com/store/apps/details?id=com.cibeg.mobile).",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = "٢) من الإعدادات: إعدادات التطبيق ← التطبيقات ← اختار البنك ← آخر الصفحة فيه اسم الحزمة.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = "٣) من قرشك: البنك يبعت إشعار مرة واحدة، واضغط «تحديث القائمة» فوق وتلاقيه بالاسم.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = "شرط القراءة: صلاحية «قراءة الإشعارات» مفعّلة لقرشك، والبنك بيبعت إشعار فيه المبلغ (مش رسالة SMS بس)، والتطبيق مش متوقف قسريًا، والأفضل تستثنيه من توفير البطارية.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }

                            customPackagesList.forEach { pkg ->
                                val enabled = prefs.whitelistedNotificationPackages.contains(pkg)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = pkg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onTogglePackage(pkg, it) },
                                    )
                                    IconButton(onClick = { onRemoveCustomPackage(pkg) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "حذف $pkg",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Fallback Link
                item {
                    OutlinedButton(
                        onClick = onOpenPasteFallback,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("بديل بدون صلاحيات: لصق رسالة أو مشاركة إشعار")
                    }
                }
            }
        }
    }
}
