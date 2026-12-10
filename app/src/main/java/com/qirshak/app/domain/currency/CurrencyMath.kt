package com.qirshak.app.domain.currency

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

object CurrencyMath {

    val MC: MathContext = MathContext(12, RoundingMode.HALF_EVEN)

    val DEFAULT_RATES_TO_EGP: Map<String, BigDecimal> = mapOf(
        "EGP" to BigDecimal.ONE,
        "USD" to BigDecimal("50.0"),
        "SAR" to BigDecimal("13.3333333333"),
        "AED" to BigDecimal("13.6147038802"),
        "EUR" to BigDecimal("54.0"),
        "GBP" to BigDecimal("63.2911392405"),
        "KWD" to BigDecimal("162.866449511"),
        "QAR" to BigDecimal("13.7362637363"),
    )

    fun minorToMajor(minor: Long, currencyCode: String): BigDecimal {
        val decimals = CurrencyCatalog.decimalsFor(currencyCode).coerceIn(0, 4)
        return BigDecimal.valueOf(minor).movePointLeft(decimals)
    }

    fun majorToMinor(major: BigDecimal, currencyCode: String): Long {
        val decimals = CurrencyCatalog.decimalsFor(currencyCode).coerceIn(0, 4)
        return major.movePointRight(decimals)
            .setScale(0, RoundingMode.HALF_EVEN)
            .toLong()
    }

    fun convertMinor(
        amountMinor: Long,
        fromCurrency: String,
        toCurrency: String,
        ratesToEgp: Map<String, BigDecimal> = DEFAULT_RATES_TO_EGP,
    ): Long {
        val from = fromCurrency.trim().uppercase(Locale.US)
        val to = toCurrency.trim().uppercase(Locale.US)
        if (from == to) return amountMinor

        val fromRate = resolveRateToEgp(from, ratesToEgp)
        val toRate = resolveRateToEgp(to, ratesToEgp)
        if (fromRate <= BigDecimal.ZERO || toRate <= BigDecimal.ZERO) return amountMinor

        val fromMajor = minorToMajor(amountMinor, from)
        val egpMajor = fromMajor.multiply(fromRate, MC)
        val targetMajor = if (to == "EGP") egpMajor else egpMajor.divide(toRate, MC)
        return majorToMinor(targetMajor, to)
    }

    fun toEgpMinor(
        amountMinor: Long,
        currency: String,
        ratesToEgp: Map<String, BigDecimal> = DEFAULT_RATES_TO_EGP,
    ): Long = convertMinor(amountMinor, currency, "EGP", ratesToEgp)

    fun fromEgpMinor(
        egpMinor: Long,
        targetCurrency: String,
        ratesToEgp: Map<String, BigDecimal> = DEFAULT_RATES_TO_EGP,
    ): Long = convertMinor(egpMinor, "EGP", targetCurrency, ratesToEgp)

    fun rateToEgpFromUsdRates(
        targetUnitsPerUsd: BigDecimal,
        egpPerUsd: BigDecimal,
    ): BigDecimal? {
        if (targetUnitsPerUsd <= BigDecimal.ZERO || egpPerUsd <= BigDecimal.ZERO) return null
        return egpPerUsd.divide(targetUnitsPerUsd, MC)
    }

    fun toBigDecimalRates(ratesDouble: Map<String, Double>): Map<String, BigDecimal> {
        if (ratesDouble.isEmpty()) return DEFAULT_RATES_TO_EGP
        val out = LinkedHashMap<String, BigDecimal>(ratesDouble.size + 1)
        out["EGP"] = BigDecimal.ONE
        ratesDouble.forEach { (code, value) ->
            if (value > 0.0 && value.isFinite()) {
                out[code.trim().uppercase(Locale.US)] = BigDecimal.valueOf(value)
            }
        }
        return out
    }

    private fun resolveRateToEgp(code: String, ratesToEgp: Map<String, BigDecimal>): BigDecimal {
        if (code == "EGP") return BigDecimal.ONE
        return ratesToEgp[code]
            ?: DEFAULT_RATES_TO_EGP[code]
            ?: BigDecimal.ONE
    }
}
