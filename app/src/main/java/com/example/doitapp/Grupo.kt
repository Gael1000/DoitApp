package com.example.doitapp

data class Grupo(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val codigoInvitacion: String = "",
    val creadoPor: String = "",
    val miembros: List<String> = emptyList(),
    val habitoId: String = ""
)