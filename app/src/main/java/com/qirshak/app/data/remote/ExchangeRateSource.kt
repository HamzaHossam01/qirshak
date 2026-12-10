package com.qirshak.app.data.remote

import com.squareup.moshi.JsonReader
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class FetchedExchangeRates(
    val ratesPerUsd: Map<String, BigDecimal>,
    val rateDate: String,
    val timestampMillis: Long,
    val sourceName: String,
)

interface ExchangeRateSource {
    val sourceName: String
    suspend fun fetchUsdRates(): FetchedExchangeRates
}

fun interface HttpTextFetcher {
    suspend fun fetch(url: String): String
}

class OkHttpTextFetcher(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
) : HttpTextFetcher {
    override suspend fun fetch(url: String): String {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body for $url")
        }
    }
}

class OpenErApiExchangeRateSource(
    private val fetcher: HttpTextFetcher = OkHttpTextFetcher(),
    private val endpointUrl: String = ENDPOINT_URL,
) : ExchangeRateSource {
    override val sourceName: String = SOURCE_NAME

    override suspend fun fetchUsdRates(): FetchedExchangeRates {
        val json = fetcher.fetch(endpointUrl)
        return parseOpenErApiJson(json)
    }

    companion object {
        const val SOURCE_NAME = "open.er-api.com"
        const val ENDPOINT_URL = "https://open.er-api.com/v6/latest/USD"

        fun parseOpenErApiJson(json: String): FetchedExchangeRates {
            val rates = LinkedHashMap<String, BigDecimal>()
            var unixSec: Long? = null
            var utcDateStr: String? = null

            val buffer = Buffer().writeUtf8(json)
            JsonReader.of(buffer).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "time_last_update_unix" -> {
                            unixSec = readOptionalScalarString(reader)?.toLongOrNull()
                        }
                        "time_last_update_utc" -> {
                            utcDateStr = readOptionalScalarString(reader)
                        }
                        "rates" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    val code = reader.nextName().trim().uppercase(Locale.US)
                                    val valueStr = readOptionalScalarString(reader)
                                    val bd = valueStr?.let { runCatching { BigDecimal(it) }.getOrNull() }
                                    if (code.isNotEmpty() && bd != null && bd > BigDecimal.ZERO) {
                                        rates[code] = bd
                                    }
                                }
                                reader.endObject()
                            } else {
                                reader.skipValue()
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }

            require(rates.isNotEmpty()) { "Missing rates in open.er-api.com response" }
            val parsedDate = parseRfc1123Date(utcDateStr)
                ?: unixSec?.let {
                    java.time.Instant.ofEpochSecond(it).atZone(ZoneOffset.UTC).toLocalDate()
                }
                ?: LocalDate.now(ZoneOffset.UTC)
            val tsMillis = unixSec?.times(1000L)
                ?: parsedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

            return FetchedExchangeRates(
                ratesPerUsd = rates,
                rateDate = parsedDate.toString(),
                timestampMillis = tsMillis,
                sourceName = SOURCE_NAME,
            )
        }

        private fun parseRfc1123Date(raw: String?): LocalDate? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                ZonedDateTime.parse(raw.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toLocalDate()
            }.getOrNull()
        }
    }
}

class FawazExchangeRateSource(
    private val fetcher: HttpTextFetcher = OkHttpTextFetcher(),
    private val endpointUrl: String = ENDPOINT_URL,
) : ExchangeRateSource {
    override val sourceName: String = SOURCE_NAME

    override suspend fun fetchUsdRates(): FetchedExchangeRates {
        val json = fetcher.fetch(endpointUrl)
        return parseFawazUsdJson(json)
    }

    companion object {
        const val SOURCE_NAME = "fawazahmed0/currency-api"
        const val ENDPOINT_URL =
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"

        fun parseFawazUsdJson(json: String): FetchedExchangeRates {
            val rates = LinkedHashMap<String, BigDecimal>()
            var dateStr: String? = null

            val buffer = Buffer().writeUtf8(json)
            JsonReader.of(buffer).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "date" -> {
                            dateStr = readOptionalScalarString(reader)
                        }
                        "usd" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    val code = reader.nextName().trim().uppercase(Locale.US)
                                    val valueStr = readOptionalScalarString(reader)
                                    val bd = valueStr?.let { runCatching { BigDecimal(it) }.getOrNull() }
                                    if (code.isNotEmpty() && bd != null && bd > BigDecimal.ZERO) {
                                        rates[code] = bd
                                    }
                                }
                                reader.endObject()
                            } else {
                                reader.skipValue()
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }

            require(rates.isNotEmpty()) { "Missing usd map in fawazahmed0 response" }
            val parsedDate = dateStr?.let { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
                ?: LocalDate.now(ZoneOffset.UTC)
            val tsMillis = parsedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

            return FetchedExchangeRates(
                ratesPerUsd = rates,
                rateDate = parsedDate.toString(),
                timestampMillis = tsMillis,
                sourceName = SOURCE_NAME,
            )
        }
    }
}

private fun readOptionalScalarString(reader: JsonReader): String? {
    return when (reader.peek()) {
        JsonReader.Token.STRING,
        JsonReader.Token.NUMBER,
        -> reader.nextString()
        JsonReader.Token.NULL -> {
            reader.nextNull<Any>()
            null
        }
        else -> {
            reader.skipValue()
            null
        }
    }
}
