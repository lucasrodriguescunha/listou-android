package br.com.listou.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import br.com.listou.R
import com.google.android.material.color.MaterialColors

/**
 * Deslizar um item para o lado exclui (a tela oferece "Desfazer" logo em seguida).
 * Enquanto desliza, aparece por trás um fundo vermelho com a lixeira: o usuário vê o que vai acontecer.
 * Cabeçalhos de seção não deslizam.
 */
class DeslizarParaExcluir(
    contexto: Context,
    private val aoDeslizar: (posicao: Int) -> Unit
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

    private val fundo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaterialColors.getColor(
            contexto, com.google.android.material.R.attr.colorErrorContainer, Color.RED
        )
    }
    private val icone = ContextCompat.getDrawable(contexto, R.drawable.ic_excluir)!!.mutate().apply {
        setTint(
            MaterialColors.getColor(
                contexto, com.google.android.material.R.attr.colorOnErrorContainer, Color.WHITE
            )
        )
    }
    private val raio = contexto.resources.getDimension(R.dimen.raio_item)
    private val margemIcone = contexto.resources.getDimensionPixelSize(R.dimen.margem_grande)

    override fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int =
        if (viewHolder is ItemAdapter.ItemViewHolder) super.getSwipeDirs(recyclerView, viewHolder) else 0

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        aoDeslizar(viewHolder.bindingAdapterPosition)
    }

    override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
    ) {
        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f) {
            val v = viewHolder.itemView
            c.drawRoundRect(
                v.left.toFloat(), v.top.toFloat(), v.right.toFloat(), v.bottom.toFloat(),
                raio, raio, fundo
            )
            val tamanho = icone.intrinsicWidth
            val topo = v.top + (v.height - tamanho) / 2
            val esquerda = if (dX > 0) v.left + margemIcone else v.right - margemIcone - tamanho
            icone.setBounds(esquerda, topo, esquerda + tamanho, topo + tamanho)
            icone.draw(c)
        }
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
    }
}
