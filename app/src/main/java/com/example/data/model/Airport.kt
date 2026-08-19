package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Airport(
    val code: String,
    val name: String,
    val country: String = "Other"
) {
    val displayName: String
        get() = "$name ($code)"

    val searchKey: String
        get() = "$name $code $country".lowercase()
}

@JsonClass(generateAdapter = true)
data class OriginWithDestinations(
    val code: String,
    val name: String? = null,
    val country: String? = null,
    val destinations: List<AirportDestination>? = null
)

@JsonClass(generateAdapter = true)
data class AirportDestination(
    val code: String,
    val name: String? = null,
    val country: String? = null
)
