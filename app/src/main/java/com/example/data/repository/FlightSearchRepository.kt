package com.example.data.repository

import com.example.data.model.ConnectedRouteGroup
import com.example.data.model.FlightDirectResult
import com.example.data.model.FlightSearchProcessRequest
import com.example.data.model.ProcessResponse
import com.example.data.model.TaskStatusResponse
import com.example.data.remote.ApiClient
import com.example.data.remote.WizzApiService
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream

sealed class FlightSearchResultState {
    data class NoneModeResults(
        val results: List<FlightDirectResult>,
        val taskId: String,
        val isPartial: Boolean,
        val hasFile: Boolean,
        val isDone: Boolean
    ) : FlightSearchResultState()

    data class WithModeResults(
        val results: ConnectedRouteGroup,
        val taskId: String,
        val isPartial: Boolean,
        val hasFile: Boolean,
        val isDone: Boolean
    ) : FlightSearchResultState()

    data class Scanning(
        val taskId: String,
        val message: String = "Scanning... results will appear here soon."
    ) : FlightSearchResultState()

    data class Empty(
        val message: String = "No results found for this search. Try different dates or routes."
    ) : FlightSearchResultState()

    data class Error(
        val message: String
    ) : FlightSearchResultState()
}

class FlightSearchRepository(
    private val apiService: WizzApiService = ApiClient.apiService
) {
    private val moshi = ApiClient.moshi

    private val directListType = Types.newParameterizedType(List::class.java, FlightDirectResult::class.java)
    private val directListAdapter: JsonAdapter<List<FlightDirectResult>> = moshi.adapter(directListType)
    private val withGroupAdapter: JsonAdapter<ConnectedRouteGroup> = moshi.adapter(ConnectedRouteGroup::class.java)
    private val mapAdapter: JsonAdapter<Map<String, Any?>> = moshi.adapter(Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java))

    suspend fun startSearch(request: FlightSearchProcessRequest): Result<ProcessResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.startProcess(request)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.error != null) {
                    Result.failure(Exception(body.error))
                } else if (body.taskId.isNullOrBlank()) {
                    Result.failure(Exception("Missing task ID from server response"))
                } else {
                    Result.success(body)
                }
            } else {
                val errorStr = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                Result.failure(Exception("Failed to start search: $errorStr"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pollSearchStatus(
        taskId: String,
        mode: String
    ): Result<FlightSearchResultState> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTaskStatus(taskId)
            if (!response.isSuccessful || response.body() == null) {
                val err = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                return@withContext Result.failure(Exception("Status check failed: $err"))
            }

            val statusResp = response.body()!!
            if (!statusResp.error.isNullOrBlank()) {
                return@withContext Result.success(FlightSearchResultState.Error(statusResp.error))
            }

            val isDone = statusResp.done == true || statusResp.status == "done"
            val isPartial = statusResp.partial == true
            val hasFile = statusResp.hasFile == true

            // Extract the data node (handling nested data or message strings)
            val dataNode: Any? = statusResp.data ?: statusResp.results ?: statusResp.message

            val parsedState = parsePayload(
                dataNode = dataNode,
                taskId = taskId,
                mode = mode,
                isDone = isDone,
                isPartial = isPartial,
                hasFile = hasFile
            )

            Result.success(parsedState)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parsePayload(
        dataNode: Any?,
        taskId: String,
        mode: String,
        isDone: Boolean,
        isPartial: Boolean,
        hasFile: Boolean
    ): FlightSearchResultState {
        if (dataNode == null) {
            return if (isDone) {
                FlightSearchResultState.Empty()
            } else {
                FlightSearchResultState.Scanning(taskId)
            }
        }

        // Check if dataNode is a JSON string that needs parsing
        var targetJson: String? = null
        var innerObj: Any? = dataNode

        if (dataNode is String) {
            try {
                targetJson = dataNode
            } catch (_: Exception) {}
        } else {
            try {
                targetJson = moshi.adapter(Any::class.java).toJson(dataNode)
            } catch (_: Exception) {}
        }

        if (targetJson == null) {
            return if (isDone) FlightSearchResultState.Empty() else FlightSearchResultState.Scanning(taskId)
        }

        // Check if wrapped in results object
        try {
            val map = mapAdapter.fromJson(targetJson)
            if (map != null && (map.containsKey("results") || map.containsKey("data"))) {
                val nested = map["results"] ?: map["data"]
                if (nested != null) {
                    targetJson = moshi.adapter(Any::class.java).toJson(nested)
                }
            }
        } catch (_: Exception) {}

        if (mode == "with") {
            try {
                val withGroup = withGroupAdapter.fromJson(targetJson)
                if (withGroup != null && (withGroup.direct.isNotEmpty() || withGroup.oneStop.isNotEmpty() || withGroup.twoStops.isNotEmpty())) {
                    return FlightSearchResultState.WithModeResults(
                        results = withGroup,
                        taskId = taskId,
                        isPartial = isPartial,
                        hasFile = hasFile,
                        isDone = isDone
                    )
                }
            } catch (_: Exception) {}

            return if (isDone) FlightSearchResultState.Empty() else FlightSearchResultState.Scanning(taskId)
        } else {
            // mode == "none" (direct flights list)
            try {
                val directList = directListAdapter.fromJson(targetJson)
                if (!directList.isNullOrEmpty()) {
                    return FlightSearchResultState.NoneModeResults(
                        results = directList,
                        taskId = taskId,
                        isPartial = isPartial,
                        hasFile = hasFile,
                        isDone = isDone
                    )
                }
            } catch (_: Exception) {}

            return if (isDone) FlightSearchResultState.Empty() else FlightSearchResultState.Scanning(taskId)
        }
    }

    suspend fun downloadResultsFile(taskId: String, destinationFile: File): Result<File> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.downloadResults(taskId)
            if (response.isSuccessful && response.body() != null) {
                val body: ResponseBody = response.body()!!
                body.byteStream().use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Result.success(destinationFile)
            } else {
                Result.failure(Exception("Failed to download file: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
