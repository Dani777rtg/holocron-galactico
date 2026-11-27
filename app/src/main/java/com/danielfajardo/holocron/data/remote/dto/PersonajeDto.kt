package com.danielfajardo.holocron.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Reflejo exacto del JSON de people/. Los números llegan como texto ("172", "unknown", "1,358"). */
data class PersonajeDto(
    val name: String,
    val height: String,
    val mass: String,
    @SerializedName("birth_year") val birthYear: String,
    val gender: String,
    val homeworld: String,
    val films: List<String>,
    val url: String
)
