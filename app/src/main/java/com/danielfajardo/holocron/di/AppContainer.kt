package com.danielfajardo.holocron.di

import com.danielfajardo.holocron.data.remote.RetrofitClient
import com.danielfajardo.holocron.data.repository.StarWarsRepository

/** Inyección de dependencias manual: crea y comparte el Repository. */
class AppContainer {
    val repository: StarWarsRepository by lazy { StarWarsRepository(RetrofitClient.api) }
}
