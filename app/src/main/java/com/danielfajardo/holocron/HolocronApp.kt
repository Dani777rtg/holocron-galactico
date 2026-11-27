package com.danielfajardo.holocron

import android.app.Application
import com.danielfajardo.holocron.di.AppContainer

/** Se crea una sola vez al abrir la app y guarda el contenedor de dependencias. */
class HolocronApp : Application() {
    val container = AppContainer()
}
