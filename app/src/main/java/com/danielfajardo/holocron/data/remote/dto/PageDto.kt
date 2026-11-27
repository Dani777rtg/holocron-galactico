package com.danielfajardo.holocron.data.remote.dto

/** Forma común de todas las listas de SWAPI (people/, films/, planets/...). */
data class PageDto<T>(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<T>
)
