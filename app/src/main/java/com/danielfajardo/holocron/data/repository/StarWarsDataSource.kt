package com.danielfajardo.holocron.data.repository

import com.danielfajardo.holocron.data.model.DetallePersonaje
import com.danielfajardo.holocron.data.model.PaginaPersonajes
import com.danielfajardo.holocron.data.model.Pelicula
import com.danielfajardo.holocron.data.model.Personaje

/**
 * Contrato de la capa de datos que usan los ViewModels (bonus, Opción C).
 * StarWarsRepository lo implementa con SWAPI; en las pruebas se usa un repositorio falso
 * que devuelve datos controlados, sin red.
 */
interface StarWarsDataSource {
    suspend fun obtenerPersonajes(pagina: Int): Result<PaginaPersonajes>
    suspend fun buscarPersonajes(texto: String): Result<List<Personaje>>
    suspend fun obtenerDetalle(id: Int): Result<DetallePersonaje>
    suspend fun obtenerPeliculas(): Result<List<Pelicula>>
}
