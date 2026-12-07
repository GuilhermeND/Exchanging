package com.example.exchanging

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import com.example.exchanging.exchange.Currency
import java.math.BigDecimal

class BancoCarteira(context: Context) : SQLiteOpenHelper(context, "carteira.db", null, 1) {
    override fun onCreate(banco: SQLiteDatabase) {
        banco.execSQL("CREATE TABLE saldos (moeda TEXT PRIMARY KEY, valor TEXT NOT NULL)")
    }

    override fun onUpgrade(banco: SQLiteDatabase, versaoAnterior: Int, versaoNova: Int) = Unit

    fun consultarSaldos(): Map<String, BigDecimal> {
        return readableDatabase.rawQuery("SELECT moeda, valor FROM saldos", null).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getString(0), cursor.getString(1).toBigDecimal())
                }
            }
        }
    }

    fun depositar(valor: BigDecimal) {
        writableDatabase.transaction {
            val moeda = Currency.BRL.name
            val saldo = consultarSaldos()[moeda] ?: BigDecimal.ZERO
            val dados = ContentValues().apply {
                put("moeda", moeda)
                put("valor", (saldo + valor).toPlainString())
            }
            replaceOrThrow("saldos", null, dados)
        }
    }

    fun converter(origem: Currency, destino: Currency, valorOrigem: BigDecimal, valorDestino: BigDecimal): Boolean {
        return writableDatabase.transaction {
            val saldos = consultarSaldos()
            val saldoOrigem = saldos[origem.name] ?: BigDecimal.ZERO
            if (saldoOrigem < valorOrigem) return@transaction false

            val saldoDestino = saldos[destino.name] ?: BigDecimal.ZERO
            listOf(origem to saldoOrigem - valorOrigem, destino to saldoDestino + valorDestino).forEach { (moeda, valor) ->
                val dados = ContentValues().apply {
                    put("moeda", moeda.name)
                    put("valor", valor.toPlainString())
                }
                replaceOrThrow("saldos", null, dados)
            }
            true
        }
    }
}
