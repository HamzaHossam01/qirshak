package com.qirshak.app.core.util

import com.qirshak.app.data.preferences.UserPreferences

/**
 * مكان واحد لتنسيق المبالغ في الشاشات: الجنيه المصري وأرقام المستخدم.
 * أي شاشة عايزة تعرض مبلغ بتنادي هنا، بدل ما كل شاشة تكرّر نفس النداء.
 */
fun egpText(amountMinor: Long, prefs: UserPreferences): String =
    NumberFormatter.formatMinorAmount(amountMinor, "EGP", prefs.useArabicDigits)
