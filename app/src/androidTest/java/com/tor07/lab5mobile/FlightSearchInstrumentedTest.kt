package com.tor07.lab5mobile

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.recyclerview.widget.RecyclerView
import com.tor07.lab5mobile.data.local.FavoriteFlightEntity
import com.tor07.lab5mobile.data.local.FlightSearchDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FlightSearchInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val migrationDbName = "flight-search-migration-test.db"
    private var migrationDb: FlightSearchDatabase? = null

    @Before fun resetAppState() = runBlocking {
        val app = context as FlightSearchApp
        app.repository.clearLastSearch()
        app.database.flightSearchDao().clearFavorites()
    }

    @After fun closeMigrationDatabase() {
        migrationDb?.close()
        migrationDb = null
        context.deleteDatabase(migrationDbName)
    }

    @Test fun assetMigrationPreservesAirportsAndFavoritesAndPersistsFavoriteAfterReopen() = runBlocking {
        context.deleteDatabase(migrationDbName)
        val assetFile = File(context.cacheDir, "flight-search-original-for-test.db")
        context.assets.open("flight_search.db").use { input -> assetFile.outputStream().use { output -> input.copyTo(output) } }
        val original = SQLiteDatabase.openDatabase(assetFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val originalAirports = original.rawQuery("SELECT id, name, iata_code, passengers FROM airport ORDER BY id", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(AirportSnapshot(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3)))
            }
        }
        val originalFavorites = original.rawQuery("SELECT id, departure_code, destination_code FROM favorite ORDER BY id", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(FavoriteSnapshot(cursor.getInt(0), cursor.getString(1), cursor.getString(2)))
            }
        }
        original.close()
        assertEquals(33, originalAirports.size)

        migrationDb = Room.databaseBuilder(context, FlightSearchDatabase::class.java, migrationDbName)
            .createFromAsset("flight_search.db")
            .addMigrations(FlightSearchDatabase.MIGRATION_0_1)
            .addCallback(FlightSearchDatabase.DERIVED_ROUTE_CALLBACK)
            .build()
        val migrated = migrationDb!!.openHelper.writableDatabase
        assertEquals(originalAirports, migrated.query(SimpleSQLiteQuery("SELECT id, name, iata_code, passengers FROM airport ORDER BY id")).use { cursor ->
            buildList { while (cursor.moveToNext()) add(AirportSnapshot(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3))) }
        })
        assertEquals(originalFavorites, migrated.query(SimpleSQLiteQuery("SELECT id, departure_code, destination_code FROM favorite ORDER BY id")).use { cursor ->
            buildList { while (cursor.moveToNext()) add(FavoriteSnapshot(cursor.getInt(0), cursor.getString(1), cursor.getString(2))) }
        })
        assertEquals(1056, migrated.query(SimpleSQLiteQuery("SELECT COUNT(*) FROM flight")).use { it.moveToFirst(); it.getInt(0) })
        assertEquals(0, migrated.query(SimpleSQLiteQuery("SELECT COUNT(*) FROM flight WHERE id != departure_airport_id * 1000 + arrival_airport_id OR departure_airport_id = arrival_airport_id")).use { it.moveToFirst(); it.getInt(0) })

        val dao = migrationDb!!.flightSearchDao()
        assertEquals("FCO", dao.findAirport("FCO")?.iataCode)
        assertTrue(dao.observeAirportSuggestions("Leonardo da Vinci").first().any { it.iataCode == "FCO" })
        dao.addFavorite(FavoriteFlightEntity(departureCode = "FCO", destinationCode = "CPH"))
        assertTrue(dao.observeFavorites().first().single().isFavorite)

        migrationDb!!.close()
        migrationDb = Room.databaseBuilder(context, FlightSearchDatabase::class.java, migrationDbName)
            .createFromAsset("flight_search.db")
            .addMigrations(FlightSearchDatabase.MIGRATION_0_1)
            .build()
        assertEquals("CPH", migrationDb!!.flightSearchDao().observeFavorites().first().single().arrivalCode)
        assertEquals(originalAirports, migrationDb!!.openHelper.readableDatabase.query(SimpleSQLiteQuery("SELECT id, name, iata_code, passengers FROM airport ORDER BY id")).use { cursor ->
            buildList { while (cursor.moveToNext()) add(AirportSnapshot(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3))) }
        })
        assetFile.delete()
        Unit
    }

    @Test fun searchFavoriteAndEmptyQueryStayInSyncAfterActivityRecreation() {
        val scenario = androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java)
        onView(withId(R.id.search_input)).perform(typeText("FCO"))
        waitForItemCount(scenario, atLeast = 1)
        onView(withId(R.id.route_list)).perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(0, click()))
        waitForItemCount(scenario, atLeast = 32)
        onView(withId(R.id.route_list)).perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(0, clickChildView(R.id.favorite_button)))
        waitForFavoriteAtPosition(scenario, 0, expected = true)
        onView(withId(R.id.route_list)).check(matches(atPosition(0, hasDescendant(withContentDescription(R.string.remove_favorite)))))

        scenario.recreate()
        waitForItemCount(scenario, atLeast = 32)
        onView(withId(R.id.search_input)).check(matches(withText("FCO")))
        onView(withId(R.id.route_list)).check(matches(atPosition(0, hasDescendant(withContentDescription(R.string.remove_favorite)))))

        onView(withId(R.id.search_input)).perform(replaceText(""))
        waitForItemCount(scenario, atLeast = 1)
        onView(withText(R.string.favorites_title)).check(matches(withText(R.string.favorites_title)))
        onView(withId(R.id.route_list)).perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(0, clickChildView(R.id.favorite_button)))
        waitForEmptyState(scenario)
        scenario.close()
    }

    @Test fun savedDepartureIsRestoredAtLaunch() = runBlocking {
        (context as FlightSearchApp).repository.saveLastSearch("MUC")
        val scenario = androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java)
        waitForItemCount(scenario, atLeast = 32)
        onView(withId(R.id.search_input)).check(matches(withText("MUC")))
        onView(withId(R.id.section_title)).check(matches(withText(context.getString(R.string.flights_from, "MUC"))))
        scenario.close()
    }

    private fun waitForItemCount(scenario: androidx.test.core.app.ActivityScenario<MainActivity>, atLeast: Int) {
        val deadline = System.currentTimeMillis() + 8_000
        var count = 0
        while (System.currentTimeMillis() < deadline && count < atLeast) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { activity -> count = activity.findViewById<RecyclerView>(R.id.route_list).adapter?.itemCount ?: 0 }
            if (count < atLeast) Thread.sleep(40)
        }
        assertTrue("Expected at least $atLeast list items but found $count", count >= atLeast)
    }

    private fun waitForFavoriteAtPosition(scenario: androidx.test.core.app.ActivityScenario<MainActivity>, position: Int, expected: Boolean) {
        val expectedDescription = context.getString(if (expected) R.string.remove_favorite else R.string.add_favorite)
        val deadline = System.currentTimeMillis() + 5_000
        var matches = false
        while (System.currentTimeMillis() < deadline && !matches) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { activity ->
                val recycler = activity.findViewById<RecyclerView>(R.id.route_list)
                val item = recycler.findViewHolderForAdapterPosition(position)?.itemView
                matches = item?.findViewById<android.view.View>(R.id.favorite_button)?.contentDescription == expectedDescription
            }
            if (!matches) Thread.sleep(40)
        }
        assertTrue("Favorite status did not become $expected", matches)
    }

    private fun waitForEmptyState(scenario: androidx.test.core.app.ActivityScenario<MainActivity>) {
        val deadline = System.currentTimeMillis() + 5_000
        var visible = false
        while (System.currentTimeMillis() < deadline && !visible) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { activity -> visible = activity.findViewById<android.widget.TextView>(R.id.empty_state).visibility == android.view.View.VISIBLE }
            if (!visible) Thread.sleep(40)
        }
        assertTrue("Empty favorites state did not appear after removing the route", visible)
    }

    private fun clickChildView(viewId: Int) = object : androidx.test.espresso.ViewAction {
        override fun getConstraints() = org.hamcrest.Matchers.allOf(
            androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(android.view.View::class.java),
            androidx.test.espresso.matcher.ViewMatchers.isDisplayed(),
        )
        override fun getDescription() = "Click child view $viewId"
        override fun perform(uiController: androidx.test.espresso.UiController, view: android.view.View) {
            view.findViewById<android.view.View>(viewId).performClick()
        }
    }

    private fun atPosition(position: Int, itemMatcher: org.hamcrest.Matcher<android.view.View>) = object : org.hamcrest.TypeSafeMatcher<android.view.View>() {
        override fun describeTo(description: org.hamcrest.Description) { description.appendText("RecyclerView item at position $position") }
        override fun matchesSafely(view: android.view.View): Boolean {
            val recycler = view as? RecyclerView ?: return false
            val holder = recycler.findViewHolderForAdapterPosition(position) ?: return false
            return itemMatcher.matches(holder.itemView)
        }
    }
    private data class AirportSnapshot(val id: Int, val name: String, val iataCode: String, val passengers: Int)
    private data class FavoriteSnapshot(val id: Int, val departureCode: String, val destinationCode: String)
}
