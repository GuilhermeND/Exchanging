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
    BTC(8),
    ETH(18)
}

class QuoteException(message: String, cause: Throwable? = null) : IOException(message, cause)

class CurrencyConverter(private val apiKey: String? = null) {
    suspend fun convert(
        source: Currency,
        destination: Currency,
        amount: BigDecimal
    ): BigDecimal {
        require(source != destination) { "Escolha moedas diferentes." }
        require(amount.signum() > 0) { "Informe um valor maior que zero." }
        require(amount.stripTrailingZeros().scale() <= source.decimalPlaces) {
            "O valor ultrapassa as casas decimais da moeda de origem."
        }

        val currencies = listOf(source, destination).filter { it != Currency.BRL }
        val rates = withContext(Dispatchers.IO) { loadBrlRates(currencies) }
        val result = amount.multiply(rates.getValue(source))
            .divide(rates.getValue(destination), destination.decimalPlaces, RoundingMode.HALF_UP)
        require(result.signum() > 0) { "O valor é pequeno demais para a moeda de destino." }
        return result
    }

    private fun loadBrlRates(currencies: List<Currency>): Map<Currency, BigDecimal> {
        val pairs = currencies.joinToString(",") { "${it.name}-BRL" }
        try {
            val connection = URL("https://economia.awesomeapi.com.br/json/last/$pairs")
                .openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/json")
                apiKey?.let { connection.setRequestProperty("x-api-key", it) }

                val status = connection.responseCode
                if (status != HttpURLConnection.HTTP_OK) {
                    throw QuoteException("A AwesomeAPI não retornou a cotação (HTTP $status).")
                }
                val quotes = connection.inputStream.bufferedReader(Charsets.UTF_8).use {
                    JSONObject(it.readText())
                }
                return buildMap {
                    put(Currency.BRL, BigDecimal.ONE)
                    for (currency in currencies) {
                        val quote = quotes.getJSONObject("${currency.name}BRL")
                        val rate = quote.optString("bid").toBigDecimalOrNull()
                        if (rate == null || rate.signum() <= 0) {
                            throw QuoteException("Cotação inválida para ${currency.name}.")
                        }
                        put(currency, rate)
                    }
                }
            } finally {
                connection.disconnect()
            }
        } catch (error: JSONException) {
            throw QuoteException("A AwesomeAPI retornou uma resposta inválida.", error)
        } catch (error: QuoteException) {
            throw error
        } catch (error: IOException) {
            throw QuoteException("Não foi possível consultar a AwesomeAPI. Tente novamente.", error)
        }
    }
}
