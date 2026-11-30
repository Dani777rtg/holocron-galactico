package com.danielfajardo.holocron.ui.components

import java.text.NumberFormat
import java.util.Locale

/*
 * Formato de presentación. El mapper ya convirtió "unknown" en null (capa de datos);
 * aquí solo se decide CÓMO se le muestra al usuario (capa de UI).
 */

private const val DESCONOCIDO = "Desconocido"
private val formatoNumero: NumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"))

/** 172 -> "172 cm", null -> "Desconocido". */
fun Int?.comoAltura(): String = this?.let { "$it cm" } ?: DESCONOCIDO

/** 77.0 -> "77 kg", 1358.0 -> "1.358 kg", null -> "Desconocido". */
fun Double?.comoPeso(): String = this?.let { "${formatoNumero.format(it)} kg" } ?: DESCONOCIDO

/** Textos que SWAPI deja como "unknown" o "n/a" se muestran como "Desconocido". */
fun String.oDesconocido(): String =
    if (equals("unknown", ignoreCase = true) || equals("n/a", ignoreCase = true)) DESCONOCIDO else this
