package com.danielfajardo.holocron.data.mapper

import com.danielfajardo.holocron.data.model.DetallePersonaje
import com.danielfajardo.holocron.data.model.PaginaPersonajes
import com.danielfajardo.holocron.data.model.Pelicula
import com.danielfajardo.holocron.data.model.Personaje
import com.danielfajardo.holocron.data.remote.dto.PageDto
import com.danielfajardo.holocron.data.remote.dto.PeliculaDto
import com.danielfajardo.holocron.data.remote.dto.PersonajeDto

/** "https://swapi.dev/api/people/1/" -> 1. SWAPI no trae id en el JSON. */
fun String.idDesdeUrl(): Int = trimEnd('/').substringAfterLast('/').toInt()

/** "77" -> 77.0, "1,358" -> 1358.0, "unknown" / "n/a" -> null. */
fun String.aDoubleONull(): Double? = replace(",", "").toDoubleOrNull()

/** "172" -> 172, "unknown" -> null. */
fun String.aIntONull(): Int? = replace(",", "").toIntOrNull()

fun PersonajeDto.toPersonaje(): Personaje = Personaje(
    id = url.idDesdeUrl(),
    nombre = name,
    genero = gender
)

fun PageDto<PersonajeDto>.toPaginaPersonajes(): PaginaPersonajes = PaginaPersonajes(
    personajes = results.map { it.toPersonaje() },
    hayMas = next != null
)

fun PersonajeDto.toDetalle(planeta: String, peliculas: List<String>): DetallePersonaje =
    DetallePersonaje(
        id = url.idDesdeUrl(),
        nombre = name,
        alturaCm = height.aIntONull(),
        masaKg = mass.aDoubleONull(),
        anioNacimiento = birthYear,
        genero = gender,
        planetaNatal = planeta,
        peliculas = peliculas
    )

fun PeliculaDto.toPelicula(): Pelicula = Pelicula(
    id = url.idDesdeUrl(),
    episodio = episodeId,
    titulo = title,
    director = director,
    fechaEstreno = releaseDate
)
