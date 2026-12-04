package com.tor07.lab5mobile.domain.model

data class FlightRoute(
    val flightId: Int,
    val departureCode: String,
    val departureName: String,
    val arrivalCode: String,
    val arrivalName: String,
    val isFavorite: Boolean,
)
