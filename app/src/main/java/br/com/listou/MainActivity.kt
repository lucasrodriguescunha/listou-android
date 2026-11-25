package br.com.listou

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import br.com.listou.data.ItemDao
import br.com.listou.data.ItemDaoSQLite
import br.com.listou.model.ItemCompra
import br.com.listou.ui.DeslizarParaExcluir
import br.com.listou.ui.ItemAdapter
import br.com.listou.ui.ItemListener
import br.com.listou.ui.LinhaLista
import br.com.listou.ui.emReais
import br.com.listou.ui.formatarQuantidade
import br.com.listou.ui.montarLinhas
import br.com.listou.ui.nomeDaUnidade
import br.com.listou.ui.paraNumero
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity(), ItemListener {

    private lateinit var dao: ItemDao
    private lateinit var adapter: ItemAdapter
    private lateinit var rvItens: RecyclerView
    private lateinit var cardResumo: View
    private lateinit var txtTotalCarrinho: TextView
    private lateinit var txtTotalPrevisto: TextView
    private lateinit var progresso: LinearProgressIndicator
    private lateinit var txtProgresso: TextView
    private lateinit var btnFinalizar: Button
    private lateinit var layoutVazio: View
    private lateinit var barraAdicionar: View
    private lateinit var tilNovoItem: TextInputLayout
    private lateinit var edtNovoItem: TextInputEditText

    private var itens: List<ItemCompra> = emptyList()
    private var carrinhoRecolhido = false
    private val reorganizarLista = Runnable { carregarItens() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        dao = ItemDaoSQLite(this)

        rvItens = findViewById(R.id.rvItens)
        cardResumo = findViewById(R.id.cardResumo)
        txtTotalCarrinho = findViewById(R.id.txtTotalCarrinho)
        txtTotalPrevisto = findViewById(R.id.txtTotalPrevisto)
        progresso = findViewById(R.id.progresso)
        txtProgresso = findViewById(R.id.txtProgresso)
        btnFinalizar = findViewById(R.id.btnFinalizar)
        layoutVazio = findViewById(R.id.layoutVazio)
        barraAdicionar = findViewById(R.id.barraAdicionar)
        tilNovoItem = findViewById(R.id.tilNovoItem)
        edtNovoItem = findViewById(R.id.edtNovoItem)
        ViewCompat.setAccessibilityHeading(findViewById(R.id.txtTituloApp), true)

        // Edge-to-edge: o app desenha atrás das barras do sistema. A raiz recua do topo e
        // das laterais; a barra de adicionar recua do fundo (navegação ou teclado aberto),
        // assim o fundo dela vai até a borda da tela e ela sobe junto com o teclado.
        val paddingBaseBarra = barraAdicionar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val barras = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(barras.left, barras.top, barras.right, 0)
            barraAdicionar.updatePadding(bottom = paddingBaseBarra + barras.bottom)
            insets
        }

        carrinhoRecolhido = savedInstanceState?.getBoolean(ESTADO_CARRINHO_RECOLHIDO) ?: false

        adapter = ItemAdapter(this)
        rvItens.layoutManager = LinearLayoutManager(this)
        rvItens.adapter = adapter
        ItemTouchHelper(DeslizarParaExcluir(this) { posicao ->
            adapter.itemNaPosicao(posicao)?.let { aoExcluir(it) }
        }).attachToRecyclerView(rvItens)

        btnFinalizar.setOnClickListener { confirmarFinalizarCompra() }
        findViewById<Button>(R.id.btnAdicionar).setOnClickListener { adicionarRapido() }
        edtNovoItem.setOnEditorActionListener { _, acao, evento ->
            val enter = evento?.keyCode == KeyEvent.KEYCODE_ENTER
            if (acao == EditorInfo.IME_ACTION_DONE || enter) {
                if (evento == null || evento.action == KeyEvent.ACTION_DOWN) adicionarRapido()
                true // mantém o teclado aberto para digitar o próximo item
            } else {
                false
            }
        }
        tilNovoItem.setEndIconOnClickListener {
            abrirFormulario(nome = edtNovoItem.text.toString().trim())
            edtNovoItem.text = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(ESTADO_CARRINHO_RECOLHIDO, carrinhoRecolhido)
    }

    override fun onResume() {
        super.onResume()
        carregarItens()
    }

    override fun onPause() {
        super.onPause()
        rvItens.removeCallbacks(reorganizarLista)
    }

    private fun carregarItens(aoConcluir: () -> Unit = {}) {
        itens = dao.listarTodos()
        mostrarLinhas(aoConcluir)
        atualizarResumo()
    }

    /**
     * Atualiza a lista sem a tela pular. Quando o primeiro item visível muda de lugar
     * (ex.: desce para "No carrinho"), o RecyclerView tende a rolar atrás dele; guardando e
     * devolvendo o estado do LayoutManager, a rolagem fica onde o usuário deixou.
     */
    private fun mostrarLinhas(aoConcluir: () -> Unit = {}) {
        val rolagem = rvItens.layoutManager?.onSaveInstanceState()
        adapter.atualizar(montarLinhas(itens, carrinhoRecolhido)) {
            rvItens.layoutManager?.onRestoreInstanceState(rolagem)
            aoConcluir()
        }
    }

    private fun atualizarResumo() {
        val noCarrinho = itens.filter { it.comprado }
        val vazia = itens.isEmpty()
        cardResumo.isVisible = !vazia
        layoutVazio.isVisible = vazia

        txtTotalCarrinho.text = noCarrinho.sumOf { it.subtotal }.emReais()
        txtTotalPrevisto.text = itens.sumOf { it.subtotal }.emReais()
        progresso.max = maxOf(itens.size, 1)
        progresso.setProgressCompat(noCarrinho.size, true)

        val tudoNoCarrinho = !vazia && noCarrinho.size == itens.size
        txtProgresso.text = if (tudoNoCarrinho) {
            getString(R.string.progresso_completo)
        } else {
            resources.getQuantityString(R.plurals.progresso_itens, itens.size, noCarrinho.size, itens.size)
        }
        btnFinalizar.isVisible = noCarrinho.isNotEmpty()
    }

    /** Barra de baixo: cria o item só com o nome. Detalhes (preço, categoria...) ficam para depois. */
    private fun adicionarRapido() {
        val nome = edtNovoItem.text.toString().trim()
        if (nome.isEmpty()) {
            edtNovoItem.requestFocus()
            return
        }
        val id = dao.inserir(ItemCompra(nome = nome))
        edtNovoItem.text = null
        carregarItens { rolarAteItem(id) }
    }

    private fun rolarAteItem(id: Long) {
        val posicao = adapter.currentList.indexOfFirst { it is LinhaLista.Item && it.item.id == id }
        if (posicao >= 0) rvItens.smoothScrollToPosition(posicao)
    }

    private fun abrirFormulario(id: Long = 0L, nome: String = "") {
        val intent = Intent(this, FormItemActivity::class.java)
        if (id != 0L) intent.putExtra(FormItemActivity.EXTRA_ID, id)
        if (nome.isNotEmpty()) intent.putExtra(FormItemActivity.EXTRA_NOME, nome)
        startActivity(intent)
    }

    override fun aoClicar(item: ItemCompra) {
        abrirFormulario(id = item.id)
    }

    override fun aoMarcarComprado(item: ItemCompra, comprado: Boolean) {
        dao.atualizar(item.copy(comprado = comprado))
        itens = dao.listarTodos()
        atualizarResumo() // o total muda na hora

        // A lista só se reorganiza depois de um instante: dá para ver o item sendo marcado
        // antes de ele descer para "No carrinho", e um toque rápido em seguida não cai,
        // sem querer, no item que subiria para o lugar dele.
        rvItens.removeCallbacks(reorganizarLista)
        rvItens.postDelayed(reorganizarLista, ATRASO_REORGANIZAR_MS)

        if (comprado && item.preco == 0.0) {
            Snackbar.make(rvItens, getString(R.string.item_no_carrinho, item.nome), DURACAO_AVISO_COM_ACAO_MS)
                .setAnchorView(barraAdicionar)
                .setAction(R.string.acao_informar_preco) { pedirPreco(item.id) }
                .show()
        }
    }

    /** Diálogo rápido "Quanto custou?", para o total gasto ficar certo sem abrir o formulário. */
    @SuppressLint("InflateParams") // a view de um diálogo não tem pai
    private fun pedirPreco(id: Long) {
        val item = dao.buscarPorId(id) ?: return
        val conteudo = layoutInflater.inflate(R.layout.dialogo_preco, null)
        val tilPreco = conteudo.findViewById<TextInputLayout>(R.id.tilPrecoDialogo)
        val edtPreco = conteudo.findViewById<TextInputEditText>(R.id.edtPrecoDialogo)
        tilPreco.hint = getString(R.string.dica_preco_dialogo, getString(nomeDaUnidade(item.unidade)))

        val dialogo = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.titulo_preco)
            .setMessage(
                getString(R.string.mensagem_preco, item.nome, item.quantidade.formatarQuantidade(), item.unidade)
            )
            .setView(conteudo)
            .setNegativeButton(R.string.botao_agora_nao, null)
            .setPositiveButton(R.string.botao_salvar) { _, _ ->
                val preco = edtPreco.text.toString().paraNumero()
                if (preco != null && preco > 0) {
                    dao.buscarPorId(id)?.let { dao.atualizar(it.copy(preco = preco)) }
                    carregarItens()
                }
            }
            .create()
        dialogo.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        dialogo.show()
        edtPreco.requestFocus()
    }

    override fun aoExcluir(item: ItemCompra) {
        dao.excluir(item.id)
        carregarItens()
        // Sem caixa de confirmação: excluir é rápido e o "Desfazer" corrige um engano
        Snackbar.make(rvItens, getString(R.string.item_removido, item.nome), DURACAO_AVISO_COM_ACAO_MS)
            .setAnchorView(barraAdicionar)
            .setAction(R.string.acao_desfazer) {
                dao.inserir(item) // mesmo id: o item volta para o mesmo lugar
                carregarItens()
            }
            .show()
    }

    override fun aoAlternarCarrinho() {
        carrinhoRecolhido = !carrinhoRecolhido
        mostrarLinhas()
    }

    private fun confirmarFinalizarCompra() {
        val noCarrinho = itens.filter { it.comprado }
        if (noCarrinho.isEmpty()) return
        val total = noCarrinho.sumOf { it.subtotal }.emReais()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.titulo_finalizar)
            .setMessage(
                resources.getQuantityString(R.plurals.mensagem_finalizar, noCarrinho.size, noCarrinho.size, total)
            )
            .setNegativeButton(R.string.botao_cancelar, null)
            .setPositiveButton(R.string.botao_finalizar_curto) { _, _ ->
                dao.excluirComprados()
                carrinhoRecolhido = false
                carregarItens()
                Snackbar.make(rvItens, getString(R.string.compra_finalizada, total), Snackbar.LENGTH_LONG)
                    .setAnchorView(barraAdicionar)
                    .show()
            }
            .show()
    }

    private companion object {
        const val ESTADO_CARRINHO_RECOLHIDO = "carrinho_recolhido"
        const val ATRASO_REORGANIZAR_MS = 600L

        // Avisos com botão (Desfazer, Informar preço) ficam mais tempo que o padrão (2,75 s):
        // no mercado a pessoa está com uma mão ocupada e precisa de tempo para reagir.
        const val DURACAO_AVISO_COM_ACAO_MS = 6000
    }
}
