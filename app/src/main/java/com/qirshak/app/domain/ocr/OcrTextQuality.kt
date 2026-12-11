package com.qirshak.app.domain.ocr

/**
 * Decides whether an OCR pass actually read something, so the screen can try the
 * other engine instead of handing the user an empty parse.
 *
 * Counting letters rather than characters matters: the Latin engine happily
 * returns stray digits and punctuation from an Arabic receipt, which looks like
 * output but carries no merchant or item names.
 */
object OcrTextQuality {

    const val MIN_LETTERS = 8

    fun letterCount(text: String?): Int = text?.count { it.isLetter() } ?: 0

    fun hasEnoughText(text: String?, minLetters: Int = MIN_LETTERS): Boolean =
        letterCount(text) >= minLetters
}
