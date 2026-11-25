package br.com.listou

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.widget.doAfterTextChanged
import br.com.listou.data.ItemDao
import br.com.listou.data.ItemDaoSQLite
import br.com.listou.model.ItemCompra
import br.com.listou.ui.emReais
import br.com.listou.ui.formatarPreco
import br.com.listou.ui.formatarQuantidade
import br.com.listou.ui.nomeDaUnidade
import br.com.listou.ui.paraNumero
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.math.BigDecimal
import java.math.RoundingMode

class FormItemActivity : AppCompatActivity() {

    private lateinit var dao: ItemDao
    private lateinit var tilNome: TextInputLayout
    private lateinit var edtNome: TextInputEditText
    private lateinit var tilQuantidade: TextInputLayout
    private lateinit var edtQuantidade: TextInputEditText
    private lateinit var btnMenos: Button
    private lateinit var grpUnidade: ChipGroup
    private lateinit var tilPreco: TextInputLayout
    private lateinit var edtPreco: TextInputEditText
    private lateinit var actCategoria: MaterialAutoCompleteTextView
    private lateinit var swtNoCarrinho: MaterialSwitch

    private var idItem = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_form_item)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            // ime() = teclado: com ele aberto, o botão Salvar sobe e continua visível
            val barras = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        dao = ItemDaoSQLite(this)

        tilNome = findViewById(R.id.tilNome)
        edtNome = findViewById(R.id.edtNome)
        tilQuantidade = findViewById(R.id.tilQuantidade)
        edtQuantidade = findViewById(R.id.edtQuantidade)
        btnMenos = findViewById(R.id.btnMenos)
        grpUnidade = findViewById(R.id.grpUnidade)
        tilPreco = findViewById(R.id.tilPreco)
        edtPreco = findViewById(R.id.edtPreco)
        actCategoria = findViewById(R.id.actCategoria)
        swtNoCarrinho = findViewById(R.id.swtNoCarrinho)

        idItem = intent.getLongExtra(EXTRA_ID, 0L)
        val editando = idItem != 0L

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setTitle(if (editando) R.string.titulo_editar else R.string.titulo_novo)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.menu.findItem(R.id.acaoExcluir).isVisible = editando
        toolbar.setOnMenuItemClickListener { acao ->
            if (acao.itemId == R.id.acaoExcluir) {
                confirmarExclusao()
                true
            } else {
                false
            }
        }

        // Só preenche na primeira abertura. Se a tela girar, os campos já guardam
        // sozinhos o que foi digitado, e preencher de novo apagaria as alterações.
        if (savedInstanceState == null) {
            if (editando) {
                preencherCampos()
            } else {
                edtQuantidade.setText("1")
                edtNome.setText(intent.getStringExtra(EXTRA_NOME).orEmpty())
                edtNome.setSelection(edtNome.length())
                mostrarTeclado()
            }
        }

        btnMenos.setOnClickListener { mudarQuantidade(-1) }
        findViewById<Button>(R.id.btnMais).setOnClickListener { mudarQuantidade(+1) }

        // O erro some assim que a pessoa começa a corrigir o campo
        edtNome.doAfterTextChanged { tilNome.error = null }
        edtQuantidade.doAfterTextChanged {
            tilQuantidade.error = null
            atualizarDicas()
        }
        edtPreco.doAfterTextChanged {
            tilPreco.error = null
            atualizarDicas()
        }
        grpUnidade.setOnCheckedStateChangeListener { _, _ -> atualizarDicas() }
        atualizarDicas()

        findViewById<Button>(R.id.btnSalvar).setOnClickListener { salvar() }
    }

    private fun mostrarTeclado() {
        edtNome.requestFocus()
        edtNome.post {
            WindowCompat.getInsetsController(window, edtNome).show(WindowInsetsCompat.Type.ime())
        }
    }

    private fun preencherCampos() {
        val item = dao.buscarPorId(idItem) ?: return
        edtNome.setText(item.nome)
        edtQuantidade.setText(item.quantidade.formatarQuantidade())
        selecionarUnidade(item.unidade)
        if (item.preco > 0) edtPreco.setText(item.preco.formatarPreco())
        // false = não filtrar as sugestões; assim a setinha continua mostrando todas
        actCategoria.setText(item.categoria, false)
        swtNoCarrinho.isChecked = item.comprado
    }

    private fun selecionarUnidade(unidade: String) {
        val chip = grpUnidade.children
            .filterIsInstance<Chip>()
            .firstOrNull { it.text.toString() == unidade }
        if (chip != null) grpUnidade.check(chip.id)
    }

    private fun unidadeSelecionada(): String {
        val chip = grpUnidade.findViewById<Chip>(grpUnidade.checkedChipId)
        return chip?.text?.toString() ?: getString(R.string.unidade_un)
    }

    /** Quanto o − e o + mudam: meio quilo ou meio litro, ou uma unidade inteira. */
    private fun passoDaQuantidade(): Double = when (grpUnidade.checkedChipId) {
        R.id.chipKg, R.id.chipL -> 0.5
        else -> 1.0
    }

    private fun mudarQuantidade(direcao: Int) {
        val atual = edtQuantidade.text.toString().paraNumero() ?: 0.0
        val nova = BigDecimal.valueOf(atual + direcao * passoDaQuantidade())
            .setScale(3, RoundingMode.HALF_UP)
            .toDouble()
        if (nova <= 0.0) return
        edtQuantidade.setText(nova.formatarQuantidade())
        edtQuantidade.setSelection(edtQuantidade.length())
    }

    /** Dica do preço conforme a unidade, subtotal ao vivo e o botão − só quando dá para diminuir. */
    private fun atualizarDicas() {
        val quantidade = edtQuantidade.text.toString().paraNumero()
        val preco = edtPreco.text.toString().paraNumero()

        tilPreco.hint = getString(R.string.dica_preco, getString(nomeDaUnidade(unidadeSelecionada())))
        tilPreco.helperText =
            if (quantidade != null && quantidade > 0 && preco != null && preco > 0) {
                getString(R.string.subtotal_previsto, ItemCompra.calcularSubtotal(quantidade, preco).emReais())
            } else {
                null
            }
        btnMenos.isEnabled = (quantidade ?: 0.0) > passoDaQuantidade()
    }

    private fun salvar() {
        val nome = edtNome.text.toString().trim()
        val quantidade = edtQuantidade.text.toString().paraNumero()
        val textoPreco = edtPreco.text.toString().trim()
        val preco = if (textoPreco.isEmpty()) 0.0 else textoPreco.paraNumero()
        val categoria = actCategoria.text.toString().trim()

        tilNome.error = if (nome.isEmpty()) getString(R.string.erro_obrigatorio) else null
        tilQuantidade.error =
            if (quantidade == null || quantidade <= 0.0) getString(R.string.erro_quantidade) else null
        tilPreco.error = if (preco == null) getString(R.string.erro_preco) else null

        if (nome.isEmpty() || quantidade == null || quantidade <= 0.0 || preco == null) return

        val item = ItemCompra(
            id = idItem,
            nome = nome,
            quantidade = quantidade,
            unidade = unidadeSelecionada(),
            preco = preco,
            categoria = categoria,
            comprado = swtNoCarrinho.isChecked
        )

        if (idItem == 0L) {
            dao.inserir(item)
        } else {
            dao.atualizar(item)
        }

        Toast.makeText(this, R.string.item_salvo, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun confirmarExclusao() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.titulo_excluir)
            .setMessage(getString(R.string.mensagem_excluir, edtNome.text.toString().trim()))
            .setNegativeButton(R.string.botao_cancelar, null)
            .setPositiveButton(R.string.botao_excluir) { _, _ ->
                dao.excluir(idItem)
                Toast.makeText(this, R.string.item_excluido, Toast.LENGTH_SHORT).show()
                finish()
            }
            .show()
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_NOME = "extra_nome"
    }
}
