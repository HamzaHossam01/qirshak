package com.qirshak.app.domain.currency

import java.util.Locale

data class CurrencyInfo(
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val symbolAr: String,
    val symbolEn: String,
    val decimals: Int = 2,
    val isPrimary: Boolean = false,
)

object CurrencyCatalog {

    val primaryCodes: List<String> = listOf("EGP", "USD", "SAR", "AED", "EUR", "GBP", "KWD", "QAR")

    val zeroDecimalCodes: Set<String> = setOf(
        "BIF", "CLP", "DJF", "GNF", "ISK", "JPY", "KMF", "KRW",
        "PYG", "RWF", "UGX", "VND", "VUV", "XAF", "XOF", "XPF",
    )

    val threeDecimalCodes: Set<String> = setOf(
        "BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND",
    )

    private fun decimalsForRaw(code: String): Int = when (code) {
        in zeroDecimalCodes -> 0
        in threeDecimalCodes -> 3
        else -> 2
    }

    private fun entry(
        code: String,
        nameAr: String,
        nameEn: String,
        symbolAr: String = code,
        symbolEn: String = code,
    ): CurrencyInfo = CurrencyInfo(
        code = code,
        nameAr = nameAr,
        nameEn = nameEn,
        symbolAr = symbolAr,
        symbolEn = symbolEn,
        decimals = decimalsForRaw(code),
        isPrimary = code in primaryCodes,
    )

