package com.example.doitapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val auth = FirebaseAuth.getInstance()
            val userId = auth.currentUser?.uid ?: return
            val db = FirebaseFirestore.getInstance()

            db.collection("habitos")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener { documents ->
                    for (doc in documents) {
                        val habito = Habito(
                            id = doc.id,
                            nombre = doc.getString("nombre") ?: "",
                            descripcion = doc.getString("descripcion") ?: "",
                            dias = doc.getString("dias") ?: "",
                            horas = doc.getString("horas") ?: "",
                            categoria = doc.getString("categoria") ?: "",
                            userId = userId
                        )
                        NotificationHelper.programarNotificaciones(context, habito)
                    }
                }
        }
    }
}