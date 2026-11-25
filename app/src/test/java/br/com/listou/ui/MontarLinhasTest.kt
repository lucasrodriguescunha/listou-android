package br.com.listou.ui

import br.com.listou.model.ItemCompra
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MontarLinhasTest {

    private var proximoId = 1L
    private fun item(nome: String, categoria: String = "", comprado: Boolean = false) =
        ItemCompra(id = proximoId++, nome = nome, categoria = categoria, comprado = comprado)

    /** Resumo legível: "[Seção]" para cabeçalhos e o nome para itens. */
    private fun resumo(linhas: List<LinhaLista>) = linhas.map {
        when (it) {
            is LinhaLista.Secao -> if (it.ehCarrinho) "[Carrinho ${it.quantidade}]" else "[${it.titulo} ${it.quantidade}]"
            is LinhaLista.Item -> it.item.nome
        }
    }

    @Test
    fun agrupaPorCategoria_semCategoriaPrimeiro_carrinhoNoFim() {
        val itens = listOf(
            item("Banana", "Hortifrúti"),
            item("Sabão", "Limpeza", comprado = true),
            item("Pilhas"),
            item("Alface", "Hortifrúti"),
            item("Arroz", "Mercearia")
        )
        assertEquals(
            listOf(
                "[ 1]", "Pilhas",
                "[Hortifrúti 2]", "Alface", "Banana",
                "[Mercearia 1]", "Arroz",
                "[Carrinho 1]", "Sabão"
            ),
            resumo(montarLinhas(itens, carrinhoRecolhido = false))
        )
    }

    @Test
    fun ordemAlfabetica_ignoraAcentosEMaiusculas() {
        val itens = listOf(item("pão"), item("Óleo"), item("Ovos"), item("arroz"), item("Água"))
        val nomes = resumo(montarLinhas(itens, carrinhoRecolhido = false)).drop(1)
        assertEquals(listOf("Água", "arroz", "Óleo", "Ovos", "pão"), nomes)
    }

    @Test
    fun categoriasComCaixaDiferente_ficamNaMesmaSecao() {
        val itens = listOf(item("Pão", "Padaria"), item("Bolo", "padaria"))
        val linhas = montarLinhas(itens, carrinhoRecolhido = false)
        assertEquals(1, linhas.count { it is LinhaLista.Secao })
    }

    @Test
    fun carrinhoRecolhido_mostraSoOCabecalho() {
        val itens = listOf(item("Leite", comprado = true), item("Café", comprado = true), item("Sal"))
        val linhas = montarLinhas(itens, carrinhoRecolhido = true)
        val carrinho = linhas.last() as LinhaLista.Secao
        assertTrue(carrinho.ehCarrinho && carrinho.recolhida)
        assertEquals(2, carrinho.quantidade)
        assertEquals(listOf("[ 1]", "Sal", "[Carrinho 2]"), resumo(linhas))
    }

    @Test
    fun listaVazia_naoTemLinhas() {
        assertTrue(montarLinhas(emptyList(), carrinhoRecolhido = false).isEmpty())
    }
}
