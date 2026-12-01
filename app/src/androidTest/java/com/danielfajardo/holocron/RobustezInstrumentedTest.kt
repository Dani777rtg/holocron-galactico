package com.danielfajardo.holocron

import android.util.Log
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * Pruebas instrumentadas de robustez (Parte 6): corren en el emulador contra SWAPI real.
 * Automatizan "Cargar más" (checkpoint 5.3), E2 (se cae la red al paginar) y E1 (sin internet
 * desde el inicio). El modo avión se activa con un comando del sistema desde la prueba.
 *
 * Las pausas largas (pausaParaCaptura) existen solo para poder tomar la captura de evidencia
 * de cada paso mientras la prueba corre; no son necesarias para que la prueba pase.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class RobustezInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun shell(comando: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(comando)
            .close()
    }

    private fun modoAvion(activo: Boolean) {
        shell("cmd connectivity airplane-mode " + if (activo) "enable" else "disable")
        Thread.sleep(if (activo) 3_000 else 8_000) // tiempo para que la red cambie de verdad
    }

    private fun paso(texto: String) = Log.d("HolocronTest", texto)

    private fun pausaParaCaptura(texto: String) {
        paso("CAPTURA: $texto")
        Thread.sleep(12_000)
    }

    private fun esperarTexto(texto: String, ms: Long = 20_000) {
        compose.waitUntil(ms) {
            compose.onAllNodes(hasText(texto, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun bajarHasta(texto: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(texto, substring = true))
    }

    @After
    fun restaurarRed() {
        modoAvion(false) // pase lo que pase, la red queda encendida al terminar
    }

    /** Checkpoint 5.3: "Cargar más" agrega 10 personajes sin duplicar los anteriores. */
    @Test
    fun a_cargarMas_agregaLaSiguientePagina() {
        compose.onNodeWithText("Personajes").performClick()
        esperarTexto("Luke Skywalker")

        bajarHasta("Cargar más")
        pausaParaCaptura("final de la pagina 1 con el boton Cargar mas")

        compose.onNodeWithText("Cargar más").performClick()
        esperarTexto("Anakin Skywalker") // primer personaje de la pagina 2 (id 11)
        bajarHasta("Anakin Skywalker")
        pausaParaCaptura("pagina 2 agregada debajo de la pagina 1")

        bajarHasta("Cargar más")
        pausaParaCaptura("final de la pagina 2: 20 personajes y de nuevo Cargar mas")
    }

    /** E2: con la lista cargada se cae la red y se pulsa "Cargar más". */
    @Test
    fun b_E2_seCaeLaRedAlPaginar_conservaLaLista() {
        compose.onNodeWithText("Personajes").performClick()
        esperarTexto("Luke Skywalker")

        modoAvion(true)
        bajarHasta("Cargar más")
        compose.onNodeWithText("Cargar más").performClick()

        esperarTexto("Sin conexión")
        bajarHasta("Sin conexión")
        pausaParaCaptura("E2: lista conservada y error de paginacion abajo")
    }

    /** E1: sin internet desde el inicio -> Error; vuelve la red -> Reintentar -> lista. */
    @Test
    fun c_E1_sinInternetDesdeElInicio_reintentarCarga() {
        modoAvion(true)
        compose.onNodeWithText("Personajes").performClick()

        esperarTexto("Sin conexión")
        pausaParaCaptura("E1: ErrorView sin conexion")

        modoAvion(false)
        compose.onNodeWithText("Reintentar").performClick()

        esperarTexto("Luke Skywalker", ms = 30_000)
        pausaParaCaptura("E1: tras Reintentar la lista carga")
    }
}
