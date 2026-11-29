package com.example.exchanging.exchange

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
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

    amountField.doAfterTextChanged { feedback.text = "" }
    val clearFeedback = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
            feedback.text = ""
        }

        override fun onNothingSelected(parent: AdapterView<*>) = Unit
    }
    origin.onItemSelectedListener = clearFeedback
    destination.onItemSelectedListener = clearFeedback
    var conversion: Job? = null
    convert.setOnClickListener {
        val from = currencies[origin.selectedItemPosition]
        val to = currencies[destination.selectedItemPosition]
        val amount = amountField.text.toString().trim().replace(',', '.').toBigDecimalOrNull()
        val error = when {
            from == to -> "Escolha moedas diferentes."
            amount == null || amount.signum() <= 0 -> "Informe um valor maior que zero."
            amount.stripTrailingZeros().scale() > from.decimalPlaces ->
                "O valor ultrapassa as casas decimais da moeda de origem."
            else -> null
        }
        feedback.text = error.orEmpty()
        if (error != null || amount == null) return@setOnClickListener

        context.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(amountField.windowToken, 0)
        amountField.clearFocus()
        setLoading(true)
        conversion = scope.launch {
            try {
                val insufficient = "Saldo insuficiente em ${from.name}."
                if (readBalance(from) < amount) {
                    feedback.text = insufficient
                    return@launch
                }
                val credit = converter.convert(from, to, amount)
                feedback.text = if (confirmConversion(from, to, amount, credit)) {
                    "Valor convertido: ${credit.toPlainString().replace('.', ',')} ${to.name}"
                } else {
                    insufficient
                }
            } catch (failure: QuoteException) {
                feedback.text = failure.message
            } catch (failure: IllegalArgumentException) {
                feedback.text = failure.message
            } catch (_: IOException) {
                feedback.text = "Não foi possível acessar a carteira. Tente novamente."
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