    val all: List<CurrencyInfo> = listOf(
        // Primary currencies first in catalog
        entry("EGP", "جنيه مصري", "Egyptian Pound", "ج.م", "EGP"),
        entry("USD", "دولار أمريكي", "US Dollar", "$", "$"),
        entry("SAR", "ريال سعودي", "Saudi Riyal", "ر.س", "SAR"),
        entry("AED", "درهم إماراتي", "UAE Dirham", "د.إ", "AED"),
        entry("EUR", "يورو", "Euro", "€", "€"),
        entry("GBP", "جنيه إسترليني", "British Pound", "£", "£"),
        entry("KWD", "دينار كويتي", "Kuwaiti Dinar", "د.ك", "KWD"),
        entry("QAR", "ريال قطري", "Qatari Riyal", "ر.ق", "QAR"),

        // Full ISO 4217 world currencies (alphabetical by ISO code)
        entry("AFN", "أفغاني أفغاني", "Afghan Afghani", "أف", "AFN"),
        entry("ALL", "ليك ألباني", "Albanian Lek", "ليك", "ALL"),
        entry("AMD", "درام أرميني", "Armenian Dram", "درام", "AMD"),
        entry("ANG", "غيلدر الأنتيل الهولندية", "Netherlands Antillean Guilder", "ANG", "ANG"),
        entry("AOA", "كوانزا أنغولي", "Angolan Kwanza", "AOA", "AOA"),
        entry("ARS", "بيزو أرجنتيني", "Argentine Peso", "ARS", "ARS"),
        entry("AUD", "دولار أسترالي", "Australian Dollar", "A$", "A$"),
        entry("AWG", "فلورن أروبي", "Aruban Florin", "AWG", "AWG"),
        entry("AZN", "مانات أذربيجاني", "Azerbaijani Manat", "AZN", "AZN"),
        entry("BAM", "مارك البوسنة والهرسك", "Bosnia-Herzegovina Convertible Mark", "BAM", "BAM"),
        entry("BBD", "دولار بربادوسي", "Barbadian Dollar", "BBD", "BBD"),
        entry("BDT", "تاكا بنغلاديشي", "Bangladeshi Taka", "৳", "BDT"),
        entry("BGN", "ليف بلغاري", "Bulgarian Lev", "BGN", "BGN"),
        entry("BHD", "دينار بحريني", "Bahraini Dinar", "د.ب", "BHD"),
        entry("BIF", "فرنك بوروندي", "Burundian Franc", "BIF", "BIF"),
        entry("BMD", "دولار برمودي", "Bermudian Dollar", "BMD", "BMD"),
        entry("BND", "دولار بروناي", "Brunei Dollar", "BND", "BND"),
        entry("BOB", "بوليفيانو بوليفي", "Bolivian Boliviano", "BOB", "BOB"),
        entry("BRL", "ريال برازيلي", "Brazilian Real", "R$", "R$"),
        entry("BSD", "دولار باهامي", "Bahamian Dollar", "BSD", "BSD"),
        entry("BTN", "نغولتروم بوتاني", "Bhutanese Ngultrum", "BTN", "BTN"),
        entry("BWP", "بولا بوتسواني", "Botswanan Pula", "BWP", "BWP"),
        entry("BYN", "روبل بيلاروسي", "Belarusian Ruble", "BYN", "BYN"),
        entry("BZD", "دولار بليزي", "Belize Dollar", "BZD", "BZD"),
        entry("CAD", "دولار كندي", "Canadian Dollar", "CA$", "CA$"),
        entry("CDF", "فرنك كونغولي", "Congolese Franc", "CDF", "CDF"),
        entry("CHF", "فرنك سويسري", "Swiss Franc", "CHF", "CHF"),
        entry("CLP", "بيزو تشيلي", "Chilean Peso", "CLP", "CLP"),
        entry("CNY", "يوان صيني", "Chinese Yuan", "¥", "CNY"),
        entry("COP", "بيزو كولومبي", "Colombian Peso", "COP", "COP"),
        entry("CRC", "كولون كوستاريكي", "Costa Rican Colón", "CRC", "CRC"),
        entry("CUC", "بيزو كوبي قابل للتحويل", "Cuban Convertible Peso", "CUC", "CUC"),
        entry("CUP", "بيزو كوبي", "Cuban Peso", "CUP", "CUP"),
        entry("CVE", "إسكودو الرأس الأخضر", "Cape Verdean Escudo", "CVE", "CVE"),
        entry("CZK", "كورونا تشيكية", "Czech Koruna", "CZK", "CZK"),
        entry("DJF", "فرنك جيبوتي", "Djiboutian Franc", "DJF", "DJF"),
        entry("DKK", "كرونة دنماركية", "Danish Krone", "DKK", "DKK"),
        entry("DOP", "بيزو دومينيكاني", "Dominican Peso", "DOP", "DOP"),
        entry("DZD", "دينار جزائري", "Algerian Dinar", "د.ج", "DZD"),
        entry("ERN", "ناكفا إريتري", "Eritrean Nakfa", "ERN", "ERN"),
        entry("ETB", "بير إثيوبي", "Ethiopian Birr", "ETB", "ETB"),
        entry("FJD", "دولار فيجي", "Fijian Dollar", "FJD", "FJD"),
        entry("FKP", "جنيه جزر فوكلاند", "Falkland Islands Pound", "FKP", "FKP"),
        entry("GEL", "لاري جورجي", "Georgian Lari", "GEL", "GEL"),
        entry("GGP", "جنيه غيرنزي", "Guernsey Pound", "GGP", "GGP"),
        entry("GHS", "سيدي غاني", "Ghanaian Cedi", "GHS", "GHS"),
        entry("GIP", "جنيه جبل طارق", "Gibraltar Pound", "GIP", "GIP"),
        entry("GMD", "دالاسي غامبي", "Gambian Dalasi", "GMD", "GMD"),
        entry("GNF", "فرنك غيني", "Guinean Franc", "GNF", "GNF"),
        entry("GTQ", "كيتزال غواتيمالي", "Guatemalan Quetzal", "GTQ", "GTQ"),
        entry("GYD", "دولار غياني", "Guyanese Dollar", "GYD", "GYD"),
        entry("HKD", "دولار هونغ كونغ", "Hong Kong Dollar", "HK$", "HK$"),
        entry("HNL", "ليمبيرا هندوراسي", "Honduran Lempira", "HNL", "HNL"),
        entry("HTG", "غورد هايتي", "Haitian Gourde", "HTG", "HTG"),
        entry("HUF", "فورنت مجري", "Hungarian Forint", "HUF", "HUF"),
        entry("IDR", "روبية إندونيسية", "Indonesian Rupiah", "IDR", "IDR"),
        entry("ILS", "شيكل", "Israeli New Shekel", "₪", "ILS"),
        entry("IMP", "جنيه جزيرة مان", "Manx Pound", "IMP", "IMP"),
        entry("INR", "روبية هندية", "Indian Rupee", "₹", "INR"),
        entry("IQD", "دينار عراقي", "Iraqi Dinar", "د.ع", "IQD"),
        entry("IRR", "ريال إيراني", "Iranian Rial", "ر.إ", "IRR"),
        entry("ISK", "كرونة أيسلندية", "Icelandic Króna", "ISK", "ISK"),
        entry("JEP", "جنيه جيرزي", "Jersey Pound", "JEP", "JEP"),
        entry("JMD", "دولار جامايكي", "Jamaican Dollar", "JMD", "JMD"),
        entry("JOD", "دينار أردني", "Jordanian Dinar", "د.أ", "JOD"),
        entry("JPY", "ين ياباني", "Japanese Yen", "¥", "JPY"),
        entry("KES", "شلن كيني", "Kenyan Shilling", "KES", "KES"),
        entry("KGS", "سوم قيرغيزستاني", "Kyrgystani Som", "KGS", "KGS"),
        entry("KHR", "رييل كمبودي", "Cambodian Riel", "KHR", "KHR"),
        entry("KMF", "فرنك قمري", "Comorian Franc", "KMF", "KMF"),
        entry("KPW", "وون كوري شمالي", "North Korean Won", "KPW", "KPW"),
        entry("KRW", "وون كوري جنوبي", "South Korean Won", "₩", "KRW"),
        entry("KYD", "دولار جزر كايمان", "Cayman Islands Dollar", "KYD", "KYD"),
        entry("KZT", "تينغ كازاخستاني", "Kazakhstani Tenge", "KZT", "KZT"),
        entry("LAK", "كيب لاوسي", "Laotian Kip", "LAK", "LAK"),
        entry("LBP", "ليرة لبنانية", "Lebanese Pound", "ل.ل", "LBP"),
        entry("LKR", "روبية سريلانكية", "Sri Lankan Rupee", "LKR", "LKR"),
        entry("LRD", "دولار ليبيري", "Liberian Dollar", "LRD", "LRD"),
        entry("LSL", "لوتي ليسوتو", "Lesotho Loti", "LSL", "LSL"),
        entry("LYD", "دينار ليبي", "Libyan Dinar", "د.ل", "LYD"),
        entry("MAD", "درهم مغربي", "Moroccan Dirham", "د.م", "MAD"),
        entry("MDL", "ليو مولدوفي", "Moldovan Leu", "MDL", "MDL"),
        entry("MGA", "أرياري مدغشقري", "Malagasy Ariary", "MGA", "MGA"),
        entry("MKD", "دينار مقدوني", "Macedonian Denar", "MKD", "MKD"),
        entry("MMK", "كيات ميانماري", "Myanma Kyat", "MMK", "MMK"),
        entry("MNT", "توغريك منغولي", "Mongolian Tugrik", "MNT", "MNT"),
        entry("MOP", "باتاكا ماكاوي", "Macanese Pataca", "MOP", "MOP"),
        entry("MRU", "أوقية موريتانية", "Mauritanian Ouguiya", "أ.م", "MRU"),
        entry("MUR", "روبية موريشيوسية", "Mauritian Rupee", "MUR", "MUR"),
        entry("MVR", "روفيا مالديفية", "Maldivian Rufiyaa", "MVR", "MVR"),
        entry("MWK", "كواشا ملاوية", "Malawian Kwacha", "MWK", "MWK"),
        entry("MXN", "بيزو مكسيكي", "Mexican Peso", "MX$", "MXN"),
        entry("MYR", "رينغيت ماليزي", "Malaysian Ringgit", "MYR", "MYR"),
        entry("MZN", "ميتيكال موزمبيقي", "Mozambican Metical", "MZN", "MZN"),
        entry("NAD", "دولار ناميبي", "Namibian Dollar", "NAD", "NAD"),
        entry("NGN", "نايرا نيجيري", "Nigerian Naira", "₦", "NGN"),
        entry("NIO", "كوردوبا نيكاراغوي", "Nicaraguan Córdoba", "NIO", "NIO"),
        entry("NOK", "كرونة نرويجية", "Norwegian Krone", "NOK", "NOK"),
        entry("NPR", "روبية نيبالية", "Nepalese Rupee", "NPR", "NPR"),
        entry("NZD", "دولار نيوزيلندي", "New Zealand Dollar", "NZ$", "NZ$"),
        entry("OMR", "ريال عماني", "Omani Rial", "ر.ع", "OMR"),
        entry("PAB", "بالبوا بنمي", "Panamanian Balboa", "PAB", "PAB"),
        entry("PEN", "سول بيروفي", "Peruvian Sol", "PEN", "PEN"),
        entry("PGK", "كينا بابوا غينيا الجديدة", "Papua New Guinean Kina", "PGK", "PGK"),
        entry("PHP", "بيزو فلبيني", "Philippine Peso", "₱", "PHP"),
        entry("PKR", "روبية باكستانية", "Pakistani Rupee", "PKR", "PKR"),
        entry("PLN", "زلوتي بولندي", "Polish Zloty", "PLN", "PLN"),
        entry("PYG", "غواراني باراغواياني", "Paraguayan Guarani", "PYG", "PYG"),
        entry("RON", "ليو روماني", "Romanian Leu", "RON", "RON"),
        entry("RSD", "دينار صربي", "Serbian Dinar", "RSD", "RSD"),
        entry("RUB", "روبل روسي", "Russian Ruble", "₽", "RUB"),
        entry("RWF", "فرنك رواندي", "Rwandan Franc", "RWF", "RWF"),
        entry("SBD", "دولار جزر سليمان", "Solomon Islands Dollar", "SBD", "SBD"),
        entry("SCR", "روبية سيشيلية", "Seychellois Rupee", "SCR", "SCR"),
        entry("SDG", "جنيه سوداني", "Sudanese Pound", "ج.س", "SDG"),
        entry("SEK", "كرونة سويدية", "Swedish Krona", "SEK", "SEK"),
        entry("SGD", "دولار سنغافوري", "Singapore Dollar", "S$", "SGD"),
        entry("SHP", "جنيه سانت هيلينا", "Saint Helena Pound", "SHP", "SHP"),
        entry("SLE", "ليون سيراليوني", "Sierra Leonean Leone", "SLE", "SLE"),
        entry("SLL", "ليون سيراليوني قديم", "Sierra Leonean Leone (Old)", "SLL", "SLL"),
        entry("SOS", "شلن صومالي", "Somali Shilling", "SOS", "SOS"),
        entry("SRD", "دولار سورينامي", "Surinamese Dollar", "SRD", "SRD"),
        entry("SSP", "جنيه جنوب السودان", "South Sudanese Pound", "SSP", "SSP"),
        entry("STN", "دوبرا ساو تومي وبرينسيبي", "São Tomé & Príncipe Dobra", "STN", "STN"),
        entry("SVC", "كولون سلفادوري", "Salvadoran Colón", "SVC", "SVC"),
        entry("SYP", "ليرة سورية", "Syrian Pound", "ل.س", "SYP"),
        entry("SZL", "ليلانغيني سوازيلندي", "Swazi Lilangeni", "SZL", "SZL"),
        entry("THB", "بات تايلاندي", "Thai Baht", "฿", "THB"),
        entry("TJS", "سوموني طاجيكستاني", "Tajikistani Somoni", "TJS", "TJS"),
        entry("TMT", "مانات تركمانستاني", "Turkmenistani Manat", "TMT", "TMT"),
        entry("TND", "دينار تونسي", "Tunisian Dinar", "د.ت", "TND"),
        entry("TOP", "بانغا تونغي", "Tongan Paʻanga", "TOP", "TOP"),
        entry("TRY", "ليرة تركية", "Turkish Lira", "₺", "TRY"),
        entry("TTD", "دولار ترينيداد وتوباغو", "Trinidad & Tobago Dollar", "TTD", "TTD"),
        entry("TWD", "دولار تايواني جديد", "New Taiwan Dollar", "NT$", "TWD"),
        entry("TZS", "شلن تنزاني", "Tanzanian Shilling", "TZS", "TZS"),
        entry("UAH", "هريفنيا أوكرانية", "Ukrainian Hryvnia", "₴", "UAH"),
        entry("UGX", "شلن أوغندي", "Ugandan Shilling", "UGX", "UGX"),
        entry("UYU", "بيزو أوروغواياني", "Uruguayan Peso", "UYU", "UYU"),
        entry("UZS", "سوم أوزبكستاني", "Uzbekistan Som", "UZS", "UZS"),
        entry("VED", "بوليفار فنزويلي رقمي", "Venezuelan Bolívar Digital", "VED", "VED"),
        entry("VES", "بوليفار فنزويلي", "Venezuelan Bolívar", "VES", "VES"),
        entry("VND", "دونغ فيتنامي", "Vietnamese Dong", "₫", "VND"),
        entry("VUV", "فاتو فانواتي", "Vanuatu Vatu", "VUV", "VUV"),
        entry("WST", "تالا ساموي", "Samoan Tala", "WST", "WST"),
        entry("XAF", "فرنك وسط أفريقي", "Central African CFA Franc", "XAF", "XAF"),
        entry("XCD", "دولار شرق الكاريبي", "East Caribbean Dollar", "EC$", "XCD"),
        entry("XDR", "حقوق السحب الخاصة", "Special Drawing Rights", "XDR", "XDR"),
        entry("XOF", "فرنك غرب أفريقي", "West African CFA Franc", "XOF", "XOF"),
        entry("XPF", "فرنك س ف ب", "CFP Franc", "XPF", "XPF"),
        entry("YER", "ريال يمني", "Yemeni Rial", "ر.ي", "YER"),
        entry("ZAR", "راند جنوب أفريقي", "South African Rand", "ZAR", "ZAR"),
        entry("ZMW", "كواشا زامبي", "Zambian Kwacha", "ZMW", "ZMW"),
        entry("ZWG", "ذهب زيمبابوي", "Zimbabwe Gold", "ZWG", "ZWG"),
        entry("ZWL", "دولار زيمبابوي", "Zimbabwean Dollar", "ZWL", "ZWL"),
    ).distinctBy { it.code }

