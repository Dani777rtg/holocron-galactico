package com.danielfajardo.holocron.ui.components

import retrofit2.HttpException
import java.io.IOException

/**
 * Traduce una excepción técnica a un mensaje para el usuario (sin términos técnicos).
 * Vive en la capa de UI porque el texto que ve el usuario es responsabilidad de la UI.
 */
fun Throwable.aMensajeUsuario(): String = when (this) {
    is IOException -> "Sin conexión. Revisa tu internet e inténtalo de nuevo."
    is HttpException -> when (code()) {
        404 -> "No encontramos ese registro en el Holocrón."
        in 500..599 -> "El Holocrón no responde en este momento (${code()}). Inténtalo más tarde."
        else -> "No pudimos completar la consulta (${code()})."
    }
    else -> "Ocurrió un error inesperado."
}
