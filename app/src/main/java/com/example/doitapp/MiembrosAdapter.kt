package com.example.doitapp

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MiembroAdapter(
    private val listaMiembros: MutableList<MiembroRanking>,
    private val onMiembroClick: ((MiembroRanking) -> Unit)? = null
) : RecyclerView.Adapter<MiembroAdapter.MiembroViewHolder>() {

    class MiembroViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtPosicion: TextView = itemView.findViewById(R.id.txtPosicion)
        val txtNombreMiembro: TextView = itemView.findViewById(R.id.txtNombreMiembro)
        val txtRachaMiembro: TextView = itemView.findViewById(R.id.txtRachaMiembro)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MiembroViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_miembro, parent, false)
        return MiembroViewHolder(view)
    }

    override fun onBindViewHolder(holder: MiembroViewHolder, position: Int) {
        val miembro = listaMiembros[position]

        holder.txtPosicion.text = when (position) {
            0 -> "🏆"
            1 -> "🥈"
            2 -> "🥉"
            else -> "${position + 1}."
        }

        holder.txtNombreMiembro.text = miembro.username
        holder.txtRachaMiembro.text = "🔥 ${miembro.racha} días"

        holder.itemView.setOnClickListener {
            onMiembroClick?.invoke(miembro)
        }
    }

    override fun getItemCount(): Int = listaMiembros.size
}