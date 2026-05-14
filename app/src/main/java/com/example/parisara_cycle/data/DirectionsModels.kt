package com.example.parisara_cycle.data

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil

data class DirectionsResponse(
    val routes: List<Route>,
    val status: String,
    val error_message: String? = null
)

data class Route(
    val overview_polyline: Polyline,
    val legs: List<Leg>
)

data class Polyline(
    val points: String
)

data class Leg(
    val distance: TextValue,
    val duration: TextValue,
    val start_address: String,
    val end_address: String,
    val steps: List<Step>
)

data class Step(
    val distance: TextValue,
    val duration: TextValue,
    val end_location: Location,
    val html_instructions: String,
    val polyline: Polyline,
    val start_location: Location,
    val travel_mode: String,
    val maneuver: String? = null
)

data class Location(
    val lat: Double,
    val lng: Double
) {
    fun toLatLng() = LatLng(lat, lng)
}

data class TextValue(
    val text: String,
    val value: Int
)

fun decodePolyline(encoded: String): List<LatLng> {
    return PolyUtil.decode(encoded)
}
