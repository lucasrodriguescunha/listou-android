package br.com.listou.ui

import androidx.annotation.StringRes
import br.com.listou.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

private val BRASIL: Locale = Locale.forLanguageTag("pt-BR")
private val formatoMoeda = NumberFormat.getCurrencyInstance(BRASIL)
private val formatoQuantidade = DecimalFormat("0.###", DecimalFormatSymbols(BRASIL))
private val formatoPreco = DecimalFormat("0.00", DecimalFormatSymbols(BRASIL))

/** 12.9 -> "R$ 12,90" */
fun Double.emReais(): String = formatoMoeda.format(this)

/** 2.0 -> "2" · 1.5 -> "1,5" (sem casas decimais desnecessárias) */
fun Double.formatarQuantidade(): String = formatoQuantidade.format(this)

/** 6.49 -> "6,49": o formato usado para preencher o campo de preço na edição */
fun Double.formatarPreco(): String = formatoPreco.format(this)

/** Aceita vírgula ou ponto: "1,5" e "1.5" viram 1.5. Texto inválido vira null. */
fun String.paraNumero(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** Nome da unidade para frases como "Preço por kg" ou "Preço por pacote". */
@StringRes
fun nomeDaUnidade(unidade: String): Int = when (unidade) {
    "kg" -> R.string.nome_kg
    "L" -> R.string.nome_l
    "pct" -> R.string.nome_pct
    "cx" -> R.string.nome_cx
    "dz" -> R.string.nome_dz
    else -> R.string.nome_un
}
