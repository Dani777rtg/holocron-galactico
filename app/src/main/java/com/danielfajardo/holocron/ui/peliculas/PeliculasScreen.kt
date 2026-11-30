package com.danielfajardo.holocron.ui.peliculas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.danielfajardo.holocron.data.model.Pelicula
import com.danielfajardo.holocron.ui.components.BarraSuperior
import com.danielfajardo.holocron.ui.components.ErrorView
import com.danielfajardo.holocron.ui.components.LoadingView

/** Muestra las películas en el orden que entrega el ViewModel (ya vienen por episodio). */
@Composable
fun PeliculasScreen(
    onVolver: () -> Unit,
    viewModel: PeliculasViewModel = viewModel(factory = PeliculasViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Películas", onVolver = onVolver)
        when (val s = state) {
            PeliculasUiState.Loading -> LoadingView()
            is PeliculasUiState.Error -> ErrorView(mensaje = s.mensaje, onReintentar = viewModel::reintentar)
            is PeliculasUiState.Success -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(s.peliculas, key = { it.id }) { pelicula -> TarjetaPelicula(pelicula) }
            }
        }
    }
}

@Composable
private fun TarjetaPelicula(pelicula: Pelicula) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Episodio ${pelicula.episodio} — ${pelicula.titulo}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = "Director: ${pelicula.director}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Estreno: ${pelicula.fechaEstreno}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
