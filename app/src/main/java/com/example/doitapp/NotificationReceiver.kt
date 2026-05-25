package com.example.doitapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val nombreHabito = intent.getStringExtra("nombreHabito") ?: "Tu hábito"
        val mensaje = intent.getStringExtra("mensaje") ?: "¡No olvides tu hábito!"
        val notifId = intent.getIntExtra("notifId", 0)
        val habitoId = intent.getStringExtra("habitoId") ?: ""
        val dia = intent.getIntExtra("diaSemana", -1)
        val offsetMinutos = intent.getIntExtra("offsetMinutos", 0)
        val hora = intent.getIntExtra("horaHabito", -1)
        val minuto = intent.getIntExtra("minutoHabito", -1)
        val diasString = intent.getStringExtra("diasString") ?: ""

        // Mostrar la notificación
        val channelId = "habitos_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de hábitos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de recordatorio de hábitos"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Doit 📋")
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(notifId, notification)

        // Reprogramar para la semana siguiente automáticamente
        if (dia != -1 && hora != -1 && minuto != -1 && habitoId.isNotEmpty()) {
            NotificationHelper.programarSiguienteSemana(
                context, notifId, dia, hora, minuto, offsetMinutos,
                nombreHabito, mensaje, habitoId, diasString
            )
        }
    }
}