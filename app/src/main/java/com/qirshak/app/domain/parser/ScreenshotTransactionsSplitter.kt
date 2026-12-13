package com.qirshak.app.domain.parser

/** One message-sized piece of text found in a screenshot, with the bank it seems to come from. */
data class ScreenshotBlock(val text: String, val bankName: String?)

/**
 * Turns the text Tesseract reads out of one screenshot of several bank messages into separate
 * messages, so each one can be parsed on its own. Works offline and never guesses silently:
 * anything it cannot split cleanly is still returned as a block, and the parser decides whether
 * it is a transaction or noise.
 */
object ScreenshotTransactionsSplitter {

    private val amountRegex = Regex(
        """(?i)(?:[0-9٠-٩]+(?:[.,٫٬][0-9٠-٩]{1,3})*(?:[.,٫٬][0-9٠-٩]{1,2})?)\s*(?:egp|le|l\.e|جنيه|ج\.م|جم|usd|\$|sar|aed|eur|€)""",
    )

    private val keywordRegex = Regex(
        """(?i)(?:خصم|مشتريات|شراء|سحب|دفع|تحويل|سداد|إيداع|ايداع|استلمت|راتب|استرداد|مرتب|""" +
            """debited|debit|purchase|withdrawn|spent|paid|credited|credit|deposit|received|refund|\bpos\b|\batm\b)""",
    )

    /** Chrome around a phone screenshot: status bar, header, timestamps, date separators. */
    private val noiseLine = Regex(
        """^(?:\d{1,2}:\d{2}(?:\s?[ap]\.?m\.?)?|\d{1,3}\s?%|5g|4g|3g|lte|wi-?fi|رسائل|الرسائل|sms|mms|""" +
            """اليوم|أمس|امس|today|yesterday|\+?\d{1,6})$""",
        RegexOption.IGNORE_CASE,
    )

    fun split(ocrText: String): List<ScreenshotBlock> {
        val lines = ocrText.lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() && !noiseLine.matches(it) }

        val blocks = mutableListOf<ScreenshotBlock>()
        val buffer = StringBuilder()
        var bank: String? = null

        fun flush() {
            val text = buffer.toString().trim()
            if (text.isNotEmpty()) {
                val named = bank ?: BankDirectory.fromText(text)
                blocks += ScreenshotBlock(text, named)
            }
            buffer.setLength(0)
        }

        for (line in lines) {
            val hasAmount = amountRegex.containsMatchIn(line)
            val startsMessage = hasAmount && keywordRegex.containsMatchIn(line)
            val headerBank = if (!hasAmount && line.length <= 40) {
                BankDirectory.fromSender(line) ?: BankDirectory.fromText(line)
            } else {
                null
            }
            when {
                headerBank != null && !startsMessage -> {
                    flush()
                    bank = headerBank
                }
                startsMessage -> {
                    flush()
                    buffer.append(line)
                }
                else -> {
                    // Every line belongs to the message being built, including the first one:
                    // a bank message can open with a greeting before the amount appears, and
                    // dropping that line would drop the whole message.
                    if (buffer.isNotEmpty()) buffer.append(' ')
                    buffer.append(line)
                }
            }
        }
        flush()

        // A screenshot of a conversation often repeats the same message in a preview bubble.
        return blocks.distinctBy { it.text.lowercase().replace(Regex("\\s+"), " ") }
    }
}
