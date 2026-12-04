package com.tor07.lab5mobile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FlightSearchDao {
    @Query("""
        SELECT id, name, iata_code FROM airport
        WHERE iata_code LIKE :query || '%' COLLATE NOCASE
           OR name LIKE '%' || :query || '%' COLLATE NOCASE
        ORDER BY CASE WHEN iata_code LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
                 passengers DESC, name COLLATE NOCASE
        LIMIT 8
    """)
    fun observeAirportSuggestions(query: String): Flow<List<AirportSuggestionRow>>

    @Query("SELECT * FROM airport WHERE iata_code = :code COLLATE NOCASE LIMIT 1")
    suspend fun findAirport(code: String): AirportEntity?

    @Query("""
        SELECT flight.id AS flight_id,
               departure.iata_code AS departure_code,
               departure.name AS departure_name,
               arrival.iata_code AS arrival_code,
               arrival.name AS arrival_name,
               CASE WHEN favorite.id IS NULL THEN 0 ELSE 1 END AS isFavorite
        FROM flight
        JOIN airport AS departure ON departure.id = flight.departure_airport_id
        JOIN airport AS arrival ON arrival.id = flight.arrival_airport_id
        LEFT JOIN favorite ON favorite.departure_code = departure.iata_code
                          AND favorite.destination_code = arrival.iata_code
        WHERE departure.iata_code = :departureCode COLLATE NOCASE
        ORDER BY arrival.passengers DESC, arrival.name COLLATE NOCASE
    """)
    fun observeFlightsFrom(departureCode: String): Flow<List<FlightRouteRow>>

    @Query("""
        SELECT flight.id AS flight_id,
               departure.iata_code AS departure_code,
               departure.name AS departure_name,
               arrival.iata_code AS arrival_code,
               arrival.name AS arrival_name,
               1 AS isFavorite
        FROM favorite
        JOIN airport AS departure ON departure.iata_code = favorite.departure_code
        JOIN airport AS arrival ON arrival.iata_code = favorite.destination_code
        JOIN flight ON flight.departure_airport_id = departure.id
                   AND flight.arrival_airport_id = arrival.id
        ORDER BY favorite.id DESC
    """)
    fun observeFavorites(): Flow<List<FlightRouteRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(favorite: FavoriteFlightEntity)

    @Query("DELETE FROM favorite WHERE departure_code = :departureCode AND destination_code = :arrivalCode")
    suspend fun removeFavorite(departureCode: String, arrivalCode: String)

    @Query("DELETE FROM favorite")
    suspend fun clearFavorites()
}
