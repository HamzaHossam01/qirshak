package com.qirshak.app.data.repository

import com.qirshak.app.data.local.dao.ExchangeRateDao
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.remote.ExchangeRateSource
import com.qirshak.app.data.remote.FetchedExchangeRates
import com.qirshak.app.domain.currency.CurrencyCatalog
import com.qirshak.app.domain.currency.CurrencyMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.Locale

sealed class ExchangeRateSyncResult {
    data class Success(
        val updatedCount: Int,
        val source: String,
        val rateDate: String,
        val fetchedAt: Long,
    ) : ExchangeRateSyncResult()

    data class OfflineFallback(val reason: String) : ExchangeRateSyncResult()
}

class ExchangeRateRepository(
    private val exchangeRateDao: ExchangeRateDao,
    private val prefsRepo: PreferencesRepository,
    private val primarySource: ExchangeRateSource,
    private val fallbackSource: ExchangeRateSource,
) {
    val cachedRatesFlow: Flow<List<ExchangeRateCacheEntity>> = exchangeRateDao.observeAll()

    val ratesToEgpFlow: Flow<Map<String, BigDecimal>> = cachedRatesFlow.map { entities ->
        buildRatesMap(entities)
    }

    suspend fun getRatesToEgpSnapshot(): Map<String, BigDecimal> =
        buildRatesMap(exchangeRateDao.getAllSnapshot())

    suspend fun refreshIfStale(
        maxAgeMillis: Long = STALE_REFRESH_THRESHOLD_MS,
        nowMillis: Long = System.currentTimeMillis(),
    ): ExchangeRateSyncResult {
        val current = exchangeRateDao.getAllSnapshot()
        val latestFetch = current.maxOfOrNull { it.fetchedAt } ?: 0L
        if (current.isNotEmpty() && nowMillis - latestFetch < maxAgeMillis) {
            return ExchangeRateSyncResult.Success(
                updatedCount = current.size,
                source = current.first().source,
                rateDate = current.first().rateDate,
                fetchedAt = latestFetch,
            )
        }
        return syncNow(nowMillis)
    }

    suspend fun syncNow(nowMillis: Long = System.currentTimeMillis()): ExchangeRateSyncResult =
        withContext(Dispatchers.IO) {
            val (firstResult, secondResult) = coroutineScope {
                val firstDeferred = async { runCatching { primarySource.fetchUsdRates() } }
                val secondDeferred = async { runCatching { fallbackSource.fetchUsdRates() } }
                firstDeferred.await() to secondDeferred.await()
            }

            val candidates = listOfNotNull(firstResult.getOrNull(), secondResult.getOrNull())
            if (candidates.isEmpty()) {
                val errorReason = firstResult.exceptionOrNull()?.localizedMessage
                    ?: secondResult.exceptionOrNull()?.localizedMessage
                    ?: "Network unavailable"
                return@withContext ExchangeRateSyncResult.OfflineFallback(errorReason)
            }

            val chosen = pickNewestCandidate(candidates)
            val egpPerUsd = chosen.ratesPerUsd["EGP"]
            if (egpPerUsd == null || egpPerUsd <= BigDecimal.ZERO) {
                // If chosen lacked EGP, try the other candidate
                val alt = candidates.firstOrNull { (it.ratesPerUsd["EGP"] ?: BigDecimal.ZERO) > BigDecimal.ZERO }
                    ?: return@withContext ExchangeRateSyncResult.OfflineFallback("Missing EGP quote")
                return@withContext persistCandidate(alt, nowMillis)
            }
            persistCandidate(chosen, nowMillis)
        }

    private suspend fun persistCandidate(
        chosen: FetchedExchangeRates,
        nowMillis: Long,
    ): ExchangeRateSyncResult {
        val egpPerUsd = chosen.ratesPerUsd["EGP"]
            ?: return ExchangeRateSyncResult.OfflineFallback("Missing EGP quote")

        val catalogCodes = CurrencyCatalog.all.map { it.code }.toSet()
        val entities = ArrayList<ExchangeRateCacheEntity>(chosen.ratesPerUsd.size + 1)

        chosen.ratesPerUsd.forEach { (rawCode, ratePerUsd) ->
            val code = rawCode.trim().uppercase(Locale.US)
            if (code in catalogCodes && ratePerUsd > BigDecimal.ZERO) {
                val rateToEgp = if (code == "EGP") {
                    BigDecimal.ONE
                } else {
                    CurrencyMath.rateToEgpFromUsdRates(ratePerUsd, egpPerUsd)
                }
                if (rateToEgp != null && rateToEgp > BigDecimal.ZERO) {
                    entities.add(
                        ExchangeRateCacheEntity(
                            code = code,
                            rateToEgp = rateToEgp.stripTrailingZeros().toPlainString(),
                            ratePerUsd = ratePerUsd.stripTrailingZeros().toPlainString(),
                            rateDate = chosen.rateDate,
                            source = chosen.sourceName,
                            fetchedAt = nowMillis,
                        )
                    )
                }
            }
        }
        if (entities.none { it.code == "EGP" }) {
            entities.add(
                ExchangeRateCacheEntity(
                    code = "EGP",
                    rateToEgp = "1",
                    ratePerUsd = egpPerUsd.stripTrailingZeros().toPlainString(),
                    rateDate = chosen.rateDate,
                    source = chosen.sourceName,
                    fetchedAt = nowMillis,
                )
            )
        }

        if (entities.isEmpty()) {
            return ExchangeRateSyncResult.OfflineFallback("No supported currencies found")
        }

        exchangeRateDao.upsertAll(entities)

        val mapByCode = entities.associateBy { it.code }
        val prefsSnap = prefsRepo.getSnapshot()
        val usdToEgp = mapByCode["USD"]?.rateToEgp?.toDoubleOrNull() ?: prefsSnap.usdToEgpRate
        val sarToEgp = mapByCode["SAR"]?.rateToEgp?.toDoubleOrNull() ?: prefsSnap.sarToEgpRate
        val aedToEgp = mapByCode["AED"]?.rateToEgp?.toDoubleOrNull() ?: prefsSnap.aedToEgpRate
        val eurToEgp = mapByCode["EUR"]?.rateToEgp?.toDoubleOrNull() ?: prefsSnap.eurToEgpRate

        prefsRepo.updateExchangeRates(
            usd = usdToEgp,
            sar = sarToEgp,
            aed = aedToEgp,
            eur = eurToEgp,
            timestamp = nowMillis,
        )

        return ExchangeRateSyncResult.Success(
            updatedCount = entities.size,
            source = chosen.sourceName,
            rateDate = chosen.rateDate,
            fetchedAt = nowMillis,
        )
    }

    private fun pickNewestCandidate(candidates: List<FetchedExchangeRates>): FetchedExchangeRates {
        return candidates.maxWithOrNull(
            compareBy<FetchedExchangeRates> { it.rateDate }
                .thenBy { it.timestampMillis }
                .thenBy { if (it.sourceName.contains("open.er-api")) 1 else 0 },
        ) ?: candidates.first()
    }

    private fun buildRatesMap(entities: List<ExchangeRateCacheEntity>): Map<String, BigDecimal> {
        val out = LinkedHashMap<String, BigDecimal>(CurrencyMath.DEFAULT_RATES_TO_EGP)
        entities.forEach { entity ->
            val bd = runCatching { BigDecimal(entity.rateToEgp) }.getOrNull()
            if (bd != null && bd > BigDecimal.ZERO) {
                out[entity.code.uppercase(Locale.US)] = bd
            }
        }
        out["EGP"] = BigDecimal.ONE
        return out
    }

    companion object {
        const val STALE_REFRESH_THRESHOLD_MS = 12L * 60L * 60L * 1000L
        const val STALE_WARNING_THRESHOLD_MS = 24L * 60L * 60L * 1000L
    }
}
