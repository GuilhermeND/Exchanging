package com.example.exchanging.exchange

import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

enum class Currency(val decimalPlaces: Int) {
    BRL(2),
    USD(2),
    EUR(2),
    BTC(10),
    ETH(10)
}

class CurrencyConverter(private val apiKey: String? = null) {
    suspend fun convert(
        source: Currency,
        destination: Currency,
        amount: BigDecimal
    ): BigDecimal {
        val currencies = listOf(source, destination).filter { it != Currency.BRL }
        val rates = withContext(Dispatchers.IO) { loadBrlRates(currencies) }
        return amount.multiply(rates.getValue(source))
            .divide(rates.getValue(destination), destination.decimalPlaces, RoundingMode.HALF_UP)
    }

    private fun loadBrlRates(currencies: List<Currency>): Map<Currency, BigDecimal> {
        val pairs = currencies.joinToString(",") { "${it.name}-BRL" }
        val connection = URL("https://economia.awesomeapi.com.br/json/last/$pairs")
            .openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            apiKey?.let { connection.setRequestProperty("x-api-key", it) }

            val quotes = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val rates = mutableMapOf(Currency.BRL to BigDecimal.ONE)
            for (currency in currencies) {
                val quote = quotes.getJSONObject("${currency.name}BRL")
                val rate = quote.optString("bid").toBigDecimalOrNull()
                if (rate == null || rate.signum() <= 0) {
                    throw IOException("Cotação inválida para ${currency.name}.")
                }
                rates[currency] = rate
            }
            return rates
        } catch (error: JSONException) {
            throw IOException("Resposta inválida da AwesomeAPI.", error)
        } finally {
            connection.disconnect()
        }
    }
}
