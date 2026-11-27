package com.danielfajardo.holocron.data.remote.dto

/** Reflejo del JSON de planets/{id}/. population llega como texto ("200000", "unknown"). */
data class PlanetaDto(
    val name: String,
    val climate: String,
    val population: String,
    val url: String
)
