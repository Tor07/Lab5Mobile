package com.tor07.lab5mobile

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.tor07.lab5mobile.ui.FlightSearchViewModel
import com.tor07.lab5mobile.ui.SearchListAdapter
import com.tor07.lab5mobile.ui.SearchMessage
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var viewModel: FlightSearchViewModel
    private lateinit var searchInput: TextInputEditText
    private lateinit var sectionTitle: TextView
    private lateinit var emptyState: TextView
    private lateinit var loading: ProgressBar
    private lateinit var listAdapter: SearchListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val app = application as FlightSearchApp
        viewModel = ViewModelProvider(this, FlightSearchViewModel.Factory(app.repository))[FlightSearchViewModel::class.java]
        searchInput = findViewById(R.id.search_input)
        sectionTitle = findViewById(R.id.section_title)
        emptyState = findViewById(R.id.empty_state)
        loading = findViewById(R.id.loading_indicator)
        listAdapter = SearchListAdapter(viewModel::selectAirport, viewModel::toggleFavorite)
        findViewById<RecyclerView>(R.id.route_list).adapter = listAdapter

        searchInput.doAfterTextChanged { text ->
            val query = text?.toString().orEmpty()
            if (query != viewModel.state.value.query) viewModel.onQueryChanged(query)
        }
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.submitQuery()
                true
            } else false
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun render(state: com.tor07.lab5mobile.ui.SearchScreenState) {
        if (searchInput.text?.toString() != state.query) {
            searchInput.setText(state.query)
            searchInput.setSelection(state.query.length)
        }
        loading.visibility = if (state.isLoading) android.view.View.VISIBLE else android.view.View.GONE

        val showingSuggestions = state.query.isNotBlank() && state.selectedAirport == null && state.suggestions.isNotEmpty()
        sectionTitle.text = when {
            showingSuggestions -> getString(R.string.suggestions_title)
            state.selectedAirport != null -> getString(R.string.flights_from, state.selectedAirport.iataCode)
            else -> getString(R.string.favorites_title)
        }

        if (showingSuggestions) {
            listAdapter.showSuggestions(state.suggestions)
        } else {
            listAdapter.showRoutes(state.routes)
        }

        val showEmpty = !state.isLoading && state.routes.isEmpty() && state.suggestions.isEmpty() && state.message != null
        emptyState.visibility = if (showEmpty) android.view.View.VISIBLE else android.view.View.GONE
        emptyState.text = when (state.message) {
            SearchMessage.NO_AIRPORT -> getString(R.string.no_airport)
            SearchMessage.NO_ROUTES -> if (state.query.isBlank()) getString(R.string.no_favorites) else getString(R.string.no_routes)
            SearchMessage.DATABASE_ERROR -> getString(R.string.database_error)
            null -> ""
        }
    }
}
