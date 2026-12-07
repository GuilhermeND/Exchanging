package com.example.exchanging

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.exchanging.exchange.conversionScreen
import java.math.BigDecimal
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

class ConversaoActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            conversionScreen(
                context = this,
                scope = scope,
                readBalance = { moeda ->
                    BancoCarteira(this).use { it.consultarSaldos()[moeda.name] ?: BigDecimal.ZERO }
                },
                confirmConversion = { origem, destino, valorOrigem, valorDestino ->
                    BancoCarteira(this).use { it.converter(origem, destino, valorOrigem, valorDestino) }
                }
            )
        )

        val content = findViewById<View>(R.id.tela_conversao)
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

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
