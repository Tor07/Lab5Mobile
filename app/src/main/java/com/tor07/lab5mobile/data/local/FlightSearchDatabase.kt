package com.tor07.lab5mobile.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [AirportEntity::class, FlightEntity::class, FavoriteFlightEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FlightSearchDatabase : RoomDatabase() {
    abstract fun flightSearchDao(): FlightSearchDao

    companion object {
        const val DATABASE_NAME = "flight_search.db"

        // The published asset is version 0 and contains airport + favorite only.
        // Add the route table and derive airport-to-airport routes without inventing schedules.
        val MIGRATION_0_1 = object : Migration(0, 1) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS flight (
                        id INTEGER NOT NULL PRIMARY KEY,
                        departure_airport_id INTEGER NOT NULL,
                        arrival_airport_id INTEGER NOT NULL,
                        FOREIGN KEY(departure_airport_id) REFERENCES airport(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(arrival_airport_id) REFERENCES airport(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_flight_departure_airport_id ON flight(departure_airport_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_flight_arrival_airport_id ON flight(arrival_airport_id)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_flight_departure_airport_id_arrival_airport_id ON flight(departure_airport_id, arrival_airport_id)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_airport_iata_code ON airport(iata_code)")
                insertDerivedRoutes(db)
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_favorite_departure_code_destination_code ON favorite(departure_code, destination_code)")
            }
        }

        private fun insertDerivedRoutes(db: SupportSQLiteDatabase) {
            db.execSQL("""
                INSERT OR IGNORE INTO flight (id, departure_airport_id, arrival_airport_id)
                SELECT departure.id * 1000 + arrival.id, departure.id, arrival.id
                FROM airport AS departure CROSS JOIN airport AS arrival
                WHERE departure.id != arrival.id
            """.trimIndent())
        }

        val DERIVED_ROUTE_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                insertDerivedRoutes(db)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                insertDerivedRoutes(db)
            }
        }

        @Volatile private var instance: FlightSearchDatabase? = null

        fun getInstance(context: Context): FlightSearchDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, FlightSearchDatabase::class.java, DATABASE_NAME)
                .createFromAsset("flight_search.db")
                .addMigrations(MIGRATION_0_1)
                .addCallback(DERIVED_ROUTE_CALLBACK)
                .build()
                .also { instance = it }
        }
    }
}
