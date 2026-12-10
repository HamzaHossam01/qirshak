package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.TransactionType

data class ParsedStatementRow(
    val rawIndex: Int,
    val timestamp: Long,
    val amountMinor: Long,
    val currency: String = "EGP",
    val type: TransactionType = TransactionType.EXPENSE,
    val merchant: String,
    val note: String = "",
    val suggestedCategoryId: Long,
    val isDuplicate: Boolean = false,
    val isSelected: Boolean = !isDuplicate,
)

data class StatementParseResult(
    val rows: List<ParsedStatementRow>,
    val totalCount: Int,
    val duplicateCount: Int,
    val errors: List<String> = emptyList(),
)

data class ParsedTransaction(
    val date: Long,
    val amount: Long,
    val description: String,
    val suggestedCategory: Long,
    val isExpense: Boolean,
    val rawLine: String,
) {
    fun toParsedStatementRow(index: Int, isDuplicate: Boolean = false): ParsedStatementRow {
        return ParsedStatementRow(
            rawIndex = index,
            timestamp = date,
            amountMinor = amount,
            currency = "EGP",
            type = if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME,
            merchant = description,
            note = "",
            suggestedCategoryId = suggestedCategory,
            isDuplicate = isDuplicate,
            isSelected = !isDuplicate,
        )
    }
}
