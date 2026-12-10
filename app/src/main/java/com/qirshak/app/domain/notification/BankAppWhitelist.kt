package com.qirshak.app.domain.notification

data class BankNotificationApp(
    val id: String,
    val displayNameAr: String,
    val displayNameEn: String,
    val packageName: String,
    val categoryLabel: String,
)

object BankAppWhitelist {

    val defaultApps: List<BankNotificationApp> = listOf(
        BankNotificationApp("cib", "البنك التجاري الدولي CIB", "CIB Egypt", "com.cibeg.mobile", "بنك"),
        BankNotificationApp("nbe", "البنك الأهلي المصري NBE", "NBE Mobile", "com.nbe.nbe", "بنك"),
        BankNotificationApp("bm", "بنك مصر", "Banque Misr", "com.banquemisr.bm", "بنك"),
        BankNotificationApp("qnb", "QNB الأهلي", "QNB Alahli", "com.qnb.qnbalahli", "بنك"),
        BankNotificationApp("alex", "بنك الإسكندرية", "AlexBank", "com.alexbank.mobile", "بنك"),
        BankNotificationApp("hsbc", "HSBC مصر", "HSBC Egypt", "uk.co.hsbc.hsbcegypt", "بنك"),
        BankNotificationApp("instapay", "إنستاباي InstaPay", "InstaPay Egypt", "com.egyptianbanks.instapay", "تحويلات"),
        BankNotificationApp("fawry", "فوري myFawry", "Fawry", "com.fawry.myfawry", "مدفوعات"),
        BankNotificationApp("vf_cash", "فودافون كاش", "Vodafone Cash", "com.vodafone.vodafoneapp", "محفظة"),
        BankNotificationApp("etisalat_cash", "اتصالات كاش", "Etisalat Cash", "com.etisalat.cash", "محفظة"),
        BankNotificationApp("orange_cash", "أورنج كاش", "Orange Cash", "com.orange.orangecash", "محفظة"),
        BankNotificationApp("valu", "فاليو ValU", "ValU", "com.valu.android", "تقسيط"),
    )

    private val byPackage: Map<String, BankNotificationApp> = defaultApps.associateBy { it.packageName }

    fun defaultPackageSet(): Set<String> = defaultApps.mapTo(LinkedHashSet()) { it.packageName }

    fun findByPackage(packageName: String?): BankNotificationApp? =
        packageName?.trim()?.let { byPackage[it] }

    fun labelForPackage(packageName: String): String {
        val clean = packageName.trim()
        return byPackage[clean]?.displayNameEn ?: clean
    }
}

object NotificationWhitelistFilter {

    /**
     * Strict whitelist gate: returns true ONLY when [packageName] is non-blank
     * and explicitly present in [enabledPackages]. Must be called BEFORE reading
     * any notification extras/content.
     */
    fun shouldProcess(packageName: String?, enabledPackages: Set<String>): Boolean {
        if (packageName.isNullOrBlank()) return false
        val normalized = packageName.trim()
        return enabledPackages.any { it.equals(normalized, ignoreCase = false) }
    }

    fun isValidPackageName(candidate: String): Boolean {
        val clean = candidate.trim()
        return Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$""").matches(clean)
    }
}
