package com.qirshak.app.data.local

import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.TransactionType

object DefaultSeedData {

    val defaultCategories: List<CategoryEntity> = listOf(
        // Expense Categories (IDs 1..16)
        CategoryEntity(id = 1, name = "أكل ومطاعم", icon = "restaurant", colorHex = "#E06D44", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 2, name = "بقالة وسوبرماركت", icon = "shopping_cart", colorHex = "#2E8B57", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 3, name = "مواصلات", icon = "directions_car", colorHex = "#3B82F6", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 4, name = "بنزين", icon = "local_gas_station", colorHex = "#D97706", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 5, name = "فواتير", icon = "receipt_long", colorHex = "#0EA5E9", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 6, name = "موبايل وإنترنت", icon = "wifi", colorHex = "#6366F1", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 7, name = "إيجار", icon = "home", colorHex = "#8B5CF6", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 8, name = "صحة وصيدلية", icon = "medical_services", colorHex = "#EC4899", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 9, name = "تعليم", icon = "school", colorHex = "#14B8A6", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 10, name = "ترفيه واشتراكات", icon = "movie", colorHex = "#F43F5E", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 11, name = "ملابس", icon = "checkroom", colorHex = "#A855F7", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 12, name = "هدايا وصدقات", icon = "volunteer_activism", colorHex = "#10B981", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 13, name = "أقساط", icon = "calendar_month", colorHex = "#B45309", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 14, name = "تحويلات", icon = "swap_horiz", colorHex = "#0284C7", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 15, name = "سحب نقدي", icon = "atm", colorHex = "#475569", isDefault = true, type = TransactionType.EXPENSE),
        CategoryEntity(id = 16, name = "أخرى", icon = "category", colorHex = "#64748B", isDefault = true, type = TransactionType.EXPENSE),
        // Income Categories (IDs 17..19)
        CategoryEntity(id = 17, name = "مرتب", icon = "payments", colorHex = "#059669", isDefault = true, type = TransactionType.INCOME),
        CategoryEntity(id = 18, name = "تحويل وارد", icon = "call_received", colorHex = "#0D9488", isDefault = true, type = TransactionType.INCOME),
        CategoryEntity(id = 19, name = "دخل إضافي", icon = "savings", colorHex = "#65A30D", isDefault = true, type = TransactionType.INCOME),
    )

    val defaultAccounts: List<AccountEntity> = listOf(
        AccountEntity(id = 1, name = "نقدي", last4 = null, currency = "EGP"),
        AccountEntity(id = 2, name = "بنك", last4 = null, currency = "EGP"),
        AccountEntity(id = 3, name = "محفظة إلكترونية", last4 = null, currency = "EGP"),
    )

    val defaultSmsPatterns: List<SmsPatternEntity> = listOf(
        SmsPatternEntity(
            id = 1,
            senderId = "CIB",
            regex = """(?i)(?:debited|purchase|تم خصم|عملية شراء).*?([0-9٠-٩.,]+)\s*(EGP|جنيه|ج\.م|USD).*?(?:at|لدى|من)\s+([^\n.,]+)""",
            fieldsMapping = """{"amount":1,"currency":2,"merchant":3,"type":"EXPENSE"}""",
            enabled = true,
        ),
        SmsPatternEntity(
            id = 2,
            senderId = "NBE",
            regex = """(?i)(?:تم خصم|شراء|سحب).*?([0-9٠-٩.,]+)\s*(EGP|جنيه|ج\.م).*?(?:من|لدى)\s+([^\n.,]+)""",
            fieldsMapping = """{"amount":1,"currency":2,"merchant":3,"type":"EXPENSE"}""",
            enabled = true,
        ),
        SmsPatternEntity(
            id = 3,
            senderId = "InstaPay",
            regex = """(?i)(?:تم تحويل|تم استلام|sent|received).*?([0-9٠-٩.,]+)\s*(EGP|جنيه|ج\.م)""",
            fieldsMapping = """{"amount":1,"currency":2,"type":"AUTO"}""",
            enabled = true,
        ),
        SmsPatternEntity(
            id = 4,
            senderId = "VodafoneCash",
            regex = """(?i)(?:تم تحويل|تم خصم|تم استلام|دفع).*?([0-9٠-٩.,]+)\s*(?:جنيه|ج\.م|EGP)""",
            fieldsMapping = """{"amount":1,"type":"AUTO"}""",
            enabled = true,
        ),
    )
}
