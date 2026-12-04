package com.tor07.lab5mobile.domain.usecase

import com.tor07.lab5mobile.domain.model.FlightRoute
import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class ToggleFavorite(private val repository: FlightSearchRepository) {
    suspend operator fun invoke(route: FlightRoute, favorite: Boolean) = repository.setFavorite(route, favorite)
}
