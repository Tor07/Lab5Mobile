package com.tor07.lab5mobile

import android.app.Application
import com.tor07.lab5mobile.data.local.FlightSearchDatabase
import com.tor07.lab5mobile.data.repository.FlightSearchRepositoryImpl
import com.tor07.lab5mobile.domain.repository.FlightSearchRepository

class FlightSearchApp : Application() {
    val database by lazy { FlightSearchDatabase.getInstance(this) }
    val repository: FlightSearchRepository by lazy { FlightSearchRepositoryImpl(database.flightSearchDao(), applicationContext) }
}
