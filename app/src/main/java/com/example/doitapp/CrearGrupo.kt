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
import com.example.doitapp.databinding.ActivityCrearGrupoBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class CrearGrupo : AppCompatActivity() {

    private lateinit var binding: ActivityCrearGrupoBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val diasSeleccionados = mutableSetOf<String>()
    private val diasSemana = arrayOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    private val categorias = listOf("Deporte", "Salud", "Estudio", "Personal", "Trabajo", "Otros")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrearGrupoBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val adapterCat = ArrayAdapter(this, android.R.layout.simple_spinner_item, categorias)
        adapterCat.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategoriaGrupo.adapter = adapterCat

        binding.etHoraHabito.isFocusable = false
        binding.etHoraHabito.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, h, m ->
                binding.etHoraHabito.setText(String.format("%02d:%02d", h, m))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        binding.etDiasHabito.isFocusable = false
        binding.etDiasHabito.setOnClickListener {
            val sel = BooleanArray(diasSemana.size) { diasSeleccionados.contains(diasSemana[it]) }
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Selecciona los días")
                .setMultiChoiceItems(diasSemana, sel) { _, which, isChecked ->
                    if (isChecked) diasSeleccionados.add(diasSemana[which])
                    else diasSeleccionados.remove(diasSemana[which])
                }
                .setPositiveButton("Aceptar") { _, _ ->
                    val ordenados = diasSemana.filter { diasSeleccionados.contains(it) }
                    binding.etDiasHabito.setText(ordenados.joinToString(", "))
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnCrearGrupoConfirmar.setOnClickListener { crearGrupo() }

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

    private fun crearGrupo() {
        val nombreGrupo = binding.etNombreGrupo.text.toString().trim()
        val descripcion = binding.etDescripcionGrupo.text.toString().trim()
        val codigo = binding.etCodigoGrupo.text.toString().trim().uppercase()
        val nombreHabito = binding.etNombreHabito.text.toString().trim()
        val dias = binding.etDiasHabito.text.toString().trim()
        val hora = binding.etHoraHabito.text.toString().trim()
        val categoria = binding.spinnerCategoriaGrupo.selectedItem?.toString() ?: ""
        val userId = auth.currentUser?.uid ?: return

        // Validaciones nombre grupo
        if (nombreGrupo.isEmpty()) {
            binding.etNombreGrupo.error = "El nombre no puede estar vacío"
            return
        }
        if (nombreGrupo.length < 3) {
            binding.etNombreGrupo.error = "Mínimo 3 caracteres"
            return
        }
        if (nombreGrupo.length > 30) {
            binding.etNombreGrupo.error = "Máximo 30 caracteres"
            return
        }
        if (!nombreGrupo.all { it.isLetterOrDigit() || it.isWhitespace() }) {
            binding.etNombreGrupo.error = "El nombre no puede contener símbolos"
            return
        }

        // Validaciones descripción
        if (descripcion.length > 100) {
            binding.etDescripcionGrupo.error = "Máximo 100 caracteres"
            return
        }

        // Validaciones código
        if (codigo.isEmpty()) {
            binding.etCodigoGrupo.error = "El código no puede estar vacío"
            return
        }
        if (codigo.length < 3) {
            binding.etCodigoGrupo.error = "Mínimo 3 caracteres"
            return
        }
        if (!codigo.all { it.isLetterOrDigit() }) {
            binding.etCodigoGrupo.error = "Solo letras y números, sin símbolos"
            return
        }

        // Validaciones hábito
        if (nombreHabito.isEmpty()) {
            binding.etNombreHabito.error = "El nombre no puede estar vacío"
            return
        }
        if (nombreHabito.length < 3) {
            binding.etNombreHabito.error = "Mínimo 3 caracteres"
            return
        }
        if (nombreHabito.length > 30) {
            binding.etNombreHabito.error = "Máximo 30 caracteres"
            return
        }
        if (!nombreHabito.all { it.isLetterOrDigit() || it.isWhitespace() }) {
            binding.etNombreHabito.error = "El nombre no puede contener símbolos"
            return
        }
        if (dias.isEmpty()) {
            binding.etDiasHabito.error = "Selecciona al menos un día"
            return
        }
        if (hora.isEmpty()) {
            binding.etHoraHabito.error = "Selecciona la hora"
            return
        }

        // Verificar nombre de grupo único para este usuario
        db.collection("grupos")
            .whereEqualTo("creadoPor", userId)
            .whereEqualTo("nombre", nombreGrupo)
            .get()
            .addOnSuccessListener { docsNombre ->
                if (!docsNombre.isEmpty) {
                    binding.etNombreGrupo.error = "Ya tienes un grupo con ese nombre"
                    return@addOnSuccessListener
                }

                // Verificar código único
                db.collection("grupos").whereEqualTo("codigoInvitacion", codigo).get()
                    .addOnSuccessListener { docs ->
                        if (!docs.isEmpty) {
                            binding.etCodigoGrupo.error = "Este código ya está en uso"
                            return@addOnSuccessListener
                        }

                        val grupo = hashMapOf(
                            "nombre" to nombreGrupo,
                            "descripcion" to descripcion,
                            "codigoInvitacion" to codigo,
                            "creadoPor" to userId,
                            "miembros" to listOf(userId),
                            "habitoId" to "",
                            "fechaCreacion" to com.google.firebase.Timestamp.now()
                        )

                        db.collection("grupos").add(grupo)
                            .addOnSuccessListener { grupoRef ->
                                val grupoId = grupoRef.id

                                val habitoGrupo = hashMapOf(
                                    "nombre" to nombreHabito,
                                    "descripcion" to descripcion,
                                    "dias" to dias,
                                    "horas" to hora,
                                    "categoria" to categoria,
                                    "userId" to userId,
                                    "grupoId" to grupoId,
                                    "racha" to 0,
                                    "fechaCreacion" to com.google.firebase.Timestamp.now()
                                )

                                db.collection("habitos").add(habitoGrupo)
                                    .addOnSuccessListener { habitoRef ->
                                        db.collection("grupos").document(grupoId)
                                            .update("habitoId", habitoRef.id)
                                            .addOnSuccessListener {
                                                val habitoObj = Habito(
                                                    id = habitoRef.id,
                                                    nombre = nombreHabito,
                                                    descripcion = descripcion,
                                                    dias = dias,
                                                    horas = hora,
                                                    categoria = categoria,
                                                    userId = userId,
                                                    grupoId = grupoId
                                                )
                                                NotificationHelper.programarNotificaciones(this, habitoObj)
                                                Toast.makeText(this, "¡Grupo creado!", Toast.LENGTH_SHORT).show()
                                                startActivity(Intent(this, Grupos::class.java).apply {
                                                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                })
                                                finish()
                                            }
                                    }
                                    .addOnFailureListener { e ->
                                        Toast.makeText(this, "Error al crear hábito: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al verificar el código", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al verificar el nombre del grupo", Toast.LENGTH_SHORT).show()
            }
    }
}