package com.tor07.lab5mobile.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.tor07.lab5mobile.R
import com.tor07.lab5mobile.domain.model.Airport
import com.tor07.lab5mobile.domain.model.FlightRoute

class SearchListAdapter(
    private val onAirportSelected: (Airport) -> Unit,
    private val onFavoriteToggled: (FlightRoute) -> Unit,
) : ListAdapter<SearchListAdapter.Row, RecyclerView.ViewHolder>(DIFF) {

    fun showSuggestions(airports: List<Airport>) = submitList(airports.map(Row::Suggestion))
    fun showRoutes(routes: List<FlightRoute>) = submitList(routes.map(Row::Route))

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is Row.Suggestion -> TYPE_SUGGESTION
        is Row.Route -> TYPE_ROUTE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_SUGGESTION) {
            SuggestionHolder(inflater.inflate(R.layout.item_airport_suggestion, parent, false), onAirportSelected)
        } else {
            RouteHolder(inflater.inflate(R.layout.item_flight_route, parent, false), onFavoriteToggled)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is Row.Suggestion -> (holder as SuggestionHolder).bind(row.airport)
            is Row.Route -> (holder as RouteHolder).bind(row.route)
        }
    }

    sealed interface Row {
        data class Suggestion(val airport: Airport) : Row
        data class Route(val route: FlightRoute) : Row
    }

    private class SuggestionHolder(itemView: View, private val onSelected: (Airport) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val code: TextView = itemView.findViewById(R.id.airport_code)
        private val name: TextView = itemView.findViewById(R.id.airport_name)

        fun bind(airport: Airport) {
            code.text = airport.iataCode
            name.text = airport.name
            itemView.contentDescription = itemView.context.getString(R.string.select_airport_accessibility, airport.iataCode, airport.name)
            itemView.setOnClickListener { onSelected(airport) }
        }
    }

    private class RouteHolder(itemView: View, private val onToggle: (FlightRoute) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val departure: TextView = itemView.findViewById(R.id.departure_text)
        private val arrival: TextView = itemView.findViewById(R.id.arrival_text)
        private val flightId: TextView = itemView.findViewById(R.id.flight_id_text)
        private val favoriteButton: MaterialButton = itemView.findViewById(R.id.favorite_button)

        fun bind(route: FlightRoute) {
            departure.text = itemView.context.getString(R.string.airport_line, route.departureCode, route.departureName)
            arrival.text = itemView.context.getString(R.string.airport_line, route.arrivalCode, route.arrivalName)
            flightId.text = itemView.context.getString(R.string.flight_id, route.flightId)
            favoriteButton.setText(if (route.isFavorite) R.string.favorite_symbol_filled else R.string.favorite_symbol_empty)
            favoriteButton.contentDescription = itemView.context.getString(
                if (route.isFavorite) R.string.remove_favorite else R.string.add_favorite,
            )
            favoriteButton.isSelected = route.isFavorite
            favoriteButton.setOnClickListener { onToggle(route) }
        }
    }

    private companion object {
        const val TYPE_SUGGESTION = 0
        const val TYPE_ROUTE = 1
        val DIFF = object : DiffUtil.ItemCallback<Row>() {
            override fun areItemsTheSame(oldItem: Row, newItem: Row): Boolean = when {
                oldItem is Row.Suggestion && newItem is Row.Suggestion -> oldItem.airport.id == newItem.airport.id
                oldItem is Row.Route && newItem is Row.Route -> oldItem.route.flightId == newItem.route.flightId
                else -> false
            }

            override fun areContentsTheSame(oldItem: Row, newItem: Row): Boolean = oldItem == newItem
        }
    }
}
