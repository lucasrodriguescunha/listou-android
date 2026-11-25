package br.com.listou.ui

import br.com.listou.model.ItemCompra
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatacaoTest {

    // O NumberFormat do pt-BR usa espaço não separável (U+00A0) depois do "R$"
    private fun semEspacoEspecial(texto: String) = texto.replace(' ', ' ')

    @Test
    fun emReais_usaVirgulaEDuasCasas() {
        assertEquals("R$ 12,90", semEspacoEspecial(12.9.emReais()))
        assertEquals("R$ 0,00", semEspacoEspecial(0.0.emReais()))
        assertEquals("R$ 1.234,50", semEspacoEspecial(1234.5.emReais()))
    }

    @Test
    fun formatarQuantidade_tiraZerosInuteis() {
        assertEquals("2", 2.0.formatarQuantidade())
        assertEquals("1,5", 1.5.formatarQuantidade())
        assertEquals("0,25", 0.25.formatarQuantidade())
        assertEquals("1000", 1000.0.formatarQuantidade())
    }

    @Test
    fun formatarPreco_volta_comoNumeroValido() {
        assertEquals("6,49", 6.49.formatarPreco())
        assertEquals(6.49, 6.49.formatarPreco().paraNumero()!!, 0.0001)
    }

    @Test
    fun paraNumero_aceitaVirgulaEPonto() {
        assertEquals(1.5, "1,5".paraNumero()!!, 0.0001)
        assertEquals(1.5, "1.5".paraNumero()!!, 0.0001)
        assertEquals(4.0, " 4 ".paraNumero()!!, 0.0001)
        assertNull("".paraNumero())
        assertNull("1,2,3".paraNumero())
        assertNull(",".paraNumero())
    }

    @Test
    fun subtotal_eQuantidadeVezesPreco() {
        val banana = ItemCompra(nome = "Banana", quantidade = 1.5, unidade = "kg", preco = 6.99, categoria = "Hortifrúti")
        assertEquals(10.49, banana.subtotal, 0.0001) // 10,485 arredonda para cima
        val semPreco = banana.copy(preco = 0.0)
        assertEquals(0.0, semPreco.subtotal, 0.0)
    }

    @Test
    fun totalDaLista_bateComASomaDosSubtotaisMostrados() {
        val itens = listOf(
            ItemCompra(nome = "Arroz", quantidade = 1.0, preco = 24.90, categoria = "Mercearia"),
            ItemCompra(nome = "Feijão", quantidade = 2.0, preco = 8.49, categoria = "Mercearia"),
            ItemCompra(nome = "Leite", quantidade = 6.0, preco = 4.79, categoria = "Laticínios"),
            ItemCompra(nome = "Banana", quantidade = 1.5, preco = 6.99, categoria = "Hortifrúti"),
            ItemCompra(nome = "Pão", quantidade = 0.5, preco = 15.90, categoria = "Padaria"),
            ItemCompra(nome = "Detergente", quantidade = 2.0, preco = 2.49, categoria = "Limpeza")
        )
        // 24,90 + 16,98 + 28,74 + 10,49 + 7,95 + 4,98
        assertEquals("R$ 94,04", semEspacoEspecial(itens.sumOf { it.subtotal }.emReais()))
    }
}
