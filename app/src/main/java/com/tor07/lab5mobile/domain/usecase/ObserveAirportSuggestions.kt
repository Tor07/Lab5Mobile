package com.tor07.lab5mobile.domain.usecase

import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class ObserveAirportSuggestions(private val repository: FlightSearchRepository) {
    operator fun invoke(query: String) = repository.observeAirportSuggestions(query.trim())
}
