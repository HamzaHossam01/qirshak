package com.qirshak.app.core.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.LocaleListCompat
import com.qirshak.app.R
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.preferences.AppIconChoice
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.domain.beforebuy.BeforeBuyVerdict
import com.qirshak.app.domain.burnrate.BurnRateVerdict
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.domain.debt.DebtStatus
import com.qirshak.app.domain.installment.InstallmentItemStatus
import com.qirshak.app.domain.locale.AppLanguageChoice
import com.qirshak.app.domain.locale.AppLocaleHelper
import com.qirshak.app.domain.notification.BankNotificationApp
import com.qirshak.app.domain.subscription.SubscriptionCadence
import com.qirshak.app.domain.subscription.SubscriptionStatus
import java.util.Locale

object LocaleController {

    /** اللغة الافتراضية للتطبيق لما المستخدم ما يختارش: عربي. */
    const val DEFAULT_LANGUAGE_TAG = "ar"

    private const val PREFS_NAME = "qirshak_language"
    private const val KEY_CHOICE = "language_choice"

    /** اللغة اللي المستخدم اختارها بنفسه، أو null لو مااختارش (يعني العربي هو الافتراضي). */
    fun storedChoice(context: Context): AppLanguageChoice? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CHOICE, null) ?: return null
        return runCatching { AppLanguageChoice.valueOf(raw) }.getOrNull()
    }

    /** بنحفظ اختيار المستخدم عشان يتقرا قبل ما أي شاشة تتفتح في المرة الجاية. */
    fun rememberChoice(context: Context, choice: AppLanguageChoice) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHOICE, choice.name)
            .apply()
    }

    /** الاختيار الحالي للعرض في شاشة اللغة: العربي لو المستخدم مااختارش حاجة. */
    fun currentSelection(context: Context): AppLanguageChoice =
        storedChoice(context) ?: AppLanguageChoice.ARABIC

    /**
     * قرشك عربي أولًا: بنلفّ الـContext باللغة المطلوبة قبل ما الواجهة تتبني،
     * عشان التطبيق يفتح عربي حتى لو لغة الجهاز إنجليزي.
     */
    fun localizedBaseContext(context: Context): Context {
        val locale = Locale.forLanguageTag(effectiveLanguageTag(context))
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    /** اللغة الفعلية للواجهة: اختيار المستخدم، وإلا العربي. */
    fun effectiveLanguageTag(context: Context): String = when (val choice = storedChoice(context)) {
        AppLanguageChoice.ARABIC -> "ar"
        AppLanguageChoice.ENGLISH -> "en"
        AppLanguageChoice.SYSTEM -> AppLocaleHelper.resolveSupportedLanguageTag(
            Resources.getSystem().configuration.locales[0]?.language,
        )
        null -> DEFAULT_LANGUAGE_TAG
    }

    fun applySelection(choice: AppLanguageChoice) {
        val list = when (choice) {
            AppLanguageChoice.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            AppLanguageChoice.ARABIC -> LocaleListCompat.forLanguageTags("ar")
            AppLanguageChoice.ENGLISH -> LocaleListCompat.forLanguageTags("en")
        }
        AppCompatDelegate.setApplicationLocales(list)
    }

    // نفس قاعدة التطبيق: اختيار المستخدم، وإلا العربي — حتى في العمليات اللي مالهاش Activity (الويدجت).
    fun activeLanguageTag(context: Context): String = effectiveLanguageTag(context)

    fun isArabicActive(context: Context): Boolean =
        AppLocaleHelper.isArabicLanguageTag(activeLanguageTag(context))

    fun localizedContext(context: Context): Context {
        val tag = activeLanguageTag(context)
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun isArabicConfiguration(configuration: Configuration): Boolean {
        // بنقرا لغة الـConfiguration نفسها، لأن الـContext بيتلف باللغة الصح قبل ما الواجهة تتبني.
        val lang = configuration.locales[0]?.language ?: DEFAULT_LANGUAGE_TAG
        return AppLocaleHelper.isArabicLanguageTag(lang)
    }

    @Composable
    fun isArabicUi(): Boolean {
        val config = LocalConfiguration.current
        return isArabicConfiguration(config)
    }

    fun localizedCategoryName(category: CategoryEntity?, context: Context): String {
        if (category == null) return context.getString(R.string.cat_16)
        val resId = categoryStringResOrNull(category.id)
        return if (resId != null && category.isDefault) {
            context.getString(resId)
        } else {
            category.name
        }
    }

    fun localizedCategoryName(categoryId: Long, fallbackName: String, isDefault: Boolean, context: Context): String {
        val resId = categoryStringResOrNull(categoryId)
        return if (resId != null && isDefault) context.getString(resId) else fallbackName
    }

    fun localizedAccountName(account: AccountEntity?, context: Context): String {
        if (account == null) return context.getString(R.string.account_default_cash)
        return when (account.id) {
            1L -> if (account.name == "نقدي") context.getString(R.string.account_default_cash) else account.name
            2L -> if (account.name == "بنك") context.getString(R.string.account_default_bank) else account.name
            3L -> if (account.name == "محفظة إلكترونية") context.getString(R.string.account_default_wallet) else account.name
            else -> account.name
        }
    }

    fun localizedThemeMode(mode: ThemeMode, context: Context): String = when (mode) {
        ThemeMode.SYSTEM -> context.getString(R.string.theme_system)
        ThemeMode.LIGHT -> context.getString(R.string.theme_light)
        ThemeMode.DARK -> context.getString(R.string.theme_dark)
        ThemeMode.PURE_WHITE -> context.getString(R.string.theme_pure_white)
    }

    fun localizedAppIconTitle(choice: AppIconChoice, context: Context): String = when (choice) {
        AppIconChoice.WALLET_C2 -> context.getString(R.string.app_icon_wallet_title)
        AppIconChoice.COINS_C1 -> context.getString(R.string.app_icon_coins_title)
    }

    fun localizedAppIconSubtitle(choice: AppIconChoice, context: Context): String = when (choice) {
        AppIconChoice.WALLET_C2 -> context.getString(R.string.app_icon_wallet_subtitle)
        AppIconChoice.COINS_C1 -> context.getString(R.string.app_icon_coins_subtitle)
    }

    fun localizedSourceLabel(source: TransactionSource, context: Context): String = when (source) {
        TransactionSource.MANUAL -> context.getString(R.string.source_manual)
        TransactionSource.SMS -> context.getString(R.string.source_sms)
        TransactionSource.NOTIFICATION -> context.getString(R.string.source_notification)
        TransactionSource.VOICE -> context.getString(R.string.source_voice)
        TransactionSource.RECEIPT -> context.getString(R.string.source_receipt)
        TransactionSource.SUBSCRIPTION -> context.getString(R.string.source_subscription)
    }

    fun localizedBankAppName(app: BankNotificationApp, context: Context): String =
        if (isArabicActive(context)) app.displayNameAr else app.displayNameEn

    fun localizedBankCategory(categoryLabel: String, context: Context): String = when (categoryLabel) {
        "بنك" -> context.getString(R.string.notif_cat_bank)
        "تحويلات" -> context.getString(R.string.notif_cat_transfers)
        "مدفوعات" -> context.getString(R.string.notif_cat_payments)
        "محفظة" -> context.getString(R.string.notif_cat_wallet)
        "تقسيط" -> context.getString(R.string.notif_cat_installments)
        else -> categoryLabel
    }

    fun localizedDebtDirection(direction: DebtDirection, context: Context): String = when (direction) {
        DebtDirection.THEY_OWE_ME -> context.getString(R.string.debt_dir_they_owe_me)
        DebtDirection.I_OWE_THEM -> context.getString(R.string.debt_dir_i_owe_them)
    }

    fun localizedDebtStatus(status: DebtStatus, context: Context): String = when (status) {
        DebtStatus.OPEN -> context.getString(R.string.debt_status_open)
        DebtStatus.SETTLED -> context.getString(R.string.debt_status_settled)
    }

    fun localizedInstallmentItemStatus(status: InstallmentItemStatus, context: Context): String = when (status) {
        InstallmentItemStatus.PAID -> context.getString(R.string.inst_status_paid)
        InstallmentItemStatus.UPCOMING -> context.getString(R.string.inst_status_upcoming)
        InstallmentItemStatus.OVERDUE -> context.getString(R.string.inst_status_overdue)
    }

    fun localizedSubscriptionCadence(cadence: SubscriptionCadence, context: Context): String = when (cadence) {
        SubscriptionCadence.WEEKLY -> context.getString(R.string.sub_cadence_weekly)
        SubscriptionCadence.MONTHLY -> context.getString(R.string.sub_cadence_monthly)
        SubscriptionCadence.QUARTERLY -> context.getString(R.string.sub_cadence_quarterly)
        SubscriptionCadence.YEARLY -> context.getString(R.string.sub_cadence_yearly)
    }

    fun localizedSubscriptionStatus(status: SubscriptionStatus, context: Context): String = when (status) {
        SubscriptionStatus.SUGGESTED -> context.getString(R.string.sub_status_suggested)
        SubscriptionStatus.CONFIRMED -> context.getString(R.string.sub_status_confirmed)
        SubscriptionStatus.DISMISSED -> context.getString(R.string.sub_status_dismissed)
    }

    fun localizedBurnRateVerdict(verdict: BurnRateVerdict, context: Context): String = when (verdict) {
        BurnRateVerdict.SAFE -> context.getString(R.string.burn_rate_verdict_safe)
        BurnRateVerdict.TIGHT -> context.getString(R.string.burn_rate_verdict_tight)
        BurnRateVerdict.DEFICIT -> context.getString(R.string.burn_rate_verdict_deficit)
        BurnRateVerdict.INSUFFICIENT -> context.getString(R.string.burn_rate_verdict_insufficient)
    }

    fun localizedBeforeBuyVerdict(verdict: BeforeBuyVerdict, context: Context): String = when (verdict) {
        BeforeBuyVerdict.EMPTY -> context.getString(R.string.before_buy_verdict_empty)
        BeforeBuyVerdict.SAFE -> context.getString(R.string.before_buy_verdict_safe)
        BeforeBuyVerdict.THINK_TWICE -> context.getString(R.string.before_buy_verdict_think_twice)
        BeforeBuyVerdict.DANGEROUS -> context.getString(R.string.before_buy_verdict_dangerous)
        BeforeBuyVerdict.NO_FINANCIAL_DATA -> context.getString(R.string.before_buy_verdict_no_data)
    }

    private fun categoryStringResOrNull(id: Long): Int? = when (id) {
        1L -> R.string.cat_1
        2L -> R.string.cat_2
        3L -> R.string.cat_3
        4L -> R.string.cat_4
        5L -> R.string.cat_5
        6L -> R.string.cat_6
        7L -> R.string.cat_7
        8L -> R.string.cat_8
        9L -> R.string.cat_9
        10L -> R.string.cat_10
        11L -> R.string.cat_11
        12L -> R.string.cat_12
        13L -> R.string.cat_13
        14L -> R.string.cat_14
        15L -> R.string.cat_15
        16L -> R.string.cat_16
        17L -> R.string.cat_17
        18L -> R.string.cat_18
        19L -> R.string.cat_19
        else -> null
    }
}
