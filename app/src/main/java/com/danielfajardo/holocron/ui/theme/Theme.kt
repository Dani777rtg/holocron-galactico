package com.danielfajardo.holocron.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Tema oscuro fijo con acentos amarillos (siempre oscuro, sin colores dinámicos). */
private val HolocronColorScheme = darkColorScheme(
    primary = AmarilloHolocron,
    onPrimary = Color.Black,
    primaryContainer = AmarilloOscuro,
    onPrimaryContainer = Color.Black,
    secondary = AmarilloOscuro,
    onSecondary = Color.Black,
    background = Espacio,
    onBackground = TextoClaro,
    surface = Espacio,
    onSurface = TextoClaro,
    surfaceVariant = PanelVariante,
    onSurfaceVariant = TextoTenue,
    surfaceContainerHighest = PanelOscuro,
    outline = AmarilloOscuro,
    error = RojoSith
)

@Composable
fun HolocronTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HolocronColorScheme,
        typography = Typography,
        content = content
    )
}
