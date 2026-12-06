package com.example.exchanging.exchange

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import com.example.exchanging.R
import java.io.IOException
import java.math.BigDecimal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

fun conversionScreen(
    context: Context,
    scope: CoroutineScope,
    readBalance: suspend (Currency) -> BigDecimal,
    confirmConversion: suspend (Currency, Currency, BigDecimal, BigDecimal) -> Boolean,
    converter: CurrencyConverter = CurrencyConverter()
): View {
    val currencies = Currency.entries
    val content = LayoutInflater.from(context).inflate(R.layout.screen_conversion, null)
    val origin = content.findViewById<Spinner>(R.id.conversion_origin).apply {
        setUpCurrencyPicker(context.getString(R.string.conversion_origin), Currency.BRL)
    }
    val destination = content.findViewById<Spinner>(R.id.conversion_destination).apply {
        setUpCurrencyPicker(context.getString(R.string.conversion_destination), Currency.USD)
    }
    val amountField = content.findViewById<EditText>(R.id.conversion_amount)
    val convert = content.findViewById<Button>(R.id.conversion_submit)
    val progress = content.findViewById<ProgressBar>(R.id.conversion_progress)
    val feedback = content.findViewById<TextView>(R.id.conversion_feedback)

    val controls = listOf(origin, destination, amountField, convert)
    fun setLoading(loading: Boolean) {
        controls.forEach { it.isEnabled = !loading }
        progress.visibility = if (loading) View.VISIBLE else View.GONE
    }

    var conversion: Job? = null
    convert.setOnClickListener {
        val from = currencies[origin.selectedItemPosition]
        val to = currencies[destination.selectedItemPosition]
        val amount = amountField.text.toString().trim().replace(',', '.').toBigDecimalOrNull()
        if (amount == null || amount.signum() <= 0) {
            feedback.text = "Digite um valor maior que zero."
            return@setOnClickListener
        }

        val error = when {
            from == to -> "Escolha moedas diferentes."
            amount.stripTrailingZeros().scale() > from.decimalPlaces ->
                "Use até ${from.decimalPlaces} casas decimais."
            else -> null
        }
        if (error != null) {
            feedback.text = error
            return@setOnClickListener
        }

        feedback.text = ""
        setLoading(true)
        conversion = scope.launch {
            try {
                val insufficient = "Você não tem saldo suficiente em ${from.name}."
                if (readBalance(from) < amount) {
                    feedback.text = insufficient
                    return@launch
                }

                val credit = converter.convert(from, to, amount)
                feedback.text = if (confirmConversion(from, to, amount, credit)) {
                    val valorFormatado = credit.toPlainString().replace('.', ',')
                    "Você recebeu $valorFormatado ${to.name}."
                } else {
                    insufficient
                }
            } catch (_: IOException) {
                feedback.text = "Não deu para converter agora. Tente de novo."
            } finally {
                setLoading(false)
            }
        }
    }

    content.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = Unit

        override fun onViewDetachedFromWindow(view: View) {
            conversion?.cancel()
        }
    })
    return content
}

private fun Spinner.setUpCurrencyPicker(label: String, initial: Currency) {
    adapter = ArrayAdapter(
        context,
        android.R.layout.simple_spinner_item,
        Currency.entries.map { "$label · ${it.name}" }
    ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
    setSelection(initial.ordinal)
}
