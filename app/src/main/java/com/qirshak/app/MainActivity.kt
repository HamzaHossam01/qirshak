package com.qirshak.app

import com.qirshak.app.R
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.core.util.ShareIntake
import com.qirshak.app.core.util.SharedIntake
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionItemEntity
import com.qirshak.app.domain.ledger.LedgerTotalsCalculator
import com.qirshak.app.domain.receipt.TransactionItemInput
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.DashNavBar
import com.qirshak.app.ui.components.DashNavItem
import com.qirshak.app.ui.components.ExpandableSpeedDialFab
import com.qirshak.app.ui.components.GoalDelayBottomSheet
import com.qirshak.app.ui.components.QirshakLogoImage
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.screens.AboutScreen
import com.qirshak.app.ui.screens.AddEditTransactionScreen
import com.qirshak.app.ui.screens.BackupCsvScreen
import com.qirshak.app.ui.screens.BeforeBuyScreen
import com.qirshak.app.ui.screens.ScreenshotImportScreen
import com.qirshak.app.ui.screens.BudgetsScreen
import com.qirshak.app.ui.screens.BurnRateDetailScreen
import com.qirshak.app.ui.screens.ChallengesScreen
import com.qirshak.app.ui.screens.DailyRuleScreen
import com.qirshak.app.ui.screens.DebtsScreen
import com.qirshak.app.ui.screens.ExchangeRatesScreen
import com.qirshak.app.ui.screens.EllemmaScreen
import com.qirshak.app.ui.screens.EnvelopeScreen
import com.qirshak.app.ui.screens.ExpensesScreen
import com.qirshak.app.ui.screens.GoldScreen
import com.qirshak.app.ui.screens.HomeScreen
import com.qirshak.app.ui.screens.InstallmentMonthScreen
import com.qirshak.app.ui.screens.InstallmentsScreen
import com.qirshak.app.ui.screens.JameyaDetailScreen
import com.qirshak.app.ui.screens.JameyaListScreen
import com.qirshak.app.ui.screens.LanguageScreen
import com.qirshak.app.ui.screens.MonthlyReportScreen
import com.qirshak.app.ui.screens.MoreScreen
import com.qirshak.app.ui.screens.NotificationAccessScreen
import com.qirshak.app.ui.screens.DriveRestoreScreen
import com.qirshak.app.ui.screens.OnboardingRestoreScreen
import com.qirshak.app.ui.screens.OnboardingTutorialScreen
import com.qirshak.app.ui.screens.PriceWatchDetailScreen
import com.qirshak.app.ui.screens.PriceWatchListScreen
import com.qirshak.app.ui.screens.PrivacyScreen
import com.qirshak.app.ui.screens.ReceiptOcrScreen
import com.qirshak.app.ui.screens.ReviewInboxScreen
import com.qirshak.app.ui.screens.RulesScreen
import com.qirshak.app.ui.screens.SavingsGoalsScreen
import com.qirshak.app.ui.screens.SettingsScreen
import com.qirshak.app.ui.screens.SilentBillScreen
import com.qirshak.app.ui.screens.SmallChangeScreen
import com.qirshak.app.ui.screens.SmsPasteScreen
import com.qirshak.app.ui.screens.StatementImportScreen
import com.qirshak.app.ui.screens.StatsScreen
import com.qirshak.app.ui.screens.UnitPriceScreen
import com.qirshak.app.ui.screens.VoiceExpenseScreen
import com.qirshak.app.ui.screens.WeeklySummaryScreen
import com.qirshak.app.ui.theme.QirshakTheme
import com.qirshak.app.ui.viewmodel.GoldViewModel
import com.qirshak.app.ui.viewmodel.MainViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
)

private data class PrefillDraft(
    val amountMajor: String = "",
    val merchant: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val categoryId: Long = 1L,
    val timestamp: Long = System.currentTimeMillis(),
    val source: TransactionSource = TransactionSource.MANUAL,
    val rawText: String? = null,
    val receiptPath: String? = null,
    val accountId: Long? = null,
    val note: String = "",
    val currency: String = "EGP",
)

class MainActivity : AppCompatActivity() {

