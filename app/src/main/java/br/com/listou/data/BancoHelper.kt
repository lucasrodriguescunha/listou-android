package br.com.listou.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BancoHelper(context: Context) :
    SQLiteOpenHelper(context, NOME_BANCO, null, VERSAO_BANCO) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABELA_ITENS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NOME TEXT NOT NULL,
                $COL_QUANTIDADE REAL NOT NULL DEFAULT 1,
                $COL_UNIDADE TEXT NOT NULL DEFAULT 'un',
                $COL_PRECO REAL NOT NULL DEFAULT 0,
                $COL_CATEGORIA TEXT NOT NULL,
                $COL_COMPRADO INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        inserirExemplo(db, "Arroz", 1.0, "pct", 24.90, "Mercearia")
        inserirExemplo(db, "Feijão carioca", 2.0, "pct", 8.49, "Mercearia")
        inserirExemplo(db, "Leite integral", 6.0, "L", 4.79, "Laticínios")
        inserirExemplo(db, "Banana", 1.5, "kg", 6.99, "Hortifrúti")
        inserirExemplo(db, "Pão francês", 0.5, "kg", 15.90, "Padaria")
        inserirExemplo(db, "Detergente", 2.0, "un", 2.49, "Limpeza")
    }

    // Migração sem apagar os dados: cada versão aplica só o que mudou desde a anterior.
    // (Apagar a tabela e recriar, como no Acervo, faria o usuário perder a lista.)
    override fun onUpgrade(db: SQLiteDatabase, versaoAntiga: Int, versaoNova: Int) {
        if (versaoAntiga < 2) {
            // v2: "sem categoria" passou a ser gravado como texto vazio
            db.execSQL(
                "UPDATE $TABELA_ITENS SET $COL_CATEGORIA = '' WHERE $COL_CATEGORIA = 'Sem categoria'"
            )
        }
    }

    private fun inserirExemplo(
        db: SQLiteDatabase,
        nome: String,
        quantidade: Double,
        unidade: String,
        preco: Double,
        categoria: String
    ) {
        val valores = ContentValues().apply {
            put(COL_NOME, nome)
            put(COL_QUANTIDADE, quantidade)
            put(COL_UNIDADE, unidade)
            put(COL_PRECO, preco)
            put(COL_CATEGORIA, categoria)
            put(COL_COMPRADO, 0)
        }
        db.insert(TABELA_ITENS, null, valores)
    }

    companion object {
        const val NOME_BANCO = "listou.db"
        const val VERSAO_BANCO = 2

        const val TABELA_ITENS = "itens"
        const val COL_ID = "id"
        const val COL_NOME = "nome"
        const val COL_QUANTIDADE = "quantidade"
        const val COL_UNIDADE = "unidade"
        const val COL_PRECO = "preco"
        const val COL_CATEGORIA = "categoria"
        const val COL_COMPRADO = "comprado"
    }
}
