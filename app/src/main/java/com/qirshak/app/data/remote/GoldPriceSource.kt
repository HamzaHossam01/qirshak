package com.qirshak.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

data class GoldQuote(
    val ounceUsd: Double,
    val usdToEgp: Double,
    val sarToEgp: Double,
    val aedToEgp: Double,
    val eurToEgp: Double,
    val sourceName: String,
    val fetchedAt: Long = System.currentTimeMillis(),
)

interface GoldPriceSource {
    val sourceName: String
    suspend fun fetchLatestQuote(): GoldQuote
}

object GoldPriceCalculator {
    const val TROY_OUNCE_GRAMS = 31.1035

    fun calculate24kEgp(ounceUsd: Double, usdToEgp: Double): Double =
        (ounceUsd / TROY_OUNCE_GRAMS) * usdToEgp

    fun calculateKaratEgp(price24Egp: Double, karat: Int, premiumPercent: Double = 0.0): Double {
        val base = when (karat) {
            24 -> price24Egp
            21 -> price24Egp * 21.0 / 24.0
            18 -> price24Egp * 18.0 / 24.0
            else -> price24Egp * (karat / 24.0)
        }
        return base * (1.0 + premiumPercent / 100.0)
    }

    fun calculateGoldPoundEgp(price21EgpWithPremium: Double): Double =
        price21EgpWithPremium * 8.0
}

@JsonClass(generateAdapter = true)
data class GoldApiResponse(
    @Json(name = "price") val price: Double?,
)

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    @Json(name = "rates") val rates: Map<String, Double>?,
)

@JsonClass(generateAdapter = true)
data class FawazXauResponse(
    @Json(name = "xau") val xau: Map<String, Double>?,
)

interface GoldApiService {
    @GET("https://api.gold-api.com/price/XAU")
    suspend fun getXauPrice(): GoldApiResponse

    @GET("https://open.er-api.com/v6/latest/USD")
    suspend fun getUsdRates(): OpenErApiResponse

    @GET
    suspend fun getFawazXau(@Url url: String): FawazXauResponse
}

class PrimaryGoldPriceSource(
    private val api: GoldApiService,
) : GoldPriceSource {
    override val sourceName: String = "gold-api.com + open.er-api.com"

    override suspend fun fetchLatestQuote(): GoldQuote {
        val xau = api.getXauPrice()
        val ratesResp = api.getUsdRates()
        val ounceUsd = xau.price ?: error("Missing XAU price")
        val rates = ratesResp.rates ?: error("Missing exchange rates")
        val egp = rates["EGP"] ?: error("Missing EGP rate")
        val sar = rates["SAR"] ?: 3.75
        val aed = rates["AED"] ?: 3.6725
        val eur = rates["EUR"] ?: 0.92
        return GoldQuote(
            ounceUsd = ounceUsd,
            usdToEgp = egp,
            sarToEgp = egp / sar,
            aedToEgp = egp / aed,
            eurToEgp = egp / eur,
            sourceName = sourceName,
        )
    }
}

class FallbackGoldPriceSource(
    private val api: GoldApiService,
) : GoldPriceSource {
    override val sourceName: String = "fawazahmed0/currency-api"

    override suspend fun fetchLatestQuote(): GoldQuote {
        val xauResp = api.getFawazXau(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/xau.json"
        )
        val map = xauResp.xau ?: error("Missing fallback XAU map")
        val ounceUsd = map["usd"] ?: error("Missing fallback XAU/USD")
        val ounceEgp = map["egp"] ?: error("Missing fallback XAU/EGP")
        val usdToEgp = ounceEgp / ounceUsd
        val sarPerUsd = (map["sar"] ?: (ounceUsd * 3.75)) / ounceUsd
        val aedPerUsd = (map["aed"] ?: (ounceUsd * 3.67)) / ounceUsd
        val eurPerUsd = (map["eur"] ?: (ounceUsd * 0.92)) / ounceUsd
        return GoldQuote(
            ounceUsd = ounceUsd,
            usdToEgp = usdToEgp,
            sarToEgp = usdToEgp / sarPerUsd,
            aedToEgp = usdToEgp / aedPerUsd,
            eurToEgp = usdToEgp / eurPerUsd,
            sourceName = sourceName,
        )
    }
}

object NetworkClientFactory {
    fun createGoldApiService(): GoldApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://api.gold-api.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GoldApiService::class.java)
    }
}
