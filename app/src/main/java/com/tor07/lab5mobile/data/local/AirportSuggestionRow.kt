package com.tor07.lab5mobile.data.local

import androidx.room.ColumnInfo

data class AirportSuggestionRow(
    val id: Int,
    val name: String,
    @ColumnInfo(name = "iata_code") val iataCode: String,
)

data class FlightRouteRow(
    @ColumnInfo(name = "flight_id") val flightId: Int,
    @ColumnInfo(name = "departure_code") val departureCode: String,
    @ColumnInfo(name = "departure_name") val departureName: String,
    @ColumnInfo(name = "arrival_code") val arrivalCode: String,
    @ColumnInfo(name = "arrival_name") val arrivalName: String,
    val isFavorite: Boolean,
)
