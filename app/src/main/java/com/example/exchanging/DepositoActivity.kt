package com.example.exchanging

import android.app.Activity
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.exchanging.exchange.Currency

class DepositoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_deposito)

        val content = findViewById<View>(R.id.tela_deposito)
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

        val campoValor = findViewById<EditText>(R.id.valor_deposito)
        findViewById<Button>(R.id.botao_confirmar_deposito).setOnClickListener {
            val valor = campoValor.text.toString().trim().replace(',', '.').toBigDecimalOrNull()
            if (valor == null || valor.signum() <= 0) {
                campoValor.error = getString(R.string.deposito_valor_invalido)
                return@setOnClickListener
            }
            if (valor.stripTrailingZeros().scale() > Currency.BRL.decimalPlaces) {
                campoValor.error = getString(R.string.deposito_casas_decimais, Currency.BRL.decimalPlaces)
                return@setOnClickListener
            }

            try {
                BancoCarteira(this).use { it.depositar(valor) }
                finish()
            } catch (_: SQLiteException) {
                Toast.makeText(this, R.string.deposito_falhou, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
