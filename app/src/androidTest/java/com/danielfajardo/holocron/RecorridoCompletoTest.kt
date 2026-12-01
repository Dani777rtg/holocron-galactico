package com.danielfajardo.holocron

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Recorrido completo de la app (prueba de punta a punta contra SWAPI real), en el orden que
 * pide el video del taller: Home → Personajes → buscar → Cargar más → Detalle → Volver →
 * Películas → modo avión → Reintentar. Las pausas solo hacen que el recorrido se vea al grabarlo.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class RecorridoCompletoTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun pausa(segundos: Int) = Thread.sleep(segundos * 1_000L)

    private fun modoAvion(activo: Boolean) {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("cmd connectivity airplane-mode " + if (activo) "enable" else "disable")
            .close()
        pausa(if (activo) 3 else 8)
    }

    private fun esperarTexto(texto: String, ms: Long = 20_000) {
        compose.waitUntil(ms) {
            compose.onAllNodes(hasText(texto, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun bajarHasta(texto: String) =
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(texto, substring = true))

    private fun buscar(texto: String) {
        val campo = compose.onNode(hasSetTextAction())
        campo.performTextClearance()
        if (texto.isNotEmpty()) campo.performTextInput(texto)
        compose.onNodeWithText("Buscar", useUnmergedTree = true).performClick()
    }

    private fun volver() = compose.onAllNodes(hasText("Volver", substring = true)).onFirst().performClick()

    @After
    fun restaurarRed() = modoAvion(false)

    @Test
    fun recorridoCompleto() {
        // 1. Home
        pausa(4)
        compose.onNodeWithText("Personajes").performClick()

        // 2. Lista de personajes
        esperarTexto("Luke Skywalker")
        pausa(4)

        // 3. Búsqueda con resultados y sin resultados
        buscar("sky")
        esperarTexto("Anakin Skywalker")
        pausa(4)
        buscar("xyz")
        esperarTexto("Ningún registro")
        pausa(4)

        // 4. Volver a la lista y "Cargar más"
        buscar("")
        esperarTexto("Luke Skywalker")
        bajarHasta("Cargar más")
        pausa(3)
        compose.onNodeWithText("Cargar más").performClick()
        esperarTexto("Anakin Skywalker")
        bajarHasta("Anakin Skywalker")
        pausa(4)

        // 5. Detalle de Luke y Volver
        bajarHasta("Luke Skywalker")
        compose.onNodeWithText("Luke Skywalker").performClick()
        esperarTexto("Tatooine")
        pausa(5)
        volver()
        pausa(2)
        volver()

        // 6. Películas ordenadas por episodio
        compose.onNodeWithText("Películas").performClick()
        esperarTexto("Episodio 1")
        pausa(5)
        volver()

        // 7. Modo avión → error → vuelve la red → Reintentar
        modoAvion(true)
        compose.onNodeWithText("Personajes").performClick()
        esperarTexto("Sin conexión")
        pausa(4)
        modoAvion(false)
        compose.onNodeWithText("Reintentar").performClick()
        esperarTexto("Luke Skywalker", ms = 30_000)
        pausa(4)
    }
}
