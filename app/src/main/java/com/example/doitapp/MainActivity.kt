package com.example.doitapp

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.doitapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var habitoAdapter: HabitoAdapter
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val listaHabitos = mutableListOf<Habito>()
    private val listaHabitosFull = mutableListOf<Habito>()
    private var categoriaActual = "Todas las categorías"
    private var textoBusqueda = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            startActivity(Intent(this, Login::class.java))
            finish()
            return
        }

        habitoAdapter = HabitoAdapter(listaHabitos) { cargarHabitos() }
        binding.recyclerHabitos.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = habitoAdapter
        }

        val categorias = listOf(
            "Todas las categorías", "Deportes", "Salud",
            "Estudio", "Personal", "Trabajo", "Otros"
        )
        val adapterSpinner = ArrayAdapter(this, android.R.layout.simple_spinner_item, categorias)
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerFiltro.adapter = adapterSpinner

        binding.spinnerFiltro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                categoriaActual = categorias[position]
                aplicarFiltros()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        binding.etBuscador.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                textoBusqueda = s.toString().trim()
                aplicarFiltros()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        cargarHabitos()

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> true
                R.id.nav_crear -> {
                    startActivity(Intent(this, Crearhabito::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); true
                }
                R.id.nav_grupos -> {
                    startActivity(Intent(this, Grupos::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); true
                }
                R.id.nav_perfil -> {
                    startActivity(Intent(this, Perfil::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }); true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cargarHabitos()
    }

    private fun aplicarFiltros() {
        listaHabitos.clear()
        var lista = listaHabitosFull.toList()

        val filtroPorCategoria = categoriaActual != "Todas las categorías"
        val filtroPorNombre = textoBusqueda.isNotEmpty()

        if (filtroPorCategoria) {
            lista = lista.filter { it.categoria == categoriaActual }
        }
        if (filtroPorNombre) {
            lista = lista.filter { it.nombre.contains(textoBusqueda, ignoreCase = true) }
        }

        listaHabitos.addAll(lista)
        habitoAdapter.notifyDataSetChanged()

        if (listaHabitos.isEmpty()) {
            binding.textoVacio.visibility = View.VISIBLE
            binding.recyclerHabitos.visibility = View.GONE

            // Mensaje diferente según el filtro activo
            binding.textoVacio.text = when {
                listaHabitosFull.isEmpty() ->
                    "No tienes hábitos aún.\n¡Crea el primero!"
                filtroPorNombre && filtroPorCategoria ->
                    "No hay hábitos llamados \"$textoBusqueda\"\nen la categoría $categoriaActual"
                filtroPorNombre ->
                    "No hay hábitos llamados\n\"$textoBusqueda\""
                filtroPorCategoria ->
                    "No tienes hábitos en\nla categoría $categoriaActual"
                else ->
                    "No tienes hábitos aún.\n¡Crea el primero!"
            }
        } else {
            binding.textoVacio.visibility = View.GONE
            binding.recyclerHabitos.visibility = View.VISIBLE
        }
    }

    private fun cargarHabitos() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("habitos")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                listaHabitosFull.clear()
                for (doc in documents) {
                    val habito = doc.toObject(Habito::class.java).copy(id = doc.id)
                    if (habito.grupoId.isEmpty()) {
                        listaHabitosFull.add(habito)
                    }
                }
                aplicarFiltros()
            }
            .addOnFailureListener {
                binding.textoVacio.visibility = View.VISIBLE
                binding.recyclerHabitos.visibility = View.GONE
                binding.textoVacio.text = "Error al cargar los hábitos.\nComprueba tu conexión"
            }
    }
}