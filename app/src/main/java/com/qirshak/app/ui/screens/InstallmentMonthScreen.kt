package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.installment.InstallmentItemStatus
import com.qirshak.app.domain.installment.InstallmentMonthItem
import com.qirshak.app.domain.installment.InstallmentMonthResult
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentMonthScreen(
    result: InstallmentMonthResult,
    prefs: UserPreferences,
    onMarkPaid: (Long) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val qirshakColors = LocalQirshakColors.current
    var selectedFilter by remember { mutableStateOf<InstallmentItemStatus?>(null) }

    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)

    val monthName = FiscalDateUtils.arabicMonthName(result.targetMonth.monthValue, isArabicUi)
    val yearStr = NumberFormatter.formatInt(result.targetMonth.year, prefs.useArabicDigits)

    val filteredItems = if (selectedFilter == null) {
        result.items
    } else {
        result.items.filter { it.status == selectedFilter }
    }

    Scaffold(
        modifier = modifier.testTag("installment_month_screen"),
        topBar = {
            DashTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_installment_month),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                result.items.isEmpty() && result.activeInstallmentsCount == 0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyStateCard(
                            title = stringResource(R.string.installment_month_empty_title),
                            subtitle = stringResource(R.string.installment_month_empty_desc),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Summary Hero Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CreditCard,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.inst_month_title, monthName, yearStr),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.inst_month_count, NumberFormatter.formatInt(result.items.size, prefs.useArabicDigits)),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.installment_month_total_due),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = maskOrAmount(result.totalDueThisMonthMinor),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.installment_month_remaining),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = maskOrAmount(result.remainingThisMonthMinor),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (result.remainingThisMonthMinor > 0L) MaterialTheme.colorScheme.primary else qirshakColors.income,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.installment_month_lifetime_balance),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        )
                                        Text(
                                            text = maskOrAmount(result.totalRemainingLifetimeBalanceMinor),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }

                                    if (result.overduePastMonthsMinor > 0L) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.installment_month_overdue_past),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = maskOrAmount(result.overduePastMonthsMinor),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Filter Chips Row
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedFilter == null,
                                    onClick = { selectedFilter = null },
                                    label = { Text(stringResource(R.string.label_all)) },
                                )
                                FilterChip(
                                    selected = selectedFilter == InstallmentItemStatus.OVERDUE,
                                    onClick = { selectedFilter = if (selectedFilter == InstallmentItemStatus.OVERDUE) null else InstallmentItemStatus.OVERDUE },
                                    label = { Text(stringResource(R.string.inst_filter_overdue)) },
                                )
                                FilterChip(
                                    selected = selectedFilter == InstallmentItemStatus.UPCOMING,
                                    onClick = { selectedFilter = if (selectedFilter == InstallmentItemStatus.UPCOMING) null else InstallmentItemStatus.UPCOMING },
                                    label = { Text(stringResource(R.string.inst_filter_upcoming)) },
                                )
                                FilterChip(
                                    selected = selectedFilter == InstallmentItemStatus.PAID,
                                    onClick = { selectedFilter = if (selectedFilter == InstallmentItemStatus.PAID) null else InstallmentItemStatus.PAID },
                                    label = { Text(stringResource(R.string.inst_filter_paid)) },
                                )
                            }
                        }

                        // Items list
                        if (filteredItems.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = stringResource(R.string.installment_month_empty_title),
                                    subtitle = stringResource(R.string.installment_month_empty_desc),
                                )
                            }
                        } else {
                            items(filteredItems, key = { it.installmentId }) { item ->
                            val dueDateStr = "${NumberFormatter.formatInt(item.dueDay, prefs.useArabicDigits)} $monthName"
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.inst_due_date, dueDateStr),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = maskOrAmount(item.amountMinor),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = when (item.status) {
                                                    InstallmentItemStatus.PAID -> qirshakColors.income.copy(alpha = 0.18f)
                                                    InstallmentItemStatus.OVERDUE -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                                                    InstallmentItemStatus.UPCOMING -> MaterialTheme.colorScheme.secondaryContainer
                                                },
                                            ) {
                                                Text(
                                                    text = stringResource(when (item.status) {
                                                        InstallmentItemStatus.OVERDUE -> R.string.inst_filter_overdue
                                                        InstallmentItemStatus.UPCOMING -> R.string.inst_filter_upcoming
                                                        InstallmentItemStatus.PAID -> R.string.inst_filter_paid
                                                    }),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (item.status) {
                                                        InstallmentItemStatus.PAID -> qirshakColors.income
                                                        InstallmentItemStatus.OVERDUE -> MaterialTheme.colorScheme.error
                                                        InstallmentItemStatus.UPCOMING -> MaterialTheme.colorScheme.onSecondaryContainer
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.inst_months_left, NumberFormatter.formatInt(item.monthsRemaining, prefs.useArabicDigits), NumberFormatter.formatInt(item.totalMonths, prefs.useArabicDigits)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )

                                        if (item.status != InstallmentItemStatus.PAID) {
                                            Button(
                                                onClick = { onMarkPaid(item.installmentId) },
                                                modifier = Modifier.testTag("installment_month_pay_btn_${item.installmentId}"),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(stringResource(R.string.installment_month_action_pay))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
