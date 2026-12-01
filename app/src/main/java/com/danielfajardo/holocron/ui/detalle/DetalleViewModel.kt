package com.danielfajardo.holocron.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.danielfajardo.holocron.HolocronApp
import com.danielfajardo.holocron.data.repository.StarWarsDataSource
import com.danielfajardo.holocron.ui.components.aMensajeUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Detalle de un personaje. La pantalla llama cargar(id) desde un LaunchedEffect,
 * que se repite al rotar; por eso cargar() ignora el id que ya cargó o está cargando.
 */
class DetalleViewModel(private val repository: StarWarsDataSource) : ViewModel() {

    private val _uiState = MutableStateFlow<DetalleUiState>(DetalleUiState.Loading)
    val uiState: StateFlow<DetalleUiState> = _uiState.asStateFlow()

    private var idActual: Int? = null

    fun cargar(id: Int) {
        // Mismo id y no terminó en error: ya está cargado o cargando -> no se repite la petición
        if (id == idActual && _uiState.value !is DetalleUiState.Error) return
        pedir(id)
    }

    /** Fuerza la recarga del último id (botón "Reintentar"). */
    fun reintentar() {
        idActual?.let { pedir(it) }
    }

    private fun pedir(id: Int) {
        idActual = id
        viewModelScope.launch {
            _uiState.value = DetalleUiState.Loading
            _uiState.value = repository.obtenerDetalle(id).fold(
                onSuccess = { DetalleUiState.Success(it) },
                onFailure = { DetalleUiState.Error(it.aMensajeUsuario()) }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HolocronApp
                DetalleViewModel(app.container.repository)
            }
        }
    }
}
