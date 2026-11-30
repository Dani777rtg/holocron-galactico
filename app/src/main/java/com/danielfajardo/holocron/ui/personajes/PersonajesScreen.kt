package com.danielfajardo.holocron.ui.personajes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.danielfajardo.holocron.data.model.Personaje
import com.danielfajardo.holocron.ui.components.BarraSuperior
import com.danielfajardo.holocron.ui.components.EmptyView
import com.danielfajardo.holocron.ui.components.ErrorView
import com.danielfajardo.holocron.ui.components.LoadingView
import com.danielfajardo.holocron.ui.components.oDesconocido

/**
 * Lista de personajes. Solo observa el estado y envía eventos al ViewModel:
 * no llama a la red, no ordena ni filtra.
 */
@Composable
fun PersonajesScreen(
    onPersonajeClick: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: PersonajesViewModel = viewModel(factory = PersonajesViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // El texto del campo es estado de UI: sobrevive a la rotación con rememberSaveable
    var texto by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Personajes", onVolver = onVolver)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Buscar por nombre") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.buscar(texto) }),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { viewModel.buscar(texto) }) { Text("Buscar") }
        }

        when (val s = state) {
            PersonajesUiState.Loading -> LoadingView()
            is PersonajesUiState.Error -> ErrorView(mensaje = s.mensaje, onReintentar = viewModel::reintentar)
            is PersonajesUiState.Empty ->
                EmptyView(mensaje = "Ningún registro del Holocrón coincide con «${s.consulta}»")
            is PersonajesUiState.Success -> ListaPersonajes(
                estado = s,
                onPersonajeClick = onPersonajeClick,
                onCargarMas = viewModel::cargarMas
            )
        }
    }
}

@Composable
private fun ListaPersonajes(
    estado: PersonajesUiState.Success,
    onPersonajeClick: (Int) -> Unit,
    onCargarMas: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(estado.personajes, key = { it.id }) { personaje ->
            FilaPersonaje(personaje = personaje, onClick = { onPersonajeClick(personaje.id) })
        }
        item {
            PiePaginacion(estado = estado, onCargarMas = onCargarMas)
        }
    }
}

@Composable
private fun FilaPersonaje(personaje: Personaje, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = personaje.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Género: ${personaje.genero.oDesconocido()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Al final de la lista: error de paginación, spinner pequeño o botón "Cargar más". */
@Composable
private fun PiePaginacion(estado: PersonajesUiState.Success, onCargarMas: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            estado.errorPaginacion != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = estado.errorPaginacion,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = onCargarMas, modifier = Modifier.padding(top = 8.dp)) { Text("Reintentar") }
            }
            estado.cargandoMas -> CircularProgressIndicator(modifier = Modifier.size(32.dp))
            estado.hayMas -> Button(onClick = onCargarMas) { Text("Cargar más") }
        }
    }
}
