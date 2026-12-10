package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.dao.MerchantRuleDao
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.local.entity.TransactionType

class SmartCategorizer(
    private val merchantRuleDao: MerchantRuleDao? = null,
) {
    /**
     * Built-in Egyptian merchant and keyword dictionary mapped to default category IDs.
     */
    private val egyptianKeywordMap: List<Pair<List<String>, Long>> = listOf(
        // 1: أكل ومطاعم
        listOf(
            "مطعم", "كافيه", "قهوة", "cafe", "coffee", "restaurant", "طلبات", "talabat",
            "elmenus", "المنيو", "ماكدونالدز", "mcdonald", "كنتاكي", "kfc", "بازوكا",
            "ستاربكس", "starbucks", "costa", "cilantro", "سيلانترو", "بيتزا", "pizza",
            "برجر", "burger", "شاورما", "كشري", "فول", "فطار", "غدا", "عشا", "حلويات",
            "العبد", "لابوار", "tseppas", "breadfast", "بريدفاست", "عصير"
        ) to 1L,
        // 2: بقالة وسوبرماركت
        listOf(
            "كارفور", "carrefour", "سبينيس", "spinneys", "هايبر", "hyper", "كازيون",
            "kazyon", "بيم", "bim", "مترو ماركت", "metro market", "فتح الله", "fathalla",
            "أوسكار", "oscar", "سعودي", "seoudi", "جورميه", "gourmet", "سوبرماركت",
            "supermarket", "بقالة", "خضار", "فاكهة", "لبن", "عيش", "فرن", "محمصه", "ألفا ماركت"
        ) to 2L,
        // 3: مواصلات
        listOf(
            "أوبر", "uber", "كريم", "careem", "indrive", "إندرايف", "سويفل", "swvl",
            "مواصلات", "تاكسي", "ميكروباص", "مترو الانفاق", "مترو الأنفاق", "قطار", "أتوبيس",
            "didi", "ديدي", "باركنج", "parking", "كارتة"
        ) to 3L,
        // 4: بنزين
        listOf(
            "بنزين", "سولار", "توتال", "total", "chillout", "شيل أوت", "وطنية", "wataniya",
            "موبيل", "mobil", "تعاون", "التعاون", "شيل", "shell", "غاز طبيعي سيارة", "cargas",
            "طاقة", "taqa", "إمارات مصر", "misr petroleum", "بنزينة", "وقود"
        ) to 4L,
        // 14: تحويلات (checked before mobile/telecom so Vodafone Cash / InstaPay maps to transfers)
        listOf(
            "تحويل", "transfer", "instapay", "إنستاباي", "انستاباي", "ipn", "vodafone cash",
            "فودافون كاش", "محفظة", "wallet"
        ) to 14L,
        // 15: سحب نقدي
        listOf("سحب نقدي", "atm", "ماكينة", "صراف", "cash withdrawal", "withdrawal") to 15L,
        // 6: موبايل وإنترنت (checked before generic bills so "Vodafone Bill" maps to telecom)
        listOf(
            "فودافون", "vodafone", "أورنج", "orange", "اتصالات", "etisalat", "وي",
            "telecom egypt", "internet", "إنترنت", "انترنت", "باقة", "شحن رصيد", "موبايل",
            "adsl", "fiber", "we pay"
        ) to 6L,
        // 5: فواتير
        listOf(
            "كهرباء", "electric", "غاز", "بتروتريد", "petrotrade", "مياه", "water",
            "فاتورة", "bill", "شحن عداد", "نور", "صيانة", "فوري", "fawry", "aman", "أمان"
        ) to 5L,
        // 7: إيجار
        listOf("إيجار", "ايجار", "rent", "سكن", "شقة", "عقار") to 7L,
        // 8: صحة وصيدلية
        listOf(
            "صيدلية", "pharmacy", "العزبي", "ezaby", "19011", "سيف", "seif", "رشدي",
            "roshdy", "دواء", "علاج", "مستشفى", "hospital", "دكتور", "عيادة", "clinic",
            "معمل", "المختبر", "البرج", "تحليل", "أشعة", "أسنان"
        ) to 8L,
        // 9: تعليم
        listOf(
            "مدرسة", "school", "جامعة", "university", "كورس", "course", "udemy", "coursera",
            "كتاب", "كتب", "مكتبة", "سمير وعلي", "دروس", "تعليم", "حضانة", "مصاريف دراسة"
        ) to 9L,
        // 10: ترفيه واشتراكات
        listOf(
            "نتفلكس", "netflix", "سبوتيفاي", "spotify", "شاهد", "shahid", "watchit",
            "سينما", "cinema", "اشتراك", "subscription", "youtube", "apple", "google play",
            "steam", "playstation", "ألعاب", "خروجة", "نادي", "جيم", "gym"
        ) to 10L,
        // 11: ملابس
        listOf(
            "ملابس", "هدوم", "zara", "زارا", "lc waikiki", "وايكيكي", "defacto", "ديفاكتو",
            "h&m", "pull&bear", "bershka", "nike", "adidas", "أديداس", "نايك", "حذاء",
            "جزمة", "شنطة", "قطونيل", "mobaco", "concrete", "توكيل"
        ) to 11L,
        // 12: هدايا وصدقات
        listOf(
            "هدية", "هدايا", "gift", "صدقة", "زكاة", "تبرع", "charity", "رسالة", "مصر الخير",
            "بهية", "57357", "أهل مصر", "نقطة"
        ) to 12L,
        // 13: أقساط
        listOf(
            "قسط", "أقساط", "اقساط", "installment", "valu", "فاليو", "sympl", "سيمبل",
            "souhoola", "سهولة", "forsan", "حالا", "halan", "تمويل"
        ) to 13L,
    )

    private val incomeKeywordMap: List<Pair<List<String>, Long>> = listOf(
        listOf("مرتب", "راتب", "salary", "payroll", "قبض", "مكافأة", "حافز") to 17L,
        listOf("تحويل وارد", "استلام", "credited", "deposit", "إيداع", "ايداع", "حوالة", "instapay") to 18L,
    )

    suspend fun suggestCategory(
        merchantOrText: String,
        type: TransactionType,
        rulesOverride: List<MerchantRuleEntity>? = null,
    ): Long {
        val text = merchantOrText.trim().lowercase()
        val rules = rulesOverride ?: merchantRuleDao?.getAllSnapshot().orEmpty()

        // Tier 1: USER rules
        val userRules = rules.filter { it.source == RuleSource.USER }
        findMatchingRule(text, userRules)?.let { return it.categoryId }

        // Tier 2: LEARNED rules
        val learnedRules = rules.filter { it.source == RuleSource.LEARNED }
        findMatchingRule(text, learnedRules)?.let { return it.categoryId }

        // Tier 3: Built-in Egyptian dictionary
        return suggestFromDictionary(text, type)
    }

    fun suggestFromDictionary(rawText: String, type: TransactionType): Long {
        val text = rawText.lowercase()
        if (type == TransactionType.INCOME) {
            for ((keywords, categoryId) in incomeKeywordMap) {
                if (keywords.any { text.contains(it) }) return categoryId
            }
            return 19L // دخل إضافي
        }
        for ((keywords, categoryId) in egyptianKeywordMap) {
            if (keywords.any { text.contains(it) }) return categoryId
        }
        return 16L // أخرى
    }

    private fun findMatchingRule(text: String, rules: List<MerchantRuleEntity>): MerchantRuleEntity? {
        if (text.isBlank()) return null
        return rules.firstOrNull { rule ->
            val pattern = rule.pattern.trim()
            if (pattern.isEmpty()) false
            else if (rule.isRegex) {
                runCatching { Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(text) }
                    .getOrDefault(false)
            } else {
                text.contains(pattern.lowercase())
            }
        }
    }

    /**
     * Records a user category correction. If applyToAll is true, saves a USER rule immediately.
     * Otherwise tracks hits; after 2 corrections for the same merchant, promotes to LEARNED rule.
     */
    suspend fun recordMerchantEdit(
        merchant: String,
        newCategoryId: Long,
        applyToAll: Boolean,
    ): Boolean {
        val clean = merchant.trim()
        if (clean.length < 2 || merchantRuleDao == null) return false
        val existing = merchantRuleDao.findByExactPattern(clean)
        if (applyToAll) {
            if (existing != null) {
                merchantRuleDao.update(
                    existing.copy(
                        categoryId = newCategoryId,
                        source = RuleSource.USER,
                        hits = existing.hits + 1,
                    )
                )
            } else {
                merchantRuleDao.insert(
                    MerchantRuleEntity(
                        pattern = clean,
                        categoryId = newCategoryId,
                        source = RuleSource.USER,
                        hits = 1,
                    )
                )
            }
            return true
        } else {
            if (existing != null && existing.categoryId == newCategoryId) {
                val nextHits = existing.hits + 1
                val promoted = if (nextHits >= 2 && existing.source != RuleSource.USER) {
                    RuleSource.LEARNED
                } else {
                    existing.source
                }
                merchantRuleDao.update(existing.copy(hits = nextHits, source = promoted))
                return promoted == RuleSource.LEARNED
            } else if (existing == null) {
                // First edit stored with hits = 1 as pending candidate; 2nd edit promotes to LEARNED
                merchantRuleDao.insert(
                    MerchantRuleEntity(
                        pattern = clean,
                        categoryId = newCategoryId,
                        source = RuleSource.LEARNED,
                        hits = 1,
                    )
                )
            } else {
                merchantRuleDao.update(
                    existing.copy(
                        categoryId = newCategoryId,
                        hits = 1,
                        source = RuleSource.LEARNED,
                    )
                )
            }
            return false
        }
    }
}