    private val byCodeMap: Map<String, CurrencyInfo> = all.associateBy { it.code }

    fun byCode(code: String): CurrencyInfo? =
        byCodeMap[code.trim().uppercase(Locale.US)]

    fun decimalsFor(code: String): Int {
        val upper = code.trim().uppercase(Locale.US)
        return byCodeMap[upper]?.decimals ?: decimalsForRaw(upper)
    }

    fun symbolFor(code: String, isArabic: Boolean): String {
        val upper = code.trim().uppercase(Locale.US)
        val info = byCodeMap[upper]
        return if (info != null) {
            if (isArabic) info.symbolAr else info.symbolEn
        } else {
            upper
        }
    }

    fun displayName(code: String, isArabic: Boolean): String {
        val upper = code.trim().uppercase(Locale.US)
        val info = byCodeMap[upper] ?: return upper
        return if (isArabic) info.nameAr else info.nameEn
    }

    fun fullLabel(code: String, isArabic: Boolean): String {
        val upper = code.trim().uppercase(Locale.US)
        val info = byCodeMap[upper] ?: return upper
        return if (isArabic) {
            "${info.nameAr} (${info.symbolAr})"
        } else {
            "${info.nameEn} (${info.symbolEn})"
        }
    }

    fun primaryCurrencies(): List<CurrencyInfo> =
        primaryCodes.mapNotNull { byCodeMap[it] }

