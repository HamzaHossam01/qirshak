package com.qirshak.app.domain.ocr

/**
 * ترتيب النص اللي بيطلع من موديل OCR.
 *
 * الموديل بيمشي على الصورة من الشمال لليمين، فبيطلع الكلام العربي بترتيب بصري:
 * «مقر نامتئالا ةقاطب» بدل «بطاقة الائتمان رقم». الدالة دي بترجّعه لترتيبه المنطقي،
 * من غير ما تبوّظ الأرقام والكلام اللاتيني اللي جوه السطر.
 */
object OcrTextOrder {

    fun toLogical(visual: String): String {
        if (visual.isEmpty()) return visual
        val chars = visual.toCharArray()
        // 1) اقلب السطر كله
        chars.reverse()
        // 2) اقلب كل مقطع لاتيني/أرقام تاني، لأنه كان مظبوط أصلاً
        var i = 0
        while (i < chars.size) {
            if (isLtr(chars[i])) {
                var j = i
                while (j < chars.size && isLtr(chars[j])) j++
                reverseRange(chars, i, j - 1)
                i = j
            } else {
                i++
            }
        }
        return String(chars)
    }

    private fun reverseRange(chars: CharArray, from: Int, to: Int) {
        var a = from
        var b = to
        while (a < b) {
            val t = chars[a]
            chars[a] = chars[b]
            chars[b] = t
            a++
            b--
        }
    }

    private fun isLtr(ch: Char): Boolean {
        if (ch.isDigit()) return true
        return when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT,
            Character.DIRECTIONALITY_EUROPEAN_NUMBER,
            Character.DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR,
            Character.DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR,
            -> true
            else -> ch in 'a'..'z' || ch in 'A'..'Z'
        }
    }
}
