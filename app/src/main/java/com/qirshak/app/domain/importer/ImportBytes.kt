package com.qirshak.app.domain.importer

/**
 * فحص نوع ملف الاستيراد من أول بايتاته، مش من امتداد الاسم:
 * المستخدم ممكن يختار ملف من مكان بيغيّر الامتداد، والبايتات هي الحقيقة.
 */
object ImportBytes {

    fun isZip(bytes: ByteArray): Boolean =
        bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()

    /** ملفات إكسل القديمة (xls) بتبدأ بتوقيع OLE، ومفيش دعم ليها فبنقولها للمستخدم بوضوح. */
    fun isOldExcel(bytes: ByteArray): Boolean {
        val signature = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte(),
        )
        if (bytes.size < signature.size) return false
        return signature.indices.all { bytes[it] == signature[it] }
    }

    fun isPdf(bytes: ByteArray): Boolean =
        bytes.size > 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()

    fun isImage(bytes: ByteArray): Boolean {
        val jpeg = bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
        val png = bytes.size > 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        return jpeg || png
    }

    /** أصغر inSampleSize يخلّي أطول ضلع في الصورة ≤ [maxSide]، بدل فك صورة كاملة في الذاكرة. */
    fun sampleSizeFor(width: Int, height: Int, maxSide: Int): Int {
        if (maxSide <= 0 || width <= 0 || height <= 0) return 1
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / sample > maxSide) sample *= 2
        return sample
    }
}
