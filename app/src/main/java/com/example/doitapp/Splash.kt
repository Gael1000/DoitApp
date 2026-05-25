package com.example.doitapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.doitapp.databinding.ActivitySplashBinding
import com.google.firebase.auth.FirebaseAuth

class Splash : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Tanto si acepta como si no, navegamos
        navegar()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        animarEntrada()
    }

    private fun animarEntrada() {
        binding.imageView.animate()
            .alpha(1f)
            .setDuration(800)
            .setStartDelay(300)
            .start()

        binding.txtSlogan.animate()
            .alpha(1f)
            .setDuration(800)
            .setStartDelay(700)
            .start()

        binding.progressBar.animate()
            .alpha(1f)
            .setDuration(500)
            .setStartDelay(1000)
            .withEndAction {
                binding.root.postDelayed({
                    pedirPermisoNotificaciones()
                }, 1200)
            }
            .start()
    }

    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Ya tiene permiso, navegar directamente
                    navegar()
                }
                else -> {
                    // Pedir permiso, el sistema muestra el diálogo automáticamente
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            // Android < 13 no necesita permiso explícito
            navegar()
        }
    }

    private fun navegar() {
        val destino = if (FirebaseAuth.getInstance().currentUser != null) {
            MainActivity::class.java
        } else {
            Login::class.java
        }
        startActivity(Intent(this, destino))
        finish()
    }
}