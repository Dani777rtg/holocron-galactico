package com.danielfajardo.holocron.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Una sola instancia de Retrofit para toda la app. */
object RetrofitClient {
    // Para usar el espejo, cambia solo esta línea por "https://swapi.py4e.com/api/"
    private const val BASE_URL = "https://swapi.dev/api/"

    val api: StarWarsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StarWarsApiService::class.java)
    }
}
