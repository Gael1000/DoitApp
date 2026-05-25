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
import com.example.doitapp.databinding.ActivityEditarHabitoBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class EditarHabito : AppCompatActivity() {

    private lateinit var binding: ActivityEditarHabitoBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private val listaCategorias = mutableListOf<String>()
    private val diasSeleccionados = mutableSetOf<String>()
    private val diasSemana = arrayOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    private var habitoId: String = ""
    private var nombreOriginal: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditarHabitoBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        habitoId = intent.getStringExtra("habitoId") ?: ""
        nombreOriginal = intent.getStringExtra("nombre") ?: ""
        val descripcion = intent.getStringExtra("descripcion") ?: ""
        val dias = intent.getStringExtra("dias") ?: ""
        val horas = intent.getStringExtra("horas") ?: ""
        val categoria = intent.getStringExtra("categoria") ?: ""

        binding.editNombre.setText(nombreOriginal)
        binding.editDescripcion.setText(descripcion)
        binding.editHoras.setText(horas)
        binding.editDias.setText(dias)

        dias.split(", ").forEach { if (it.isNotEmpty()) diasSeleccionados.add(it) }

        cargarCategorias(categoria)

        binding.editHoras.isFocusable = false
        binding.editHoras.setOnClickListener {
            val calendar = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                binding.editHoras.setText(String.format("%02d:%02d", hour, minute))
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
        }

        binding.editDias.isFocusable = false
        binding.editDias.setOnClickListener {
            val seleccionados = BooleanArray(diasSemana.size) { diasSeleccionados.contains(diasSemana[it]) }
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Selecciona los días")
                .setMultiChoiceItems(diasSemana, seleccionados) { _, which, isChecked ->
                    if (isChecked) diasSeleccionados.add(diasSemana[which])
                    else diasSeleccionados.remove(diasSemana[which])
                }
                .setPositiveButton("Aceptar") { _, _ ->
                    val ordenados = diasSemana.filter { diasSeleccionados.contains(it) }
                    binding.editDias.setText(ordenados.joinToString(", "))
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnGuardarCambios.setOnClickListener {
            guardarCambios()
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_crear
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                R.id.nav_crear -> true
                R.id.nav_grupos -> {
                    startActivity(Intent(this, Grupos::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                R.id.nav_perfil -> {
                    startActivity(Intent(this, Perfil::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                else -> false
            }
        }
    }

    private fun cargarCategorias(categoriaActual: String) {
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
                binding.editCategoria.adapter = adapter
                val index = listaCategorias.indexOf(categoriaActual)
                if (index >= 0) binding.editCategoria.setSelection(index)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar categorías", Toast.LENGTH_SHORT).show()
            }
    }

    private fun guardarCambios() {
        val nombre = binding.editNombre.text.toString().trim()
        val descripcion = binding.editDescripcion.text.toString().trim()
        val dias = binding.editDias.text.toString().trim()
        val horas = binding.editHoras.text.toString().trim()
        val categoria = binding.editCategoria.selectedItem?.toString() ?: ""
        val userId = auth.currentUser?.uid ?: return

        // Limpiar errores previos
        binding.editNombre.error = null
        binding.editDescripcion.error = null
        binding.editDias.error = null
        binding.editHoras.error = null

        // Validaciones
        if (nombre.isEmpty()) {
            binding.editNombre.error = "El nombre no puede estar vacío"
            return
        }
        if (nombre.length < 3) {
            binding.editNombre.error = "Mínimo 3 caracteres"
            return
        }
        if (nombre.length > 30) {
            binding.editNombre.error = "Máximo 30 caracteres"
            return
        }
        if (nombre.all { it.isDigit() }) {
            binding.editNombre.error = "El nombre no puede ser solo números"
            return
        }
        if (!nombre.all { it.isLetterOrDigit() || it.isWhitespace() }) {
            binding.editNombre.error = "El nombre no puede contener símbolos"
            return
        }
        if (descripcion.length > 100) {
            binding.editDescripcion.error = "Máximo 100 caracteres"
            return
        }
        if (dias.isEmpty()) {
            binding.editDias.error = "Selecciona al menos un día"
            return
        }
        if (horas.isEmpty()) {
            binding.editHoras.error = "Selecciona la hora"
            return
        }
        if (categoria.isEmpty()) {
            Toast.makeText(this, "Selecciona una categoría", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnGuardarCambios.isEnabled = false

        // Si el nombre cambió, comprobar que no exista otro hábito con ese nombre
        if (nombre != nombreOriginal) {
            db.collection("habitos")
                .whereEqualTo("userId", userId)
                .whereEqualTo("grupoId", "")
                .whereEqualTo("nombre", nombre)
                .get()
                .addOnSuccessListener { docs ->
                    if (!docs.isEmpty) {
                        binding.btnGuardarCambios.isEnabled = true
                        binding.editNombre.error = "Ya tienes un hábito con ese nombre"
                        return@addOnSuccessListener
                    }
                    actualizarHabito(nombre, descripcion, dias, horas, categoria, userId)
                }
                .addOnFailureListener {
                    binding.btnGuardarCambios.isEnabled = true
                    Toast.makeText(this, "Error al verificar el nombre", Toast.LENGTH_SHORT).show()
                }
        } else {
            actualizarHabito(nombre, descripcion, dias, horas, categoria, userId)
        }
    }

    private fun actualizarHabito(nombre: String, descripcion: String, dias: String, horas: String, categoria: String, userId: String) {
        // Cancelar notificaciones anteriores
        val habitoAnterior = Habito(
            id = habitoId,
            nombre = intent.getStringExtra("nombre") ?: "",
            dias = intent.getStringExtra("dias") ?: "",
            horas = intent.getStringExtra("horas") ?: "",
            descripcion = intent.getStringExtra("descripcion") ?: "",
            categoria = intent.getStringExtra("categoria") ?: "",
            userId = userId
        )
        NotificationHelper.cancelarNotificaciones(this, habitoAnterior)

        db.collection("habitos").document(habitoId)
            .update(
                "nombre", nombre,
                "descripcion", descripcion,
                "dias", dias,
                "horas", horas,
                "categoria", categoria
            )
            .addOnSuccessListener {
                val habitoActualizado = Habito(
                    id = habitoId,
                    nombre = nombre,
                    descripcion = descripcion,
                    dias = dias,
                    horas = horas,
                    categoria = categoria,
                    userId = userId
                )
                NotificationHelper.programarNotificaciones(this, habitoActualizado)
                Toast.makeText(this, "¡Hábito actualizado!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnGuardarCambios.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}