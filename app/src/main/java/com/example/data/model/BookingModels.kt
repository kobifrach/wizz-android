package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BuyFlightRequest(
    val origin: String,
    val destination: String,
    val date: String,
    @Json(name = "flight_code") val flightCode: String
)

@JsonClass(generateAdapter = true)
data class BuyFlightResponse(
    @Json(name = "task_id") val taskId: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BookingStatusResponse(
    val status: String? = null, // "waiting_for_extras", "waiting_for_payment", "waiting_for_credentials", "completed", "error"
    val data: Any? = null,
    val screenshot: String? = null, // Base64 png data
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class ExtraOption(
    val title: String = "",
    val price: String = ""
)

@JsonClass(generateAdapter = true)
data class PaymentSummary(
    val route: String = "",
    val date: String = "",
    val items: List<PaymentItem> = emptyList(),
    val total: String = ""
)

@JsonClass(generateAdapter = true)
data class PaymentItem(
    val description: String = "",
    val price: String = ""
)

@JsonClass(generateAdapter = true)
data class PaymentDetails(
    val name: String,
    val number: String,
    val expiry: String, // MM/YY
    val cvv: String
)

@JsonClass(generateAdapter = true)
data class AuthCredentials(
    val username: String,
    val password: String
)
