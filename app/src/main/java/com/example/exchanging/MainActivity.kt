package com.example.exchanging

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.exchanging.exchange.Currency
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val content = findViewById<View>(R.id.main_content)
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.botao_depositar).setOnClickListener {
            startActivity(Intent(this, DepositoActivity::class.java))
        }
        findViewById<Button>(R.id.botao_listar).setOnClickListener {
            startActivity(Intent(this, ListaRecursosActivity::class.java))
        }
        findViewById<Button>(R.id.botao_converter).setOnClickListener {
            startActivity(Intent(this, ConversaoActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val saldos = BancoCarteira(this).use { it.consultarSaldos() }
        val saldo = saldos[Currency.BRL.name] ?: BigDecimal.ZERO
        findViewById<TextView>(R.id.saldo_em_reais).text =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(saldo)
    }
}
