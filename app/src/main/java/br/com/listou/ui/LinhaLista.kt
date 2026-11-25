package br.com.listou.ui

import br.com.listou.model.ItemCompra
import java.text.Collator
import java.util.Locale

/**
 * Cada linha da lista é um cabeçalho de seção ou um item.
 * "sealed" garante que só existem estes dois tipos: o `when` do adapter não esquece nenhum.
 */
sealed interface LinhaLista {

    data class Secao(
        val titulo: String,
        val quantidade: Int,
        val ehCarrinho: Boolean = false,
        val recolhida: Boolean = false
    ) : LinhaLista {
        /** Identidade da seção para o DiffUtil (o número de itens pode mudar, a seção é a mesma). */
        val chave: String
            get() = if (ehCarrinho) CHAVE_CARRINHO else titulo.lowercase()
    }

    data class Item(val item: ItemCompra) : LinhaLista
}

private const val CHAVE_CARRINHO = "#carrinho"

// Ordem alfabética do português: ignora acentos e maiúsculas ("Óleo" fica junto de "Ovos",
// e não depois do "Z", como no COLLATE NOCASE do SQLite, que só entende letras sem acento).
private val ordemPortugues: Collator =
    Collator.getInstance(Locale.forLanguageTag("pt-BR")).apply { strength = Collator.PRIMARY }

/**
 * Monta as linhas da tela a partir dos itens:
 * 1. o que falta pegar, agrupado por categoria (o corredor do mercado), "Sem categoria" primeiro;
 * 2. no fim, a seção "No carrinho" (que pode estar recolhida).
 * É uma função pura (sem Android), por isso tem teste unitário próprio.
 */
fun montarLinhas(itens: List<ItemCompra>, carrinhoRecolhido: Boolean): List<LinhaLista> {
    val porNome = compareBy(ordemPortugues) { item: ItemCompra -> item.nome }
    val (noCarrinho, pendentes) = itens.partition { it.comprado }
    val linhas = mutableListOf<LinhaLista>()

    pendentes
        .groupBy { it.categoria.trim().lowercase() }
        .entries
        .sortedWith(compareBy(ordemPortugues) { it.key })
        .forEach { (_, doGrupo) ->
            linhas += LinhaLista.Secao(titulo = doGrupo.first().categoria.trim(), quantidade = doGrupo.size)
            doGrupo.sortedWith(porNome).mapTo(linhas) { LinhaLista.Item(it) }
        }

    if (noCarrinho.isNotEmpty()) {
        linhas += LinhaLista.Secao(
            titulo = "",
            quantidade = noCarrinho.size,
            ehCarrinho = true,
            recolhida = carrinhoRecolhido
        )
        if (!carrinhoRecolhido) {
            noCarrinho.sortedWith(porNome).mapTo(linhas) { LinhaLista.Item(it) }
        }
    }
    return linhas
}
