package com.qirshak.app.core.util

import com.qirshak.app.domain.currency.CurrencyCatalog
import com.qirshak.app.domain.currency.CurrencyMath
import java.math.BigDecimal

object CurrencyConverter {

    val supportedSecondaryCurrencies = listOf("USD", "SAR", "AED", "EUR")
    val primaryCurrencies: List<String> = CurrencyCatalog.primaryCodes

    fun toEgpMinor(
        amountMinor: Long,
        currency: String,
        ratesMap: Map<String, Double> = emptyMap(),
    ): Long {
        val bdRates = CurrencyMath.toBigDecimalRates(ratesMap)
        return CurrencyMath.toEgpMinor(amountMinor, currency, bdRates)
    }

    fun fromEgpMinor(
        egpMinor: Long,
        targetCurrency: String,
        ratesMap: Map<String, Double> = emptyMap(),
    ): Long {
        val bdRates = CurrencyMath.toBigDecimalRates(ratesMap)
        return CurrencyMath.fromEgpMinor(egpMinor, targetCurrency, bdRates)
    }

    fun toEgpMinorDecimal(
        amountMinor: Long,
        currency: String,
        ratesMap: Map<String, BigDecimal>,
    ): Long = CurrencyMath.toEgpMinor(amountMinor, currency, ratesMap)

    fun fromEgpMinorDecimal(
        egpMinor: Long,
        targetCurrency: String,
        ratesMap: Map<String, BigDecimal>,
    ): Long = CurrencyMath.fromEgpMinor(egpMinor, targetCurrency, ratesMap)

    fun convertMinorDecimal(
        amountMinor: Long,
        fromCurrency: String,
        toCurrency: String,
        ratesMap: Map<String, BigDecimal>,
    ): Long = CurrencyMath.convertMinor(amountMinor, fromCurrency, toCurrency, ratesMap)
}
