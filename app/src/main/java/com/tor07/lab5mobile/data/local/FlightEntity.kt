package com.tor07.lab5mobile.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "flight",
    foreignKeys = [
        ForeignKey(entity = AirportEntity::class, parentColumns = ["id"], childColumns = ["departure_airport_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = AirportEntity::class, parentColumns = ["id"], childColumns = ["arrival_airport_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("departure_airport_id"), Index("arrival_airport_id"), Index(value = ["departure_airport_id", "arrival_airport_id"], unique = true)],
)
data class FlightEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "departure_airport_id") val departureAirportId: Int,
    @ColumnInfo(name = "arrival_airport_id") val arrivalAirportId: Int,
)
