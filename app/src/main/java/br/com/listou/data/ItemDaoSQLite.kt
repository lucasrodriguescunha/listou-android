package br.com.listou.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import br.com.listou.model.ItemCompra

class ItemDaoSQLite(context: Context) : ItemDao {

    private val banco = BancoHelper(context)

    override fun listarTodos(): List<ItemCompra> {
        val itens = mutableListOf<ItemCompra>()
        val db = banco.readableDatabase
        val cursor = db.query(
            BancoHelper.TABELA_ITENS,   // tabela
            null,                       // colunas (null = todas)
            null, null,                 // WHERE e seus argumentos
            null, null,                 // GROUP BY e HAVING
            // ORDER BY: primeiro o que falta pegar (comprado = 0), agrupado por
            // categoria (o corredor do mercado) e, dentro dela, em ordem alfabética.
            "${BancoHelper.COL_COMPRADO} ASC, " +
                "${BancoHelper.COL_CATEGORIA} COLLATE NOCASE ASC, " +
                "${BancoHelper.COL_NOME} COLLATE NOCASE ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                itens.add(cursorParaItem(it))
            }
        }
        return itens
    }

    override fun buscarPorId(id: Long): ItemCompra? {
        val db = banco.readableDatabase
        val cursor = db.query(
            BancoHelper.TABELA_ITENS,
            null,
            "${BancoHelper.COL_ID} = ?",
            arrayOf(id.toString()),
            null, null, null
        )
        return cursor.use {
            if (it.moveToFirst()) cursorParaItem(it) else null
        }
    }

    override fun inserir(item: ItemCompra): Long {
        val db = banco.writableDatabase
        val valores = paraContentValues(item)
        if (item.id != 0L) valores.put(BancoHelper.COL_ID, item.id)
        return db.insert(BancoHelper.TABELA_ITENS, null, valores)
    }

    override fun atualizar(item: ItemCompra): Int {
        val db = banco.writableDatabase
        return db.update(
            BancoHelper.TABELA_ITENS,
            paraContentValues(item),
            "${BancoHelper.COL_ID} = ?",
            arrayOf(item.id.toString())
        )
    }

    override fun excluir(id: Long): Int {
        val db = banco.writableDatabase
        return db.delete(
            BancoHelper.TABELA_ITENS,
            "${BancoHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    override fun excluirComprados(): Int {
        val db = banco.writableDatabase
        return db.delete(
            BancoHelper.TABELA_ITENS,
            "${BancoHelper.COL_COMPRADO} = ?",
            arrayOf("1")
        )
    }

    private fun paraContentValues(item: ItemCompra) = ContentValues().apply {
        put(BancoHelper.COL_NOME, item.nome)
        put(BancoHelper.COL_QUANTIDADE, item.quantidade)
        put(BancoHelper.COL_UNIDADE, item.unidade)
        put(BancoHelper.COL_PRECO, item.preco)
        put(BancoHelper.COL_CATEGORIA, item.categoria)
        put(BancoHelper.COL_COMPRADO, if (item.comprado) 1 else 0)
    }

    private fun cursorParaItem(cursor: Cursor) = ItemCompra(
        id = cursor.getLong(cursor.getColumnIndexOrThrow(BancoHelper.COL_ID)),
        nome = cursor.getString(cursor.getColumnIndexOrThrow(BancoHelper.COL_NOME)),
        quantidade = cursor.getDouble(cursor.getColumnIndexOrThrow(BancoHelper.COL_QUANTIDADE)),
        unidade = cursor.getString(cursor.getColumnIndexOrThrow(BancoHelper.COL_UNIDADE)),
        preco = cursor.getDouble(cursor.getColumnIndexOrThrow(BancoHelper.COL_PRECO)),
        categoria = cursor.getString(cursor.getColumnIndexOrThrow(BancoHelper.COL_CATEGORIA)),
        comprado = cursor.getInt(cursor.getColumnIndexOrThrow(BancoHelper.COL_COMPRADO)) == 1
    )
}
