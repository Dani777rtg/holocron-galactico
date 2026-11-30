package com.danielfajardo.holocron.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.danielfajardo.holocron.ui.detalle.DetalleScreen
import com.danielfajardo.holocron.ui.home.HomeScreen
import com.danielfajardo.holocron.ui.peliculas.PeliculasScreen
import com.danielfajardo.holocron.ui.personajes.PersonajesScreen

/** Rutas de la app. Entre pantallas solo viaja el id del personaje, nunca el objeto. */
object Rutas {
    const val HOME = "home"
    const val PERSONAJES = "personajes"
    const val DETALLE = "detalle/{id}"
    const val PELICULAS = "peliculas"

    fun detalle(id: Int) = "detalle/$id"
}

@Composable
fun HolocronNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Rutas.HOME, modifier = modifier) {
        composable(Rutas.HOME) {
            HomeScreen(
                onPersonajes = { navController.navigate(Rutas.PERSONAJES) },
                onPeliculas = { navController.navigate(Rutas.PELICULAS) }
            )
        }
        composable(Rutas.PERSONAJES) {
            PersonajesScreen(
                onPersonajeClick = { id -> navController.navigate(Rutas.detalle(id)) },
                onVolver = { navController.popBackStack() }
            )
        }
        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entrada ->
            val id = entrada.arguments?.getInt("id") ?: 0
            DetalleScreen(id = id, onVolver = { navController.popBackStack() })
        }
        composable(Rutas.PELICULAS) {
            PeliculasScreen(onVolver = { navController.popBackStack() })
        }
    }
}
