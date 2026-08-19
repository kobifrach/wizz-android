package com.example.data.remote

import com.example.data.model.BookingStatusResponse
import com.example.data.model.BuyFlightRequest
import com.example.data.model.BuyFlightResponse
import com.example.data.model.FlightSearchProcessRequest
import com.example.data.model.OriginWithDestinations
import com.example.data.model.ProcessResponse
import com.example.data.model.TaskStatusResponse
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface WizzApiService {

    @POST("process")
    suspend fun startProcess(
        @Body request: FlightSearchProcessRequest
    ): Response<ProcessResponse>

    @GET("status/{taskId}")
    suspend fun getTaskStatus(
        @Path("taskId") taskId: String
    ): Response<TaskStatusResponse>

    @GET("download/{taskId}")
    suspend fun downloadResults(
        @Path("taskId") taskId: String
    ): Response<ResponseBody>

    @POST("buy_flight")
    suspend fun buyFlight(
        @Body request: BuyFlightRequest
    ): Response<BuyFlightResponse>

    @GET("check_booking_status/{taskId}")
    suspend fun checkBookingStatus(
        @Path("taskId") taskId: String
    ): Response<BookingStatusResponse>

    @POST("submit_booking_response/{taskId}")
    suspend fun submitBookingResponse(
        @Path("taskId") taskId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("updated_pairs.json")
    suspend fun getUpdatedPairs(): Response<List<OriginWithDestinations>>

    @GET("airports_origins.json")
    suspend fun getAirportsOrigins(): Response<List<OriginWithDestinations>>
}
