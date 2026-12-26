package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.dialogTestTags
import com.qirshak.app.ui.components.ConfirmDeleteDialog
import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.rememberNotificationPermissionRequester
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.viewmodel.BudgetProgressUi
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    budgets: List<BudgetProgressUi>,
    categories: List<CategoryEntity>,
    prefs: UserPreferences,
    initialEditBudgetId: Long? = null,
    onConsumeEditBudgetId: () -> Unit = {},
    onSaveBudget: (categoryId: Long?, limitMinor: Long, rollover: Boolean, existingId: Long) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    FeatureIntroDialog(FeatureIntros.BUDGETS)
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BudgetEntity?>(null) }
    val qirshakColors = LocalQirshakColors.current
    val requestNotificationPermission = rememberNotificationPermissionRequester()

    LaunchedEffect(initialEditBudgetId, budgets) {
        if (initialEditBudgetId != null && initialEditBudgetId > 0L) {
            val found = budgets.firstOrNull { it.budget.id == initialEditBudgetId }?.budget
            if (found != null) {
                editingBudget = found
                showAddEditDialog = true
                onConsumeEditBudgetId()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DashHeader(
                    wordmark = stringResource(R.string.nav_budgets),
                    date = stringResource(R.string.budgets_count, NumberFormatter.formatInt(budgets.size, prefs.useArabicDigits)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.add_budget),
                        tint = LocalDashColors.current.accent,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .clickable {
                                editingBudget = null
                                showAddEditDialog = true
                            }
                            .testTag("add_budget_btn")
                            .padding(4.dp),
                    )
                }
            }

            if (budgets.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.bud_empty_title),
                        subtitle = stringResource(R.string.bud_empty_subtitle),
                    )
                }
            } else {
                items(budgets, key = { it.budget.id }) { item ->
                    val pct = (item.ratio * 100f).toDouble()
                    val barColor = when {
                        item.ratio >= 1.0f -> qirshakColors.expense
                        item.ratio >= 0.8f -> qirshakColors.warning
                        else -> LocalDashColors.current.accent
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingBudget = item.budget
                                showAddEditDialog = true
                            },
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (item.rolloverBonusEgpMinor > 0L) {
                                        Text(
                                            text = stringResource(R.string.bud_rollover, NumberFormatter.formatMinorAmount(item.rolloverBonusEgpMinor, "EGP", prefs.useArabicDigits)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = qirshakColors.income,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = NumberFormatter.formatPercent(pct, prefs.useArabicDigits),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = barColor,
                                    )
                                    IconButton(onClick = {
                                        editingBudget = item.budget
                                        showAddEditDialog = true
                                    }) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = stringResource(R.string.title_edit_budget),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteTarget = item.budget },
                                        modifier = Modifier.testTag("budget_delete_btn"),
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.bud_delete_cd),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { item.ratio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = barColor,
                                trackColor = qirshakColors.progressTrack,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.bud_spent, NumberFormatter.formatMinorAmount(item.spentEgpMinor, "EGP", prefs.useArabicDigits)),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = stringResource(R.string.bud_limit, NumberFormatter.formatMinorAmount(item.effectiveLimitEgpMinor, "EGP", prefs.useArabicDigits)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = "${stringResource(R.string.daily_remaining_prefix)} ${NumberFormatter.formatMinorAmount(item.remainingPerDayEgpMinor, "EGP", prefs.useArabicDigits)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        val expenseCats = remember(categories) { categories.filter { it.type == TransactionType.EXPENSE } }
        val target = editingBudget
        var selectedCatId by remember(target) { mutableStateOf(target?.categoryId) }
        var limitText by remember(target) {
            mutableStateOf(
                target?.monthlyLimit?.let {
                    String.format(Locale.US, "%.2f", it / 100.0).removeSuffix(".00")
                }.orEmpty(),
            )
        }
        var rollover by remember(target) { mutableStateOf(target?.rolloverEnabled ?: false) }

        AlertDialog(
            properties = inputSafeDialogProperties(limitText.isNotBlank()),

            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { showAddEditDialog = false },
            title = {
                Text(if (target != null) stringResource(R.string.title_edit_budget) else stringResource(R.string.add_budget))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text(stringResource(R.string.bud_limit_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_limit_input"),
                    )
                    Text(stringResource(R.string.bud_category), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedCatId == null,
                            onClick = { selectedCatId = null },
                            label = { Text(stringResource(R.string.bud_total_month)) },
                        )
                        expenseCats.take(10).forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.rollover_label), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = rollover, onCheckedChange = { rollover = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = NumberFormatter.parseAmountToMinor(limitText)
                        if (minor != null && minor > 0L) {
                            onSaveBudget(selectedCatId, minor, rollover, target?.id ?: 0L)
                            showAddEditDialog = false
                            requestNotificationPermission()
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_budget_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddEditDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    deleteTarget?.let { target ->
        val categoryName = categories.firstOrNull { it.id == target.categoryId }?.name
        ConfirmDeleteDialog(
            title = if (categoryName.isNullOrBlank()) {
                stringResource(R.string.confirm_delete_title)
            } else {
                stringResource(R.string.confirm_delete_named_title, categoryName)
            },
            message = stringResource(R.string.confirm_delete_message),
            confirmTag = "budget_delete_confirm_btn",
            onConfirm = {
                onDeleteBudget(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}
