package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.data.repository.ExchangeRateRepository
import com.qirshak.app.domain.currency.CurrencyCatalog
import com.qirshak.app.domain.currency.CurrencyInfo
import com.qirshak.app.domain.currency.CurrencyMath
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExchangeRatesScreen(
    rates: List<ExchangeRateCacheEntity>,
    isSyncing: Boolean,
    errorMessage: String?,
    prefs: UserPreferences,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAr = LocaleController.isArabicUi()
    val useDigitsAr = prefs.useArabicDigits && isAr
    val qirshakColors = LocalQirshakColors.current
    var searchQuery by remember { mutableStateOf("") }

    val cachedByCode = remember(rates) { rates.associateBy { it.code.uppercase() } }
    val latestFetchedAt = remember(rates) { rates.maxOfOrNull { it.fetchedAt } ?: 0L }
    val latestSource = remember(rates) { rates.firstOrNull()?.source }
    val latestRateDate = remember(rates) { rates.firstOrNull()?.rateDate }
    val isStale = remember(latestFetchedAt) {
        latestFetchedAt > 0L &&
            (System.currentTimeMillis() - latestFetchedAt) > ExchangeRateRepository.STALE_WARNING_THRESHOLD_MS
    }

    val (primaries, others) = remember(searchQuery, isAr) {
        CurrencyCatalog.groupedSections(searchQuery, isAr)
    }

    Scaffold(
        modifier = modifier.testTag("exchange_rates_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_exchange_rates)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fx_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_desc),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fx_refresh_btn"),
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.fx_refresh_desc),
                            )
                        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Status summary card
                item(key = "fx_status_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CurrencyExchange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = stringResource(R.string.fx_status_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.fx_currency_count,
                                            rates.size.coerceAtLeast(CurrencyMath.DEFAULT_RATES_TO_EGP.size),
                                            rates.size.coerceAtLeast(CurrencyMath.DEFAULT_RATES_TO_EGP.size),
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            val syncDateText = if (latestFetchedAt > 0L) {
                                FiscalDateUtils.formatArabicDate(
                                    epochMillis = latestFetchedAt,
                                    useArabicDigits = useDigitsAr,
                                    isArabic = isAr,
                                )
                            } else {
                                stringResource(R.string.fx_never_synced)
                            }
                            Text(
                                text = stringResource(R.string.fx_last_sync_label, syncDateText),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )

                            if (!latestSource.isNullOrBlank()) {
                                val datePart = latestRateDate?.takeIf { it.isNotBlank() } ?: syncDateText
                                Text(
                                    text = stringResource(R.string.fx_source_date_label, latestSource, datePart),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.fx_default_rates_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }

                            if (isStale) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = qirshakColors.warning.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fx_stale_warning_badge"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = qirshakColors.warning,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.fx_stale_warning),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onRefresh,
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fx_sync_now_btn"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSyncing) {
                                        stringResource(R.string.fx_syncing_label)
                                    } else {
                                        stringResource(R.string.fx_sync_now_btn)
                                    },
                                )
                            }
                        }
                    }
                }

                // Offline error banner if present
                if (!errorMessage.isNullOrBlank()) {
                    item(key = "fx_error_card") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fx_error_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        text = stringResource(R.string.fx_offline_banner, errorMessage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                                TextButton(
                                    onClick = onDismissError,
                                    modifier = Modifier.testTag("fx_error_dismiss_btn"),
                                ) {
                                    Text(stringResource(R.string.ok_label))
                                }
                            }
                        }
                    }
                }

                // Search bar
                item(key = "fx_search_row") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.currency_picker_search_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.clear_search_desc),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fx_search_input"),
                    )
                }

                if (primaries.isEmpty() && others.isEmpty()) {
                    item(key = "fx_empty_search") {
                        EmptyStateCard(
                            title = stringResource(R.string.currency_picker_empty_title),
                            subtitle = stringResource(R.string.currency_picker_empty_desc),
                        )
                    }
                } else {
                    if (primaries.isNotEmpty()) {
                        item(key = "fx_primary_header") {
                            Text(
                                text = stringResource(R.string.currency_picker_primary_section),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(primaries, key = { "fx_p_${it.code}" }) { info ->
                            ExchangeRateRowCard(
                                info = info,
                                cached = cachedByCode[info.code],
                                isArabic = isAr,
                                useDigitsAr = useDigitsAr,
                            )
                        }
                    }

                    if (others.isNotEmpty()) {
                        item(key = "fx_others_header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.currency_picker_all_section),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(others, key = { "fx_o_${it.code}" }) { info ->
                            ExchangeRateRowCard(
                                info = info,
                                cached = cachedByCode[info.code],
                                isArabic = isAr,
                                useDigitsAr = useDigitsAr,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExchangeRateRowCard(
    info: CurrencyInfo,
    cached: ExchangeRateCacheEntity?,
    isArabic: Boolean,
    useDigitsAr: Boolean,
) {
    val name = if (isArabic) info.nameAr else info.nameEn
    val fallbackRate = CurrencyMath.DEFAULT_RATES_TO_EGP[info.code]
    val rateToEgpBd = remember(cached, fallbackRate) {
        cached?.rateToEgp?.toBigDecimalOrNull() ?: fallbackRate
    }
    val ratePerUsdBd = remember(cached, rateToEgpBd) {
        cached?.ratePerUsd?.toBigDecimalOrNull() ?: run {
            val egpPerUsd = CurrencyMath.DEFAULT_RATES_TO_EGP["USD"] ?: BigDecimal("50.0")
            if (rateToEgpBd != null && rateToEgpBd > BigDecimal.ZERO) {
                egpPerUsd.divide(rateToEgpBd, CurrencyMath.MC)
            } else null
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fx_row_${info.code}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = info.code,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Column {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = ratePerUsdBd?.let {
                            val formattedUsd = NumberFormatter.formatDouble(
                                value = it.toDouble(),
                                decimals = 2,
                                useArabicDigits = useDigitsAr,
                                isArabicLocale = isArabic,
                            )
                            stringResource(R.string.fx_usd_rate_line, formattedUsd, info.code)
                        } ?: stringResource(R.string.fx_rate_unavailable),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val egpFormatted = rateToEgpBd?.let {
                    NumberFormatter.formatBigDecimalAmount(
                        amount = it,
                        currencyCode = "EGP",
                        useArabicDigits = useDigitsAr,
                        includeSymbol = true,
                        isArabicLocale = isArabic,
                        decimals = 2,
                    )
                } ?: "—"
                Text(
                    text = egpFormatted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (cached != null) {
                        stringResource(R.string.fx_per_unit, info.code)
                    } else if (fallbackRate != null) {
                        stringResource(R.string.fx_default_tag)
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
