package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// Request sent to POST /process
@JsonClass(generateAdapter = true)
data class FlightSearchProcessRequest(
    val username: String,
    val password: String,
    val routes: List<Any>, // Can be List<RouteNoneItem> or List<RouteWithItem>
    @Json(name = "dates") val dates: List<String>? = null,
    val mode: String, // "none" or "with"
    val description: String
)

@JsonClass(generateAdapter = true)
data class RouteWithItem(
    val origin: String,
    val dest: String
)

@JsonClass(generateAdapter = true)
data class RouteNoneItem(
    val origin: String,
    val dest: String,
    val dates: List<String>
)

@JsonClass(generateAdapter = true)
data class ProcessResponse(
    @Json(name = "task_id") val taskId: String? = null,
    val error: String? = null,
    val message: Any? = null
)

// Response from GET /status/{taskId}
@JsonClass(generateAdapter = true)
data class TaskStatusResponse(
    val status: String? = null,
    val done: Boolean? = null,
    val partial: Boolean? = null,
    @Json(name = "has_file") val hasFile: Boolean? = null,
    val error: String? = null,
    @Json(name = "task_id") val taskId: String? = null,
    val data: Any? = null,
    val message: Any? = null,
    val results: Any? = null
)

// Direct Flight Result Item (mode "none")
@JsonClass(generateAdapter = true)
data class FlightDirectResult(
    @Json(name = "From") val from: String? = null,
    @Json(name = "From_Code") val fromCode: String? = null,
    @Json(name = "To") val to: String? = null,
    @Json(name = "To_Code") val toCode: String? = null,
    @Json(name = "Date") val date: String? = null,
    @Json(name = "Status") val status: String? = null,
    @Json(name = "Flight_Code") val flightCode: String? = null,
    @Json(name = "Departure_Time") val departureTime: String? = null,
    @Json(name = "Arrival_Time") val arrivalTime: String? = null,
    @Json(name = "Duration") val duration: String? = null,
    @Json(name = "Price") val price: String? = null,
    @Json(name = "Currency") val currency: String? = null,
    @Json(name = "Stops") val stops: Any? = null,
    @Json(name = "Carrier") val carrier: String? = null,
    @Json(name = "Departure_Date") val departureDate: String? = null,
    @Json(name = "Arrival_Date") val arrivalDate: String? = null
)

// Connected Flight Result (mode "with")
@JsonClass(generateAdapter = true)
data class ConnectedRouteGroup(
    val direct: List<ConnectedRouteItem> = emptyList(),
    @Json(name = "1-stop") val oneStop: List<ConnectedRouteItem> = emptyList(),
    @Json(name = "2-stops") val twoStops: List<ConnectedRouteItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ConnectedRouteItem(
    @Json(name = "Route") val route: String? = null,
    @Json(name = "Total_Price") val totalPrice: Any? = null,
    @Json(name = "Total_Time") val totalTime: Any? = null,
    @Json(name = "Segments") val segments: List<RouteSegment> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RouteSegment(
    @Json(name = "From") val from: String? = null,
    @Json(name = "Origin") val origin: String? = null,
    @Json(name = "Departure") val departure: String? = null,
    @Json(name = "To") val to: String? = null,
    @Json(name = "Destination") val destination: String? = null,
    @Json(name = "Arrival") val arrival: String? = null,
    @Json(name = "Departure_Time") val departureTime: String? = null,
    @Json(name = "Arrival_Time") val arrivalTime: String? = null,
    @Json(name = "Departure_Date") val departureDate: String? = null,
    @Json(name = "Arrival_Date") val arrivalDate: String? = null,
    @Json(name = "Date") val date: String? = null,
    @Json(name = "Flight_Code") val flightCode: String? = null,
    @Json(name = "Flight") val flight: String? = null,
    @Json(name = "Carrier") val carrier: String? = null
) {
    val originDisplay: String
        get() = from ?: origin ?: departure ?: ""

    val destDisplay: String
        get() = to ?: destination ?: arrival ?: ""

    val departureDateTimeDisplay: String
        get() {
            val d = departureDate ?: date ?: ""
            val t = departureTime ?: departure ?: ""
            return if (d.isNotBlank() && t.isNotBlank()) "$d $t" else t.ifBlank { d }
        }

    val arrivalDateTimeDisplay: String
        get() {
            val d = arrivalDate ?: date ?: ""
            val t = arrivalTime ?: arrival ?: ""
            return if (d.isNotBlank() && t.isNotBlank()) "$d $t" else t.ifBlank { d }
        }

    val flightCodeDisplay: String
        get() = flightCode ?: flight ?: ""
}
