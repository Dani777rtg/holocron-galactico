package com.danielfajardo.holocron.ui.detalle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.danielfajardo.holocron.data.model.DetallePersonaje
import com.danielfajardo.holocron.ui.components.BarraSuperior
import com.danielfajardo.holocron.ui.components.ErrorView
import com.danielfajardo.holocron.ui.components.LoadingView
import com.danielfajardo.holocron.ui.components.comoAltura
import com.danielfajardo.holocron.ui.components.comoPeso
import com.danielfajardo.holocron.ui.components.oDesconocido

/** Recibe solo el id desde la navegación; los datos los trae el ViewModel. */
@Composable
fun DetalleScreen(
    id: Int,
    onVolver: () -> Unit,
    viewModel: DetalleViewModel = viewModel(factory = DetalleViewModel.Factory)
) {
    // Al rotar se vuelve a ejecutar, pero cargar() ignora el id que ya tiene
    LaunchedEffect(id) { viewModel.cargar(id) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Detalle", onVolver = onVolver)
        when (val s = state) {
            DetalleUiState.Loading -> LoadingView()
            is DetalleUiState.Error -> ErrorView(mensaje = s.mensaje, onReintentar = viewModel::reintentar)
            is DetalleUiState.Success -> ContenidoDetalle(detalle = s.detalle)
        }
    }
}

@Composable
private fun ContenidoDetalle(detalle: DetallePersonaje) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = detalle.nombre,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dato("Altura", detalle.alturaCm.comoAltura())
                Dato("Peso", detalle.masaKg.comoPeso())
                Dato("Año de nacimiento", detalle.anioNacimiento.oDesconocido())
                Dato("Género", detalle.genero.oDesconocido())
                Dato("Planeta natal", detalle.planetaNatal.oDesconocido())
            }
        }
        Text(text = "Películas (${detalle.peliculas.size})", style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                detalle.peliculas.forEachIndexed { i, titulo ->
                    if (i > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Column {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = valor, style = MaterialTheme.typography.bodyLarge)
    }
}
