package com.example.data.repository

import com.example.data.model.AuthCredentials
import com.example.data.model.BookingStatusResponse
import com.example.data.model.BuyFlightRequest
import com.example.data.model.BuyFlightResponse
import com.example.data.model.ExtraOption
import com.example.data.model.PaymentDetails
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentSummary
import com.example.data.remote.ApiClient
import com.example.data.remote.WizzApiService
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

sealed class BookingStatusState {
    data class InProgress(val taskId: String, val message: String = "Processing booking...") : BookingStatusState()
    data class WaitingForExtras(val taskId: String, val extras: List<ExtraOption>) : BookingStatusState()
    data class WaitingForPayment(val taskId: String, val summary: PaymentSummary) : BookingStatusState()
    data class WaitingForCredentials(val taskId: String) : BookingStatusState()
    data class Completed(val taskId: String, val screenshotBase64: String?) : BookingStatusState()
    data class Error(val taskId: String, val message: String, val screenshotBase64: String?) : BookingStatusState()
}

class BookingRepository(
    private val apiService: WizzApiService = ApiClient.apiService
) {
    private val moshi = ApiClient.moshi

    private val extrasListType = Types.newParameterizedType(List::class.java, ExtraOption::class.java)
    private val extrasListAdapter: JsonAdapter<List<ExtraOption>> = moshi.adapter(extrasListType)
    private val paymentSummaryAdapter: JsonAdapter<PaymentSummary> = moshi.adapter(PaymentSummary::class.java)
    private val paymentDetailsAdapter: JsonAdapter<PaymentDetails> = moshi.adapter(PaymentDetails::class.java)
    private val credentialsAdapter: JsonAdapter<AuthCredentials> = moshi.adapter(AuthCredentials::class.java)

    suspend fun buyFlight(request: BuyFlightRequest): Result<BuyFlightResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.buyFlight(request)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.error != null) {
                    Result.failure(Exception(body.error))
                } else if (body.taskId.isNullOrBlank()) {
                    Result.failure(Exception("Failed to start booking: Missing task ID"))
                } else {
                    Result.success(body)
                }
            } else {
                val err = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                Result.failure(Exception("Failed to initiate booking: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkBookingStatus(taskId: String): Result<BookingStatusState> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.checkBookingStatus(taskId)
            if (!response.isSuccessful || response.body() == null) {
                val err = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                return@withContext Result.failure(Exception("Status check failed: $err"))
            }

            val body = response.body()!!
            val state = parseBookingStatus(taskId, body)
            Result.success(state)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseBookingStatus(taskId: String, body: BookingStatusResponse): BookingStatusState {
        return when (body.status) {
            "waiting_for_extras" -> {
                val extrasList = parseExtras(body.data)
                BookingStatusState.WaitingForExtras(taskId, extrasList)
            }
            "waiting_for_payment" -> {
                val summary = parsePaymentSummary(body.data)
                BookingStatusState.WaitingForPayment(taskId, summary)
            }
            "waiting_for_credentials" -> {
                BookingStatusState.WaitingForCredentials(taskId)
            }
            "completed" -> {
                BookingStatusState.Completed(taskId, body.screenshot)
            }
            "error" -> {
                BookingStatusState.Error(taskId, body.error ?: "Booking failed", body.screenshot)
            }
            else -> {
                BookingStatusState.InProgress(taskId)
            }
        }
    }

    private fun parseExtras(data: Any?): List<ExtraOption> {
        if (data == null) return emptyList()
        try {
            val json = moshi.adapter(Any::class.java).toJson(data)
            val parsed = extrasListAdapter.fromJson(json)
            if (parsed != null) return parsed
        } catch (_: Exception) {}

        // Fallback manual map parsing if needed
        if (data is List<*>) {
            return data.mapNotNull { item ->
                if (item is Map<*, *>) {
                    val title = item["title"]?.toString() ?: ""
                    val price = item["price"]?.toString() ?: ""
                    ExtraOption(title = title, price = price)
                } else null
            }
        }
        return emptyList()
    }

    private fun parsePaymentSummary(data: Any?): PaymentSummary {
        if (data == null) return PaymentSummary()
        try {
            val json = moshi.adapter(Any::class.java).toJson(data)
            val parsed = paymentSummaryAdapter.fromJson(json)
            if (parsed != null) return parsed
        } catch (_: Exception) {}

        if (data is Map<*, *>) {
            val route = data["route"]?.toString() ?: ""
            val date = data["date"]?.toString() ?: ""
            val total = data["total"]?.toString() ?: ""
            val itemsRaw = data["items"] as? List<*>
            val items = itemsRaw?.mapNotNull { item ->
                if (item is Map<*, *>) {
                    PaymentItem(
                        description = item["description"]?.toString() ?: "",
                        price = item["price"]?.toString() ?: ""
                    )
                } else null
            } ?: emptyList()

            return PaymentSummary(route = route, date = date, items = items, total = total)
        }
        return PaymentSummary()
    }

    suspend fun submitExtrasResponse(taskId: String, selectedExtras: List<ExtraOption>): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = extrasListAdapter.toJson(selectedExtras)
            val body = json.toRequestBody("application/json".toMediaTypeOrNull())
            val response = apiService.submitBookingResponse(taskId, body)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("HTTP ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitPaymentResponse(taskId: String, paymentDetails: PaymentDetails?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = if (paymentDetails != null) paymentDetailsAdapter.toJson(paymentDetails) else "null"
            val body = json.toRequestBody("application/json".toMediaTypeOrNull())
            val response = apiService.submitBookingResponse(taskId, body)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("HTTP ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitCredentialsResponse(taskId: String, creds: AuthCredentials): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = credentialsAdapter.toJson(creds)
            val body = json.toRequestBody("application/json".toMediaTypeOrNull())
            val response = apiService.submitBookingResponse(taskId, body)
            if (response.isSuccessful) Result.success(Unit) else Result.failure(Exception("HTTP ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
