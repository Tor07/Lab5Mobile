package com.tor07.lab5mobile.domain.usecase

import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class ObserveFavorites(private val repository: FlightSearchRepository) {
    operator fun invoke() = repository.observeFavorites()
}
