package com.danielfajardo.holocron.ui.personajes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.danielfajardo.holocron.HolocronApp
import com.danielfajardo.holocron.data.repository.StarWarsDataSource
import com.danielfajardo.holocron.ui.components.aMensajeUsuario
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lista paginada + búsqueda. La View solo puede llamar a cargarMas(), buscar() y reintentar().
 */
class PersonajesViewModel(private val repository: StarWarsDataSource) : ViewModel() {

    private val _uiState = MutableStateFlow<PersonajesUiState>(PersonajesUiState.Loading)
    val uiState: StateFlow<PersonajesUiState> = _uiState.asStateFlow()

    private var paginaActual = 1
    private var ultimaConsulta = ""

    /** Petición en curso: si el usuario busca mientras algo carga, la anterior se cancela. */
    private var trabajo: Job? = null

    init {
        cargarPrimeraPagina()
    }

    private fun cargarPrimeraPagina() {
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            _uiState.value = PersonajesUiState.Loading
            paginaActual = 1
            _uiState.value = repository.obtenerPersonajes(paginaActual).fold(
                onSuccess = { PersonajesUiState.Success(it.personajes, it.hayMas) },
                onFailure = { PersonajesUiState.Error(it.aMensajeUsuario()) }
            )
        }
    }

    /** Pide la siguiente página y la concatena. Si falla, conserva la lista ya cargada. */
    fun cargarMas() {
        val actual = _uiState.value as? PersonajesUiState.Success ?: return
        if (!actual.hayMas || actual.cargandoMas) return // evita la doble carga al tocar rápido

        _uiState.value = actual.copy(cargandoMas = true, errorPaginacion = null)
        val siguiente = paginaActual + 1

        trabajo = viewModelScope.launch {
            repository.obtenerPersonajes(siguiente).fold(
                onSuccess = { pagina ->
                    paginaActual = siguiente
                    _uiState.value = actual.copy(
                        personajes = (actual.personajes + pagina.personajes).distinctBy { it.id },
                        hayMas = pagina.hayMas,
                        cargandoMas = false,
                        errorPaginacion = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = actual.copy(
                        cargandoMas = false,
                        errorPaginacion = error.aMensajeUsuario()
                    )
                }
            )
        }
    }

    /** Texto en blanco = volver a la lista paginada. Si no, búsqueda en el servidor. */
    fun buscar(texto: String) {
        val consulta = texto.trim()
        ultimaConsulta = consulta
        if (consulta.isBlank()) {
            cargarPrimeraPagina()
            return
        }
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            _uiState.value = PersonajesUiState.Loading
            _uiState.value = repository.buscarPersonajes(consulta).fold(
                onSuccess = { lista ->
                    if (lista.isEmpty()) PersonajesUiState.Empty(consulta)
                    else PersonajesUiState.Success(lista, hayMas = false)
                },
                onFailure = { PersonajesUiState.Error(it.aMensajeUsuario()) }
            )
        }
    }

    /** Repite la última operación que falló: la paginación, la búsqueda o la lista. */
    fun reintentar() {
        val estado = _uiState.value
        when {
            estado is PersonajesUiState.Success && estado.errorPaginacion != null -> cargarMas()
            ultimaConsulta.isBlank() -> cargarPrimeraPagina()
            else -> buscar(ultimaConsulta)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HolocronApp
                PersonajesViewModel(app.container.repository)
            }
        }
    }
}
