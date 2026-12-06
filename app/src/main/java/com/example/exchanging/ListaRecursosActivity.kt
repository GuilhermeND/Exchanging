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

class ListaRecursosActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_recursos)

        val tela = findViewById<View>(R.id.tela_lista_recursos)
        ViewCompat.setOnApplyWindowInsetsListener(tela) { view, insets ->
            val barras = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        findViewById<Button>(R.id.botao_voltar).setOnClickListener {
            finish()
        }

        val lista = findViewById<ListView>(R.id.lista_recursos)
        val recursos = Currency.entries.map { moeda ->
            val nome = when (moeda) {
                Currency.BRL -> R.string.moeda_real
                Currency.USD -> R.string.moeda_dolar
                Currency.EUR -> R.string.moeda_euro
                Currency.BTC -> R.string.moeda_bitcoin
                Currency.ETH -> R.string.moeda_ethereum
            }
            val saldo = "0," + "0".repeat(moeda.decimalPlaces)
            getString(R.string.recurso_com_saldo_inicial, getString(nome), moeda.name, saldo)
        }
        lista.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, recursos)
    }
}
