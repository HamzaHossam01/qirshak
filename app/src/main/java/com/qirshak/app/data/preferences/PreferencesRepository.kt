package com.qirshak.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.notification.NotificationWhitelistFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qirshak_prefs")

enum class ThemeMode(val labelAr: String) {
    SYSTEM("حسب النظام"),
    LIGHT("فاتح"),
    DARK("غامق"),
    PURE_WHITE("أبيض ناصع"),
    ;

    companion object {
        fun fromStored(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppIconChoice(
    val aliasClassName: String,
    val labelAr: String,
    val subtitleAr: String,
) {
    WALLET_C2("com.qirshak.app.LauncherC2", "المحفظة", "الأيقونة الافتراضية"),
    COINS_C1("com.qirshak.app.LauncherC1", "العملة", "أيقونة العملات المتدرجة"),
    ;

    companion object {
        fun fromStored(raw: String?): AppIconChoice =
            entries.firstOrNull { it.name == raw } ?: WALLET_C2
    }
}

data class GoldHistoryPoint(
    val timestamp: Long,
    val price24Egp: Double,
)

data class UserPreferences(
    /** باك أب اختياري على جوجل درايف — التطبيق شغال عادي لو مفيش حساب. */
    val driveBackupEnabled: Boolean = false,
    val driveBackupEmail: String = "",
    val driveBackupFolderId: String = "",
    val driveBackupLastAtMillis: Long = 0L,
    /**
     * كلمة سر اختيارية للنسخة، في صورة مشفّرة بمفتاح الجهاز (مش الكلمة نفسها).
     * فاضية = مفيش كلمة، والنسخة بتتقفل بمفتاح التطبيق وترجع لوحدها على موبايل جديد.
     */
    val driveBackupSecret: String = "",
    /** مزامنة تلقائية مع مجلد التطبيق المخفي على درايف. اختيارية بالكامل. */
    val driveSyncEnabled: Boolean = false,
    val driveSyncFileId: String = "",
    val driveSyncLocalChangedAtMillis: Long = 0L,
    val driveSyncLastAtMillis: Long = 0L,
    val driveSyncLastError: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appIcon: AppIconChoice = AppIconChoice.WALLET_C2,
    val useArabicDigits: Boolean = true,
    val secondaryCurrencyEnabled: Boolean = false,
    val secondaryCurrency: String = "USD",
    val usdToEgpRate: Double = 50.0,
    val sarToEgpRate: Double = 13.33,
    val aedToEgpRate: Double = 13.61,
    val eurToEgpRate: Double = 54.0,
    val ratesUpdatedAt: Long = 0L,
    val fiscalMonthStartDay: Int = 1,
    val goldPremiumPercent: Double = 0.0,
    val manualGold24PriceEgp: Double? = null,
    val keepReceiptImages: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    /** اتسأل مرة واحدة على نسخة درايف، فمش بنسأله تاني كل مرة يفتح التطبيق. */
    val driveRestoreOfferAnswered: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val isPrivacyMaskEnabled: Boolean = false,
    val dailySummaryEnabled: Boolean = false,
    val autoBackupEnabled: Boolean = false,
    val autoBackupTreeUri: String? = null,
    val smsSenders: List<String> = DEFAULT_SENDERS,
    val whitelistedNotificationPackages: Set<String> = BankAppWhitelist.defaultPackageSet(),
    val customNotificationPackages: Set<String> = emptySet(),
    val notificationDisclosureAccepted: Boolean = false,
    val goldHistory: List<GoldHistoryPoint> = emptyList(),
    val tesseractDataPath: String? = null,
    val budgetAlertLevelsSent: Map<String, Int> = emptyMap(),
    val snoozedInstallmentsUntil: Map<Long, Long> = emptyMap(),
    val weekStartDay: Int = 5, // java.time.DayOfWeek.FRIDAY.value
    val weeklySummaryNotifEnabled: Boolean = false,
    val smallChangeThresholdMinor: Long = 2500L,
    val lastAutoBackupAt: Long = 0L,
    val lastAutoBackupError: String? = null,
    val lastAutoBackupErrorAt: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val verifiedBanksMerged: Boolean = false,
) {
    fun ratesMap(): Map<String, Double> = mapOf(
        "EGP" to 1.0,
        "USD" to usdToEgpRate,
        "SAR" to sarToEgpRate,
        "AED" to aedToEgpRate,
        "EUR" to eurToEgpRate,
    )

    companion object {
        val DEFAULT_SENDERS = listOf(
            "CIB", "NBE", "BanqueMisr", "BM", "QNB", "AlexBank", "HSBC",
            "InstaPay", "VodafoneCash", "VF-Cash", "EtisalatCash", "OrangeCash",
            "Fawry", "ValU", "Telda", "Axis", "AAIB", "ADIB", "SAIB", "FABMisr",
        )
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_ICON = stringPreferencesKey("app_icon")
        val USE_ARABIC_DIGITS = booleanPreferencesKey("use_arabic_digits")
        val SECONDARY_CURRENCY_ENABLED = booleanPreferencesKey("secondary_currency_enabled")
        val SECONDARY_CURRENCY = stringPreferencesKey("secondary_currency")
        val USD_TO_EGP = doublePreferencesKey("usd_to_egp")
        val SAR_TO_EGP = doublePreferencesKey("sar_to_egp")
        val AED_TO_EGP = doublePreferencesKey("aed_to_egp")
        val EUR_TO_EGP = doublePreferencesKey("eur_to_egp")
        val RATES_UPDATED_AT = longPreferencesKey("rates_updated_at")
        val FISCAL_START_DAY = intPreferencesKey("fiscal_start_day")
        val GOLD_PREMIUM_PCT = doublePreferencesKey("gold_premium_pct")
        val MANUAL_GOLD_24 = doublePreferencesKey("manual_gold_24")
        val KEEP_RECEIPT_IMAGES = booleanPreferencesKey("keep_receipt_images")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val IS_PRIVACY_MASK_ENABLED = booleanPreferencesKey("is_privacy_mask_enabled")
        val DAILY_SUMMARY = booleanPreferencesKey("daily_summary")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_URI = stringPreferencesKey("auto_backup_uri")
        val DRIVE_BACKUP_ENABLED = booleanPreferencesKey("drive_backup_enabled")
        val DRIVE_BACKUP_EMAIL = stringPreferencesKey("drive_backup_email")
        val DRIVE_BACKUP_FOLDER_ID = stringPreferencesKey("drive_backup_folder_id")
        val DRIVE_BACKUP_LAST_AT = longPreferencesKey("drive_backup_last_at")
        val DRIVE_BACKUP_SECRET = stringPreferencesKey("drive_backup_secret")
        val DRIVE_RESTORE_OFFER_ANSWERED = booleanPreferencesKey("drive_restore_offer_answered")
        val DRIVE_SYNC_ENABLED = booleanPreferencesKey("drive_sync_enabled")
        val DRIVE_SYNC_FILE_ID = stringPreferencesKey("drive_sync_file_id")
        val DRIVE_SYNC_LOCAL_CHANGED_AT = longPreferencesKey("drive_sync_local_changed_at")
        val DRIVE_SYNC_LAST_AT = longPreferencesKey("drive_sync_last_at")
        val DRIVE_SYNC_LAST_ERROR = stringPreferencesKey("drive_sync_last_error")
        val SMS_SENDERS = stringPreferencesKey("sms_senders_csv")
        val WHITELISTED_PACKAGES = stringPreferencesKey("whitelisted_notification_packages_csv")
        val CUSTOM_PACKAGES = stringPreferencesKey("custom_notification_packages_csv")
        val NOTIFICATION_DISCLOSURE_ACCEPTED = booleanPreferencesKey("notification_disclosure_accepted")
        val GOLD_HISTORY = stringPreferencesKey("gold_history_csv")
        val TESSERACT_PATH = stringPreferencesKey("tesseract_path")
        val BUDGET_ALERTS_SENT = stringPreferencesKey("budget_alerts_sent_csv")
        val SNOOZED_INSTALLMENTS = stringPreferencesKey("snoozed_installments_csv")
        val WEEK_START_DAY = intPreferencesKey("week_start_day")
        val WEEKLY_SUMMARY_NOTIF = booleanPreferencesKey("weekly_summary_notif_enabled")
        val SMALL_CHANGE_THRESHOLD = longPreferencesKey("small_change_threshold")
        val LAST_AUTO_BACKUP_AT = longPreferencesKey("last_auto_backup_at")
        val LAST_AUTO_BACKUP_ERROR = stringPreferencesKey("last_auto_backup_error")
        val LAST_AUTO_BACKUP_ERROR_AT = longPreferencesKey("last_auto_backup_error_at")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val VERIFIED_BANKS_MERGED = booleanPreferencesKey("verified_banks_merged_v2")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val sendersRaw = prefs[Keys.SMS_SENDERS]
        val senders = if (sendersRaw.isNullOrBlank()) {
            UserPreferences.DEFAULT_SENDERS
        } else {
            sendersRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        val whitelistedRaw = prefs[Keys.WHITELISTED_PACKAGES]
        val whitelisted = when {
            whitelistedRaw == null -> BankAppWhitelist.defaultPackageSet()
            whitelistedRaw == NONE_SENTINEL || whitelistedRaw.isBlank() -> emptySet()
            // A system or non-financial package that was added before this rule existed is dropped
            // here, so a stored list can never feed the listener something it must not read.
            else -> NotificationWhitelistFilter.sanitize(
                whitelistedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            )
        }
        val customRaw = prefs[Keys.CUSTOM_PACKAGES]
        val customPackages = if (customRaw.isNullOrBlank()) {
            emptySet()
        } else {
            customRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        val history = parseGoldHistory(prefs[Keys.GOLD_HISTORY].orEmpty())
        val manualGold = prefs[Keys.MANUAL_GOLD_24]?.takeIf { it > 0.0 }
        UserPreferences(
            driveBackupEnabled = prefs[Keys.DRIVE_BACKUP_ENABLED] ?: false,
            driveBackupEmail = prefs[Keys.DRIVE_BACKUP_EMAIL] ?: "",
            driveBackupFolderId = prefs[Keys.DRIVE_BACKUP_FOLDER_ID] ?: "",
            driveBackupLastAtMillis = prefs[Keys.DRIVE_BACKUP_LAST_AT] ?: 0L,
            driveBackupSecret = prefs[Keys.DRIVE_BACKUP_SECRET] ?: "",
            driveSyncEnabled = prefs[Keys.DRIVE_SYNC_ENABLED] ?: false,
            driveSyncFileId = prefs[Keys.DRIVE_SYNC_FILE_ID] ?: "",
            driveSyncLocalChangedAtMillis = prefs[Keys.DRIVE_SYNC_LOCAL_CHANGED_AT] ?: 0L,
            driveSyncLastAtMillis = prefs[Keys.DRIVE_SYNC_LAST_AT] ?: 0L,
            driveSyncLastError = prefs[Keys.DRIVE_SYNC_LAST_ERROR],
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            appIcon = AppIconChoice.fromStored(prefs[Keys.APP_ICON]),
            useArabicDigits = prefs[Keys.USE_ARABIC_DIGITS] ?: true,
            secondaryCurrencyEnabled = prefs[Keys.SECONDARY_CURRENCY_ENABLED] ?: false,
            secondaryCurrency = prefs[Keys.SECONDARY_CURRENCY] ?: "USD",
            usdToEgpRate = prefs[Keys.USD_TO_EGP] ?: 50.0,
            sarToEgpRate = prefs[Keys.SAR_TO_EGP] ?: 13.33,
            aedToEgpRate = prefs[Keys.AED_TO_EGP] ?: 13.61,
            eurToEgpRate = prefs[Keys.EUR_TO_EGP] ?: 54.0,
            ratesUpdatedAt = prefs[Keys.RATES_UPDATED_AT] ?: 0L,
            fiscalMonthStartDay = (prefs[Keys.FISCAL_START_DAY] ?: 1).coerceIn(1, 31),
            goldPremiumPercent = prefs[Keys.GOLD_PREMIUM_PCT] ?: 0.0,
            manualGold24PriceEgp = manualGold,
            keepReceiptImages = prefs[Keys.KEEP_RECEIPT_IMAGES] ?: true,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            driveRestoreOfferAnswered = prefs[Keys.DRIVE_RESTORE_OFFER_ANSWERED] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE] ?: false,
            isPrivacyMaskEnabled = prefs[Keys.IS_PRIVACY_MASK_ENABLED] ?: false,
            dailySummaryEnabled = prefs[Keys.DAILY_SUMMARY] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupTreeUri = prefs[Keys.AUTO_BACKUP_URI],
            smsSenders = senders,
            whitelistedNotificationPackages = whitelisted,
            customNotificationPackages = customPackages,
            notificationDisclosureAccepted = prefs[Keys.NOTIFICATION_DISCLOSURE_ACCEPTED] ?: false,
            goldHistory = history,
            tesseractDataPath = prefs[Keys.TESSERACT_PATH],
            budgetAlertLevelsSent = parseIntMap(prefs[Keys.BUDGET_ALERTS_SENT].orEmpty()),
            snoozedInstallmentsUntil = parseLongMap(prefs[Keys.SNOOZED_INSTALLMENTS].orEmpty()),
            weekStartDay = (prefs[Keys.WEEK_START_DAY] ?: 5).coerceIn(1, 7),
            weeklySummaryNotifEnabled = prefs[Keys.WEEKLY_SUMMARY_NOTIF] ?: false,
            smallChangeThresholdMinor = prefs[Keys.SMALL_CHANGE_THRESHOLD] ?: 2500L,
            lastAutoBackupAt = prefs[Keys.LAST_AUTO_BACKUP_AT] ?: 0L,
            lastAutoBackupError = prefs[Keys.LAST_AUTO_BACKUP_ERROR],
            lastAutoBackupErrorAt = prefs[Keys.LAST_AUTO_BACKUP_ERROR_AT] ?: 0L,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false,
            verifiedBanksMerged = prefs[Keys.VERIFIED_BANKS_MERGED] ?: false,
        )
    }

    suspend fun setSmallChangeThresholdMinor(minor: Long) {
        context.dataStore.edit { it[Keys.SMALL_CHANGE_THRESHOLD] = minor.coerceAtLeast(100L) }
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAppIcon(choice: AppIconChoice) {
        context.dataStore.edit { it[Keys.APP_ICON] = choice.name }
    }

    suspend fun setUseArabicDigits(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_ARABIC_DIGITS] = enabled }
    }

    suspend fun setSecondaryCurrency(enabled: Boolean, currencyCode: String) {
        context.dataStore.edit {
            it[Keys.SECONDARY_CURRENCY_ENABLED] = enabled
            it[Keys.SECONDARY_CURRENCY] = currencyCode
        }
    }

    suspend fun updateExchangeRates(usd: Double, sar: Double, aed: Double, eur: Double, timestamp: Long) {
        context.dataStore.edit {
            it[Keys.USD_TO_EGP] = usd
            it[Keys.SAR_TO_EGP] = sar
            it[Keys.AED_TO_EGP] = aed
            it[Keys.EUR_TO_EGP] = eur
            it[Keys.RATES_UPDATED_AT] = timestamp
        }
    }

    suspend fun setFiscalMonthStartDay(day: Int) {
        context.dataStore.edit { it[Keys.FISCAL_START_DAY] = day.coerceIn(1, 31) }
    }

    suspend fun setGoldPremiumPercent(percent: Double) {
        context.dataStore.edit { it[Keys.GOLD_PREMIUM_PCT] = percent.coerceIn(0.0, 50.0) }
    }

    suspend fun setManualGold24Price(priceEgp: Double?) {
        context.dataStore.edit {
            if (priceEgp == null || priceEgp <= 0.0) {
                it.remove(Keys.MANUAL_GOLD_24)
            } else {
                it[Keys.MANUAL_GOLD_24] = priceEgp
            }
        }
    }

    suspend fun appendGoldHistoryPoint(point: GoldHistoryPoint) {
        context.dataStore.edit { prefs ->
            val current = parseGoldHistory(prefs[Keys.GOLD_HISTORY].orEmpty()).toMutableList()
            current.add(point)
            val trimmed = current.takeLast(30)
            prefs[Keys.GOLD_HISTORY] = trimmed.joinToString(";") { "${it.timestamp}:${it.price24Egp}" }
        }
    }

    suspend fun setKeepReceiptImages(keep: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_RECEIPT_IMAGES] = keep }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setDriveRestoreOfferAnswered(answered: Boolean = true) {
        context.dataStore.edit { it[Keys.DRIVE_RESTORE_OFFER_ANSWERED] = answered }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setPrivacyMaskEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_PRIVACY_MASK_ENABLED] = enabled }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_SUMMARY] = enabled }
    }

    suspend fun setWeekStartDay(dayOfWeekValue: Int) {
        context.dataStore.edit { it[Keys.WEEK_START_DAY] = dayOfWeekValue.coerceIn(1, 7) }
    }

    suspend fun setWeeklySummaryNotifEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEEKLY_SUMMARY_NOTIF] = enabled }
    }

    suspend fun setAutoBackup(enabled: Boolean, treeUri: String?) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_ENABLED] = enabled
            if (treeUri != null) {
                it[Keys.AUTO_BACKUP_URI] = treeUri
                it.remove(Keys.LAST_AUTO_BACKUP_ERROR)
            }
        }
    }

    suspend fun recordAutoBackupSuccess(timestampMillis: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            it[Keys.LAST_AUTO_BACKUP_AT] = timestampMillis
            it.remove(Keys.LAST_AUTO_BACKUP_ERROR)
            it.remove(Keys.LAST_AUTO_BACKUP_ERROR_AT)
        }
    }

    suspend fun recordAutoBackupError(
        errorMessage: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        context.dataStore.edit {
            it[Keys.LAST_AUTO_BACKUP_ERROR] = errorMessage
            it[Keys.LAST_AUTO_BACKUP_ERROR_AT] = timestampMillis
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    /**
     * One-time merge of the verified bank package names into an existing whitelist.
     * The older defaults carried package names that did not match the real apps, so a
     * person who had them switched on was reading nothing. This only adds packages.
     */
    suspend fun mergeVerifiedBankDefaults() {
        val snapshot = getSnapshot()
        if (snapshot.verifiedBanksMerged) return
        val merged = NotificationWhitelistFilter.sanitize(
            snapshot.whitelistedNotificationPackages + BankAppWhitelist.defaultPackageSet(),
        )
        context.dataStore.edit {
            it[Keys.WHITELISTED_PACKAGES] = merged.joinToString(",")
            it[Keys.VERIFIED_BANKS_MERGED] = true
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.TUTORIAL_COMPLETED] = completed }
    }

    suspend fun setSmsSenders(senders: List<String>) {
        context.dataStore.edit { it[Keys.SMS_SENDERS] = senders.joinToString(",") }
    }

    suspend fun setNotificationDisclosureAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_DISCLOSURE_ACCEPTED] = accepted }
    }

    suspend fun setWhitelistedNotificationPackages(packages: Set<String>) {
        val clean = NotificationWhitelistFilter.sanitize(packages)
        context.dataStore.edit {
            it[Keys.WHITELISTED_PACKAGES] = if (clean.isEmpty()) NONE_SENTINEL else clean.joinToString(",")
        }
    }

    suspend fun toggleWhitelistedNotificationPackage(packageName: String, enabled: Boolean) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        // The operating system and non-financial apps are never a source of bank transactions.
        if (enabled && NotificationWhitelistFilter.isBlockedPackage(clean)) return
        val current = getSnapshot().whitelistedNotificationPackages.toMutableSet()
        if (enabled) current.add(clean) else current.remove(clean)
        setWhitelistedNotificationPackages(current)
    }

    /** Returns false when the package is one the app must never read. */
    suspend fun addCustomNotificationPackage(packageName: String): Boolean {
        val clean = packageName.trim()
        if (clean.isEmpty()) return false
        if (NotificationWhitelistFilter.isBlockedPackage(clean)) return false
        val snapshot = getSnapshot()
        val updatedCustom = (snapshot.customNotificationPackages + clean).filter {
            BankAppWhitelist.findByPackage(it) == null
        }.toSet()
        val updatedWhitelisted = snapshot.whitelistedNotificationPackages + clean
        context.dataStore.edit {
            it[Keys.CUSTOM_PACKAGES] = updatedCustom.joinToString(",")
            it[Keys.WHITELISTED_PACKAGES] = if (updatedWhitelisted.isEmpty()) NONE_SENTINEL else updatedWhitelisted.joinToString(",")
        }
        return true
    }

    suspend fun removeCustomNotificationPackage(packageName: String) {
        val clean = packageName.trim()
        val snapshot = getSnapshot()
        val updatedCustom = snapshot.customNotificationPackages - clean
        val updatedWhitelisted = snapshot.whitelistedNotificationPackages - clean
        context.dataStore.edit {
            it[Keys.CUSTOM_PACKAGES] = updatedCustom.joinToString(",")
            it[Keys.WHITELISTED_PACKAGES] = if (updatedWhitelisted.isEmpty()) NONE_SENTINEL else updatedWhitelisted.joinToString(",")
        }
    }

    suspend fun setTesseractDataPath(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(Keys.TESSERACT_PATH) else it[Keys.TESSERACT_PATH] = path
        }
    }

    /**
     * Marks a budget threshold (80 or 100) as notified for the given fiscal period start millis.
     * Returns true if it was newly triggered, false if this threshold or a higher one was already sent.
     */
    suspend fun markBudgetAlertSentIfNew(budgetId: Long, periodStartMillis: Long, threshold: Int): Boolean {
        val key = "${budgetId}_$periodStartMillis"
        var triggered = false
        context.dataStore.edit { prefs ->
            val map = parseIntMap(prefs[Keys.BUDGET_ALERTS_SENT].orEmpty()).toMutableMap()
            val prev = map[key] ?: 0
            if (prev < threshold) {
                map[key] = threshold
                triggered = true
                // Keep latest entries bounded
                val trimmed = map.entries.toList().takeLast(64)
                prefs[Keys.BUDGET_ALERTS_SENT] = trimmed.joinToString(";") { "${it.key}:${it.value}" }
            }
        }
        return triggered
    }

    suspend fun snoozeInstallmentUntil(installmentId: Long, untilMillis: Long) {
        context.dataStore.edit { prefs ->
            val map = parseLongMap(prefs[Keys.SNOOZED_INSTALLMENTS].orEmpty()).toMutableMap()
            map[installmentId] = untilMillis
            prefs[Keys.SNOOZED_INSTALLMENTS] = map.entries.joinToString(";") { "${it.key}:${it.value}" }
        }
    }

    suspend fun clearInstallmentSnooze(installmentId: Long) {
        context.dataStore.edit { prefs ->
            val map = parseLongMap(prefs[Keys.SNOOZED_INSTALLMENTS].orEmpty()).toMutableMap()
            if (map.remove(installmentId) != null) {
                prefs[Keys.SNOOZED_INSTALLMENTS] = map.entries.joinToString(";") { "${it.key}:${it.value}" }
            }
        }
    }

    suspend fun exportToMap(): Map<String, String> {
        val prefs = context.dataStore.data.first()
        return prefs.asMap().mapKeys { it.key.name }.mapValues { it.value.toString() }
    }

    suspend fun importFromMap(values: Map<String, String>) {
        context.dataStore.edit { prefs ->
            values["theme_mode"]?.let { prefs[Keys.THEME_MODE] = ThemeMode.fromStored(it).name }
            values["app_icon"]?.let { prefs[Keys.APP_ICON] = AppIconChoice.fromStored(it).name }
            values["use_arabic_digits"]?.toBooleanStrictOrNull()?.let { prefs[Keys.USE_ARABIC_DIGITS] = it }
            values["secondary_currency_enabled"]?.toBooleanStrictOrNull()?.let { prefs[Keys.SECONDARY_CURRENCY_ENABLED] = it }
            values["secondary_currency"]?.let { prefs[Keys.SECONDARY_CURRENCY] = it }
            values["fiscal_start_day"]?.toIntOrNull()?.let { prefs[Keys.FISCAL_START_DAY] = it.coerceIn(1, 31) }
            values["gold_premium_pct"]?.toDoubleOrNull()?.let { prefs[Keys.GOLD_PREMIUM_PCT] = it }
            values["keep_receipt_images"]?.toBooleanStrictOrNull()?.let { prefs[Keys.KEEP_RECEIPT_IMAGES] = it }
            values["is_privacy_mask_enabled"]?.toBooleanStrictOrNull()?.let { prefs[Keys.IS_PRIVACY_MASK_ENABLED] = it }
            values["daily_summary"]?.toBooleanStrictOrNull()?.let { prefs[Keys.DAILY_SUMMARY] = it }
            values["sms_senders_csv"]?.let { prefs[Keys.SMS_SENDERS] = it }
            values["whitelisted_notification_packages_csv"]?.let { prefs[Keys.WHITELISTED_PACKAGES] = it }
            values["custom_notification_packages_csv"]?.let { prefs[Keys.CUSTOM_PACKAGES] = it }
            values["notification_disclosure_accepted"]?.toBooleanStrictOrNull()?.let {
                prefs[Keys.NOTIFICATION_DISCLOSURE_ACCEPTED] = it
            }
            values["week_start_day"]?.toIntOrNull()?.let { prefs[Keys.WEEK_START_DAY] = it.coerceIn(1, 7) }
            values["weekly_summary_notif_enabled"]?.toBooleanStrictOrNull()?.let {
                prefs[Keys.WEEKLY_SUMMARY_NOTIF] = it
            }
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    companion object {
        private const val NONE_SENTINEL = "__NONE__"
    }

    private fun parseGoldHistory(raw: String): List<GoldHistoryPoint> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val ts = parts[0].toLongOrNull()
                val price = parts[1].toDoubleOrNull()
                if (ts != null && price != null) GoldHistoryPoint(ts, price) else null
            } else {
                null
            }
        }
    }

    private fun parseIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val out = linkedMapOf<String, Int>()
        raw.split(";").forEach { entry ->
            val idx = entry.lastIndexOf(':')
            if (idx > 0) {
                val k = entry.substring(0, idx)
                val v = entry.substring(idx + 1).toIntOrNull()
                if (v != null) out[k] = v
            }
        }
        return out
    }

    private fun parseLongMap(raw: String): Map<Long, Long> {
        if (raw.isBlank()) return emptyMap()
        val out = linkedMapOf<Long, Long>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf(':')
            if (idx > 0) {
                val k = entry.substring(0, idx).toLongOrNull()
                val v = entry.substring(idx + 1).toLongOrNull()
                if (k != null && v != null) out[k] = v
            }
        }
        return out
    }

    suspend fun setDriveBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DRIVE_BACKUP_ENABLED] = enabled }
    }

    suspend fun setDriveBackupAccount(email: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DRIVE_BACKUP_EMAIL] = email.orEmpty()
            prefs[Keys.DRIVE_BACKUP_ENABLED] = !email.isNullOrBlank()
        }
    }

    /** بيحفظ كلمة السر في صورة مشفّرة بمفتاح الجهاز. null أو فاضي = شيل الكلمة. */
    suspend fun setDriveBackupSecret(sealed: String?) {
        context.dataStore.edit {
            if (sealed.isNullOrBlank()) it.remove(Keys.DRIVE_BACKUP_SECRET)
            else it[Keys.DRIVE_BACKUP_SECRET] = sealed
        }
    }

    /** كلمة السر المفتوحة، أو null لو مفيش كلمة (أو الجهاز مش قادر يفتح المحفوظة). */
    suspend fun driveBackupPassword(): String? =
        com.qirshak.app.data.backup.DriveBackupSecret.open(getSnapshot().driveBackupSecret)

    suspend fun setDriveBackupFolderId(folderId: String?) {
        context.dataStore.edit { it[Keys.DRIVE_BACKUP_FOLDER_ID] = folderId.orEmpty() }
    }

    suspend fun setDriveBackupLastAt(millis: Long) {
        context.dataStore.edit { it[Keys.DRIVE_BACKUP_LAST_AT] = millis }
    }

    suspend fun setDriveSyncFileId(fileId: String?) {
        context.dataStore.edit { it[Keys.DRIVE_SYNC_FILE_ID] = fileId.orEmpty() }
    }

    /** بيتنادى مع أي تغيير في البيانات، عشان نعرف مين الأحدث عند المزامنة. */
    suspend fun markDriveSyncLocalChanged(millis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.DRIVE_SYNC_LOCAL_CHANGED_AT] = millis }
    }

    suspend fun setDriveSyncLastAt(millis: Long) {
        context.dataStore.edit { it[Keys.DRIVE_SYNC_LAST_AT] = millis }
    }

    suspend fun setDriveSyncLastError(message: String?) {
        context.dataStore.edit {
            if (message.isNullOrBlank()) it.remove(Keys.DRIVE_SYNC_LAST_ERROR)
            else it[Keys.DRIVE_SYNC_LAST_ERROR] = message
        }
    }

}
