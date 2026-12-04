package com.tor07.lab5mobile.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "airport", indices = [Index(value = ["iata_code"], unique = true)])
data class AirportEntity(
    @PrimaryKey val id: Int,
    val name: String,
    @ColumnInfo(name = "iata_code") val iataCode: String,
    val passengers: Int,
)
