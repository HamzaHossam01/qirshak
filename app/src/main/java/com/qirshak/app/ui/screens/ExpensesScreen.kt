package com.qirshak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.TransactionItemCard

@Composable
fun ExpensesScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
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

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            DashHeader(
                wordmark = stringResource(R.string.nav_expenses),
                date = stringResource(R.string.dash_count_of, NumberFormatter.formatInt(filtered.size, prefs.useArabicDigits)),
            ) {
                Text(
                    text = stringResource(R.string.dash_filter),
                    style = DashType.sectionAction,
                    color = LocalDashColors.current.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "بحث") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expenses_search_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedType == null && !onlyNeedsReview && selectedSource == null,
                            onClick = {
                                selectedType = null
                                onlyNeedsReview = false
                                selectedSource = null
                                selectedCategoryId = null
                            },
                            label = { Text(stringResource(R.string.all)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedType == TransactionType.EXPENSE,
                            onClick = {
                                selectedType = if (selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            },
                            label = { Text(stringResource(R.string.expense)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedType == TransactionType.INCOME,
                            onClick = {
                                selectedType = if (selectedType == TransactionType.INCOME) null else TransactionType.INCOME
                            },
                            label = { Text(stringResource(R.string.income)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyNeedsReview,
                            onClick = { onlyNeedsReview = !onlyNeedsReview },
                            label = { Text("تحتاج مراجعة") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedSource == TransactionSource.NOTIFICATION,
                            onClick = {
                                selectedSource = if (selectedSource == TransactionSource.NOTIFICATION) null else TransactionSource.NOTIFICATION
                            },
                            label = { Text("إشعارات") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedSource == TransactionSource.SMS,
                            onClick = {
                                selectedSource = if (selectedSource == TransactionSource.SMS) null else TransactionSource.SMS
                            },
                            label = { Text("رسايل") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedSource == TransactionSource.VOICE,
                            onClick = {
                                selectedSource = if (selectedSource == TransactionSource.VOICE) null else TransactionSource.VOICE
                            },
                            label = { Text("صوت") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedSource == TransactionSource.RECEIPT,
                            onClick = {
                                selectedSource = if (selectedSource == TransactionSource.RECEIPT) null else TransactionSource.RECEIPT
                            },
                            label = { Text("فواتير") },
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(cat.name) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "مفيش عمليات مطابقة",
                        subtitle = "جرب تغيّر الفلتر أو تسجل عملية جديدة من زر (+).",
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "النتائج: ${NumberFormatter.formatInt(filtered.size, prefs.useArabicDigits)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(filtered, key = { it.id }) { tx ->
                        TransactionItemCard(
                            tx = tx,
                            category = catMap[tx.categoryId],
                            account = accMap[tx.accountId],
                            prefs = prefs,
                            onClick = { onOpenTransaction(tx.id) },
                        )
                    }
                }
            }
        }
    }
}
