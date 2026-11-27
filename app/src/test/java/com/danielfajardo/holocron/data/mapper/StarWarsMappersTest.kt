package com.danielfajardo.holocron.data.mapper

import com.danielfajardo.holocron.data.remote.dto.PageDto
import com.danielfajardo.holocron.data.remote.dto.PeliculaDto
import com.danielfajardo.holocron.data.remote.dto.PersonajeDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checkpoint 3.4 del taller + casos reales observados en SWAPI. */
class StarWarsMappersTest {

    @Test fun idDesdeUrl_personaje1() = assertEquals(1, "https://swapi.dev/api/people/1/".idDesdeUrl())

    @Test fun idDesdeUrl_planeta10() = assertEquals(10, "https://swapi.dev/api/planets/10/".idDesdeUrl())

    @Test fun aDoubleONull_conComa() = assertEquals(1358.0, "1,358".aDoubleONull())

    @Test fun aDoubleONull_unknown() = assertNull("unknown".aDoubleONull())

    @Test fun aDoubleONull_na() = assertNull("n/a".aDoubleONull())

    private fun tarkin() = PersonajeDto(
        name = "Wilhuff Tarkin", height = "180", mass = "unknown", birthYear = "64BBY",
        gender = "male", homeworld = "https://swapi.dev/api/planets/21/",
        films = listOf("https://swapi.dev/api/films/1/"), url = "https://swapi.dev/api/people/12/"
    )

    @Test fun toDetalle_tarkinSinPeso() {
        val d = tarkin().toDetalle(planeta = "Eriadu", peliculas = listOf("A New Hope"))
        assertEquals(12, d.id)
        assertEquals(180, d.alturaCm)
        assertNull(d.masaKg)
    }

    @Test fun toPaginaPersonajes_ultimaPagina() {
        val pagina = PageDto(count = 82, next = null, previous = "p8", results = listOf(tarkin()))
            .toPaginaPersonajes()
        assertFalse(pagina.hayMas)
        assertEquals(12, pagina.personajes.first().id)
    }

    @Test fun toPaginaPersonajes_hayMas() {
        val pagina = PageDto(count = 82, next = "p2", previous = null, results = listOf(tarkin()))
            .toPaginaPersonajes()
        assertTrue(pagina.hayMas)
    }

    @Test fun toPelicula_idDesdeUrl() {
        val p = PeliculaDto("A New Hope", 4, "George Lucas", "1977-05-25", "https://swapi.dev/api/films/1/")
            .toPelicula()
        assertEquals(1, p.id)
        assertEquals(4, p.episodio)
    }
}
