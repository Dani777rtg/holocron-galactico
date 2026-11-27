package com.danielfajardo.holocron.data.model

/** Personaje tal como lo muestra la lista. */
data class Personaje(val id: Int, val nombre: String, val genero: String)

/** Una página de personajes y si quedan más por cargar. */
data class PaginaPersonajes(val personajes: List<Personaje>, val hayMas: Boolean)
