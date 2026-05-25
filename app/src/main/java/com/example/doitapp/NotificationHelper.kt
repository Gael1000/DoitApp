package com.example.doitapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object NotificationHelper {

    private val diasMap = mapOf(
        "Lunes" to Calendar.MONDAY,
        "Martes" to Calendar.TUESDAY,
        "Miércoles" to Calendar.WEDNESDAY,
        "Jueves" to Calendar.THURSDAY,
        "Viernes" to Calendar.FRIDAY,
        "Sábado" to Calendar.SATURDAY,
        "Domingo" to Calendar.SUNDAY
    )

    val recordatorios = listOf(
        Pair(-60, "⏰ En 1 hora tienes \"%s\", ¡prepárate!"),
        Pair(-30, "🏃 En 30 minutos tienes \"%s\", ¡casi es la hora!"),
        Pair(-15, "⚡ En 15 minutos tienes \"%s\", ¡vamos!"),
        Pair(0, "🔔 Ahora tienes \"%s\", ¡no lo olvides!")
    )

    val diasMapPublic = mapOf(
        "Lunes" to Calendar.MONDAY,
        "Martes" to Calendar.TUESDAY,
        "Miércoles" to Calendar.WEDNESDAY,
        "Jueves" to Calendar.THURSDAY,
        "Viernes" to Calendar.FRIDAY,
        "Sábado" to Calendar.SATURDAY,
        "Domingo" to Calendar.SUNDAY
    )

    fun programarNotificaciones(context: Context, habito: Habito) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val partesHora = habito.horas.split(":")
        if (partesHora.size != 2) return
        val hora = partesHora[0].toIntOrNull() ?: return
        val minuto = partesHora[1].toIntOrNull() ?: return

        val diasHabito = habito.dias.split(", ").mapNotNull { diasMap[it.trim()] }

        for (dia in diasHabito) {
            for ((offsetMinutos, mensajeTemplate) in recordatorios) {
                val mensaje = String.format(mensajeTemplate, habito.nombre)
                val notifId = "${habito.id}_${dia}_${offsetMinutos}".hashCode()

                val calendar = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_WEEK, dia)
                    set(Calendar.HOUR_OF_DAY, hora)
                    set(Calendar.MINUTE, minuto)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MINUTE, offsetMinutos)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.WEEK_OF_YEAR, 1)
                    }
                }

                val intent = Intent(context, NotificationReceiver::class.java).apply {
                    putExtra("nombreHabito", habito.nombre)
                    putExtra("mensaje", mensaje)
                    putExtra("habitoId", habito.id)
                    putExtra("notifId", notifId)
                    putExtra("diaSemana", dia)
                    putExtra("offsetMinutos", offsetMinutos)
                    putExtra("horaHabito", hora)
                    putExtra("minutoHabito", minuto)
                    putExtra("diasString", habito.dias)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    notifId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (!alarmManager.canScheduleExactAlarms()) continue
                }

                val alarmInfo = AlarmManager.AlarmClockInfo(calendar.timeInMillis, pendingIntent)
                alarmManager.setAlarmClock(alarmInfo, pendingIntent)
            }
        }
    }

    fun programarSiguienteSemana(context: Context, notifId: Int, dia: Int, hora: Int, minuto: Int, offsetMinutos: Int, nombreHabito: String, mensaje: String, habitoId: String, diasString: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dia)
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, offsetMinutos)
            add(Calendar.WEEK_OF_YEAR, 1)
        }

        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("nombreHabito", nombreHabito)
            putExtra("mensaje", mensaje)
            putExtra("habitoId", habitoId)
            putExtra("notifId", notifId)
            putExtra("diaSemana", dia)
            putExtra("offsetMinutos", offsetMinutos)
            putExtra("horaHabito", hora)
            putExtra("minutoHabito", minuto)
            putExtra("diasString", diasString)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) return
        }

        val alarmInfo = AlarmManager.AlarmClockInfo(calendar.timeInMillis, pendingIntent)
        alarmManager.setAlarmClock(alarmInfo, pendingIntent)
    }

    fun cancelarNotificaciones(context: Context, habito: Habito) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val diasHabito = habito.dias.split(", ").mapNotNull { diasMap[it.trim()] }

        for (dia in diasHabito) {
            for ((offsetMinutos, _) in recordatorios) {
                val notifId = "${habito.id}_${dia}_${offsetMinutos}".hashCode()
                val intent = Intent(context, NotificationReceiver::class.java)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    notifId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pendingIntent)
            }
        }
    }
}