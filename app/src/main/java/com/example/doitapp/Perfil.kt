package com.example.doitapp

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivityPerfilBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class Perfil : AppCompatActivity() {

    private lateinit var binding: ActivityPerfilBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPerfilBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        cargarDatosPerfil()
        cargarHabitoDestacado()
        cargarEstadisticas()

        binding.btnSoporte.setOnClickListener {
            startActivity(Intent(this, Soporte::class.java))
        }

        binding.btnCerrarSesion.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Seguro que quieres cerrar sesión?")
                .setPositiveButton("Cerrar sesión") { _, _ ->
                    auth.signOut()
                    val intent = Intent(this, Login::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_perfil
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                R.id.nav_crear -> {
                    startActivity(Intent(this, Crearhabito::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                R.id.nav_grupos -> {
                    startActivity(Intent(this, Grupos::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                R.id.nav_perfil -> true
                else -> false
            }
        }
    }

    private fun cargarDatosPerfil() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(userId)
            .get()
            .addOnSuccessListener { doc ->
                val username = doc.getString("username") ?: "Usuario"
                binding.txtNombrePerfil.text = username
                mostrarAvatar(username)
            }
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

        binding.imgFotoPerfil.setImageBitmap(bitmap)
        binding.imgFotoPerfil.background = null
    }

    private fun cargarEstadisticas() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .whereEqualTo("grupoId", "")
            .get()
            .addOnSuccessListener { documents ->
                binding.txtNumHabitos.text = documents.size().toString()
            }

        db.collection("grupos")
            .whereArrayContains("miembros", userId)
            .get()
            .addOnSuccessListener { documents ->
                binding.txtNumGrupos.text = documents.size().toString()
            }
    }

    private fun cargarHabitoDestacado() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .whereEqualTo("grupoId", "")
            .orderBy("racha", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val habito = documents.first()
                    binding.txtHabitoDestacado.text = habito.getString("nombre") ?: ""
                    val racha = habito.getLong("racha")?.toInt() ?: 0
                    binding.txtHabitoDestacadoDias.text = "🔥 $racha días completados · ${habito.getString("dias") ?: ""}"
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
                            binding.txtHabitoDestacado.text = habito.getString("nombre") ?: ""
                            binding.txtHabitoDestacadoDias.text = habito.getString("dias") ?: ""
                        }
                    }
            }
    }
}