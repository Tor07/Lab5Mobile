package com.tor07.lab5mobile.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tor07.lab5mobile.data.local.FavoriteFlightEntity
import com.tor07.lab5mobile.data.local.FlightSearchDao
import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute
import com.tor07.lab5mobile.domain.repository.FlightSearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.flightSearchPreferences by preferencesDataStore(name = "flight_search_preferences")

class FlightSearchRepositoryImpl(
    private val dao: FlightSearchDao,
    private val appContext: Context,
) : FlightSearchRepository {
    override fun observeAirportSuggestions(query: String): Flow<List<Airport>> =
        dao.observeAirportSuggestions(query).map { rows -> rows.map { Airport(it.id, it.iataCode, it.name) } }

    override suspend fun findAirport(code: String): Airport? = dao.findAirport(code.trim().uppercase())
        ?.let { Airport(it.id, it.iataCode, it.name) }

    override fun observeFlightsFrom(departureCode: String): Flow<List<FlightRoute>> =
        dao.observeFlightsFrom(departureCode).map { rows -> rows.map { it.toDomain() } }

    override fun observeFavorites(): Flow<List<FlightRoute>> =
        dao.observeFavorites().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setFavorite(route: FlightRoute, favorite: Boolean) {
        if (favorite) {
            dao.addFavorite(FavoriteFlightEntity(departureCode = route.departureCode, destinationCode = route.arrivalCode))
        } else {
            dao.removeFavorite(route.departureCode, route.arrivalCode)
        }
    }

    override fun observeLastSearch(): Flow<String?> = appContext.flightSearchPreferences.data
        .map { preferences -> preferences[LAST_SEARCH_KEY] }

    override suspend fun saveLastSearch(code: String) {
        appContext.flightSearchPreferences.edit { preferences -> preferences[LAST_SEARCH_KEY] = code.trim().uppercase() }
    }

    override suspend fun clearLastSearch() {
        appContext.flightSearchPreferences.edit { preferences -> preferences.remove(LAST_SEARCH_KEY) }
    }

    private fun com.tor07.lab5mobile.data.local.FlightRouteRow.toDomain() = FlightRoute(
        flightId = flightId,
        departureCode = departureCode,
        departureName = departureName,
        arrivalCode = arrivalCode,
        arrivalName = arrivalName,
        isFavorite = isFavorite,
    )

    private companion object {
        val LAST_SEARCH_KEY = stringPreferencesKey("last_successful_departure_iata")
    }
}
