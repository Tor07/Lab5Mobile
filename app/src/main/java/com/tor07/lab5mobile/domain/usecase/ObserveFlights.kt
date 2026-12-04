package com.tor07.lab5mobile.domain.usecase

import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class ObserveFlights(private val repository: FlightSearchRepository) {
    operator fun invoke(code: String) = repository.observeFlightsFrom(code.trim().uppercase())
}
