package com.qirshak.app.ui.screens

import android.content.Context
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.preferences.AppIconChoice
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.pricewatch.TopInflatedWatchPreview
import com.qirshak.app.ui.components.QirshakLogoImage
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@Composable
fun MoreScreen(
    needsReviewCount: Int,
    prefs: UserPreferences,
    onOpenGold: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenStatementImport: () -> Unit = {},
    onOpenReview: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDriveRestore: () -> Unit = {},
    onOpenJameya: () -> Unit = {},
    onOpenEllemma: () -> Unit = {},
    onOpenUnitPrice: () -> Unit = {},
    onOpenEnvelopes: () -> Unit = {},
    onOpenMonthReport: () -> Unit = {},
    onOpenWeeklySummary: () -> Unit = {},
    topInflatedPreview: TopInflatedWatchPreview? = null,
    onOpenPriceWatch: () -> Unit = {},
    onOpenDebts: () -> Unit = {},
    onOpenDailyRule: () -> Unit = {},
    onOpenChallenges: () -> Unit = {},
    onOpenSilentBill: () -> Unit = {},
    onOpenSmallChange: () -> Unit = {},
    onOpenBeforeBuy: () -> Unit = {},
    onOpenExchangeRates: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_more),
                    style = DashType.cellValue,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.more_tools),
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.Bold,
                    color = LocalDashColors.current.accent,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }
            item {
                // الاختصارات الستة انتقلت هنا من الرئيسية.
                QuickShortcutRow(
                    onOpenGold = onOpenGold,
                    onOpenSavingsGoals = onOpenSavingsGoals,
                    onOpenStats = onOpenStats,
                    onOpenRules = onOpenRules,
                    onOpenPrivacy = onOpenPrivacy,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_month_report_title),
                    stringResource(R.string.more_month_report_sub),
                    Icons.Filled.Image,
                    "more_month_report",
                    onOpenMonthReport,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_envelopes_title),
                    stringResource(R.string.more_envelopes_sub),
                    Icons.Filled.Savings,
                    "more_envelopes",
                    onOpenEnvelopes,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_unit_price_title),
                    stringResource(R.string.more_unit_price_sub),
                    Icons.Filled.Straighten,
                    "more_unit_price",
                    onOpenUnitPrice,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_ellemma_title),
                    stringResource(R.string.more_ellemma_sub),
                    Icons.Filled.ReceiptLong,
                    "more_ellemma",
                    onOpenEllemma,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.title_jameya),
                    stringResource(R.string.more_jameya_sub),
                    Icons.Filled.Groups,
                    "more_jameya",
                    onOpenJameya,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.title_where_money_goes),
                    stringResource(R.string.more_weekly_sub),
                    Icons.Filled.Insights,
                    "more_weekly_summary",
                    onOpenWeeklySummary,
                )
            }
            item {
                val pwSubtitle = topInflatedPreview?.let {
                    stringResource(
                        R.string.more_price_watch_top,
                        it.watch.name,
                        NumberFormatter.formatPercent(it.overallChangePercent, prefs.useArabicDigits),
                    )
                } ?: stringResource(R.string.more_price_watch_sub)
                MoreMenuCard(
                    stringResource(R.string.title_price_watch),
                    pwSubtitle,
                    Icons.AutoMirrored.Filled.TrendingUp,
                    "more_price_watch",
                    onOpenPriceWatch,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.title_debts_friends),
                    stringResource(R.string.more_debts_sub),
                    Icons.Filled.People,
                    "more_debts",
                    onOpenDebts,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.title_daily_rule),
                    stringResource(R.string.more_daily_rule_sub),
                    Icons.Filled.Calculate,
                    "more_daily_rule",
                    onOpenDailyRule,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_challenges_title),
                    stringResource(R.string.more_challenges_subtitle),
                    Icons.Filled.EmojiEvents,
                    "more_challenges",
                    onOpenChallenges,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_silent_bill_title),
                    stringResource(R.string.more_silent_bill_subtitle),
                    Icons.Filled.Repeat,
                    "more_silent_bill",
                    onOpenSilentBill,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_small_change_title),
                    stringResource(R.string.more_small_change_subtitle),
                    Icons.Filled.Payments,
                    "more_small_change",
                    onOpenSmallChange,
                )
            }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_before_buy_title),
                    stringResource(R.string.more_before_buy_subtitle),
                    Icons.Filled.ShoppingBag,
                    "more_before_buy",
                    onOpenBeforeBuy,
                )
            }
            item { MoreMenuCard(stringResource(R.string.title_savings_goals), stringResource(R.string.more_savings_sub), Icons.Filled.Savings, "more_savings", onOpenSavingsGoals) }
            item { MoreMenuCard(stringResource(R.string.more_gold_title), stringResource(R.string.more_gold_sub), Icons.Filled.Diamond, "more_gold", onOpenGold) }
            item {
                MoreMenuCard(
                    stringResource(R.string.screen_exchange_rates),
                    stringResource(R.string.more_exchange_rates_desc),
                    Icons.Filled.CurrencyExchange,
                    "more_exchange_rates",
                    onOpenExchangeRates,
                )
            }
            item { MoreMenuCard(stringResource(R.string.more_stats_title), stringResource(R.string.more_stats_sub), Icons.Filled.BarChart, "more_stats", onOpenStats) }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_bank_notif_title),
                    stringResource(R.string.more_bank_notif_sub),
                    Icons.Filled.NotificationsActive,
                    "more_notif_access",
                    onOpenNotificationAccess,
                )
            }
            item {
                val badge = if (needsReviewCount > 0) " (${NumberFormatter.formatInt(needsReviewCount, prefs.useArabicDigits)})" else ""
                MoreMenuCard(stringResource(R.string.more_review_title) + badge, stringResource(R.string.more_review_sub), Icons.Filled.Sms, "more_review", onOpenReview)
            }
            item { MoreMenuCard(stringResource(R.string.title_statement_import), stringResource(R.string.more_import_sub), Icons.Filled.CloudDownload, "more_statement_import", onOpenStatementImport) }
            item { MoreMenuCard(stringResource(R.string.more_rules_title), stringResource(R.string.more_rules_sub), Icons.AutoMirrored.Filled.Rule, "more_rules", onOpenRules) }
            item { MoreMenuCard(stringResource(R.string.more_backup_title), stringResource(R.string.more_backup_sub), Icons.Filled.Backup, "more_backup", onOpenBackup) }
            item { MoreMenuCard(stringResource(R.string.more_privacy_title), stringResource(R.string.more_privacy_sub), Icons.Filled.Security, "more_privacy", onOpenPrivacy) }
            item { MoreMenuCard(stringResource(R.string.more_settings_title), stringResource(R.string.more_settings_sub), Icons.Filled.Settings, "more_settings", onOpenSettings) }
            item { MoreMenuCard(stringResource(R.string.more_about_title), stringResource(R.string.more_about_sub), Icons.Filled.Info, "more_about", onOpenAbout) }
            item {
                MoreMenuCard(
                    stringResource(R.string.more_drive_restore_title),
                    stringResource(R.string.more_drive_restore_sub),
                    Icons.Filled.CloudDownload,
                    "more_drive_restore",
                    onOpenDriveRestore,
                )
            }
            item {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                MoreMenuCard(
                    stringResource(R.string.more_feature_intros_title),
                    stringResource(R.string.more_feature_intros_sub),
                    Icons.Filled.Refresh,
                    "more_feature_intros",
                ) {
                    com.qirshak.app.ui.components.FeatureIntroStore.resetAll(ctx)
                    android.widget.Toast.makeText(
                        ctx,
                        ctx.getString(R.string.more_feature_intros_reset),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }
}

@Composable
private fun MoreMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = title, tint = LocalDashColors.current.accent)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = DashType.rowTitle, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = DashType.rowSubtitle, color = LocalDashColors.current.ink3)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    accounts: List<AccountEntity>,
    smsPatterns: List<SmsPatternEntity>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAppIcon: (AppIconChoice) -> Unit,
    onToggleArabicDigits: (Boolean) -> Unit,
    onSetSecondaryCurrency: (Boolean, String) -> Unit,
    onSetFiscalStartDay: (Int) -> Unit,
    onToggleKeepReceipts: (Boolean) -> Unit,
    onToggleDailySummary: (Boolean) -> Unit,
    onSetWeekStartDay: (Int) -> Unit = {},
    onToggleWeeklySummaryNotif: (Boolean) -> Unit = {},
    onOpenNotificationAccess: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onUpdateSmsSenders: (List<String>) -> Unit,
    onAddAccount: (String, String?) -> Unit,
    onToggleSmsPattern: (SmsPatternEntity) -> Unit,
    onSaveOptionalVoskPath: (String?) -> Unit,
    onSaveOptionalTesseractPath: (String?) -> Unit,
    onBack: () -> Unit,
    onCheckUpdates: (() -> Unit)? = null,
    onShowStagedUpdate: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val scope = rememberCoroutineScope()
    val requestNotificationPermission = com.qirshak.app.ui.components.rememberNotificationPermissionRequester { granted ->
        onToggleDailySummary(granted)
    }
    val requestWeeklyNotificationPermission = com.qirshak.app.ui.components.rememberNotificationPermissionRequester { granted ->
        onToggleWeeklySummaryNotif(granted)
    }

    var fiscalDayText by remember(prefs.fiscalMonthStartDay) {
        mutableStateOf(prefs.fiscalMonthStartDay.toString())
    }
    var newSender by remember { mutableStateOf("") }
    var newAccName by remember { mutableStateOf("") }
    var newAccLast4 by remember { mutableStateOf("") }

    // Phase 9 Optional Offline Packs: measure real HTTP Content-Length dynamically (zero hardcoded file sizes)
    var voskUrl by remember {
        mutableStateOf("https://alphacephei.com/vosk/models/vosk-model-small-ar-tn-0.1-linto.zip")
    }
    var voskStatus by remember { mutableStateOf<String?>(null) }
    var tesseractUrl by remember {
        mutableStateOf("https://github.com/tesseract-ocr/tessdata_fast/raw/main/ara.traineddata")
    }
    var tesseractStatus by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Language
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_language_btn")
                            .clickable { onOpenLanguage() },
                    ) {
                        DashRule()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_language_title),
                                    style = DashType.rowTitle,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.settings_language_subtitle),
                                    style = DashType.rowSubtitle,
                                    color = LocalDashColors.current.ink3,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = LocalDashColors.current.ink3,
                            )
                        }
                    }
                }

                if (onCheckUpdates != null) item {
                    OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.updater_check))
                    }
                }

                if (onShowStagedUpdate != null) item {
                    OutlinedButton(onClick = onShowStagedUpdate, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.updater_install))
                    }
                }

                // Display & Fiscal Month
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(stringResource(R.string.settings_section_appearance), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                            Text(
                                text = stringResource(R.string.settings_theme_mode),
                                style = DashType.button,
                                color = LocalDashColors.current.ink3,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = prefs.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        label = { Text(stringResource(when (mode) { ThemeMode.SYSTEM -> R.string.theme_picker_system; ThemeMode.LIGHT -> R.string.theme_picker_light; ThemeMode.DARK -> R.string.theme_picker_dark; ThemeMode.PURE_WHITE -> R.string.theme_picker_pure_white; })) },
                                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.settings_arabic_digits))
                                    Text(
                                        stringResource(R.string.settings_arabic_digits_hint),
                                        style = DashType.rowSubtitle,
                                        color = LocalDashColors.current.ink3,
                                    )
                                }
                                Switch(
                                    checked = prefs.useArabicDigits,
                                    onCheckedChange = onToggleArabicDigits,
                                    modifier = Modifier.testTag("switch_arabic_digits"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = fiscalDayText,
                                    onValueChange = { fiscalDayText = it },
                                    label = { Text(stringResource(R.string.settings_fiscal_start)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = {
                                    val day = NumberFormatter.normalizeToLatinDigits(fiscalDayText).toIntOrNull() ?: 1
                                    onSetFiscalStartDay(day.coerceIn(1, 28))
                                }) {
                                    Text(stringResource(R.string.apply))
                                }
                            }
                        }
                    }
                }

                // App Icon Switcher (C2 Wallet default vs C1 Coins)
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_app_icon),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.settings_app_icon_hint),
                                style = DashType.rowSubtitle,
                                color = LocalDashColors.current.ink3,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AppIconChoice.entries.forEach { choice ->
                                    val selected = prefs.appIcon == choice
                                    Card(
                                        shape = RoundedCornerShape(3.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) {
                                                LocalDashColors.current.bg
                                            } else {
                                                LocalDashColors.current.bg
                                            },
                                        ),
                                        border = if (selected) {
                                            BorderStroke(2.dp, LocalDashColors.current.accent)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("app_icon_${choice.name.lowercase()}")
                                            .clickable { onSetAppIcon(choice) },
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            QirshakLogoImage(
                                                appIcon = choice,
                                                size = 56.dp,
                                                cornerRadius = 14.dp,
                                                contentDescription = stringResource(when (choice) { AppIconChoice.WALLET_C2 -> R.string.icon_picker_wallet_c2; AppIconChoice.COINS_C1 -> R.string.icon_picker_coins_c1; }),
                                            )
                                            Text(
                                                text = stringResource(when (choice) { AppIconChoice.WALLET_C2 -> R.string.icon_picker_wallet_c2; AppIconChoice.COINS_C1 -> R.string.icon_picker_coins_c1; }),
                                                style = DashType.catLabel,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) {
                                                    LocalDashColors.current.accent
                                                } else {
                                                    LocalDashColors.current.ink
                                                },
                                            )
                                            Text(
                                                text = stringResource(when (choice) { AppIconChoice.WALLET_C2 -> R.string.icon_picker_sub_wallet_c2; AppIconChoice.COINS_C1 -> R.string.icon_picker_sub_coins_c1; }),
                                                style = DashType.cellLabel,
                                                color = if (selected) {
                                                    LocalDashColors.current.accent
                                                } else {
                                                    LocalDashColors.current.ink3
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Secondary Currency
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.settings_secondary_currency), fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = prefs.secondaryCurrencyEnabled,
                                    onCheckedChange = { onSetSecondaryCurrency(it, prefs.secondaryCurrency) },
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CurrencyConverter.supportedSecondaryCurrencies.forEach { code ->
                                    FilterChip(
                                        selected = prefs.secondaryCurrency == code,
                                        onClick = { onSetSecondaryCurrency(true, code) },
                                        label = { Text(NumberFormatter.currencyLabel(code, isArabicLocale = isArabicUi)) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Notifications & Receipt Images
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.settings_keep_receipts), modifier = Modifier.weight(1f))
                                Switch(checked = prefs.keepReceiptImages, onCheckedChange = onToggleKeepReceipts)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.settings_daily_summary_title))
                                    Text(
                                        stringResource(R.string.settings_daily_summary_hint),
                                        style = DashType.rowSubtitle,
                                        color = LocalDashColors.current.ink3,
                                    )
                                }
                                Switch(
                                    checked = prefs.dailySummaryEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) requestNotificationPermission() else onToggleDailySummary(false)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.settings_weekly_summary_title))
                                    Text(
                                        stringResource(R.string.settings_weekly_summary_hint),
                                        style = DashType.rowSubtitle,
                                        color = LocalDashColors.current.ink3,
                                    )
                                }
                                Switch(
                                    checked = prefs.weeklySummaryNotifEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) requestWeeklyNotificationPermission() else onToggleWeeklySummaryNotif(false)
                                    },
                                    modifier = Modifier.testTag("switch_weekly_summary_notif"),
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_week_start),
                                style = DashType.button,
                                color = LocalDashColors.current.ink3,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    5 to java.time.DayOfWeek.FRIDAY,
                                    6 to java.time.DayOfWeek.SATURDAY,
                                    7 to java.time.DayOfWeek.SUNDAY,
                                    1 to java.time.DayOfWeek.MONDAY,
                                ).map { (dowVal, dow) ->
                                    dowVal to dow.getDisplayName(
                                        java.time.format.TextStyle.FULL,
                                        java.util.Locale.getDefault(),
                                    )
                                }.forEach { (dowVal, label) ->
                                    FilterChip(
                                        selected = prefs.weekStartDay == dowVal,
                                        onClick = { onSetWeekStartDay(dowVal) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("week_start_day_$dowVal"),
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenNotificationAccess,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_notif_access_btn"),
                                shape = RoundedCornerShape(3.dp),
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_bank_notifications))
                            }
                            OutlinedButton(
                                onClick = onOpenPermissions,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_permissions_btn"),
                                shape = RoundedCornerShape(3.dp),
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_permissions_btn))
                            }
                        }
                    }
                }

                // Accounts Manager
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.settings_accounts_title), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                            accounts.forEach { acc ->
                                Text(
                                    text = if (!acc.last4.isNullOrBlank()) {
                                        stringResource(R.string.settings_account_last4, acc.name.trimEnd(), acc.last4)
                                    } else {
                                        "• ${acc.name}"
                                    },
                                    style = DashType.rowTitle,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newAccName,
                                    onValueChange = { newAccName = it },
                                    label = { Text(stringResource(R.string.settings_account_name)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = newAccLast4,
                                    onValueChange = { newAccLast4 = it.take(4) },
                                    label = { Text(stringResource(R.string.settings_last4)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.width(96.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (newAccName.isNotBlank()) {
                                        onAddAccount(newAccName, newAccLast4)
                                        newAccName = ""
                                        newAccLast4 = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_add_account))
                            }
                        }
                    }
                }

                // Bank SMS Senders & Patterns
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.settings_known_senders), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                prefs.smsSenders.forEach { s ->
                                    InputChip(
                                        selected = false,
                                        onClick = {},
                                        label = { Text(s) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.settings_remove_sender, s),
                                                modifier = Modifier.clickable {
                                                    onUpdateSmsSenders(prefs.smsSenders.filterNot { it == s })
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = newSender,
                                    onValueChange = { newSender = it },
                                    label = { Text(stringResource(R.string.settings_add_sender)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = {
                                    val clean = newSender.trim()
                                    if (clean.isNotEmpty() && !prefs.smsSenders.contains(clean)) {
                                        onUpdateSmsSenders(prefs.smsSenders + clean)
                                        newSender = ""
                                    }
                                }) {
                                    Text(stringResource(R.string.action_add))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(R.string.settings_sms_templates), style = DashType.button)
                            smsPatterns.forEach { p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(p.senderId, style = DashType.rowTitle)
                                    Switch(checked = p.enabled, onCheckedChange = { onToggleSmsPattern(p) })
                                }
                            }
                        }
                    }
                }

                // Phase 9 Optional Offline Packs (reads actual Content-Length from server)
                item {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_offline_packs_title),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.settings_offline_packs_hint),
                                style = DashType.rowSubtitle,
                                color = LocalDashColors.current.ink3,
                            )

                            OutlinedTextField(
                                value = voskUrl,
                                onValueChange = { voskUrl = it },
                                label = { Text(stringResource(R.string.settings_vosk_url)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            voskStatus = context.getString(R.string.settings_checking_size)
                                            voskStatus = fetchContentLengthLabel(voskUrl, prefs.useArabicDigits, context)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.action_check_size))
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            voskStatus = context.getString(R.string.settings_downloading)
                                            val file = File(context.filesDir, "offline_packs/vosk_ar.zip")
                                            val result = downloadPack(voskUrl, file, prefs.useArabicDigits, context)
                                            if (result.first) onSaveOptionalVoskPath(file.absolutePath)
                                            voskStatus = result.second
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_download))
                                }
                            }
                            if (voskStatus != null || prefs.voskModelPath != null) {
                                Text(
                                    text = voskStatus ?: stringResource(R.string.settings_vosk_saved),
                                    style = DashType.cellLabel,
                                    color = LocalDashColors.current.accent,
                                )
                            }

                            OutlinedTextField(
                                value = tesseractUrl,
                                onValueChange = { tesseractUrl = it },
                                label = { Text(stringResource(R.string.settings_tesseract_url)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            tesseractStatus = context.getString(R.string.settings_checking_size)
                                            tesseractStatus = fetchContentLengthLabel(tesseractUrl, prefs.useArabicDigits, context)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.action_check_size))
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            tesseractStatus = context.getString(R.string.settings_downloading)
                                            val file = File(context.filesDir, "offline_packs/ara.traineddata")
                                            val result = downloadPack(tesseractUrl, file, prefs.useArabicDigits, context)
                                            if (result.first) onSaveOptionalTesseractPath(file.absolutePath)
                                            tesseractStatus = result.second
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_download))
                                }
                            }
                            if (tesseractStatus != null || prefs.tesseractDataPath != null) {
                                Text(
                                    text = tesseractStatus ?: stringResource(R.string.settings_tesseract_saved),
                                    style = DashType.cellLabel,
                                    color = LocalDashColors.current.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val MAX_PACK_BYTES = 200L * 1024 * 1024

private fun hardenedHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
    .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
    .callTimeout(600, java.util.concurrent.TimeUnit.SECONDS)
    .build()

private suspend fun fetchContentLengthLabel(url: String, useArabicDigits: Boolean, context: Context): String =
    withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://")) { "https only" }
            val client = hardenedHttpClient()
            val req = Request.Builder().url(url).head().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext context.getString(R.string.settings_server_code, resp.code)
                val len = resp.header("Content-Length")?.toLongOrNull()
                if (len != null && len > 0L) {
                    val mb = len / (1024.0 * 1024.0)
                    val formatted = String.format(java.util.Locale.US, "%.1f", mb)
                    context.getString(R.string.settings_server_size_mb, NumberFormatter.toDisplayDigits(formatted, useArabicDigits))
                } else {
                    context.getString(R.string.settings_server_no_length)
                }
            }
        }.getOrElse { context.getString(R.string.settings_server_unreachable) }
    }

private suspend fun downloadPack(url: String, destFile: File, useArabicDigits: Boolean, context: Context): Pair<Boolean, String> =
    withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://")) { "https only" }
            destFile.parentFile?.mkdirs()
            val client = hardenedHttpClient()
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false to context.getString(R.string.settings_download_failed, resp.code)
                val body = resp.body ?: return@withContext false to context.getString(R.string.settings_download_empty)
                val contentLength = body.contentLength()
                if (contentLength > MAX_PACK_BYTES) {
                    return@withContext false to context.getString(R.string.settings_download_failed, 0)
                }
                var copied = 0L
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            copied += read
                            if (copied > MAX_PACK_BYTES) {
                                throw java.io.IOException("pack too large")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }
                val actualMb = (if (contentLength > 0) contentLength else destFile.length()) / (1024.0 * 1024.0)
                val formatted = String.format(java.util.Locale.US, "%.1f", actualMb)
                true to context.getString(R.string.settings_downloaded_mb, NumberFormatter.toDisplayDigits(formatted, useArabicDigits))
            }
        }.getOrElse { false to context.getString(R.string.settings_download_offline) }
    }
