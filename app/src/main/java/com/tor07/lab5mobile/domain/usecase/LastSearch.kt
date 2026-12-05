package com.tor07.lab5mobile.domain.usecase

import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class ObserveLastSearch(private val repository: FlightSearchRepository) {
    operator fun invoke() = repository.observeLastSearch()
}

class SaveLastSearch(private val repository: FlightSearchRepository) {
    suspend operator fun invoke(code: String) = repository.saveLastSearch(code)
}
