package com.example.doitapp

import android.app.AlertDialog
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HabitoAdapter(
    private val listaHabitos: MutableList<Habito>,
    private val onCambios: () -> Unit
) : RecyclerView.Adapter<HabitoAdapter.HabitoViewHolder>() {

    class HabitoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtNombre: TextView = itemView.findViewById(R.id.txtNombre)
        val txtDescripcion: TextView = itemView.findViewById(R.id.txtDescripcion)
        val txtHoras: TextView = itemView.findViewById(R.id.txtHoras)
        val txtDias: TextView = itemView.findViewById(R.id.txtDias)
        val txtCategoria: TextView = itemView.findViewById(R.id.txtCategoria)
        val txtRacha: TextView = itemView.findViewById(R.id.txtRacha)
        val btnCompletarHoy: TextView = itemView.findViewById(R.id.btnCompletarHoy)
        val btnEditar: TextView = itemView.findViewById(R.id.editarHabito)
        val btnEliminar: TextView = itemView.findViewById(R.id.eliminarHabito)
    }

    private val diasMap = mapOf(
        "Lunes" to Calendar.MONDAY,
        "Martes" to Calendar.TUESDAY,
        "Miércoles" to Calendar.WEDNESDAY,
        "Jueves" to Calendar.THURSDAY,
        "Viernes" to Calendar.FRIDAY,
        "Sábado" to Calendar.SATURDAY,
        "Domingo" to Calendar.SUNDAY
    )

    private fun esDiaDelHabito(dias: String): Boolean {
        val hoy = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val diasHabito = dias.split(", ").mapNotNull { diasMap[it.trim()] }
        return diasHabito.contains(hoy)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habitos, parent, false)
        return HabitoViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitoViewHolder, position: Int) {
        val habito = listaHabitos[position]
        val context = holder.itemView.context
        val db = FirebaseFirestore.getInstance()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val fechaHoy = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        holder.txtNombre.text = habito.nombre
        holder.txtDescripcion.text = habito.descripcion
        holder.txtHoras.text = "🕐 ${habito.horas}"
        holder.txtDias.text = "📅 ${habito.dias}"
        holder.txtCategoria.text = habito.categoria
        holder.txtRacha.text = "🔥 ${habito.racha} días completados"

        if (!esDiaDelHabito(habito.dias)) {
            holder.btnCompletarHoy.text = "No toca hoy"
            holder.btnCompletarHoy.setTextColor(context.getColor(android.R.color.darker_gray))
            holder.btnCompletarHoy.isClickable = false
            setupBotonesEditar(holder, habito, db, context, position, userId)
            return
        }

        val docId = "${userId}_${habito.id}_${fechaHoy}"
        db.collection("Completados").document(docId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    holder.btnCompletarHoy.text = "✓ Completado hoy"
                    holder.btnCompletarHoy.setTextColor(context.getColor(android.R.color.darker_gray))
                    holder.btnCompletarHoy.isClickable = false
                } else {
                    holder.btnCompletarHoy.text = "✓ Completar hoy"
                    holder.btnCompletarHoy.setTextColor(context.getColor(R.color.acento))
                    holder.btnCompletarHoy.isClickable = true
                }
            }

        holder.btnCompletarHoy.setOnClickListener {
            holder.btnCompletarHoy.isClickable = false
            val completado = hashMapOf(
                "userId" to userId,
                "habitoId" to habito.id,
                "fecha" to fechaHoy
            )
            db.collection("Completados").document(docId)
                .set(completado)
                .addOnSuccessListener {
                    val nuevaRacha = habito.racha + 1
                    db.collection("habitos").document(habito.id)
                        .update("racha", nuevaRacha)
                        .addOnSuccessListener {
                            holder.btnCompletarHoy.text = "✓ Completado hoy"
                            holder.btnCompletarHoy.setTextColor(context.getColor(android.R.color.darker_gray))
                            holder.txtRacha.text = "🔥 $nuevaRacha días completados"
                            Toast.makeText(context, "¡Hábito completado!", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    holder.btnCompletarHoy.isClickable = true
                    Toast.makeText(context, "Error al completar", Toast.LENGTH_SHORT).show()
                }
        }

        setupBotonesEditar(holder, habito, db, context, position, userId)
    }

    private fun setupBotonesEditar(
        holder: HabitoViewHolder,
        habito: Habito,
        db: FirebaseFirestore,
        context: android.content.Context,
        position: Int,
        userId: String
    ) {
        holder.btnEditar.setOnClickListener {
            val intent = Intent(context, EditarHabito::class.java).apply {
                putExtra("habitoId", habito.id)
                putExtra("nombre", habito.nombre)
                putExtra("descripcion", habito.descripcion)
                putExtra("dias", habito.dias)
                putExtra("horas", habito.horas)
                putExtra("categoria", habito.categoria)
            }
            context.startActivity(intent)
        }

        holder.btnEliminar.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle("Eliminar hábito")
                .setMessage("¿Seguro que quieres eliminar \"${habito.nombre}\"? Se borrarán también todos sus registros.")
                .setPositiveButton("Eliminar") { _, _ ->
                    holder.btnEliminar.isEnabled = false
                    NotificationHelper.cancelarNotificaciones(context, habito)

                    // Borrar el hábito
                    db.collection("habitos").document(habito.id)
                        .delete()
                        .addOnSuccessListener {
                            // Borrar todos los Completados de este hábito
                            db.collection("Completados")
                                .whereEqualTo("habitoId", habito.id)
                                .get()
                                .addOnSuccessListener { completados ->
                                    val batch = db.batch()
                                    for (doc in completados) {
                                        batch.delete(doc.reference)
                                    }
                                    batch.commit()
                                }
                            listaHabitos.removeAt(position)
                            notifyItemRemoved(position)
                            notifyItemRangeChanged(position, listaHabitos.size)
                            Toast.makeText(context, "Hábito eliminado", Toast.LENGTH_SHORT).show()
                            onCambios()
                        }
                        .addOnFailureListener {
                            holder.btnEliminar.isEnabled = true
                            Toast.makeText(context, "Error al eliminar", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    override fun getItemCount(): Int = listaHabitos.size
}