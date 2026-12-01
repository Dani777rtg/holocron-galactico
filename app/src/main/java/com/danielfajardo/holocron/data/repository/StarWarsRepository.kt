package com.danielfajardo.holocron.data.repository

import android.util.Log
import com.danielfajardo.holocron.data.mapper.idDesdeUrl
import com.danielfajardo.holocron.data.mapper.toDetalle
import com.danielfajardo.holocron.data.mapper.toPaginaPersonajes
import com.danielfajardo.holocron.data.mapper.toPelicula
import com.danielfajardo.holocron.data.mapper.toPersonaje
import com.danielfajardo.holocron.data.model.DetallePersonaje
import com.danielfajardo.holocron.data.model.PaginaPersonajes
import com.danielfajardo.holocron.data.model.Pelicula
import com.danielfajardo.holocron.data.model.Personaje
import com.danielfajardo.holocron.data.remote.StarWarsApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Única puerta de entrada a los datos. Llama al ApiService, aplica los mappers
 * y devuelve Result<T>: ninguna excepción de red sale de aquí.
 */
class StarWarsRepository(private val api: StarWarsApiService) : StarWarsDataSource {

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e // la cancelación no es un error: se relanza siempre
        } catch (e: Exception) {
            Log.e(TAG, "Fallo de red: ${e::class.simpleName}", e)
            Result.failure(e)
        }

    override suspend fun obtenerPersonajes(pagina: Int): Result<PaginaPersonajes> = safeCall {
        Log.d(TAG, "GET people/?page=$pagina")
        api.getPersonajes(pagina).toPaginaPersonajes()
    }

    override suspend fun buscarPersonajes(texto: String): Result<List<Personaje>> = safeCall {
        Log.d(TAG, "GET people/?search=$texto")
        api.buscarPersonajes(texto).results.map { it.toPersonaje() }
    }

    /** Personaje + planeta + películas. Planeta y películas se piden en paralelo. */
    override suspend fun obtenerDetalle(id: Int): Result<DetallePersonaje> = safeCall {
        val inicio = System.currentTimeMillis()
        val dto = api.getPersonaje(id)
        coroutineScope {
            val planeta = async { api.getPlaneta(dto.homeworld.idDesdeUrl()) }
            val peliculas = dto.films.map { url -> async { api.getPelicula(url.idDesdeUrl()) } }
            val detalle = dto.toDetalle(
                planeta = planeta.await().name,
                peliculas = peliculas.awaitAll().map { it.title }
            )
            Log.d(TAG, "Detalle $id en ${System.currentTimeMillis() - inicio} ms")
            detalle
        }
    }

    /** SWAPI las entrega en orden 4,5,6,1,2,3: aquí se ordenan por episodio. */
    override suspend fun obtenerPeliculas(): Result<List<Pelicula>> = safeCall {
        Log.d(TAG, "GET films/")
        api.getPeliculas().results
            .map { it.toPelicula() }
            .sortedBy { it.episodio }
    }

    private companion object {
        const val TAG = "Holocron"
    }
}
