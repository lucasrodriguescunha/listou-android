package br.com.listou.data

import br.com.listou.model.ItemCompra

interface ItemDao {
    fun listarTodos(): List<ItemCompra>
    fun buscarPorId(id: Long): ItemCompra?
    /** Item novo (id = 0) ganha id do banco; com id, volta com o mesmo (usado no "Desfazer"). */
    fun inserir(item: ItemCompra): Long
    fun atualizar(item: ItemCompra): Int
    fun excluir(id: Long): Int

    /** Remove da lista tudo o que já está no carrinho. Devolve quantos itens saíram. */
    fun excluirComprados(): Int
}
