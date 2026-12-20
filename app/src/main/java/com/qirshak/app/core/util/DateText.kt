package com.qirshak.app.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** تنسيق التواريخ في الشاشات في مكان واحد. */
object DateText {
    fun dayMonth(timestamp: Long): String =
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestamp))

    fun dayMonthYear(timestamp: Long): String =
        SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestamp))
}
