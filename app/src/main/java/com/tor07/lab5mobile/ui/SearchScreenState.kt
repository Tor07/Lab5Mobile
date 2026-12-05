package com.tor07.lab5mobile.ui

import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute

data class SearchScreenState(
    val query: String = "",
    val suggestions: List<Airport> = emptyList(),
    val routes: List<FlightRoute> = emptyList(),
    val selectedAirport: Airport? = null,
    val isLoading: Boolean = false,
    val message: SearchMessage? = null,
)

enum class SearchMessage { NO_AIRPORT, NO_ROUTES, DATABASE_ERROR }
