package com.example.exchanging

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.exchanging.exchange.Currency
import java.math.BigDecimal
import java.math.RoundingMode

class ListaRecursosActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_recursos)

        val content = findViewById<View>(R.id.tela_lista_recursos)
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.botao_voltar).setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        val lista = findViewById<ListView>(R.id.lista_recursos)
        val saldos = BancoCarteira(this).use { it.consultarSaldos() }
        val recursos = Currency.entries.map { moeda ->
            val nome = when (moeda) {
                Currency.BRL -> R.string.moeda_real
                Currency.USD -> R.string.moeda_dolar
                Currency.EUR -> R.string.moeda_euro
                Currency.BTC -> R.string.moeda_bitcoin
                Currency.ETH -> R.string.moeda_ethereum
            }
            val saldo = saldos[moeda.name] ?: BigDecimal.ZERO
            val saldoFormatado = saldo.setScale(moeda.decimalPlaces, RoundingMode.HALF_UP)
                .toPlainString().replace('.', ',')
            getString(R.string.recurso_com_saldo, getString(nome), moeda.name, saldoFormatado)
        }
        lista.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, recursos)
    }
}
