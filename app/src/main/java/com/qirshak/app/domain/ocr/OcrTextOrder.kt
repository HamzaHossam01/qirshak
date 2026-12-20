package com.qirshak.app.domain.ocr

/**
 * ترتيب النص اللي بيطلع من موديل OCR.
 *
 * الموديل بيمشي على الصورة من الشمال لليمين، فبيطلع الكلام العربي بترتيب بصري:
 * «مقر نامتئالا ةقاطب» بدل «بطاقة الائتمان رقم». الدالة دي بترجّعه لترتيبه المنطقي:
 * بتقلب ترتيب الكلمات، وبعدين بتقلب حروف الكلمة العربية بس، عشان الأرقام
 * والكلام اللاتيني يفضلوا زي ما هما.
 *
 * سطر مفيهوش ولا حرف عربي (إنجليزي أو أرقام بس) بيرجع زي ما هو، لأن ترتيبه أصلاً صح.
 */
object OcrTextOrder {

    fun toLogical(visual: String): String {
        if (visual.isEmpty()) return visual
        if (!containsArabic(visual)) return visual

        val parts = ArrayList<String>()
        var i = 0
        while (i < visual.length) {
            var j = i
            if (visual[i] == ' ' || visual[i] == '\t') {
                while (j < visual.length && (visual[j] == ' ' || visual[j] == '\t')) j++
            } else {
                while (j < visual.length && visual[j] != ' ' && visual[j] != '\t') j++
            }
            parts.add(visual.substring(i, j))
            i = j
        }

        val logical = StringBuilder(visual.length)
        for (part in parts.asReversed()) {
            logical.append(if (containsArabic(part)) part.reversed() else part)
        }
        return logical.toString()
    }

    /** حرف عربي أصلي أو بشكل من الأشكال التقديمية اللي بيطلع بيها الـOCR. */
    private fun containsArabic(text: String): Boolean {
        for (ch in text) {
            if (ch in '\u0600'..'\u06FF' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF') {
                return true
            }
        }
        return false
    }
}
