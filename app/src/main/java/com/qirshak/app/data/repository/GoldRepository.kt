package com.qirshak.app.data.repository

import android.content.Context
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.dao.GoldDao
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.local.entity.GoldPriceCacheEntity
import com.qirshak.app.data.preferences.GoldHistoryPoint
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.remote.GoldPriceCalculator
import com.qirshak.app.data.remote.GoldPriceSource
import kotlinx.coroutines.flow.Flow

sealed class GoldSyncResult {
    data class Success(val price24Egp: Double, val source: String) : GoldSyncResult()
    data class OfflineFallback(val message: String) : GoldSyncResult()
}

class GoldRepository(
    private val goldDao: GoldDao,
    private val prefsRepo: PreferencesRepository,
    private val primarySource: GoldPriceSource,
    private val fallbackSource: GoldPriceSource,
    private val context: Context? = null,
) {
    val holdingsFlow: Flow<List<GoldHoldingEntity>> = goldDao.observeHoldings()
    val priceCacheFlow: Flow<List<GoldPriceCacheEntity>> = goldDao.observePriceCache()

    suspend fun syncGoldAndRates(): GoldSyncResult {
        val quote = runCatching { primarySource.fetchLatestQuote() }
            .recoverCatching { fallbackSource.fetchLatestQuote() }
            .getOrNull()

        if (quote == null) {
            val msg = context?.let { LocaleController.localizedContext(it).getString(R.string.gold_offline_fallback) }
                ?: "مفيش اتصال أو تعذر التحديث؛ معروض آخر سعر محفوظ."
            return GoldSyncResult.OfflineFallback(msg)
        }

        val price24 = GoldPriceCalculator.calculate24kEgp(quote.ounceUsd, quote.usdToEgp)
        val price21 = price24 * 21.0 / 24.0
        val price18 = price24 * 18.0 / 24.0
        val now = quote.fetchedAt

        goldDao.upsertPrices(
            listOf(
                GoldPriceCacheEntity(id = 24, karat = 24, pricePerGramEgp = price24, fetchedAt = now, source = quote.sourceName),
                GoldPriceCacheEntity(id = 21, karat = 21, pricePerGramEgp = price21, fetchedAt = now, source = quote.sourceName),
                GoldPriceCacheEntity(id = 18, karat = 18, pricePerGramEgp = price18, fetchedAt = now, source = quote.sourceName),
            )
        )
        prefsRepo.updateExchangeRates(
            usd = quote.usdToEgp,
            sar = quote.sarToEgp,
            aed = quote.aedToEgp,
            eur = quote.eurToEgp,
            timestamp = now,
        )
        prefsRepo.appendGoldHistoryPoint(GoldHistoryPoint(now, price24))
        return GoldSyncResult.Success(price24, quote.sourceName)
    }

    suspend fun addHolding(holding: GoldHoldingEntity): Long = goldDao.insertHolding(holding)
    suspend fun updateHolding(holding: GoldHoldingEntity) = goldDao.updateHolding(holding)
    suspend fun deleteHolding(holding: GoldHoldingEntity) = goldDao.deleteHolding(holding)
}
