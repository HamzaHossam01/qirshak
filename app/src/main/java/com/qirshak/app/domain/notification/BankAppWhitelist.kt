package com.qirshak.app.domain.notification

data class BankNotificationApp(
    val id: String,
    val displayNameAr: String,
    val displayNameEn: String,
    val packageName: String,
    val categoryLabel: String,
)

object BankAppWhitelist {

    // Every package name below was read from that app's own Google Play listing.
    // Nothing here is a guess: a wrong package name fails silently, which is worse
    // than an empty list. Anything not listed can be added by the person from the
    // apps that posted a notification in the last seven days.
    val defaultApps: List<BankNotificationApp> = listOf(
        BankNotificationApp("nbe", "البنك الأهلي المصري NBE", "NBE Mobile", "com.ofss.obdx.and.nbe.com.eg", "بنك"),
        BankNotificationApp("bm", "بنك مصر BM Online", "Banque Misr BM Online", "com.BanqueMisr.MobileBanking", "بنك"),
        BankNotificationApp("cib", "البنك التجاري الدولي CIB", "CIB Mobile Banking", "com.cibeg.ddc1.digitalbanking.live", "بنك"),
        BankNotificationApp("qnb", "QNB الأهلي", "QNB Egypt Mobile Banking", "eg.com.qnb.eazymobile", "بنك"),
        BankNotificationApp("alex", "بنك الإسكندرية ALEXBANK", "ALEXBANK Mobile Banking", "hr.asseco.android.intesa.isbd.mbanking.alex", "بنك"),
        BankNotificationApp("bdc", "بنك القاهرة BDC", "BDC Digital Banking", "com.bdc.eg.mobile", "بنك"),
        BankNotificationApp("aaib", "البنك العربي الأفريقي AAIB", "AAIB Mobile", "com.aaib", "بنك"),
        BankNotificationApp("ca", "كريدي أجريكول banki", "Credit Agricole banki Mobile", "com.CA.Push", "بنك"),
        BankNotificationApp("adib", "بنك أبوظبي الإسلامي ADIB", "ADIB Egypt Mobile Banking", "com.ADIBEgyptPhone", "بنك"),
        BankNotificationApp("fibe", "بنك فيصل الإسلامي FIBE", "Faisal Islamic Bank FIBE", "com.fibe.mobile", "بنك"),
        BankNotificationApp("enbd", "بنك الإمارات دبي الوطني", "Emirates NBD Egypt", "enbd.mobilebanking.egyptmobile", "بنك"),
        BankNotificationApp("instapay", "إنستاباي InstaPay", "InstaPay Egypt", "com.egyptianbanks.instapay", "تحويلات"),
        BankNotificationApp("fawry", "فوري myFawry", "myfawry", "com.fawry.myfawry", "مدفوعات"),
        BankNotificationApp("ana_vodafone", "فودافون كاش (Ana Vodafone)", "Ana Vodafone", "com.emeint.android.myservices", "محفظة"),
        BankNotificationApp("phonecash", "NBE PhoneCash", "NBE-PhoneCash", "com.emeint.android.mwallet", "محفظة"),
        BankNotificationApp("etisalat_money", "اتصالات موني", "etisalat money", "com.etisalat.flous", "محفظة"),
        BankNotificationApp("orange_maxit", "أورنج كاش (Max it)", "Orange Max it", "com.orange.mobinilandme", "محفظة"),
        BankNotificationApp("we_pay", "وي باي WE Pay", "WE Pay EG", "com.TE.WEWallet", "محفظة"),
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
     * Packages that are never a bank, whatever the list says.
     *
     * The "apps that posted a notification" picker used to offer every app on the phone, so a
     * system package could be added by mistake and then every notification it posted — a count, a
     * version number, a download progress — was read as an expense. These can never be enabled,
     * and they are refused before any notification text is read.
     */
    private val blockedPrefixes = listOf(
        "android.",
        "com.android.",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.google.android.modulemetadata",
        "com.samsung.android.app.",
        "com.sec.android.app.",
        "com.miui.",
        "com.xiaomi.",
        "com.oneplus.",
        "com.oppo.",
        "com.vivo.",
        "com.huawei.android.",
        "com.transsion.",
    )

    private val blockedExact = setOf(
        "android",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.snapchat.android",
        "com.linkedin.android",
        "com.microsoft.teams",
        "com.Slack",
        "com.discord",
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.google.android.gm",
        "com.google.android.youtube",
        "com.google.android.apps.photos",
        "com.google.android.apps.maps",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.android.chrome",
        "com.android.vending",
    )

    /** True for the operating system and for apps that never send a bank transaction. */
    fun isBlockedPackage(packageName: String?): Boolean {
        val clean = packageName?.trim().orEmpty()
        if (clean.isEmpty()) return true
        if (blockedExact.any { it.equals(clean, ignoreCase = true) }) return true
        val lower = clean.lowercase()
        return blockedPrefixes.any { lower.startsWith(it) }
    }

    /**
     * Strict whitelist gate: returns true ONLY when [packageName] is non-blank, is not a system or
     * non-financial package, and is explicitly present in [enabledPackages]. Must be called BEFORE
     * reading any notification extras/content.
     */
    fun shouldProcess(packageName: String?, enabledPackages: Set<String>): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (isBlockedPackage(packageName)) return false
        val normalized = packageName.trim()
        return enabledPackages.any { it.equals(normalized, ignoreCase = false) }
    }

    /** Drops blocked packages from a stored list, so a bad entry can never be used again. */
    fun sanitize(packages: Set<String>): Set<String> =
        packages.map { it.trim() }.filter { it.isNotEmpty() && !isBlockedPackage(it) }.toSet()

    fun isValidPackageName(candidate: String): Boolean {
        val clean = candidate.trim()
        return Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$""").matches(clean)
    }
}
