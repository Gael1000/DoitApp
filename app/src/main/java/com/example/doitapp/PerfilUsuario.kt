package com.example.doitapp

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivityPerfilUsuarioBinding
import com.google.firebase.firestore.FirebaseFirestore

class PerfilUsuario : AppCompatActivity() {

    private lateinit var binding: ActivityPerfilUsuarioBinding
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPerfilUsuarioBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = FirebaseFirestore.getInstance()

        val userId = intent.getStringExtra("userId") ?: ""
        val username = intent.getStringExtra("username") ?: "Usuario"

        binding.txtNombreUsuario.text = username
        mostrarAvatar(username)

        binding.btnVolver.setOnClickListener { finish() }

        cargarEstadisticas(userId)
        cargarHabitoDestacado(userId)
    }

    private fun mostrarAvatar(username: String) {
        val inicial = username.firstOrNull()?.uppercaseChar() ?: '?'
        val size = 200

        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val paintFondo = Paint(Paint.ANTI_ALIAS_FLAG)
        paintFondo.color = resources.getColor(R.color.acento, theme)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paintFondo)

        val paintTexto = Paint(Paint.ANTI_ALIAS_FLAG)
        paintTexto.color = Color.WHITE
        paintTexto.textSize = size * 0.45f
        paintTexto.textAlign = Paint.Align.CENTER
        paintTexto.isFakeBoldText = true

        val yPos = (canvas.height / 2f) - ((paintTexto.descent() + paintTexto.ascent()) / 2f)
        canvas.drawText(inicial.toString(), size / 2f, yPos, paintTexto)

        binding.imgAvatarUsuario.setImageBitmap(bitmap)
    }

    private fun cargarEstadisticas(userId: String) {
        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .whereEqualTo("grupoId", "")
            .get()
            .addOnSuccessListener { documents ->
                binding.txtNumHabitosUsuario.text = documents.size().toString()
            }

        db.collection("grupos")
            .whereArrayContains("miembros", userId)
            .get()
            .addOnSuccessListener { documents ->
                binding.txtNumGruposUsuario.text = documents.size().toString()
            }
    }

    private fun cargarHabitoDestacado(userId: String) {
        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .whereEqualTo("grupoId", "")
            .orderBy("racha", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val habito = documents.first()
                    binding.txtHabitoDestacadoUsuario.text = habito.getString("nombre") ?: ""
                    val racha = habito.getLong("racha")?.toInt() ?: 0
                    binding.txtHabitoDiasUsuario.text = "🔥 $racha días completados · ${habito.getString("dias") ?: ""}"
                }
            }
            .addOnFailureListener {
                db.collection("habitos")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("grupoId", "")
                    .limit(1)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (!documents.isEmpty) {
                            val habito = documents.first()
                            binding.txtHabitoDestacadoUsuario.text = habito.getString("nombre") ?: ""
                            binding.txtHabitoDiasUsuario.text = habito.getString("dias") ?: ""
                        }
                    }
            }
    }
}