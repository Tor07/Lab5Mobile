package com.tor07.lab5mobile

import androidx.lifecycle.ViewModelStore
import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute
import com.tor07.lab5mobile.domain.repository.FlightSearchRepository
import com.tor07.lab5mobile.ui.FlightSearchViewModel
import com.tor07.lab5mobile.ui.SearchMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlightSearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setMainDispatcher() = Dispatchers.setMain(dispatcher)
    @After fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test fun airportSearchReturnsMatchingSuggestionsAndRoutes() = runTest(dispatcher) {
        val repository = FakeFlightSearchRepository()
        val store = ViewModelStore()
        val viewModel = FlightSearchViewModel(repository).also { store.put("flight", it) }
        runCurrent()

        viewModel.onQueryChanged("svo")
        advanceTimeBy(181)
        runCurrent()
        assertEquals(listOf("SVO"), viewModel.state.value.suggestions.map(Airport::iataCode))

        viewModel.selectAirport(viewModel.state.value.suggestions.single())
        runCurrent()
        assertEquals("SVO", viewModel.state.value.selectedAirport?.iataCode)
        assertEquals(1, viewModel.state.value.routes.size)
        assertEquals("FCO", viewModel.state.value.routes.single().arrivalCode)
        store.clear()
    }

    @Test fun favoriteIsSavedImmediatelyAndRemovingLastSearchShowsEmptyFavorites() = runTest(dispatcher) {
        val repository = FakeFlightSearchRepository()
        val store = ViewModelStore()
        val viewModel = FlightSearchViewModel(repository).also { store.put("flight", it) }
        runCurrent()
        viewModel.selectAirport(repository.airports.first { it.iataCode == "SVO" })
        runCurrent()

        val route = viewModel.state.value.routes.single()
        viewModel.toggleFavorite(route)
        runCurrent()
        assertTrue(viewModel.state.value.routes.single().isFavorite)
        assertEquals(1, repository.favoritesCount)

        viewModel.onQueryChanged("")
        runCurrent()
        assertEquals(1, viewModel.state.value.routes.size)
        viewModel.toggleFavorite(viewModel.state.value.routes.single())
        runCurrent()
        assertTrue(viewModel.state.value.routes.isEmpty())
        assertEquals(SearchMessage.NO_ROUTES, viewModel.state.value.message)
        store.clear()
    }

    @Test fun lastSuccessfulSearchIsRestoredAtStartup() = runTest(dispatcher) {
        val repository = FakeFlightSearchRepository(lastSearch = "MUC")
        val store = ViewModelStore()
        val viewModel = FlightSearchViewModel(repository).also { store.put("flight", it) }
        runCurrent()

        assertEquals("MUC", viewModel.state.value.query)
        assertEquals("MUC", viewModel.state.value.selectedAirport?.iataCode)
        assertEquals("FCO", viewModel.state.value.routes.single().arrivalCode)
        assertEquals("MUC", repository.lastSearch)
        assertFalse(viewModel.state.value.isLoading)
        store.clear()
    }

    private class FakeFlightSearchRepository(lastSearch: String? = null) : FlightSearchRepository {
        val airports = listOf(Airport(7, "SVO", "Sheremetyevo"), Airport(12, "FCO", "Leonardo da Vinci"), Airport(28, "MUC", "Munich"))
        private val allRoutes = listOf(
            FlightRoute(7012, "SVO", "Sheremetyevo", "FCO", "Leonardo da Vinci", false),
            FlightRoute(28012, "MUC", "Munich", "FCO", "Leonardo da Vinci", false),
        )
        private val favoriteKeys = mutableSetOf<Pair<String, String>>()
        private val routeFlows = mutableMapOf<String, MutableStateFlow<List<FlightRoute>>>()
        private val favoriteFlow = MutableStateFlow(emptyList<FlightRoute>())
        private val lastSearchFlow = MutableStateFlow(lastSearch)
        var savedSearch: String? = null
            private set
        val lastSearch: String? get() = lastSearchFlow.value
        val favoritesCount: Int get() = favoriteFlow.value.size

        override fun observeAirportSuggestions(query: String): Flow<List<Airport>> = flowOf(
            airports.filter { it.iataCode.contains(query, ignoreCase = true) || it.name.contains(query, ignoreCase = true) },
        )

        override suspend fun findAirport(code: String): Airport? = airports.firstOrNull { it.iataCode == code }
        override fun observeFlightsFrom(departureCode: String): Flow<List<FlightRoute>> = routeFlows.getOrPut(departureCode) {
            MutableStateFlow(allRoutes.filter { it.departureCode == departureCode }.map(::withFavorite))
        }
        override fun observeFavorites(): Flow<List<FlightRoute>> = favoriteFlow
        override suspend fun setFavorite(route: FlightRoute, favorite: Boolean) {
            val key = route.departureCode to route.arrivalCode
            if (favorite) favoriteKeys += key else favoriteKeys -= key
            routeFlows[route.departureCode]?.value = allRoutes.filter { it.departureCode == route.departureCode }.map(::withFavorite)
            favoriteFlow.value = allRoutes.filter { (it.departureCode to it.arrivalCode) in favoriteKeys }.map(::withFavorite)
        }
        override fun observeLastSearch(): Flow<String?> = lastSearchFlow
        override suspend fun saveLastSearch(code: String) {
            savedSearch = code
            lastSearchFlow.value = code
        }
        override suspend fun clearLastSearch() { lastSearchFlow.value = null }
        private fun withFavorite(route: FlightRoute) = route.copy(isFavorite = (route.departureCode to route.arrivalCode) in favoriteKeys)
    }

}
