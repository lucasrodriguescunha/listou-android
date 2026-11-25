package br.com.listou.ui

import android.annotation.SuppressLint
import android.graphics.Paint
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import br.com.listou.R
import br.com.listou.model.ItemCompra

/**
 * Adapter personalizado com dois tipos de linha (cabeçalho de seção e item).
 * É um ListAdapter: ao receber uma lista nova, o DiffUtil compara com a anterior e anima
 * só o que mudou (o item marcado desliza até "No carrinho", em vez de a lista "piscar").
 */
class ItemAdapter(
    private val listener: ItemListener
) : ListAdapter<LinhaLista, RecyclerView.ViewHolder>(Diferenca) {

    /** Troca as linhas exibidas; [aoConcluir] roda quando a lista nova já está na tela. */
    fun atualizar(novaLista: List<LinhaLista>, aoConcluir: () -> Unit = {}) {
        submitList(novaLista) { aoConcluir() }
    }

    /** O item daquela posição, ou null se for um cabeçalho. */
    fun itemNaPosicao(posicao: Int): ItemCompra? =
        (currentList.getOrNull(posicao) as? LinhaLista.Item)?.item

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is LinhaLista.Secao -> TIPO_SECAO
        is LinhaLista.Item -> TIPO_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TIPO_SECAO) {
            SecaoViewHolder(inflater.inflate(R.layout.item_secao, parent, false))
        } else {
            ItemViewHolder(inflater.inflate(R.layout.item_compra, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val linha = getItem(position)) {
            is LinhaLista.Secao -> (holder as SecaoViewHolder).vincular(linha, listener)
            is LinhaLista.Item -> (holder as ItemViewHolder).vincular(linha.item, listener)
        }
    }

    class SecaoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgIcone: ImageView = itemView.findViewById(R.id.imgIconeSecao)
        private val txtTitulo: TextView = itemView.findViewById(R.id.txtTituloSecao)
        private val txtContagem: TextView = itemView.findViewById(R.id.txtContagemSecao)
        private val imgSeta: ImageView = itemView.findViewById(R.id.imgSeta)

        fun vincular(secao: LinhaLista.Secao, listener: ItemListener) {
            val contexto = itemView.context
            val titulo = when {
                secao.ehCarrinho -> contexto.getString(R.string.secao_carrinho)
                secao.titulo.isBlank() -> contexto.getString(R.string.sem_categoria)
                else -> secao.titulo
            }
            txtTitulo.text = titulo
            txtContagem.text = contexto.getString(R.string.contagem_secao, secao.quantidade)
            imgIcone.isVisible = secao.ehCarrinho
            imgSeta.isVisible = secao.ehCarrinho
            imgSeta.rotation = if (secao.recolhida) 0f else 180f

            // Leitor de tela: "Hortifrúti, 2 itens", anunciado como título de seção
            itemView.contentDescription = contexto.resources.getQuantityString(
                R.plurals.descricao_secao, secao.quantidade, titulo, secao.quantidade
            )
            ViewCompat.setAccessibilityHeading(itemView, true)

            // Só a seção "No carrinho" é clicável. A casca pode ter sido de uma, e agora ser da outra.
            if (secao.ehCarrinho) {
                itemView.setOnClickListener { listener.aoAlternarCarrinho() }
                ViewCompat.setStateDescription(
                    itemView,
                    contexto.getString(if (secao.recolhida) R.string.estado_recolhido else R.string.estado_expandido)
                )
            } else {
                itemView.setOnClickListener(null)
                itemView.isClickable = false
                ViewCompat.setStateDescription(itemView, null)
            }
        }
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val chkComprado: CheckBox = itemView.findViewById(R.id.chkComprado)
        private val txtNome: TextView = itemView.findViewById(R.id.txtNome)
        private val txtDetalhe: TextView = itemView.findViewById(R.id.txtDetalhe)
        private val txtSubtotal: TextView = itemView.findViewById(R.id.txtSubtotal)
        private var idAcaoExcluir = View.NO_ID

        fun vincular(item: ItemCompra, listener: ItemListener) {
            val contexto = itemView.context
            val quantidade = item.quantidade.formatarQuantidade()

            txtNome.text = item.nome

            // Com preço: "1,5 kg · R$ 6,99/kg" e o subtotal à direita. Sem preço: só "1,5 kg".
            // Os dois ramos ajustam a visibilidade: a casca reciclada pode ter vindo do outro caso.
            if (item.preco > 0) {
                txtDetalhe.text = contexto.getString(
                    R.string.quantidade_preco, quantidade, item.unidade, item.preco.emReais()
                )
                txtSubtotal.text = item.subtotal.emReais()
                txtSubtotal.visibility = View.VISIBLE
            } else {
                txtDetalhe.text = contexto.getString(R.string.quantidade_unidade, quantidade, item.unidade)
                txtSubtotal.visibility = View.GONE
            }
            aplicarEstilo(item.comprado)

            // A armadilha da reciclagem: tirar o listener antigo ANTES de mudar o isChecked
            chkComprado.contentDescription = contexto.getString(R.string.descricao_no_carrinho, item.nome)
            chkComprado.setOnCheckedChangeListener(null)
            chkComprado.isChecked = item.comprado
            chkComprado.setOnCheckedChangeListener { botao, marcado ->
                aplicarEstilo(marcado) // resposta visual imediata, antes de a lista se reorganizar
                if (marcado) botao.performHapticFeedback(vibracaoConfirmar())
                listener.aoMarcarComprado(item, marcado)
            }

            itemView.setOnClickListener { listener.aoClicar(item) }

            // Quem usa leitor de tela não consegue deslizar: "Excluir" vira uma ação do item
            if (idAcaoExcluir != View.NO_ID) ViewCompat.removeAccessibilityAction(itemView, idAcaoExcluir)
            idAcaoExcluir = ViewCompat.addAccessibilityAction(
                itemView, contexto.getString(R.string.botao_excluir)
            ) { _, _ ->
                listener.aoExcluir(item)
                true
            }
        }

        /** Item no carrinho: nome riscado e textos esmaecidos. Trata os dois casos (reciclagem). */
        private fun aplicarEstilo(comprado: Boolean) {
            txtNome.paintFlags = if (comprado) {
                txtNome.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                txtNome.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            val opacidade = if (comprado) 0.55f else 1f
            txtNome.alpha = opacidade
            txtDetalhe.alpha = opacidade
            txtSubtotal.alpha = opacidade
        }

        private fun vibracaoConfirmar(): Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
    }

    private object Diferenca : DiffUtil.ItemCallback<LinhaLista>() {
        // Mesma linha? (o item com o mesmo id, a seção com a mesma chave)
        override fun areItemsTheSame(antiga: LinhaLista, nova: LinhaLista): Boolean = when {
            antiga is LinhaLista.Item && nova is LinhaLista.Item -> antiga.item.id == nova.item.id
            antiga is LinhaLista.Secao && nova is LinhaLista.Secao -> antiga.chave == nova.chave
            else -> false
        }

        // Mesmo conteúdo? Data classes comparam todos os campos com ==
        @SuppressLint("DiffUtilEquals")
        override fun areContentsTheSame(antiga: LinhaLista, nova: LinhaLista): Boolean = antiga == nova
    }

    private companion object {
        const val TIPO_SECAO = 0
        const val TIPO_ITEM = 1
    }
}
