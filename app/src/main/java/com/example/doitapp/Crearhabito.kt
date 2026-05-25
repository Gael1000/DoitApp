package com.example.doitapp

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivityCrearhabitoBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class Crearhabito : AppCompatActivity() {

    private lateinit var binding: ActivityCrearhabitoBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private val listaCategorias = mutableListOf<String>()
    private val diasSeleccionados = mutableSetOf<String>()
    private val diasSemana = arrayOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrearhabitoBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        cargarCategorias()

        binding.horasHabito.isFocusable = false
        binding.horasHabito.setOnClickListener {
            val calendar = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                binding.horasHabito.setText(String.format("%02d:%02d", hour, minute))
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
        }

        binding.diasHabito.isFocusable = false
        binding.diasHabito.setOnClickListener {
            val seleccionados = BooleanArray(diasSemana.size) { diasSeleccionados.contains(diasSemana[it]) }
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Selecciona los días")
                .setMultiChoiceItems(diasSemana, seleccionados) { _, which, isChecked ->
                    if (isChecked) diasSeleccionados.add(diasSemana[which])
                    else diasSeleccionados.remove(diasSemana[which])
                }
                .setPositiveButton("Aceptar") { _, _ ->
                    val ordenados = diasSemana.filter { diasSeleccionados.contains(it) }
                    binding.diasHabito.setText(ordenados.joinToString(", "))
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnGuardarHabito.setOnClickListener {
            guardarHabito()
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_crear
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    startActivity(intent)
                    finish()
                    true
                }
                R.id.nav_crear -> true
                R.id.nav_grupos -> {
                    val intent = Intent(this, Grupos::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    startActivity(intent)
                    true
                }
                R.id.nav_perfil -> {
                    val intent = Intent(this, Perfil::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun cargarCategorias() {
        db.collection("categorias")
            .get()
            .addOnSuccessListener { documents ->
                listaCategorias.clear()
                for (doc in documents) {
                    val nombre = doc.getString("nombre") ?: continue
                    listaCategorias.add(nombre)
                }
                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listaCategorias)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.categoriaHabito.adapter = adapter
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar categorías", Toast.LENGTH_SHORT).show()
            }
    }

    private fun guardarHabito() {
        val nombre = binding.nombreHabito.text.toString().trim()
        val descripcion = binding.descripcionHabito.text.toString().trim()
        val dias = binding.diasHabito.text.toString().trim()
        val horas = binding.horasHabito.text.toString().trim()
        val categoria = binding.categoriaHabito.selectedItem?.toString() ?: ""
        val userId = auth.currentUser?.uid ?: return

        // Validaciones locales
        if (nombre.isEmpty()) {
            binding.nombreHabito.error = "El nombre no puede estar vacío"
            return
        }
        if (nombre.length < 3) {
            binding.nombreHabito.error = "Mínimo 3 caracteres"
            return
        }
        if (nombre.length > 30) {
            binding.nombreHabito.error = "El nombre no puede tener más de 30 caracteres"
            return
        }
        if (nombre.all { it.isDigit() }) {
            binding.nombreHabito.error = "El nombre no puede ser solo números"
            return
        }
        if (!nombre.all { it.isLetterOrDigit() || it.isWhitespace() }) {
            binding.nombreHabito.error = "El nombre no puede contener símbolos"
            return
        }
        if (descripcion.length > 100) {
            binding.descripcionHabito.error = "La descripción no puede tener más de 100 caracteres"
            return
        }
        if (dias.isEmpty()) {
            binding.diasHabito.error = "Selecciona al menos un día"
            return
        }
        if (horas.isEmpty()) {
            binding.horasHabito.error = "Selecciona la hora"
            return
        }
        if (categoria.isEmpty()) {
            Toast.makeText(this, "Selecciona una categoría", Toast.LENGTH_SHORT).show()
            return
        }

        // Comprobar que no existe ya un hábito con el mismo nombre para este usuario
        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .whereEqualTo("grupoId", "")
            .whereEqualTo("nombre", nombre)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    binding.nombreHabito.error = "Ya tienes un hábito con ese nombre"
                    return@addOnSuccessListener
                }

                // Guardar el hábito
                val habito = hashMapOf(
                    "nombre" to nombre,
                    "descripcion" to descripcion,
                    "dias" to dias,
                    "horas" to horas,
                    "categoria" to categoria,
                    "userId" to userId,
                    "grupoId" to "",
                    "racha" to 0,
                    "fechaCreacion" to com.google.firebase.Timestamp.now()
                )

                db.collection("habitos")
                    .add(habito)
                    .addOnSuccessListener { documentReference ->
                        val habitoObj = Habito(
                            id = documentReference.id,
                            nombre = nombre,
                            descripcion = descripcion,
                            dias = dias,
                            horas = horas,
                            categoria = categoria,
                            userId = userId
                        )
                        NotificationHelper.programarNotificaciones(this, habitoObj)
                        Toast.makeText(this, "¡Hábito guardado!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al verificar el nombre", Toast.LENGTH_SHORT).show()
            }
    }
}