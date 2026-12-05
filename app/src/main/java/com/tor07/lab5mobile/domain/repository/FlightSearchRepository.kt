package com.tor07.lab5mobile.domain.repository

import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute
import kotlinx.coroutines.flow.Flow

interface FlightSearchRepository {
    fun observeAirportSuggestions(query: String): Flow<List<Airport>>
    suspend fun findAirport(code: String): Airport?
    fun observeFlightsFrom(departureCode: String): Flow<List<FlightRoute>>
    fun observeFavorites(): Flow<List<FlightRoute>>
    suspend fun setFavorite(route: FlightRoute, favorite: Boolean)
    fun observeLastSearch(): Flow<String?>
    suspend fun saveLastSearch(code: String)
    suspend fun clearLastSearch()
}
