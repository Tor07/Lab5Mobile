package com.tor07.lab5mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute
import com.tor07.lab5mobile.domain.repository.FlightSearchRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class FlightSearchViewModel(private val repository: FlightSearchRepository) : ViewModel() {
    private val _state = MutableStateFlow(SearchScreenState())
    val state = _state.asStateFlow()

    private var suggestionsJob: Job? = null
    private var routesJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val lastSearch = repository.observeLastSearch().first()?.takeIf(String::isNotBlank)
                if (lastSearch == null) showFavorites() else search(lastSearch, persist = false)
            } catch (_: Exception) {
                showFavorites(SearchMessage.DATABASE_ERROR)
            }
        }
    }

    fun onQueryChanged(query: String) {
        _state.update { it.copy(query = query, suggestions = emptyList(), selectedAirport = null, routes = emptyList(), message = null) }
        routesJob?.cancel()
        suggestionsJob?.cancel()
        if (query.isBlank()) {
            showFavorites()
            return
        }
        suggestionsJob = viewModelScope.launch {
            delay(180)
            repository.observeAirportSuggestions(query.trim())
                .catch { _state.update { state -> state.copy(suggestions = emptyList(), message = SearchMessage.DATABASE_ERROR) } }
                .collect { airports -> _state.update { it.copy(suggestions = airports, message = if (airports.isEmpty()) SearchMessage.NO_AIRPORT else null) } }
        }
    }

    fun selectAirport(airport: Airport) {
        viewModelScope.launch { search(airport.iataCode, persist = true) }
    }

    fun submitQuery() {
        state.value.suggestions.firstOrNull()?.let(::selectAirport)
    }

    fun toggleFavorite(route: FlightRoute) {
        viewModelScope.launch {
            try {
                repository.setFavorite(route, !route.isFavorite)
            } catch (_: Exception) {
                _state.update { it.copy(message = SearchMessage.DATABASE_ERROR) }
            }
        }
    }

    private suspend fun search(code: String, persist: Boolean) {
        val normalized = code.trim().uppercase()
        if (!normalized.matches(Regex("[A-Z]{3}"))) {
            _state.update { it.copy(query = code, suggestions = emptyList(), routes = emptyList(), selectedAirport = null, message = SearchMessage.NO_AIRPORT) }
            return
        }
        routesJob?.cancel()
        _state.update { it.copy(query = normalized, suggestions = emptyList(), selectedAirport = null, routes = emptyList(), isLoading = true, message = null) }
        try {
            val airport = repository.findAirport(normalized)
            if (airport == null) {
                _state.update { it.copy(isLoading = false, message = SearchMessage.NO_AIRPORT) }
                return
            }
            if (persist) repository.saveLastSearch(airport.iataCode)
            _state.update { it.copy(query = airport.iataCode, selectedAirport = airport, isLoading = false) }
            routesJob = viewModelScope.launch {
                repository.observeFlightsFrom(airport.iataCode)
                    .catch { _state.update { state -> state.copy(isLoading = false, message = SearchMessage.DATABASE_ERROR) } }
                    .collect { routes ->
                        _state.update { it.copy(routes = routes, message = if (routes.isEmpty()) SearchMessage.NO_ROUTES else null) }
                    }
            }
        } catch (_: Exception) {
            _state.update { it.copy(isLoading = false, message = SearchMessage.DATABASE_ERROR) }
        }
    }

    private fun showFavorites(message: SearchMessage? = null) {
        routesJob?.cancel()
        _state.update { it.copy(selectedAirport = null, suggestions = emptyList(), routes = emptyList(), isLoading = true, message = message) }
        routesJob = viewModelScope.launch {
            repository.observeFavorites()
                .catch { _state.update { state -> state.copy(isLoading = false, message = SearchMessage.DATABASE_ERROR) } }
                .collect { routes ->
                    _state.update { it.copy(routes = routes, isLoading = false, message = if (routes.isEmpty()) SearchMessage.NO_ROUTES else null) }
                }
        }
    }

    class Factory(private val repository: FlightSearchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FlightSearchViewModel(repository) as T
    }
}
