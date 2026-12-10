package com.qirshak.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.local.entity.GoldPriceCacheEntity
import com.qirshak.app.data.preferences.GoldHistoryPoint
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.remote.GoldPriceCalculator
import com.qirshak.app.data.repository.GoldRepository
import com.qirshak.app.data.repository.GoldSyncResult
import com.qirshak.app.widget.QirshakWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoldScreenUiState(
    val basePrice24Egp: Double = 0.0,
    val effective24Egp: Double = 0.0,
    val effective21Egp: Double = 0.0,
    val effective18Egp: Double = 0.0,
    val goldPoundEgp: Double = 0.0,
    val lastFetchedAt: Long = 0L,
    val sourceName: String = "",
    val isManualOverride: Boolean = false,
    val premiumPercent: Double = 0.0,
    val holdings: List<GoldHoldingEntity> = emptyList(),
    val totalHoldingsCostEgp: Double = 0.0,
    val totalHoldingsValueEgp: Double = 0.0,
    val historyPoints: List<GoldHistoryPoint> = emptyList(),
    val useArabicDigits: Boolean = true,
)

class GoldViewModel(
    private val appContext: Context,
    private val goldRepository: GoldRepository,
    private val prefsRepo: PreferencesRepository,
) : ViewModel() {

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _localeTick = MutableStateFlow(0)

    fun refreshLocale() {
        _localeTick.value++
    }

    val uiState: StateFlow<GoldScreenUiState> = combine(
        goldRepository.priceCacheFlow,
        goldRepository.holdingsFlow,
        prefsRepo.preferencesFlow,
        _localeTick,
    ) { cache: List<GoldPriceCacheEntity>, holdings: List<GoldHoldingEntity>, prefs, _ ->
        val locCtx = LocaleController.localizedContext(appContext)
        val cached24 = cache.firstOrNull { it.karat == 24 }
        val base24 = prefs.manualGold24PriceEgp ?: cached24?.pricePerGramEgp ?: 0.0
        val premium = if (prefs.manualGold24PriceEgp != null) 0.0 else prefs.goldPremiumPercent

        val eff24 = GoldPriceCalculator.calculateKaratEgp(base24, 24, premium)
        val eff21 = GoldPriceCalculator.calculateKaratEgp(base24, 21, premium)
        val eff18 = GoldPriceCalculator.calculateKaratEgp(base24, 18, premium)
        val pound = GoldPriceCalculator.calculateGoldPoundEgp(eff21)

        val totalCost = holdings.sumOf { it.grams * it.buyPricePerGram }
        val totalCurrent = holdings.sumOf { h ->
            val gramPrice = when (h.karat) {
                24 -> eff24
                21 -> eff21
                18 -> eff18
                else -> eff21
            }
            h.grams * gramPrice
        }

        GoldScreenUiState(
            basePrice24Egp = base24,
            effective24Egp = eff24,
            effective21Egp = eff21,
            effective18Egp = eff18,
            goldPoundEgp = pound,
            lastFetchedAt = cached24?.fetchedAt ?: 0L,
            sourceName = if (prefs.manualGold24PriceEgp != null) {
                locCtx.getString(R.string.gold_source_manual)
            } else {
                cached24?.source.orEmpty()
            },
            isManualOverride = prefs.manualGold24PriceEgp != null,
            premiumPercent = prefs.goldPremiumPercent,
            holdings = holdings,
            totalHoldingsCostEgp = totalCost,
            totalHoldingsValueEgp = totalCurrent,
            historyPoints = prefs.goldHistory,
            useArabicDigits = prefs.useArabicDigits,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GoldScreenUiState())

    fun refreshPrices() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val locCtx = LocaleController.localizedContext(appContext)
            when (val res = goldRepository.syncGoldAndRates()) {
                is GoldSyncResult.Success -> {
                    _syncMessage.value = locCtx.getString(R.string.gold_updated_source, res.source)
                    QirshakWidgetUpdater.updateAll(appContext)
                }
                is GoldSyncResult.OfflineFallback -> _syncMessage.value = res.message
            }
            _isSyncing.value = false
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun updatePremiumPercent(percent: Double) {
        viewModelScope.launch {
            prefsRepo.setGoldPremiumPercent(percent)
            QirshakWidgetUpdater.updateAll(appContext)
        }
    }

    fun setManualGold24(priceEgp: Double?) {
        viewModelScope.launch {
            prefsRepo.setManualGold24Price(priceEgp)
            QirshakWidgetUpdater.updateAll(appContext)
        }
    }

    fun addHolding(karat: Int, grams: Double, buyPricePerGram: Double, note: String) {
        viewModelScope.launch {
            goldRepository.addHolding(
                GoldHoldingEntity(
                    karat = karat,
                    grams = grams,
                    buyPricePerGram = buyPricePerGram,
                    buyDate = System.currentTimeMillis(),
                    note = note.trim(),
                )
            )
        }
    }

    fun deleteHolding(holding: GoldHoldingEntity) {
        viewModelScope.launch { goldRepository.deleteHolding(holding) }
    }
}