    /** نفس قاعدة التطبيق: الواجهة بتتبني بلغة المستخدم، والعربي هي الافتراضي. */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(
            com.qirshak.app.core.util.LocaleController.localizedBaseContext(newBase),
        )
    }

    private val mainViewModel: MainViewModel by viewModel()
    private val goldViewModel: GoldViewModel by viewModel()
    private var lastBackgroundTimestamp: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (com.qirshak.app.core.util.CrashGuard.hasReport(this)) {
            val report = com.qirshak.app.core.util.CrashGuard.read(this)
            setContent {
                com.qirshak.app.ui.screens.CrashReportScreen(
                    onDismiss = {
                        com.qirshak.app.core.util.CrashGuard.clear(this)
                        recreate()
                    },
                )
            }
            return
        }
        // The database is opened here, once, and a failure is caught: the app shows a recovery
        // screen instead of closing, and nothing is deleted.
        val databaseFailure = runCatching {
            val db = org.koin.core.context.GlobalContext.get()
                .get<com.qirshak.app.data.local.QirshakDatabase>()
            kotlinx.coroutines.runBlocking {
                kotlinx.coroutines.withTimeout(8_000L) { db.transactionDao().getAllSnapshot() }
            }
            null
        }.getOrElse { error -> error.stackTraceToString().take(1_500) }
        if (databaseFailure != null) {
            setContent {
                com.qirshak.app.ui.screens.RecoveryScreen(
                    details = databaseFailure,
                    onStartFresh = {
                        com.qirshak.app.core.util.Recovery.startFresh(this)
                        android.os.Process.killProcess(android.os.Process.myPid())
                    },
                )
            }
            return
        }
        NotificationHelper.createChannels(this)
        mainViewModel.refreshLocale()
        goldViewModel.refreshLocale()

        // أول ما الشاشة تطلع: الشغل اللي كان بيتعمل في Application.onCreate.
        com.qirshak.app.core.util.StartupTasks.runAfterFirstFrame(this)

        // مشاركة من تطبيق تاني: نص رسالة، أو صورة، أو كشف حساب PDF. الملف بيتنسخ هنا
        // مرة واحدة قبل ما الواجهة تتبني، عشان الشاشة تلاقيه حتى لو النشاط اتعاد بناؤه.
        val sharedIntake = ShareIntake.read(this, intent)
        val initialSharedSms = (sharedIntake as? SharedIntake.Text)?.text
        val initialSharedImagePaths = when (sharedIntake) {
            is SharedIntake.Image -> listOf(sharedIntake.file.absolutePath)
            is SharedIntake.Images -> sharedIntake.files.map { it.absolutePath }
            else -> emptyList()
        }
        val initialSharedPdfPath = (sharedIntake as? SharedIntake.Pdf)?.file?.absolutePath
        val initialEditTxId = intent?.getLongExtra(NotificationHelper.EXTRA_EDIT_TX_ID, -1L) ?: -1L
        val initialEditBudgetId = intent?.getLongExtra(NotificationHelper.EXTRA_EDIT_BUDGET_ID, -1L) ?: -1L
        val initialOpenRoute = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_ROUTE)

        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            val isUnlocked by mainViewModel.isAppUnlocked.collectAsStateWithLifecycle()

            // الـcontroller بيتعمل هنا، بره فرع القفل والبايومترك وبره فرع الشاشات الترحيبية،
            // فالشاشة اللي المستخدم واقف عليها بتفضل زي ما هي لو قفل البصمة اشتغل أو
            // النشاط اتعاد بناؤه (رجوع من منتقي الملفات مثلًا). قبل كده كان بيتعمل جوّه
            // QirshakAppShell، فأي مرة الفرع ده يتشال ويرجع، كان بيرجع للرئيسية.
            val appNavController = rememberNavController()
            // الوجهة اللي جاية من intent بتتنفذ مرة واحدة بس، وأول فتحة للنشاط بس:
            // لو النشاط اتعاد بناؤه بنفس الـintent، منسحبهاش من الشاشة اللي هو واقف عليها.
            val handleInitialIntent = savedInstanceState == null
            val initialIntentDone = remember { mutableStateOf(false) }

            LaunchedEffect(prefs.flagSecureEnabled, prefs.biometricLockEnabled) {
                if (com.qirshak.app.core.security.AppLockPolicy.isWindowSecureRequired(
                        biometricLockEnabled = prefs.biometricLockEnabled,
                        flagSecureEnabled = prefs.flagSecureEnabled,
                    )
                ) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            QirshakTheme(themeMode = prefs.themeMode) {
                if (prefs.biometricLockEnabled && !isUnlocked) {
                    BiometricLockGate(
                        prefs = prefs,
                        onUnlockRequest = {
                            launchBiometricPrompt(
                                onSuccess = { mainViewModel.unlockApp() },
                            )
                        },
                    )
                    LaunchedEffect(Unit) {
                        launchBiometricPrompt(onSuccess = { mainViewModel.unlockApp() })
                    }
                } else {
                    val isPreferencesLoaded by mainViewModel.isPreferencesLoaded.collectAsStateWithLifecycle()
                    if (isPreferencesLoaded && !prefs.onboardingCompleted) {
                        var showOnboardingLanguage by remember { mutableStateOf(false) }
                        val backupPreview by mainViewModel.backupPreview.collectAsStateWithLifecycle()
                        val isBackupBusy by mainViewModel.isBackupBusy.collectAsStateWithLifecycle()
                        val backupError by mainViewModel.backupError.collectAsStateWithLifecycle()

                        if (!prefs.tutorialCompleted) {
                            OnboardingTutorialScreen(
                                onFinish = { mainViewModel.setTutorialCompleted(true) },
                            )
                        } else if (showOnboardingLanguage) {
                            LanguageScreen(
                                onLanguageApplied = {
                                    mainViewModel.refreshLocale()
                                    goldViewModel.refreshLocale()
                                },
                                onBack = { showOnboardingLanguage = false },
                            )
                        } else {
                            OnboardingRestoreScreen(
                                prefs = prefs,
                                backupPreview = backupPreview,
                                isBackupBusy = isBackupBusy,
                                backupError = backupError,
                                onStartFresh = { mainViewModel.setOnboardingCompleted(true) },
                                onPreviewBackup = { uri: android.net.Uri, pwd: String? -> mainViewModel.previewBackup(uri, pwd) },
                                onConfirmRestoreBackup = { mode: com.qirshak.app.data.backup.RestoreMode -> mainViewModel.confirmRestoreBackup(mode) },
                                onDismissBackupPreview = { mainViewModel.dismissBackupPreview() },
                                onDismissBackupError = { mainViewModel.clearBackupError() },
                                onOpenLanguage = { showOnboardingLanguage = true },
                            )
                        }
                    } else {
                        val updatePrompt = remember { com.qirshak.app.ui.update.UpdatePrompt() }
                        val checkUpdates = com.qirshak.app.ui.update.BindUpdatePrompt(
                            updatePrompt,
                            enabled = permissionsIntroDone,
                        )
                        QirshakAppShell(
                            navController = appNavController,
                            handleInitialIntent = handleInitialIntent,
                            initialIntentDone = initialIntentDone,
                            onCheckUpdates = checkUpdates,
                            onShowStagedUpdate = if (updatePrompt.hasStaged && permissionsIntroDone) {
                                ({ updatePrompt.notice = com.qirshak.app.ui.update.UpdateNotice.SAVED })
                            } else {
                                null
                            },
                            mainViewModel = mainViewModel,
                            goldViewModel = goldViewModel,
                            initialSharedSms = initialSharedSms,
                            initialSharedImagePaths = initialSharedImagePaths,
                            initialSharedPdfPath = initialSharedPdfPath,
                            initialEditTxId = initialEditTxId,
                            initialEditBudgetId = initialEditBudgetId,
                            initialOpenRoute = initialOpenRoute,
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundTimestamp = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        val lockEnabled = mainViewModel.preferences.value.biometricLockEnabled
        if (com.qirshak.app.core.security.AppLockPolicy.shouldLockAfterBackground(
                lastBackgroundElapsedMs = lastBackgroundTimestamp,
                nowElapsedMs = System.currentTimeMillis(),
                biometricLockEnabled = lockEnabled,
            )
        ) {
            mainViewModel.lockApp()
        }
        mainViewModel.evaluateChallenges(notify = false)
    }

    private fun launchBiometricPrompt(onSuccess: () -> Unit) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun BiometricLockGate(
    prefs: UserPreferences,
    onUnlockRequest: () -> Unit,
) {
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                QirshakLogoImage(
                    appIcon = prefs.appIcon,
                    size = 72.dp,
                    cornerRadius = 20.dp,
                    contentDescription = stringResource(R.string.app_name),
                )
                Text(
                    text = stringResource(R.string.lock_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.lock_screen_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onUnlockRequest,
                    modifier = Modifier.testTag("unlock_app_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.lock_screen_unlock_btn))
                }
            }
        }
    }
}

@Composable
private fun QirshakAppShell(
    navController: androidx.navigation.NavHostController,
    handleInitialIntent: Boolean,
    initialIntentDone: androidx.compose.runtime.MutableState<Boolean>,
    onCheckUpdates: () -> Unit,
    onShowStagedUpdate: (() -> Unit)?,
    mainViewModel: MainViewModel,
    goldViewModel: GoldViewModel,
    initialSharedSms: String?,
    initialSharedImagePaths: List<String>,
    initialSharedPdfPath: String?,
    initialEditTxId: Long,
    initialEditBudgetId: Long,
    initialOpenRoute: String?,
) {
    val appContext = LocalContext.current.applicationContext
    val onboardingPrefs = remember(appContext) {
        android.preference.PreferenceManager.getDefaultSharedPreferences(appContext)
    }
    var permissionsIntroDone by remember {
        mutableStateOf(com.qirshak.app.core.util.OnboardingGuards.permissionsIntroDone(appContext))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var fabExpanded by remember { mutableStateOf(false) }
    var prefillDraft by remember { mutableStateOf<PrefillDraft?>(null) }
    // الصورة اللي جت من «مشاركة»: بتفتح شاشة قراءة الصورة ومعاها الملف، وبتتفضّى بعد
    // ما الشاشة تقراها عشان الرجوع للشاشة تاني ميعيدش القراءة لوحده.
    var sharedImagesForImport by remember(initialSharedImagePaths) {
        mutableStateOf(initialSharedImagePaths)
    }
    var pendingEditBudgetId by remember(initialEditBudgetId) {
        mutableStateOf(initialEditBudgetId.takeIf { it > 0L })
    }

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val summary by mainViewModel.dashboardSummary.collectAsStateWithLifecycle()
    val transactions by mainViewModel.transactions.collectAsStateWithLifecycle()
    val needsReviewTxs by mainViewModel.needsReviewTransactions.collectAsStateWithLifecycle()
    val needsReviewCount by mainViewModel.needsReviewCount.collectAsStateWithLifecycle()
    val categories by mainViewModel.categories.collectAsStateWithLifecycle()
    val accounts by mainViewModel.accounts.collectAsStateWithLifecycle()
    val fxRates by mainViewModel.fxBigDecimalRates.collectAsStateWithLifecycle()
    val budgetProgress by mainViewModel.budgetProgressList.collectAsStateWithLifecycle()
    val budgets by mainViewModel.budgets.collectAsStateWithLifecycle()
    val installments by mainViewModel.installments.collectAsStateWithLifecycle()
    val rules by mainViewModel.merchantRules.collectAsStateWithLifecycle()
    val smsPatterns by mainViewModel.smsPatterns.collectAsStateWithLifecycle()
    val savingsGoals by mainViewModel.savingsGoals.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val pendingDeleteUndo by mainViewModel.pendingDeleteUndo.collectAsStateWithLifecycle()
    val ellemmaSessions by mainViewModel.ellemmaSessions.collectAsStateWithLifecycle()
    val allEllemmaPeople by mainViewModel.allEllemmaPeople.collectAsStateWithLifecycle()
    val duplicateSuspects by mainViewModel.duplicateSuspects.collectAsStateWithLifecycle()
    val creditCardBills by mainViewModel.creditCardBills.collectAsStateWithLifecycle()
    val itemPrices by mainViewModel.itemPrices.collectAsStateWithLifecycle()
    val envelopes by mainViewModel.envelopes.collectAsStateWithLifecycle()
    val envelopeEntries by mainViewModel.envelopeEntries.collectAsStateWithLifecycle()
    val applyRulePrompt by mainViewModel.applyRulePrompt.collectAsStateWithLifecycle()
    val csvPreview by mainViewModel.csvPreview.collectAsStateWithLifecycle()
    val backupPreview by mainViewModel.backupPreview.collectAsStateWithLifecycle()
    val driveBackups by mainViewModel.driveBackups.collectAsStateWithLifecycle()
    val driveRestoreOffer by mainViewModel.driveRestoreOffer.collectAsStateWithLifecycle()
    val isBackupBusy by mainViewModel.isBackupBusy.collectAsStateWithLifecycle()
    val backupError by mainViewModel.backupError.collectAsStateWithLifecycle()
    val statementImportState by mainViewModel.statementImportState.collectAsStateWithLifecycle()
    val forecast by mainViewModel.forecastState.collectAsStateWithLifecycle()
    val jameyas by mainViewModel.jameyas.collectAsStateWithLifecycle()
    val allJameyaRounds by mainViewModel.allJameyaRounds.collectAsStateWithLifecycle()
    val jameyaLoading by mainViewModel.jameyaLoading.collectAsStateWithLifecycle()
    val jameyaError by mainViewModel.jameyaError.collectAsStateWithLifecycle()
    val weeklySummary by mainViewModel.weeklySummaryState.collectAsStateWithLifecycle()
    val weeklySummaryLoading by mainViewModel.weeklySummaryLoading.collectAsStateWithLifecycle()
    val weeklySummaryError by mainViewModel.weeklySummaryError.collectAsStateWithLifecycle()
    val priceWatches by mainViewModel.priceWatches.collectAsStateWithLifecycle()
    val allPricePoints by mainViewModel.allPricePoints.collectAsStateWithLifecycle()
    val topInflatedPreview by mainViewModel.topInflatedWatchPreview.collectAsStateWithLifecycle()
    val priceWatchLoading by mainViewModel.priceWatchLoading.collectAsStateWithLifecycle()
    val priceWatchError by mainViewModel.priceWatchError.collectAsStateWithLifecycle()
    val debts by mainViewModel.debts.collectAsStateWithLifecycle()
    val allDebtPayments by mainViewModel.allDebtPayments.collectAsStateWithLifecycle()
    val debtsLoading by mainViewModel.debtsLoading.collectAsStateWithLifecycle()
    val debtsError by mainViewModel.debtsError.collectAsStateWithLifecycle()
    val dailyRule by mainViewModel.dailyRuleState.collectAsStateWithLifecycle()
    val dailyRuleLoading by mainViewModel.dailyRuleLoading.collectAsStateWithLifecycle()
    val dailyRuleError by mainViewModel.dailyRuleError.collectAsStateWithLifecycle()
    val challenges by mainViewModel.challenges.collectAsStateWithLifecycle()
    val allChallengeDays by mainViewModel.allChallengeDays.collectAsStateWithLifecycle()
    val achievements by mainViewModel.achievements.collectAsStateWithLifecycle()
    val challengesLoading by mainViewModel.challengesLoading.collectAsStateWithLifecycle()
    val challengesError by mainViewModel.challengesError.collectAsStateWithLifecycle()
    val subscriptions by mainViewModel.subscriptions.collectAsStateWithLifecycle()
    val subscriptionTotals by mainViewModel.subscriptionTotals.collectAsStateWithLifecycle()
    val subscriptionsLoading by mainViewModel.subscriptionsLoading.collectAsStateWithLifecycle()
    val subscriptionsError by mainViewModel.subscriptionsError.collectAsStateWithLifecycle()
    val burnRate by mainViewModel.burnRateState.collectAsStateWithLifecycle()
    val smallChange by mainViewModel.smallChangeState.collectAsStateWithLifecycle()
    val installmentMonth by mainViewModel.installmentMonthState.collectAsStateWithLifecycle()
    val trackedSavingsGoal by mainViewModel.trackedSavingsGoal.collectAsStateWithLifecycle()
    val goalExpenseImpact by mainViewModel.goalExpenseImpact.collectAsStateWithLifecycle()

    val goldState by goldViewModel.uiState.collectAsStateWithLifecycle()
    val goldSyncing by goldViewModel.isSyncing.collectAsStateWithLifecycle()
    val goldSyncMsg by goldViewModel.syncMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearStatusMessage()
        }
    }

    // حذف حركة: الرسالة نفسها فيها «تراجع»، فالحذف بالغلط ما يبقاش نهائي. لو المستخدم
    // سابها تعدّي، الحذف بيفضل زي ما هو ومفيش حاجة بتتعلق في الذاكرة.
    LaunchedEffect(pendingDeleteUndo?.id) {
        pendingDeleteUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = appContext.getString(R.string.vm_tx_deleted),
            actionLabel = appContext.getString(R.string.undo_action),
            withDismissAction = false,
            duration = androidx.compose.material3.SnackbarDuration.Long,
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            mainViewModel.undoDeleteTransaction()
        } else {
            mainViewModel.dismissDeleteUndo()
        }
    }

    // الوجهة اللي جاية من intent (مشاركة رسالة أو ويدجت) بتتنفذ مرة واحدة بس لكل نشاط،
    // مش كل مرة الـshell يترسم تاني، وإلا كانت هتسحب المستخدم من الشاشة اللي هو فيها.
    LaunchedEffect(initialSharedSms, initialSharedImagePaths, initialSharedPdfPath, initialEditTxId, initialOpenRoute) {
        if (!handleInitialIntent || initialIntentDone.value) return@LaunchedEffect
        val handled = when {
            initialSharedImagePaths.isNotEmpty() -> {
                navController.navigate("screenshot_import")
                true
            }
            !initialSharedPdfPath.isNullOrBlank() -> {
                // كشف حساب PDF مشارك: نفس مسار الاستيراد العادي، بقراءة النص على الجهاز.
                val file = java.io.File(initialSharedPdfPath)
                if (file.exists()) {
                    mainViewModel.parseStatementFile(android.net.Uri.fromFile(file), file.name)
                }
                navController.navigate("statement_import")
                true
            }
            !initialSharedSms.isNullOrBlank() -> {
                navController.navigate("paste_sms")
                true
            }
            initialEditTxId > 0L -> {
                navController.navigate("add_edit/$initialEditTxId")
                true
            }
            !initialOpenRoute.isNullOrBlank() -> {
                if (initialOpenRoute == "add_manual") {
                    prefillDraft = null
                    navController.navigate("add_edit/-1")
                } else {
                    navController.navigate(initialOpenRoute)
                }
                true
            }
            else -> false
        }
        if (handled) initialIntentDone.value = true
    }

    val topTabs = remember {
        listOf(
            TopTab("home", R.string.nav_home, Icons.Outlined.Home, "nav_home"),
            TopTab("expenses", R.string.nav_expenses, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_expenses"),
            TopTab("budgets", R.string.nav_budgets, Icons.Outlined.AccountBalanceWallet, "nav_budgets"),
            TopTab("installments", R.string.nav_installments, Icons.Outlined.CalendarMonth, "nav_installments"),
            TopTab("more", R.string.nav_more, Icons.Outlined.Apps, "nav_more"),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in topTabs.map { it.route } ||
        currentRoute == "monthly_report"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelChrome && !useRail) {
                    DashNavBar(
                        items = topTabs.map { tab ->
                            DashNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                                testTag = tab.testTag,
                            )
                        },
                        selectedIndex = topTabs.indexOfFirst { it.route == currentRoute },
                        onSelect = { index ->
                            fabExpanded = false
                            navController.navigate(topTabs[index].route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
            floatingActionButton = {
                // زرار عائم واضح فوق الشريط السفلي، ومش جزء منه.
                if (showTopLevelChrome && currentRoute != "installments") {
                    ExpandableSpeedDialFab(
                        expanded = fabExpanded,
                        onToggle = { fabExpanded = !fabExpanded },
                        onManual = {
                            prefillDraft = null
                            navController.navigate("add_edit/-1")
                        },
                        onVoice = { navController.navigate("voice") },
                        onCamera = { navController.navigate("receipt") },
                        onPasteSms = { navController.navigate("paste_sms") },
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelChrome && useRail) {
                    NavigationRail {
                        Spacer(modifier = Modifier.height(12.dp))
                        topTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    fabExpanded = false
                                    navController.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.sp,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = if (permissionsIntroDone) "home" else "permissions",
                    modifier = Modifier.weight(1f),
                ) {
                    composable("permissions") {
                        com.qirshak.app.ui.screens.PermissionsWelcomeScreen(
                            onDone = {
                                com.qirshak.app.core.util.OnboardingGuards.markPermissionsIntroDone(appContext)
                                permissionsIntroDone = true
                                navController.navigate("home") {
                                    popUpTo("permissions") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            // بعد تسجيل الدخول: نشوف لو فيه نسخة على درايف ونسأل قبل أي استرجاع.
                            onDriveReady = { mainViewModel.checkDriveRestoreOffer(force = true) },
                        )
                    }

                    composable("home") {
                        HomeScreen(
                            creditCardBills = creditCardBills,
                            onConfirmCreditCardBill = mainViewModel::confirmCreditCardBill,
                            onRejectCreditCardBill = mainViewModel::rejectCreditCardBill,
                            onMarkCreditCardBillPaid = mainViewModel::markCreditCardBillPaid,
                            onChangeCreditCardBillReminder = mainViewModel::setCreditCardBillReminderDays,
                            duplicateSuspects = duplicateSuspects,
                            onKeepBothDuplicates = mainViewModel::keepBothDuplicates,
                            onDeleteDuplicateCharge = mainViewModel::deleteDuplicateCharge,
                            summary = summary,
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            needsReviewCount = needsReviewCount,
                            forecast = forecast,
                            weeklySummary = weeklySummary,
                            dailyRule = dailyRule,
                            onOpenTransaction = { id ->
                                prefillDraft = null
                                navController.navigate("add_edit/$id")
                            },
                            onOpenAllExpenses = { navController.navigate("expenses") },
                            onOpenReviewInbox = { navController.navigate("review") },
                            onOpenGold = { navController.navigate("gold") },
                            onOpenSavingsGoals = { navController.navigate("savings_goals") },
                            onOpenStats = { navController.navigate("stats") },
                            onOpenRules = { navController.navigate("rules") },
                            onOpenPrivacy = { navController.navigate("privacy") },
                            onOpenNotificationAccess = { navController.navigate("notification_access") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenWeeklySummary = { navController.navigate("weekly_summary") },
                            onOpenDailyRule = { navController.navigate("daily_rule") },
                            burnRate = burnRate,
                            onOpenBurnRate = { navController.navigate("burn_rate") },
                            onTogglePrivacyMask = mainViewModel::setPrivacyMaskEnabled,
                        )
                    }

                    composable("expenses") {
                        ExpensesScreen(
                            transactions = transactions,
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            onOpenTransaction = { id ->
                                prefillDraft = null
                                navController.navigate("add_edit/$id")
                            },
                            ratesToEgp = fxRates,
                        )
                    }

                    composable("budgets") {
                        BudgetsScreen(
                            budgets = budgetProgress,
                            categories = categories,
                            prefs = prefs,
                            initialEditBudgetId = pendingEditBudgetId,
                            onConsumeEditBudgetId = { pendingEditBudgetId = null },
                            onSaveBudget = mainViewModel::saveBudget,
                            onDeleteBudget = mainViewModel::deleteBudget,
                        )
                    }

                    composable("installments") {
                        InstallmentsScreen(
                            installments = installments,
                            prefs = prefs,
                            observePayments = mainViewModel::observeInstallmentPayments,
                            onAddInstallment = { title, monthly, months, day, remind ->
                                mainViewModel.addInstallment(title, monthly, months, day, remind)
                            },
                            onMarkPaid = mainViewModel::markInstallmentPaid,
                            onDeleteInstallment = mainViewModel::deleteInstallment,
                            onOpenMonthBreakdown = { navController.navigate("installment_month") },
                        )
                    }

                    composable("more") {
                        MoreScreen(
                            needsReviewCount = needsReviewCount,
                            prefs = prefs,
                            onOpenGold = { navController.navigate("gold") },
                            onOpenSavingsGoals = { navController.navigate("savings_goals") },
                            onOpenStats = { navController.navigate("stats") },
                            onOpenRules = { navController.navigate("rules") },
                            onOpenStatementImport = { navController.navigate("statement_import") },
                            onOpenReview = { navController.navigate("review") },
                            onOpenBackup = { navController.navigate("backup") },
                            onOpenPrivacy = { navController.navigate("privacy") },
                            onOpenNotificationAccess = { navController.navigate("notification_access") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenAbout = { navController.navigate("about") },
                            onOpenDriveRestore = { navController.navigate("drive_restore") },
                            onOpenJameya = { navController.navigate("jameya") },
                            onOpenEllemma = { navController.navigate("ellemma") },
                            onOpenUnitPrice = { navController.navigate("unit_price") },
                            onOpenEnvelopes = { navController.navigate("envelopes") },
                            onOpenMonthReport = { navController.navigate("month_report") },
                            onOpenWeeklySummary = { navController.navigate("weekly_summary") },
                            topInflatedPreview = topInflatedPreview,
                            onOpenPriceWatch = { navController.navigate("price_watch") },
                            onOpenDebts = { navController.navigate("debts") },
                            onOpenDailyRule = { navController.navigate("daily_rule") },
                            onOpenChallenges = { navController.navigate("challenges") },
                            onOpenSilentBill = { navController.navigate("silent_bill") },
                            onOpenSmallChange = { navController.navigate("small_change") },
                            onOpenBeforeBuy = { navController.navigate("before_buy") },
                            onOpenExchangeRates = { navController.navigate("exchange_rates") },
                        )
                    }

                    composable(
                        route = "add_edit/{txId}",
                        arguments = listOf(navArgument("txId") { type = NavType.LongType }),
                    ) { backStackEntry ->
                        val txId = backStackEntry.arguments?.getLong("txId") ?: -1L
                        var loadedTx by remember(txId) { mutableStateOf<TransactionEntity?>(null) }
                        var loadedItems by remember(txId) {
                            mutableStateOf<List<TransactionItemEntity>>(emptyList())
                        }
                        LaunchedEffect(txId) {
                            loadedTx = if (txId > 0L) mainViewModel.getTransactionById(txId) else null
                            loadedItems = if (txId > 0L) mainViewModel.getTransactionItems(txId) else emptyList()
                        }
                        val draft = prefillDraft
                        AddEditTransactionScreen(
                            existingTx = loadedTx,
                            initialAmountMajor = draft?.amountMajor.orEmpty(),
                            initialMerchant = draft?.merchant.orEmpty(),
                            initialType = draft?.type ?: TransactionType.EXPENSE,
                            initialCategoryId = draft?.categoryId ?: 1L,
                            initialTimestamp = draft?.timestamp ?: System.currentTimeMillis(),
                            initialSource = draft?.source ?: TransactionSource.MANUAL,
                            initialRawText = draft?.rawText,
                            initialReceiptPath = draft?.receiptPath,
                            initialAccountId = draft?.accountId,
                            initialNote = draft?.note.orEmpty(),
                            initialCurrency = draft?.currency,
                            existingItems = loadedItems.map { item ->
                                TransactionItemInput(
                                    name = item.name,
                                    quantity = item.quantity,
                                    lineTotalMinor = item.lineTotalMinor,
                                    unitHint = item.unitHint,
                                )
                            },
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            onSuggestCategory = mainViewModel::suggestCategory,
                            onTeachRule = mainViewModel::teachMerchantRule,
                            onSave = mainViewModel::saveTransaction,
                            onDelete = mainViewModel::deleteTransaction,
                            onDuplicate = { tx ->
                                // نفس بيانات الحركة، بتاريخ النهارده، وبدون معرّف: حركة جديدة مش تعديل.
                                // العملة بتتنقل زي ما هي، والمبلغ بيتقري بعدد خانات عملتها.
                                prefillDraft = PrefillDraft(
                                    amountMajor = java.math.BigDecimal.valueOf(tx.amount)
                                        .movePointLeft(
                                            com.qirshak.app.domain.currency.CurrencyCatalog
                                                .decimalsFor(tx.currency),
                                        )
                                        .stripTrailingZeros()
                                        .toPlainString(),
                                    merchant = tx.merchant,
                                    type = tx.type,
                                    categoryId = tx.categoryId,
                                    timestamp = System.currentTimeMillis(),
                                    source = TransactionSource.MANUAL,
                                    receiptPath = null,
                                    accountId = tx.accountId,
                                    note = tx.note,
                                    currency = tx.currency,
                                )
                                navController.navigate("add_edit/-1") {
                                    // شاشة الحركة الأصلية تتقفل، عشان الرجوع يرجع للقايمة مش للتعديل.
                                    popUpTo("add_edit/{txId}") { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("paste_sms") {
                        SmsPasteScreen(
                            initialSmsText = initialSharedSms.orEmpty(),
                            autoParse = !initialSharedSms.isNullOrBlank(),
                            prefs = prefs,
                            onOpenNotificationAccess = { navController.navigate("notification_access") },
                            onOpenScreenshotImport = { navController.navigate("screenshot_import") },
                            onParseAndSave = mainViewModel::parseAndSaveSms,
                            onOpenTransaction = { id ->
                                prefillDraft = null
                                navController.navigate("add_edit/$id")
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("screenshot_import") {
                        ScreenshotImportScreen(
                            onSaveBlocks = mainViewModel::importScreenshotBlocks,
                            onBack = { navController.popBackStack() },
                            initialImagePaths = sharedImagesForImport,
                            onInitialImagesConsumed = { sharedImagesForImport = emptyList() },
                        )
                    }

                    composable("notification_access") {
                        NotificationAccessScreen(
                            prefs = prefs,
                            onAcceptDisclosure = mainViewModel::setNotificationDisclosureAccepted,
                            onTogglePackage = mainViewModel::toggleNotificationPackage,
                            onToggleAllDefaults = mainViewModel::enableAllDefaultNotificationPackages,
                            onAddCustomPackage = mainViewModel::addCustomNotificationPackage,
                            onRemoveCustomPackage = mainViewModel::removeCustomNotificationPackage,
                            onOpenPasteFallback = { navController.navigate("paste_sms") },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("review") {
                        ReviewInboxScreen(
                            transactions = needsReviewTxs,
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            onApprove = { mainViewModel.approveReviewedTransaction(it) },
                            onEdit = { id ->
                                prefillDraft = null
                                navController.navigate("add_edit/$id")
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("voice") {
                        VoiceExpenseScreen(
                            prefs = prefs,
                            categories = categories,
                            onParseTranscript = mainViewModel::parseVoiceTranscript,
                            onProceedToConfirm = { result ->
                                prefillDraft = PrefillDraft(
                                    amountMajor = result.amountMinor?.let {
                                        String.format(java.util.Locale.US, "%.2f", it / 100.0).removeSuffix(".00")
                                    }.orEmpty(),
                                    merchant = result.merchantOrDescription,
                                    type = result.type,
                                    categoryId = result.suggestedCategoryId,
                                    timestamp = result.timestampMillis,
                                    source = TransactionSource.VOICE,
                                    rawText = result.rawTranscript,
                                )
                                navController.navigate("add_edit/-1")
                            },
                            onOpenManualEntry = {
                                prefillDraft = null
                                navController.navigate("add_edit/-1") {
                                    popUpTo("voice") { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("receipt") {
                        ReceiptOcrScreen(
                            prefs = prefs,
                            categories = categories,
                            onParseOcrText = mainViewModel::parseReceiptText,
                            onProceedToConfirm = { result, path ->
                                prefillDraft = PrefillDraft(
                                    amountMajor = result.amountMinor?.let {
                                        String.format(java.util.Locale.US, "%.2f", it / 100.0).removeSuffix(".00")
                                    }.orEmpty(),
                                    merchant = result.merchant,
                                    type = TransactionType.EXPENSE,
                                    categoryId = result.suggestedCategoryId,
                                    timestamp = result.dateMillis ?: System.currentTimeMillis(),
                                    source = TransactionSource.RECEIPT,
                                    rawText = result.rawText.take(500),
                                    receiptPath = path,
                                )
                                navController.navigate("add_edit/-1")
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("rules") {
                        RulesScreen(
                            rules = rules,
                            categories = categories,
                            prefs = prefs,
                            onSaveRule = mainViewModel::saveRule,
                            onUpdateRule = mainViewModel::updateRule,
                            onDeleteRule = mainViewModel::deleteRule,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("statement_import") {
                        StatementImportScreen(
                            state = statementImportState,
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            onParseText = mainViewModel::parseStatementText,
                            onParseFile = mainViewModel::parseStatementFile,
                            onToggleRow = mainViewModel::toggleStatementRowSelection,
                            onSelectAll = mainViewModel::selectAllStatementRows,
                            onSelectNewOnly = mainViewModel::selectNewStatementRowsOnly,
                            onUpdateCategory = mainViewModel::updateStatementRowCategory,
                            onSaveSelected = mainViewModel::saveSelectedStatementTransactions,
                            onClear = mainViewModel::clearStatementImport,
                            onBack = {
                                mainViewModel.clearStatementImport()
                                navController.popBackStack()
                            },
                        )
                    }

                    composable("gold") {
                        GoldScreen(
                            state = goldState,
                            isSyncing = goldSyncing,
                            syncMessage = goldSyncMsg,
                            onRefresh = goldViewModel::refreshPrices,
                            onUpdatePremium = goldViewModel::updatePremiumPercent,
                            onSetManual24 = goldViewModel::setManualGold24,
                            onAddHolding = goldViewModel::addHolding,
                            onDeleteHolding = goldViewModel::deleteHolding,
                            onBack = {
                                goldViewModel.clearSyncMessage()
                                navController.popBackStack()
                            },
                        )
                    }

                    composable("savings_goals") {
                        SavingsGoalsScreen(
                            goals = savingsGoals,
                            prefs = prefs,
                            onAddGoal = mainViewModel::saveSavingsGoal,
                            onContribute = mainViewModel::contributeToSavingsGoal,
                            onSetPrimary = mainViewModel::setPrimarySavingsGoal,
                            onDeleteGoal = mainViewModel::deleteSavingsGoal,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("stats") {
                        StatsScreen(
                            transactions = transactions,
                            categories = categories,
                            accounts = accounts,
                            prefs = prefs,
                            onBack = { navController.popBackStack() },
                            forecast = forecast,
                            weeklySummary = weeklySummary,
                            dailyRule = dailyRule,
                            burnRate = burnRate,
                            onOpenBurnRate = { navController.navigate("burn_rate") },
                            onOpenWeekly = { navController.navigate("weekly_summary") },
                            onOpenDailyRule = { navController.navigate("daily_rule") },
                        )
                    }

                    composable("privacy") {
                        PrivacyScreen(
                            prefs = prefs,
                            onToggleBiometric = mainViewModel::setBiometricLockEnabled,
                            onToggleFlagSecure = mainViewModel::setFlagSecureEnabled,
                            onDeleteAllData = mainViewModel::deleteAllData,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("backup") {
                        BackupCsvScreen(
                            prefs = prefs,
                            csvPreview = csvPreview,
                            backupPreview = backupPreview,
                            isBackupBusy = isBackupBusy,
                            backupError = backupError,
                            onDismissBackupError = mainViewModel::clearBackupError,
                            onExportCsvAll = { uri -> mainViewModel.exportCsv(uri) },
                            onExportCsvMonth = { uri, start, end -> mainViewModel.exportCsv(uri, start, end) },
                            onExportExcelAll = { uri -> mainViewModel.exportExcel(uri) },
                            onExportExcelMonth = { uri, start, end -> mainViewModel.exportExcel(uri, start, end) },
                            onExportPdfMonth = { uri, start, end -> mainViewModel.exportPdfReport(uri, start, end) },
                            onPreviewCsvImport = mainViewModel::previewCsvImport,
                            onConfirmCsvImport = mainViewModel::confirmCsvImport,
                            onDismissCsvPreview = mainViewModel::clearCsvPreview,
                            onExportBackup = mainViewModel::exportBackup,
                            onPreviewBackup = mainViewModel::previewBackup,
                            onConfirmRestoreBackup = mainViewModel::confirmRestoreBackup,
                            onDismissBackupPreview = mainViewModel::dismissBackupPreview,
                            onSetAutoBackup = mainViewModel::setAutoBackup,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            onCheckUpdates = onCheckUpdates,
                            onShowStagedUpdate = onShowStagedUpdate,
                            prefs = prefs,
                            accounts = accounts,
                            accountNetMinor = remember(transactions, fxRates) {
                                LedgerTotalsCalculator.netByAccount(transactions, fxRates)
                            },
                            smsPatterns = smsPatterns,
                            onSetThemeMode = mainViewModel::setThemeMode,
                            onSetAppIcon = mainViewModel::setAppIcon,
                            onToggleArabicDigits = mainViewModel::setUseArabicDigits,
                            onSetSecondaryCurrency = mainViewModel::setSecondaryCurrency,
                            onSetFiscalStartDay = mainViewModel::setFiscalMonthStartDay,
                            onToggleKeepReceipts = mainViewModel::setKeepReceiptImages,
                            onToggleDailySummary = mainViewModel::setDailySummaryEnabled,
                            onSetWeekStartDay = mainViewModel::setWeekStartDay,
                            onToggleWeeklySummaryNotif = mainViewModel::setWeeklySummaryNotifEnabled,
                            onOpenNotificationAccess = { navController.navigate("notification_access") },
                            onOpenPermissions = { navController.navigate("permissions_review") },
                            onOpenLanguage = { navController.navigate("language_settings") },
                            onUpdateSmsSenders = mainViewModel::setSmsSenders,
                            onAddAccount = mainViewModel::addAccount,
                            onToggleSmsPattern = mainViewModel::toggleSmsPattern,
                            onSaveOptionalTesseractPath = mainViewModel::setTesseractDataPath,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("permissions_review") {
                        com.qirshak.app.ui.screens.PermissionsWelcomeScreen(
                            onDone = { navController.popBackStack() },
                        )
                    }

                    composable("language_settings") {
                        LanguageScreen(
                            onBack = { navController.popBackStack() },
                            onLanguageApplied = {
                                mainViewModel.refreshLocale()
                                goldViewModel.refreshLocale()
                            },
                        )
                    }

                    composable("drive_restore") {
                        DriveRestoreScreen(
                            state = driveBackups,
                            onRefresh = mainViewModel::loadDriveBackups,
                            // بعد ما الملف يتحضّر، بنروح لشاشة النسخ الاحتياطي: هناك الملخص
                            // والتأكيد قبل ما أي حاجة تتكتب.
                            onPick = { fileId ->
                                mainViewModel.prepareDriveBackupRestore(fileId) {
                                    navController.navigate("backup") {
                                        popUpTo("drive_restore") { inclusive = true }
                                    }
                                }
                            },
                            onBackupNow = { mainViewModel.backupToDriveNow() },
                            onPickWithPassword = { fileId, password ->
                                mainViewModel.prepareDriveBackupRestore(fileId, password) {
                                    navController.navigate("backup") {
                                        popUpTo("drive_restore") { inclusive = true }
                                    }
                                }
                            },
                            onPasswordDismissed = { mainViewModel.clearDrivePasswordPrompt() },
                            onSetDrivePassword = { password ->
                                mainViewModel.setDriveBackupPassword(password)
                            },
                            onDismissError = mainViewModel::clearDriveBackupsError,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("about") {
                        AboutScreen(
                            prefs = prefs,
                            onOpenPrivacy = { navController.navigate("privacy") },
                            onOpenNotificationAccess = { navController.navigate("notification_access") },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("month_report") {
                        MonthlyReportScreen(
                            transactions = transactions,
                            categories = categories,
                            budgets = budgets,
                            prefs = prefs,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("envelopes") {
                        EnvelopeScreen(
                            envelopes = envelopes,
                            entries = envelopeEntries,
                            prefs = prefs,
                            onCreate = mainViewModel::createEnvelope,
                            onAddEntry = mainViewModel::addEnvelopeEntry,
                            onDelete = mainViewModel::deleteEnvelope,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("unit_price") {
                        UnitPriceScreen(
                            itemPrices = itemPrices,
                            prefs = prefs,
                            onAdd = mainViewModel::addItemPrice,
                            onDelete = mainViewModel::deleteItemPrice,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("ellemma") {
                        EllemmaScreen(
                            sessions = ellemmaSessions,
                            allPeople = allEllemmaPeople,
                            prefs = prefs,
                            onSave = mainViewModel::saveEllemma,
                            onDelete = mainViewModel::deleteEllemma,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("jameya") {
                        JameyaListScreen(
                            jameyas = jameyas,
                            allRounds = allJameyaRounds,
                            prefs = prefs,
                            isLoading = jameyaLoading,
                            errorMessage = jameyaError,
                            onRetrySync = mainViewModel::syncJameyaWithTransactions,
                            onCreateJameya = mainViewModel::createJameya,
                            onOpenDetail = { jId -> navController.navigate("jameya_detail/$jId") },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = "jameya_detail/{jameyaId}",
                        arguments = listOf(navArgument("jameyaId") { type = NavType.LongType }),
                    ) { backStackEntry ->
                        val jId = backStackEntry.arguments?.getLong("jameyaId") ?: -1L
                        val jameya = jameyas.firstOrNull { it.id == jId }
                        JameyaDetailScreen(
                            jameyaId = jId,
                            jameya = jameya,
                            membersFlow = mainViewModel.observeJameyaMembers(jId),
                            roundsFlow = mainViewModel.observeJameyaRounds(jId),
                            prefs = prefs,
                            isLoading = jameyaLoading,
                            errorMessage = jameyaError,
                            onSync = mainViewModel::syncJameyaWithTransactions,
                            onClearError = mainViewModel::clearJameyaError,
                            onPayRound = mainViewModel::payJameyaRound,
                            onReceivePayout = mainViewModel::receiveJameyaPayout,
                            onUpdateMembers = mainViewModel::updateJameyaMembers,
                            onToggleClosed = mainViewModel::toggleJameyaClosed,
                            onDeleteJameya = mainViewModel::deleteJameya,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("weekly_summary") {
                        WeeklySummaryScreen(
                            transactions = transactions,
                            categories = categories,
                            prefs = prefs,
                            isLoading = weeklySummaryLoading,
                            errorMessage = weeklySummaryError,
                            onRetry = mainViewModel::retryWeeklySummary,
                            onAddExpense = {
                                prefillDraft = null
                                navController.navigate("add_edit/-1")
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("price_watch") {
                        PriceWatchListScreen(
                            watches = priceWatches,
                            allPoints = allPricePoints,
                            categories = categories,
                            prefs = prefs,
                            isLoading = priceWatchLoading,
                            errorMessage = priceWatchError,
                            onRetry = mainViewModel::clearPriceWatchError,
                            onCreateWatch = mainViewModel::createPriceWatch,
                            onOpenDetail = { wId -> navController.navigate("price_watch_detail/$wId") },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = "price_watch_detail/{watchId}",
                        arguments = listOf(navArgument("watchId") { type = NavType.LongType }),
                    ) { backStackEntry ->
                        val wId = backStackEntry.arguments?.getLong("watchId") ?: -1L
                        val watch = priceWatches.firstOrNull { it.id == wId }
                        PriceWatchDetailScreen(
                            watchId = wId,
                            watch = watch,
                            pointsFlow = mainViewModel.observePricePoints(wId),
                            prefs = prefs,
                            isLoading = priceWatchLoading,
                            errorMessage = priceWatchError,
                            onClearError = mainViewModel::clearPriceWatchError,
                            onAddManualPoint = mainViewModel::addManualPricePoint,
                            onDeletePoint = mainViewModel::deletePricePoint,
                            onDeleteWatch = mainViewModel::deletePriceWatch,
                            onPreviewBackfill = mainViewModel::previewHistoricalPriceMatches,
                            onApplyBackfill = mainViewModel::applyHistoricalPriceMatches,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("debts") {
                        DebtsScreen(
                            debts = debts,
                            allPayments = allDebtPayments,
                            prefs = prefs,
                            isLoading = debtsLoading,
                            errorMessage = debtsError,
                            onRetry = mainViewModel::clearDebtsError,
                            onCreateDebt = mainViewModel::createDebt,
                            onRecordPayment = mainViewModel::recordDebtPayment,
                            onDeletePayment = mainViewModel::deleteDebtPayment,
                            onToggleSettled = mainViewModel::toggleDebtSettled,
                            onDeleteDebt = mainViewModel::deleteDebt,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("daily_rule") {
                        DailyRuleScreen(
                            result = dailyRule,
                            prefs = prefs,
                            isLoading = dailyRuleLoading,
                            errorMessage = dailyRuleError,
                            onRetry = mainViewModel::retryDailyRule,
                            onOpenBudgets = { navController.navigate("budgets") },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("challenges") {
                        ChallengesScreen(
                            challenges = challenges,
                            allDays = allChallengeDays,
                            achievements = achievements,
                            categories = categories,
                            prefs = prefs,
                            isLoading = challengesLoading,
                            errorMessage = challengesError,
                            onRetry = mainViewModel::retryChallenges,
                            onCreateChallenge = mainViewModel::createChallenge,
                            onDeleteChallenge = mainViewModel::deleteChallenge,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("silent_bill") {
                        SilentBillScreen(
                            subscriptions = subscriptions,
                            totals = subscriptionTotals,
                            prefs = prefs,
                            isLoading = subscriptionsLoading,
                            errorMessage = subscriptionsError,
                            onScan = { mainViewModel.scanSubscriptions() },
                            onConfirm = { mainViewModel.confirmSubscription(it) },
                            onDismiss = { mainViewModel.dismissSubscription(it) },
                            onDelete = { mainViewModel.deleteSubscription(it) },
                            onRetry = { mainViewModel.retrySubscriptions() },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("burn_rate") {
                        BurnRateDetailScreen(
                            burnRate = burnRate,
                            prefs = prefs,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("small_change") {
                        SmallChangeScreen(
                            result = smallChange,
                            prefs = prefs,
                            onThresholdChange = mainViewModel::setSmallChangeThreshold,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("installment_month") {
                        InstallmentMonthScreen(
                            result = installmentMonth,
                            prefs = prefs,
                            onMarkPaid = mainViewModel::markInstallmentPaidById,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("before_buy") {
                        BeforeBuyScreen(
                            monthlyBudgetLimitMinor = dailyRule.fiscalBudgetLimitMinor ?: 0L,
                            spentThisMonthMinor = dailyRule.monthSpentMinor,
                            monthlyIncomeMinor = summary.monthIncomeEgpMinor,
                            dailyAllowanceMinor = dailyRule.dailyAllowanceMinor,
                            remainingDaysInMonth = dailyRule.daysRemaining,
                            trackedGoal = trackedSavingsGoal,
                            prefs = prefs,
                            onLogAsExpense = { majorStr, merchantName ->
                                prefillDraft = PrefillDraft(
                                    amountMajor = majorStr,
                                    merchant = merchantName,
                                    type = TransactionType.EXPENSE,
                                    source = TransactionSource.MANUAL,
                                )
                                navController.navigate("add_edit/-1")
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("exchange_rates") {
                        val rates by mainViewModel.exchangeRates.collectAsStateWithLifecycle()
                        val isSyncing by mainViewModel.isFxSyncing.collectAsStateWithLifecycle()
                        val fxError by mainViewModel.fxErrorMessage.collectAsStateWithLifecycle()
                        ExchangeRatesScreen(
                            rates = rates,
                            isSyncing = isSyncing,
                            errorMessage = fxError,
                            prefs = prefs,
                            onRefresh = { mainViewModel.refreshExchangeRates() },
                            onDismissError = { mainViewModel.clearFxError() },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    val activeGoalImpact = goalExpenseImpact
    if (activeGoalImpact != null) {
        GoalDelayBottomSheet(
            impact = activeGoalImpact,
            prefs = prefs,
            onOpenGoals = {
                mainViewModel.dismissGoalImpactSheet()
                navController.navigate("savings_goals")
            },
            onDismiss = { mainViewModel.dismissGoalImpactSheet() },
        )
    }

    // جهاز جديد وفيه نسخة على درايف: بنسأل. مفيش استرجاع من غير ما حد يوافق.
    LaunchedEffect(Unit) { mainViewModel.checkDriveRestoreOffer() }
    val offer = driveRestoreOffer
    if (offer != null) {
        val offerDate = remember(offer.createdAtMillis) {
            runCatching {
                java.time.Instant.ofEpochMilli(offer.createdAtMillis)
                    .atZone(java.time.ZoneId.systemDefault())
                    .format(
                        java.time.format.DateTimeFormatter.ofPattern(
                            "d MMM yyyy",
                            java.util.Locale.getDefault(),
                        ),
                    )
            }.getOrDefault(offer.fileName)
        }
        var offerPassword by remember(offer.fileId) { mutableStateOf("") }
        AlertDialog(
            properties = inputSafeDialogProperties(offerPassword.isNotBlank()),
            onDismissRequest = { mainViewModel.dismissDriveRestoreOffer() },
            title = { Text(stringResource(R.string.offer_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.offer_body, offerDate))
                    if (offer.needsPassword) {
                        Text(
                            text = stringResource(R.string.dr2_password_body),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = offerPassword,
                            onValueChange = { offerPassword = it },
                            label = { Text(stringResource(R.string.label_password)) },
                            singleLine = true,
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_offer_password"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mainViewModel.dismissDriveRestoreOffer()
                        mainViewModel.prepareDriveBackupRestore(
                            offer.fileId,
                            offerPassword.takeIf { offer.needsPassword },
                        ) {
                            navController.navigate("backup")
                        }
                    },
                    modifier = Modifier.testTag("drive_offer_restore"),
                ) { Text(stringResource(R.string.offer_restore)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { mainViewModel.dismissDriveRestoreOffer() },
                    modifier = Modifier.testTag("drive_offer_skip"),
                ) { Text(stringResource(R.string.offer_skip)) }
            },
        )
    }

    val prompt = applyRulePrompt
    if (prompt != null) {
        AlertDialog(
            onDismissRequest = { mainViewModel.dismissApplyRulePrompt() },
            title = { Text(stringResource(R.string.apply_rule_dialog_title)) },
            text = {
                Text(stringResource(R.string.apply_rule_dialog_body, prompt.categoryName, prompt.merchant))
            },
            confirmButton = {
                TextButton(
                    onClick = { mainViewModel.confirmApplyRuleToAll(applyToAll = true) },
                    modifier = Modifier.testTag("confirm_apply_rule_all"),
                ) { Text(stringResource(R.string.apply_rule_dialog_yes)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { mainViewModel.confirmApplyRuleToAll(applyToAll = false) },
                ) { Text(stringResource(R.string.apply_rule_dialog_once)) }
            },
        )
    }
}
