package com.example.doitapp

import java.io.Serializable

data class Habito(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val dias: String = "",
    val horas: String = "",
    val categoria: String = "",
    val userId: String = "",
    val racha: Int = 0,
    val grupoId: String = ""
) : Serializable