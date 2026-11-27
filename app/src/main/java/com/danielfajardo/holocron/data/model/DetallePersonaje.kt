package com.danielfajardo.holocron.data.model

/** Detalle limpio y tipado: null significa "desconocido". */
data class DetallePersonaje(
    val id: Int,
    val nombre: String,
    val alturaCm: Int?,
    val masaKg: Double?,
    val anioNacimiento: String,
    val genero: String,
    val planetaNatal: String,
    val peliculas: List<String>
)
