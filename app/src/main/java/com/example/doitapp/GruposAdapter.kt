package com.example.doitapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GrupoAdapter(
    private val listaGrupos: MutableList<Grupo>,
    private val onGrupoClick: (Grupo) -> Unit
) : RecyclerView.Adapter<GrupoAdapter.GrupoViewHolder>() {

    class GrupoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtNombreGrupo: TextView = itemView.findViewById(R.id.txtNombreGrupo)
        val txtDescripcionGrupo: TextView = itemView.findViewById(R.id.txtDescripcionGrupo)
        val txtMiembros: TextView = itemView.findViewById(R.id.txtMiembros)
        val txtCodigo: TextView = itemView.findViewById(R.id.txtCodigo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GrupoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grupo, parent, false)
        return GrupoViewHolder(view)
    }

    override fun onBindViewHolder(holder: GrupoViewHolder, position: Int) {
        val grupo = listaGrupos[position]

        holder.txtNombreGrupo.text = grupo.nombre
        holder.txtDescripcionGrupo.text = grupo.descripcion
        holder.txtMiembros.text = "👥 ${grupo.miembros.size} miembros"
        holder.txtCodigo.text = "Código: ${grupo.codigoInvitacion}"

        holder.itemView.setOnClickListener {
            onGrupoClick(grupo)
        }
    }

    override fun getItemCount(): Int = listaGrupos.size
}