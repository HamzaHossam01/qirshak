package com.qirshak.app.ui.screens

import java.math.BigDecimal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.domain.currency.CurrencyMath
import com.qirshak.app.domain.ledger.LedgerTotalsCalculator
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.DashChip
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashSearchField
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.TransactionItemCard

/** مبلغ بالجنيه من الأصغر وحدة (قرش) للنص اللي بيتعرض، بأرقام غربية زي باقي الفلوس. */
private fun egpText(amountMinor: Long, prefs: UserPreferences): String =
    NumberFormatter.formatMinorAmount(
        amountMinor = amountMinor,
        useArabicDigits = prefs.useArabicDigits,
    )

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
    ratesToEgp: Map<String, BigDecimal> = CurrencyMath.DEFAULT_RATES_TO_EGP,
    onDuplicateTransaction: ((TransactionEntity) -> Unit)? = null,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedSource by remember { mutableStateOf<TransactionSource?>(null) }
    var onlyNeedsReview by remember { mutableStateOf(false) }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val accMap = remember(accounts) { accounts.associateBy { it.id } }

    val filtered = remember(transactions, searchQuery, selectedType, selectedCategoryId, selectedSource, onlyNeedsReview) {
        val q = NumberFormatter.normalizeToLatinDigits(searchQuery.trim()).lowercase()
        transactions.filter { tx ->
            if (selectedType != null && tx.type != selectedType) return@filter false
            if (selectedCategoryId != null && tx.categoryId != selectedCategoryId) return@filter false
            if (selectedSource != null && tx.source != selectedSource) return@filter false
            if (onlyNeedsReview && !tx.needsReview) return@filter false
            if (q.isNotEmpty()) {
                val catName = catMap[tx.categoryId]?.name.orEmpty().lowercase()
                val amountMajor = (tx.amount / 100.0).toString()
                val matches = tx.merchant.lowercase().contains(q) ||
                    tx.note.lowercase().contains(q) ||
                    catName.contains(q) ||
                    amountMajor.contains(q)
                if (!matches) return@filter false
            }
            true
        }
    }

    // إجمالي اللي ظاهر بس: البحث والفلتر بيغيّروا الأرقام دي زي ما بيغيّروا القايمة.
    val totals = remember(filtered, ratesToEgp) {
        LedgerTotalsCalculator.totals(filtered, ratesToEgp)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            DashHeader(
                wordmark = stringResource(R.string.nav_expenses),
                date = stringResource(R.string.dash_count_of, NumberFormatter.formatInt(filtered.size, prefs.useArabicDigits)),
            )
            // السطر بيفضل ظاهر حتى لو الفلتر مارجّعش ولا حركة: الصفر معلومة، والغياب
            // بيبان كأن فيه حاجة بايظة.
            run {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                        .testTag("expenses_totals"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    run {
                        Text(
                            text = stringResource(
                                R.string.expenses_totals_out,
                                egpText(totals.expenseMinor, prefs),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalQirshakColors.current.expense,
                        )
                    }
                    run {
                        Text(
                            text = stringResource(
                                R.string.expenses_totals_in,
                                egpText(totals.incomeMinor, prefs),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalQirshakColors.current.income,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.expenses_totals_net,
                            egpText(totals.netMinor, prefs),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = LocalDashColors.current.ink2,
                    )
                    if (totals.convertedFromOtherCurrencies) {
                        Text(
                            text = stringResource(R.string.expenses_totals_converted),
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalDashColors.current.ink3,
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                DashSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    hint = stringResource(R.string.search_hint),
                    clearDescription = stringResource(R.string.cd_clear),
                    searchDescription = stringResource(R.string.cd_search),
                    modifier = Modifier.testTag("expenses_search_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashChip(
                        selected = selectedType == null && !onlyNeedsReview && selectedSource == null,
                        onClick = {
                            selectedType = null
                            onlyNeedsReview = false
                            selectedSource = null
                            selectedCategoryId = null
                        },
                        text = stringResource(R.string.all),
                    )
                    DashChip(
                        selected = selectedType == TransactionType.EXPENSE,
                        onClick = {
                            selectedType = if (selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                        },
                        text = stringResource(R.string.expense),
                    )
                    DashChip(
                        selected = selectedType == TransactionType.INCOME,
                        onClick = {
                            selectedType = if (selectedType == TransactionType.INCOME) null else TransactionType.INCOME
                        },
                        text = stringResource(R.string.income),
                    )
                    DashChip(
                        selected = onlyNeedsReview,
                        onClick = { onlyNeedsReview = !onlyNeedsReview },
                        text = stringResource(R.string.filter_needs_review),
                    )
                    DashChip(
                        selected = selectedSource == TransactionSource.NOTIFICATION,
                        onClick = {
                            selectedSource = if (selectedSource == TransactionSource.NOTIFICATION) null else TransactionSource.NOTIFICATION
                        },
                        text = stringResource(R.string.source_notification),
                    )
                    DashChip(
                        selected = selectedSource == TransactionSource.SMS,
                        onClick = {
                            selectedSource = if (selectedSource == TransactionSource.SMS) null else TransactionSource.SMS
                        },
                        text = stringResource(R.string.source_sms),
                    )
                    DashChip(
                        selected = selectedSource == TransactionSource.VOICE,
                        onClick = {
                            selectedSource = if (selectedSource == TransactionSource.VOICE) null else TransactionSource.VOICE
                        },
                        text = stringResource(R.string.source_voice),
                    )
                    DashChip(
                        selected = selectedSource == TransactionSource.RECEIPT,
                        onClick = {
                            selectedSource = if (selectedSource == TransactionSource.RECEIPT) null else TransactionSource.RECEIPT
                        },
                        text = stringResource(R.string.source_receipt),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    categories.forEach { cat ->
                        DashChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            text = cat.name,
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = stringResource(R.string.expenses_empty_title),
                        subtitle = stringResource(R.string.expenses_empty_sub),
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        TransactionItemCard(
                            tx = tx,
                            category = catMap[tx.categoryId],
                            account = accMap[tx.accountId],
                            prefs = prefs,
                            onClick = { onOpenTransaction(tx.id) },
                            onDuplicate = onDuplicateTransaction?.let { duplicate -> { duplicate(tx) } },
                        )
                    }
                }
            }
        }
    }
}
