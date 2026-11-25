package br.com.listou.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import br.com.listou.R
import br.com.listou.model.ItemCompra

/**
 * Adapter comum (Parte 3): usa o layout pronto do sistema, com duas linhas de texto.
 * O app final usa o ItemAdapter; este fica no projeto para estudo e comparação.
 */
class ItemSimplesAdapter(
    private val itens: List<ItemCompra>
) : RecyclerView.Adapter<ItemSimplesAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val texto1: TextView = itemView.findViewById(android.R.id.text1)
        val texto2: TextView = itemView.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = itens[position]
        holder.texto1.text = item.nome
        holder.texto2.text = holder.itemView.context.getString(
            R.string.quantidade_unidade, item.quantidade.formatarQuantidade(), item.unidade
        )
    }

    override fun getItemCount(): Int = itens.size
}