    fun groupedSections(
        query: String,
        isArabic: Boolean,
    ): Pair<List<CurrencyInfo>, List<CurrencyInfo>> {
        val normQuery = normalizeForSearch(query)
        val matches = if (normQuery.isEmpty()) {
            all
        } else {
            all.filter { info ->
                info.code.lowercase(Locale.US).contains(normQuery) ||
                    normalizeForSearch(info.nameAr).contains(normQuery) ||
                    normalizeForSearch(info.nameEn).contains(normQuery) ||
                    normalizeForSearch(info.symbolAr).contains(normQuery) ||
                    normalizeForSearch(info.symbolEn).contains(normQuery)
            }
        }
        val primarySet = primaryCodes.toSet()
        val primaryOrder = primaryCodes.withIndex().associate { it.value to it.index }
        val primaries = matches
            .filter { it.code in primarySet }
            .sortedBy { primaryOrder[it.code] ?: Int.MAX_VALUE }
        val others = matches
            .filter { it.code !in primarySet }
            .sortedBy { if (isArabic) it.nameAr else it.code }
        return primaries to others
    }

    fun search(query: String, isArabic: Boolean): List<CurrencyInfo> {
        val (primaries, others) = groupedSections(query, isArabic)
        return primaries + others
    }

    fun normalizeForSearch(raw: String): String {
        if (raw.isBlank()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim().lowercase(Locale.US)) {
            when (ch) {
                // Remove Arabic diacritics & tatweel
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
