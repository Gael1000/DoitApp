package com.example.doitapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.doitapp.databinding.ActivityDetalleGrupoBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DetalleGrupo : AppCompatActivity() {

    private lateinit var binding: ActivityDetalleGrupoBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val listaMiembros = mutableListOf<MiembroRanking>()
    private lateinit var miembroAdapter: MiembroAdapter
    private var habitoIdGrupo = ""
    private var grupoId = ""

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleGrupoBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        grupoId = intent.getStringExtra("grupoId") ?: ""
        val nombre = intent.getStringExtra("nombre") ?: ""
        val descripcion = intent.getStringExtra("descripcion") ?: ""
        val codigo = intent.getStringExtra("codigoInvitacion") ?: ""

        binding.txtNombreDetalleGrupo.text = nombre
        binding.txtDescripcionDetalleGrupo.text = descripcion
        binding.txtCodigoDetalleGrupo.text = codigo

        miembroAdapter = MiembroAdapter(listaMiembros) { miembro ->
            val currentUserId = auth.currentUser?.uid ?: return@MiembroAdapter
            if (miembro.userId == currentUserId) {
                // Si es el propio usuario va a su perfil normal
                startActivity(Intent(this, Perfil::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
            } else {
                // Si es otro usuario va a PerfilUsuario
                startActivity(Intent(this, PerfilUsuario::class.java).apply {
                    putExtra("userId", miembro.userId)
                    putExtra("username", miembro.username)
                })
            }
        }

        binding.recyclerMiembros.apply {
            layoutManager = LinearLayoutManager(this@DetalleGrupo)
            adapter = miembroAdapter
        }

        cargarDetallesGrupo()

        binding.btnCompletarHoyGrupo.setOnClickListener {
            completarHabitoGrupo()
        }

        binding.btnAbandonarGrupo.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Abandonar grupo")
                .setMessage("¿Seguro que quieres abandonar \"$nombre\"?")
                .setPositiveButton("Abandonar") { _, _ -> abandonarGrupo() }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_grupos
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> { startActivity(Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }); finish(); true }
                R.id.nav_crear -> { startActivity(Intent(this, Crearhabito::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }); finish(); true }
                R.id.nav_grupos -> { startActivity(Intent(this, Grupos::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }); finish(); true }
                R.id.nav_perfil -> { startActivity(Intent(this, Perfil::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }); finish(); true }
                else -> false
            }
        }
    }

    private fun cargarDetallesGrupo() {
        val userId = auth.currentUser?.uid ?: return
        val fechaHoy = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        db.collection("grupos").document(grupoId).get()
            .addOnSuccessListener { doc ->
                val miembros = (doc.get("miembros") as? List<String> ?: emptyList()).distinct()

                db.collection("habitos")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("grupoId", grupoId)
                    .get()
                    .addOnSuccessListener { habitosDocs ->
                        if (!habitosDocs.isEmpty) {
                            val habitoDoc = habitosDocs.first()
                            habitoIdGrupo = habitoDoc.id
                            val dias = habitoDoc.getString("dias") ?: ""
                            binding.txtHabitoDetalleGrupo.text = habitoDoc.getString("nombre") ?: ""
                            binding.txtHabitoDiasGrupo.text = "📅 $dias"
                            binding.txtHabitoHoraGrupo.text = "🕐 ${habitoDoc.getString("horas") ?: ""}"

                            if (!esDiaDelHabito(dias)) {
                                binding.btnCompletarHoyGrupo.text = "No toca hoy"
                                binding.btnCompletarHoyGrupo.setTextColor(getColor(android.R.color.darker_gray))
                                binding.btnCompletarHoyGrupo.isClickable = false
                            } else {
                                val docId = "${userId}_${habitoIdGrupo}_${fechaHoy}"
                                db.collection("Completados").document(docId).get()
                                    .addOnSuccessListener { completadoDoc ->
                                        if (completadoDoc.exists()) {
                                            binding.btnCompletarHoyGrupo.text = "✓ Completado hoy"
                                            binding.btnCompletarHoyGrupo.setTextColor(getColor(android.R.color.darker_gray))
                                            binding.btnCompletarHoyGrupo.isClickable = false
                                        } else {
                                            binding.btnCompletarHoyGrupo.text = "✓ Completar hoy"
                                            binding.btnCompletarHoyGrupo.setTextColor(getColor(R.color.acento))
                                            binding.btnCompletarHoyGrupo.isClickable = true
                                        }
                                    }
                            }
                        }
                        cargarRankingMiembros(miembros)
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar el grupo", Toast.LENGTH_SHORT).show()
            }
    }

    private fun completarHabitoGrupo() {
        val userId = auth.currentUser?.uid ?: return
        val fechaHoy = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        if (habitoIdGrupo.isEmpty()) {
            Toast.makeText(this, "No tienes hábito de grupo", Toast.LENGTH_SHORT).show()
            return
        }

        val docId = "${userId}_${habitoIdGrupo}_${fechaHoy}"

        db.collection("Completados").document(docId).get()
            .addOnSuccessListener { completadoDoc ->
                if (completadoDoc.exists()) {
                    Toast.makeText(this, "Ya completaste este hábito hoy", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                db.collection("Completados").document(docId)
                    .set(hashMapOf("userId" to userId, "habitoId" to habitoIdGrupo, "fecha" to fechaHoy))
                    .addOnSuccessListener {
                        db.collection("habitos").document(habitoIdGrupo).get()
                            .addOnSuccessListener { habitoDoc ->
                                val nuevaRacha = (habitoDoc.getLong("racha")?.toInt() ?: 0) + 1
                                db.collection("habitos").document(habitoIdGrupo)
                                    .update("racha", nuevaRacha)
                                    .addOnSuccessListener {
                                        binding.btnCompletarHoyGrupo.text = "✓ Completado hoy"
                                        binding.btnCompletarHoyGrupo.setTextColor(getColor(android.R.color.darker_gray))
                                        binding.btnCompletarHoyGrupo.isClickable = false
                                        Toast.makeText(this, "¡Hábito completado!", Toast.LENGTH_SHORT).show()
                                        db.collection("grupos").document(grupoId).get()
                                            .addOnSuccessListener { doc ->
                                                val miembros = (doc.get("miembros") as? List<String> ?: emptyList()).distinct()
                                                cargarRankingMiembros(miembros)
                                            }
                                    }
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al completar", Toast.LENGTH_SHORT).show()
                    }
            }
    }

    private fun cargarRankingMiembros(miembros: List<String>) {
        listaMiembros.clear()
        var cargados = 0

        if (miembros.isEmpty()) {
            miembroAdapter.notifyDataSetChanged()
            return
        }

        for (userId in miembros) {
            db.collection("usuarios").document(userId).get()
                .addOnSuccessListener { usuarioDoc ->
                    val username = usuarioDoc.getString("username") ?: "Usuario"

                    db.collection("habitos")
                        .whereEqualTo("userId", userId)
                        .whereEqualTo("grupoId", grupoId)
                        .get()
                        .addOnSuccessListener { habitosDocs ->
                            val racha = if (!habitosDocs.isEmpty)
                                habitosDocs.first().getLong("racha")?.toInt() ?: 0
                            else 0

                            listaMiembros.add(MiembroRanking(username, racha, userId))
                            cargados++
                            if (cargados == miembros.size) {
                                listaMiembros.sortByDescending { it.racha }
                                miembroAdapter.notifyDataSetChanged()
                            }
                        }
                        .addOnFailureListener {
                            listaMiembros.add(MiembroRanking(username, 0, userId))
                            cargados++
                            if (cargados == miembros.size) {
                                listaMiembros.sortByDescending { it.racha }
                                miembroAdapter.notifyDataSetChanged()
                            }
                        }
                }
        }
    }

    private fun abandonarGrupo() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("grupos").document(grupoId).get()
            .addOnSuccessListener { doc ->
                val miembros = doc.get("miembros") as? MutableList<String> ?: mutableListOf()
                miembros.remove(userId)

                db.collection("habitos")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("grupoId", grupoId)
                    .get()
                    .addOnSuccessListener { habitosDocs ->
                        for (h in habitosDocs) {
                            db.collection("habitos").document(h.id).delete()
                        }
                    }

                if (miembros.isEmpty()) {
                    db.collection("grupos").document(grupoId).delete()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Grupo eliminado", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, Grupos::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            })
                            finish()
                        }
                } else {
                    db.collection("grupos").document(grupoId)
                        .update("miembros", miembros)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Has abandonado el grupo", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, Grupos::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            })
                            finish()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al abandonar el grupo", Toast.LENGTH_SHORT).show()
            }
    }
}