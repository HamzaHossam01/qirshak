package com.qirshak.app.domain.currency

import com.qirshak.app.data.remote.FawazExchangeRateSource
import com.qirshak.app.data.remote.OpenErApiExchangeRateSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CurrencyCatalogAndMathTest {

    @Test
    fun testCatalogContainsComprehensiveIsoCurrencies() {
        assertTrue("CurrencyCatalog must contain >= 150 currencies", CurrencyCatalog.all.size >= 150)
        assertNotNull(CurrencyCatalog.byCode("EGP"))
        assertNotNull(CurrencyCatalog.byCode("USD"))
        assertNotNull(CurrencyCatalog.byCode("EUR"))
        assertNotNull(CurrencyCatalog.byCode("SAR"))
        assertNotNull(CurrencyCatalog.byCode("AED"))
        assertNotNull(CurrencyCatalog.byCode("KWD"))
        assertNotNull(CurrencyCatalog.byCode("JPY"))
        assertNotNull(CurrencyCatalog.byCode("BHD"))
    }

    @Test
    fun testCurrencyDecimalsResolution() {
        // Zero decimals
        assertEquals(0, CurrencyCatalog.decimalsFor("JPY"))
        assertEquals(0, CurrencyCatalog.decimalsFor("KRW"))
        assertEquals(0, CurrencyCatalog.decimalsFor("VND"))

        // Three decimals
        assertEquals(3, CurrencyCatalog.decimalsFor("KWD"))
        assertEquals(3, CurrencyCatalog.decimalsFor("BHD"))
        assertEquals(3, CurrencyCatalog.decimalsFor("OMR"))
        assertEquals(3, CurrencyCatalog.decimalsFor("JOD"))
        assertEquals(3, CurrencyCatalog.decimalsFor("TND"))

        // Standard two decimals
        assertEquals(2, CurrencyCatalog.decimalsFor("EGP"))
        assertEquals(2, CurrencyCatalog.decimalsFor("USD"))
        assertEquals(2, CurrencyCatalog.decimalsFor("EUR"))
        assertEquals(2, CurrencyCatalog.decimalsFor("SAR"))
    }

    @Test
    fun testMajorMinorConversions() {
        // EGP (decimals = 2)
        assertEquals(5025L, CurrencyMath.majorToMinor(BigDecimal("50.25"), "EGP"))
        assertEquals(BigDecimal("50.25"), CurrencyMath.minorToMajor(5025L, "EGP"))

        // KWD (decimals = 3)
        assertEquals(1250L, CurrencyMath.majorToMinor(BigDecimal("1.250"), "KWD"))
        assertEquals(BigDecimal("1.250"), CurrencyMath.minorToMajor(1250L, "KWD"))

        // JPY (decimals = 0)
        assertEquals(1000L, CurrencyMath.majorToMinor(BigDecimal("1000"), "JPY"))
        assertEquals(BigDecimal("1000"), CurrencyMath.minorToMajor(1000L, "JPY"))
    }

    @Test
    fun testPureBigDecimalConversionAccuracy() {
        // 10 USD (1000 minor) at 50.0 EGP/USD -> 500.00 EGP (50000 minor)
        val rateToEgp = BigDecimal("50.0")
        val convertedEgpMinor = CurrencyMath.toEgpMinor(
            amountMinor = 1000L,
            currency = "USD",
            ratesToEgp = mapOf("USD" to rateToEgp),
        )
        assertEquals(50000L, convertedEgpMinor)

        // Converting 1 KWD (1000 minor, 3 decimals) at 160.0 EGP/KWD -> 160.00 EGP (16000 minor, 2 decimals)
        val kwdToEgp = BigDecimal("160.0")
        val convertedKwdMinor = CurrencyMath.toEgpMinor(
            amountMinor = 1000L,
            currency = "KWD",
            ratesToEgp = mapOf("KWD" to kwdToEgp),
        )
        assertEquals(16000L, convertedKwdMinor)
    }

    @Test
    fun testCrossCurrencyConversion() {
        // 100 EUR to USD: EUR = 55 EGP, USD = 50 EGP
        // 100 EUR = 5500 EGP -> in USD = 5500 / 50 = 110 USD
        val rates = mapOf(
            "EUR" to BigDecimal("55.0"),
            "USD" to BigDecimal("50.0"),
            "EGP" to BigDecimal.ONE,
        )
        val eurMinor = 10000L // 100.00 EUR
        val usdMinor = CurrencyMath.convertMinor(
            amountMinor = eurMinor,
            fromCurrency = "EUR",
            toCurrency = "USD",
            ratesToEgp = rates,
        )
        assertEquals(11000L, usdMinor) // 110.00 USD
    }

    @Test
    fun testCatalogSearchNormalization() {
        val (primariesAr, othersAr) = CurrencyCatalog.groupedSections("دولار", isArabic = true)
        assertTrue(primariesAr.any { it.code == "USD" } || othersAr.any { it.code == "USD" })

        val (primariesEn, othersEn) = CurrencyCatalog.groupedSections("kwd", isArabic = false)
        assertTrue(primariesEn.any { it.code == "KWD" } || othersEn.any { it.code == "KWD" })
    }

    @Test
    fun testParseOpenErApiJson() {
        val json = """
            {
                "result": "success",
                "time_last_update_unix": 1700000000,
                "time_last_update_utc": "Thu, 14 Dec 2023 00:00:01 +0000",
                "rates": {
                    "USD": 1.0,
                    "EGP": 50.25,
                    "EUR": 0.92,
                    "SAR": 3.75
                }
            }
        """.trimIndent()

        val result = OpenErApiExchangeRateSource.parseOpenErApiJson(json)
        assertEquals(4, result.ratesPerUsd.size)
        assertEquals(BigDecimal("1.0"), result.ratesPerUsd["USD"])
        assertEquals(BigDecimal("50.25"), result.ratesPerUsd["EGP"])
        assertEquals("open.er-api.com", result.sourceName)
        assertEquals("2023-12-14", result.rateDate)
    }

    @Test
    fun testParseFawazUsdJson() {
        val json = """
            {
                "date": "2024-03-01",
                "usd": {
                    "egp": 50.5,
                    "eur": 0.925,
                    "sar": 3.751
                }
            }
        """.trimIndent()

        val result = FawazExchangeRateSource.parseFawazUsdJson(json)
        assertEquals(3, result.ratesPerUsd.size)
        assertEquals(BigDecimal("50.5"), result.ratesPerUsd["EGP"])
        assertEquals(BigDecimal("0.925"), result.ratesPerUsd["EUR"])
        assertEquals(BigDecimal("3.751"), result.ratesPerUsd["SAR"])
        assertEquals("2024-03-01", result.rateDate)
    }
}
