package com.example.doitapp

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class Login : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private var intentosLogin = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        if (auth.currentUser != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding.cbShowPassword.setOnCheckedChangeListener { _, isChecked ->
            binding.contrasena.inputType = if (isChecked)
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.contrasena.setSelection(binding.contrasena.text?.length ?: 0)
        }

        findViewById<TextView>(R.id.registrar).setOnClickListener {
            startActivity(Intent(this, Registrarse::class.java))
        }

        binding.btnIniciarSesion.setOnClickListener {
            val email = binding.email.text.toString().trim()
            val password = binding.contrasena.text.toString().trim()

            // Limpiar errores previos
            binding.email.error = null
            binding.contrasena.error = null

            // Validaciones locales
            if (email.isEmpty()) {
                binding.email.error = "El email no puede estar vacío"
                return@setOnClickListener
            }
            if (email.contains(" ")) {
                binding.email.error = "El email no puede contener espacios"
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.email.error = "Formato de email no válido"
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                binding.contrasena.error = "La contraseña no puede estar vacía"
                return@setOnClickListener
            }
            if (password.length < 6) {
                binding.contrasena.error = "La contraseña tiene mínimo 6 caracteres"
                return@setOnClickListener
            }

            // Deshabilitar botón mientras se procesa
            binding.btnIniciarSesion.isEnabled = false

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    intentosLogin = 0
                    Toast.makeText(this, "¡Bienvenido!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    binding.btnIniciarSesion.isEnabled = true
                    intentosLogin++
                    when (e) {
                        is FirebaseAuthInvalidUserException ->
                            binding.email.error = "No existe ninguna cuenta con este email"
                        is FirebaseAuthInvalidCredentialsException -> {
                            binding.contrasena.error = "Contraseña incorrecta"
                            if (intentosLogin >= 3) {
                                Toast.makeText(this, "¿Olvidaste tu contraseña? Puedes recuperarla registrándote de nuevo", Toast.LENGTH_LONG).show()
                            }
                        }
                        else ->
                            Toast.makeText(this, "Error al iniciar sesión. Comprueba tu conexión", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}