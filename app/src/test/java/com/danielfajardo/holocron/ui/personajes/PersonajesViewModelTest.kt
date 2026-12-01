package com.danielfajardo.holocron.ui.personajes

import com.danielfajardo.holocron.data.model.DetallePersonaje
import com.danielfajardo.holocron.data.model.PaginaPersonajes
import com.danielfajardo.holocron.data.model.Pelicula
import com.danielfajardo.holocron.data.model.Personaje
import com.danielfajardo.holocron.data.repository.StarWarsDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Bonus (Opción C): pruebas del PersonajesViewModel con un repositorio falso.
 * No hay red: cada prueba decide qué responde el "servidor".
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PersonajesViewModelTest {

    /** Repositorio falso: devuelve exactamente lo que cada prueba le configure. */
    private class FakeRepository : StarWarsDataSource {
        val paginas = mutableMapOf<Int, Result<PaginaPersonajes>>()
        var busqueda: Result<List<Personaje>> = Result.success(emptyList())

        override suspend fun obtenerPersonajes(pagina: Int): Result<PaginaPersonajes> =
            paginas[pagina] ?: Result.failure(IOException("sin respuesta configurada"))

        override suspend fun buscarPersonajes(texto: String): Result<List<Personaje>> = busqueda

        override suspend fun obtenerDetalle(id: Int): Result<DetallePersonaje> =
            Result.failure(UnsupportedOperationException())

        override suspend fun obtenerPeliculas(): Result<List<Pelicula>> =
            Result.failure(UnsupportedOperationException())
    }

    private val luke = Personaje(1, "Luke Skywalker", "male")
    private val c3po = Personaje(2, "C-3PO", "n/a")
    private val anakin = Personaje(11, "Anakin Skywalker", "male")

    private lateinit var repo: FakeRepository

    @Before
    fun setUp() {
        // viewModelScope usa Dispatchers.Main, que no existe en la JVM: se reemplaza en las pruebas
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = FakeRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargaInicial_exitosa_emiteSuccess() {
        repo.paginas[1] = Result.success(PaginaPersonajes(listOf(luke, c3po), hayMas = true))

        val vm = PersonajesViewModel(repo)

        val estado = vm.uiState.value
        assertTrue(estado is PersonajesUiState.Success)
        estado as PersonajesUiState.Success
        assertEquals(listOf(luke, c3po), estado.personajes)
        assertTrue(estado.hayMas)
    }

    @Test
    fun busquedaSinResultados_emiteEmptyConLaConsulta() {
        repo.paginas[1] = Result.success(PaginaPersonajes(listOf(luke), hayMas = true))
        repo.busqueda = Result.success(emptyList())
        val vm = PersonajesViewModel(repo)

        vm.buscar("  xyz  ")

        assertEquals(PersonajesUiState.Empty("xyz"), vm.uiState.value)
    }

    @Test
    fun sinInternet_emiteErrorConMensajeAmable() {
        repo.paginas[1] = Result.failure(IOException("Unable to resolve host"))

        val vm = PersonajesViewModel(repo)

        assertEquals(
            PersonajesUiState.Error("Sin conexión. Revisa tu internet e inténtalo de nuevo."),
            vm.uiState.value
        )
    }

    @Test
    fun cargarMas_concatenaSinDuplicados() {
        repo.paginas[1] = Result.success(PaginaPersonajes(listOf(luke, c3po), hayMas = true))
        repo.paginas[2] = Result.success(PaginaPersonajes(listOf(c3po, anakin), hayMas = false))
        val vm = PersonajesViewModel(repo)

        vm.cargarMas()

        val estado = vm.uiState.value as PersonajesUiState.Success
        assertEquals(listOf(luke, c3po, anakin), estado.personajes)
        assertEquals(false, estado.hayMas)
    }

    @Test
    fun cargarMas_conError_conservaLaListaYMuestraErrorDePaginacion() {
        repo.paginas[1] = Result.success(PaginaPersonajes(listOf(luke, c3po), hayMas = true))
        repo.paginas[2] = Result.failure(IOException("se cayó la red"))
        val vm = PersonajesViewModel(repo)

        vm.cargarMas()

        val estado = vm.uiState.value as PersonajesUiState.Success
        assertEquals(listOf(luke, c3po), estado.personajes)
        assertEquals("Sin conexión. Revisa tu internet e inténtalo de nuevo.", estado.errorPaginacion)
        assertEquals(false, estado.cargandoMas)
    }

    @Test
    fun reintentar_despuesDeError_cargaLaLista() {
        repo.paginas[1] = Result.failure(IOException("sin internet"))
        val vm = PersonajesViewModel(repo)
        assertTrue(vm.uiState.value is PersonajesUiState.Error)

        repo.paginas[1] = Result.success(PaginaPersonajes(listOf(luke), hayMas = true))
        vm.reintentar()

        assertTrue(vm.uiState.value is PersonajesUiState.Success)
    }
}
