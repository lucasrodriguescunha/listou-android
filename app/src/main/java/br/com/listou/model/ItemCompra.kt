package br.com.listou.model

import java.math.BigDecimal
import java.math.RoundingMode

data class ItemCompra(
    val id: Long = 0,
    val nome: String,
    val quantidade: Double = 1.0,
    val unidade: String = "un",
    val preco: Double = 0.0,
    // Texto vazio = sem categoria. O rótulo "Sem categoria" é só da tela, não vai para o banco.
    val categoria: String = "",
    val comprado: Boolean = false
) {
    // Propriedade calculada: fica no corpo da classe, então não entra no
    // toString, no equals nem no copy (só as do construtor entram).
    val subtotal: Double
        get() = calcularSubtotal(quantidade, preco)

    companion object {
        /**
         * Arredonda para centavos, como no caixa (1,5 kg × R$ 6,99 = R$ 10,49):
         * assim a soma dos subtotais mostrados na lista bate com o total.
         */
        fun calcularSubtotal(quantidade: Double, preco: Double): Double =
            BigDecimal.valueOf(quantidade * preco)
                .setScale(2, RoundingMode.HALF_UP)
                .toDouble()
    }
}
