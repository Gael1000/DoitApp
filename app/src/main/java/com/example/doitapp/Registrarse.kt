package com.example.doitapp

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivityRegistrarseBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore

class Registrarse : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrarseBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrarseBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.cbShowPasswordReg.setOnCheckedChangeListener { _, isChecked ->
            val tipo = if (isChecked) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.etPassword.inputType = tipo
            binding.etRepeatPassword.inputType = tipo
            binding.etPassword.setSelection(binding.etPassword.text?.length ?: 0)
            binding.etRepeatPassword.setSelection(binding.etRepeatPassword.text?.length ?: 0)
        }

        binding.txtVerTerminos.setOnClickListener {
            startActivity(Intent(this, TerminosCondiciones::class.java))
        }

        binding.btnRegistrarse.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val repeatPassword = binding.etRepeatPassword.text.toString().trim()

            // Limpiar errores previos
            binding.etUsername.error = null
            binding.etEmail.error = null
            binding.etPassword.error = null
            binding.etRepeatPassword.error = null

            if (!validarCampos(username, email, password, repeatPassword)) return@setOnClickListener

            if (!binding.cbTerminosReg.isChecked) {
                Toast.makeText(this, "Debes aceptar los términos y condiciones", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Deshabilitar botón mientras se procesa
            binding.btnRegistrarse.isEnabled = false

            db.collection("usuarios")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener { docs ->
                    if (!docs.isEmpty) {
                        binding.btnRegistrarse.isEnabled = true
                        binding.etUsername.error = "Este nombre de usuario ya está en uso"
                        return@addOnSuccessListener
                    }

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnSuccessListener { result ->
                            val userId = result.user?.uid ?: return@addOnSuccessListener
                            val usuario = hashMapOf(
                                "username" to username,
                                "email" to email,
                                "fechaRegistro" to com.google.firebase.Timestamp.now()
                            )
                            db.collection("usuarios").document(userId)
                                .set(usuario)
                                .addOnSuccessListener {
                                    Toast.makeText(this, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, MainActivity::class.java))
                                    finish()
                                }
                                .addOnFailureListener { e ->
                                    binding.btnRegistrarse.isEnabled = true
                                    Toast.makeText(this, "Error al guardar datos: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                        }
                        .addOnFailureListener { e ->
                            binding.btnRegistrarse.isEnabled = true
                            when (e) {
                                is FirebaseAuthUserCollisionException ->
                                    binding.etEmail.error = "Este email ya está registrado"
                                else ->
                                    Toast.makeText(this, "Error al crear cuenta. Comprueba tu conexión", Toast.LENGTH_LONG).show()
                            }
                        }
                }
                .addOnFailureListener {
                    binding.btnRegistrarse.isEnabled = true
                    Toast.makeText(this, "Error de conexión. Inténtalo de nuevo", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun validarCampos(username: String, email: String, password: String, repeatPassword: String): Boolean {
        if (username.isEmpty()) {
            binding.etUsername.error = "El nombre no puede estar vacío"
            return false
        }
        if (username.length < 3) {
            binding.etUsername.error = "Mínimo 3 caracteres"
            return false
        }
        if (username.length > 20) {
            binding.etUsername.error = "Máximo 20 caracteres"
            return false
        }
        if (username.all { it.isDigit() }) {
            binding.etUsername.error = "El nombre no puede ser solo números"
            return false
        }
        if (username.contains(" ")) {
            binding.etUsername.error = "El nombre no puede contener espacios"
            return false
        }
        if (!username.all { it.isLetterOrDigit() }) {
            binding.etUsername.error = "Solo letras y números, sin símbolos ni espacios"
            return false
        }
        if (email.isEmpty()) {
            binding.etEmail.error = "El email no puede estar vacío"
            return false
        }
        if (email.contains(" ")) {
            binding.etEmail.error = "El email no puede contener espacios"
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Formato de email no válido"
            return false
        }
        if (password.isEmpty()) {
            binding.etPassword.error = "La contraseña no puede estar vacía"
            return false
        }
        if (password.length < 6) {
            binding.etPassword.error = "Mínimo 6 caracteres"
            return false
        }
        if (password.length > 30) {
            binding.etPassword.error = "Máximo 30 caracteres"
            return false
        }
        if (password.all { it.isDigit() }) {
            binding.etPassword.error = "La contraseña no puede ser solo números"
            return false
        }
        if (!password.any { it.isUpperCase() }) {
            binding.etPassword.error = "Debe contener al menos una mayúscula"
            return false
        }
        if (password.contains(" ")) {
            binding.etPassword.error = "La contraseña no puede contener espacios"
            return false
        }
        if (repeatPassword.isEmpty()) {
            binding.etRepeatPassword.error = "Repite la contraseña"
            return false
        }
        if (password != repeatPassword) {
            binding.etRepeatPassword.error = "Las contraseñas no coinciden"
            return false
        }
        return true
    }
}