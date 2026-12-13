package com.qirshak.app.domain.parser

/**
 * Recognises which bank a message or screenshot came from, so a transaction can be labelled
 * with its bank instead of a generic "SMS". Purely local: a fixed table of the names Egyptian
 * banks use in the sender line and in their messages. Nothing here reaches the network.
 */
object BankDirectory {

    private data class Bank(val display: String, val tokens: List<String>)

    private val banks = listOf(
        Bank("CIB", listOf("cib", "commercial international bank", "البنك التجاري الدولي", "التجاري الدولي")),
        Bank("البنك الأهلي المصري", listOf("nbe", "national bank of egypt", "الأهلي المصري", "الاهلي المصري", "al ahli")),
        Bank("بنك مصر", listOf("banque misr", "banquemisr", "بنك مصر")),
        Bank("بنك القاهرة", listOf("banque du caire", "bdc", "بنك القاهرة")),
        Bank("AlexBank", listOf("alexbank", "alex bank", "بنك الإسكندرية", "بنك الاسكندرية")),
        Bank("QNB", listOf("qnb", "qatar national bank")),
        Bank("HSBC", listOf("hsbc")),
        Bank("AAIB", listOf("aaib", "arab african international bank", "البنك العربي الأفريقي")),
        Bank("FABMISR", listOf("fabmisr", "first abu dhabi bank", "بنك أبوظبي الأول")),
        Bank("ADIB", listOf("adib", "abu dhabi islamic bank", "أبوظبي الإسلامي")),
        Bank("SAIB", listOf("saib", "societe arabe internationale")),
        Bank("EDBE", listOf("edbe", "export development bank")),
        Bank("EG Bank", listOf("eg bank", "egbank", "المصري الخليجي")),
        Bank("Mashreq", listOf("mashreq", "المشرق")),
        Bank("NBK", listOf("nbk", "national bank of kuwait", "الكويت الوطني")),
        Bank("Emirates NBD", listOf("emirates nbd", "enbd", "الإمارات دبي الوطني")),
        Bank("ADCB", listOf("adcb", "أبوظبي التجاري")),
        Bank("Credit Agricole", listOf("credit agricole", "كريدي أجريكول")),
        Bank("Arab Bank", listOf("arab bank", "البنك العربي")),
        Bank("Housing and Development Bank", listOf("hdb", "housing and development", "الإسكان والتعمير")),
        Bank("United Bank", listOf("united bank", "المصرف المتحد")),
        Bank("InstaPay", listOf("instapay", "انستاباي", "إنستاباي")),
        Bank("Vodafone Cash", listOf("vodafone cash", "vodafonecash", "فودافون كاش")),
        Bank("Etisalat Cash", listOf("etisalat cash", "اتصالات كاش")),
        Bank("Orange Cash", listOf("orange cash", "اورنج كاش", "أورنج كاش")),
        Bank("WE Pay", listOf("we pay", "wepay", "we cash")),
        Bank("Fawry", listOf("fawry", "فوري")),
        Bank("Meeza", listOf("meeza", "ميزة")),
        Bank("Telda", listOf("telda", "تيلدا")),
        Bank("ValU", listOf("valu", "فاليو")),
        Bank("Sympl", listOf("sympl", "سيمبل")),
        Bank("Contact", listOf("contact credit", "كونتاكت")),
    )

    /** The bank named by a sender address such as "CIB", "NBE" or "InstaPay". */
    fun fromSender(sender: String): String? {
        val haystack = sender.lowercase().trim()
        if (haystack.isEmpty()) return null
        return banks.firstOrNull { bank ->
            bank.tokens.any { token -> haystack.contains(token) }
        }?.display
    }

    /** The bank named anywhere in a header line or a message body. */
    fun fromText(text: String): String? {
        val haystack = text.lowercase()
        if (haystack.isBlank()) return null
        return banks.firstOrNull { bank ->
            bank.tokens.any { token -> haystack.contains(token) }
        }?.display
    }

    /** Every bank name this app can recognise, for the settings and privacy text. */
    fun knownBanks(): List<String> = banks.map { it.display }
}
