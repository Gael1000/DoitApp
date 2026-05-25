package com.example.doitapp

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.doitapp.databinding.ActivityGruposBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class Grupos : AppCompatActivity() {

    private lateinit var binding: ActivityGruposBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val listaGrupos = mutableListOf<Grupo>()
    private val listaGruposFull = mutableListOf<Grupo>()
    private lateinit var grupoAdapter: GrupoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGruposBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        grupoAdapter = GrupoAdapter(listaGrupos) { grupo ->
            startActivity(Intent(this, DetalleGrupo::class.java).apply {
                putExtra("grupoId", grupo.id)
                putExtra("nombre", grupo.nombre)
                putExtra("descripcion", grupo.descripcion)
                putExtra("codigoInvitacion", grupo.codigoInvitacion)
            })
        }

        binding.recyclerGrupos.apply {
            layoutManager = LinearLayoutManager(this@Grupos)
            adapter = grupoAdapter
        }

        cargarGrupos()

        binding.etBuscadorGrupos.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filtrarGrupos(s.toString().trim())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnCrearGrupo.setOnClickListener {
            startActivity(Intent(this, CrearGrupo::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
        }

        binding.btnUnirseGrupo.setOnClickListener { mostrarDialogoCodigo() }

        binding.bottomNavigation.selectedItemId = R.id.nav_grupos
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
                R.id.nav_grupos -> true
                R.id.nav_perfil -> {
                    startActivity(Intent(this, Perfil::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); finish(); true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cargarGrupos()
    }

    private fun filtrarGrupos(texto: String) {
        listaGrupos.clear()
        if (texto.isEmpty()) {
            listaGrupos.addAll(listaGruposFull)
        } else {
            listaGrupos.addAll(listaGruposFull.filter {
                it.nombre.contains(texto, ignoreCase = true)
            })
        }
        grupoAdapter.notifyDataSetChanged()

        if (listaGrupos.isEmpty()) {
            binding.layoutVacio.visibility = View.VISIBLE
            binding.recyclerGrupos.visibility = View.GONE
            binding.textoVacioGrupos.text = when {
                listaGruposFull.isEmpty() -> "No tienes grupos aún"
                texto.isNotEmpty() -> "No hay grupos llamados\n\"$texto\""
                else -> "No tienes grupos aún"
            }
        } else {
            binding.layoutVacio.visibility = View.GONE
            binding.recyclerGrupos.visibility = View.VISIBLE
        }
    }

    private fun cargarGrupos() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("grupos")
            .whereArrayContains("miembros", userId)
            .get()
            .addOnSuccessListener { documents ->
                listaGruposFull.clear()
                for (doc in documents) {
                    listaGruposFull.add(Grupo(
                        id = doc.id,
                        nombre = doc.getString("nombre") ?: "",
                        descripcion = doc.getString("descripcion") ?: "",
                        codigoInvitacion = doc.getString("codigoInvitacion") ?: "",
                        creadoPor = doc.getString("creadoPor") ?: "",
                        miembros = (doc.get("miembros") as? List<String> ?: emptyList()).distinct()
                    ))
                }
                val textoBusqueda = binding.etBuscadorGrupos.text.toString().trim()
                filtrarGrupos(textoBusqueda)
            }
            .addOnFailureListener {
                binding.layoutVacio.visibility = View.VISIBLE
                binding.recyclerGrupos.visibility = View.GONE
                binding.textoVacioGrupos.text = "Error al cargar los grupos.\nComprueba tu conexión"
            }
    }

    private fun mostrarDialogoCodigo() {
        val input = android.widget.EditText(this)
        input.hint = "Introduce el código"
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Unirse a un grupo")
            .setView(input)
            .setPositiveButton("Unirse") { _, _ ->
                val codigo = input.text.toString().trim().uppercase()
                when {
                    codigo.isEmpty() -> Toast.makeText(this, "Introduce un código", Toast.LENGTH_SHORT).show()
                    codigo.length < 3 -> Toast.makeText(this, "El código debe tener al menos 3 caracteres", Toast.LENGTH_SHORT).show()
                    !codigo.all { it.isLetterOrDigit() } -> Toast.makeText(this, "El código solo puede tener letras y números", Toast.LENGTH_SHORT).show()
                    else -> unirseConCodigo(codigo)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun unirseConCodigo(codigo: String) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("grupos").whereEqualTo("codigoInvitacion", codigo).get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Toast.makeText(this, "Código incorrecto", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val grupoDoc = documents.first()
                val miembros = (grupoDoc.get("miembros") as? MutableList<String> ?: mutableListOf())

                if (miembros.contains(userId)) {
                    Toast.makeText(this, "Ya eres miembro de este grupo", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                miembros.add(userId)
                db.collection("grupos").document(grupoDoc.id)
                    .update("miembros", miembros)
                    .addOnSuccessListener {
                        val habitoIdRef = grupoDoc.getString("habitoId") ?: ""
                        if (habitoIdRef.isNotEmpty()) {
                            db.collection("habitos").document(habitoIdRef).get()
                                .addOnSuccessListener { habitoDoc ->
                                    val habitoNuevo = hashMapOf(
                                        "nombre" to (habitoDoc.getString("nombre") ?: ""),
                                        "descripcion" to (habitoDoc.getString("descripcion") ?: ""),
                                        "dias" to (habitoDoc.getString("dias") ?: ""),
                                        "horas" to (habitoDoc.getString("horas") ?: ""),
                                        "categoria" to (habitoDoc.getString("categoria") ?: ""),
                                        "userId" to userId,
                                        "grupoId" to grupoDoc.id,
                                        "racha" to 0,
                                        "fechaCreacion" to com.google.firebase.Timestamp.now()
                                    )
                                    db.collection("habitos").add(habitoNuevo)
                                        .addOnSuccessListener { ref ->
                                            val habito = Habito(
                                                id = ref.id,
                                                nombre = habitoDoc.getString("nombre") ?: "",
                                                descripcion = habitoDoc.getString("descripcion") ?: "",
                                                dias = habitoDoc.getString("dias") ?: "",
                                                horas = habitoDoc.getString("horas") ?: "",
                                                categoria = habitoDoc.getString("categoria") ?: "",
                                                userId = userId,
                                                grupoId = grupoDoc.id
                                            )
                                            NotificationHelper.programarNotificaciones(this, habito)
                                        }
                                }
                        }
                        Toast.makeText(this, "¡Te has unido al grupo!", Toast.LENGTH_SHORT).show()
                        cargarGrupos()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al unirse", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al verificar el código. Comprueba tu conexión", Toast.LENGTH_SHORT).show()
            }
    }
}