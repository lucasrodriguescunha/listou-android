package br.com.listou.ui

import br.com.listou.model.ItemCompra

interface ItemListener {
    fun aoClicar(item: ItemCompra)
    fun aoMarcarComprado(item: ItemCompra, comprado: Boolean)
    fun aoExcluir(item: ItemCompra)

    /** Toque no cabeçalho "No carrinho": recolhe ou expande a seção. */
    fun aoAlternarCarrinho()
}
