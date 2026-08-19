package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Airport
import com.example.data.model.AuthCredentials
import com.example.data.model.BuyFlightRequest
import com.example.data.model.ExtraOption
import com.example.data.model.FlightDirectResult
import com.example.data.model.FlightSearchProcessRequest
import com.example.data.model.PaymentDetails
import com.example.data.model.PaymentSummary
import com.example.data.model.RouteNoneItem
import com.example.data.model.RouteWithItem
import com.example.data.repository.AirportRepository
import com.example.data.repository.BookingRepository
import com.example.data.repository.BookingStatusState
import com.example.data.repository.FlightSearchRepository
import com.example.data.repository.FlightSearchResultState
import com.example.data.repository.UserPreferencesRepository
import com.example.util.DateOption
import com.example.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class ConnectionMode {
    NONE, // Direct flights across route rows
    WITH  // Flights with connections
}

data class RouteRowUiState(
    val id: String = UUID.randomUUID().toString(),
    val fromAnywhere: Boolean = false,
    val originCode: String = "TLV",
    val destinationCodes: Set<String> = emptySet(),
    val anywhereDestinationCode: String = "BUD",
    val selectedDmyDates: Set<String> = emptySet()
)

data class FlightSearchUiState(
    val username: String = "",
    val password: String = "",
    val rememberMe: Boolean = true,
    val connectionMode: ConnectionMode = ConnectionMode.NONE,
    // With mode fields
    val withOriginCode: String = "TLV",
    val withDestinationCode: String = "BUD",
    val withSelectedIsoDates: Set<String> = emptySet(),
    // None mode route rows
    val routeRows: List<RouteRowUiState> = listOf(RouteRowUiState()),
    // Search Execution & Results
    val isSearching: Boolean = false,
    val searchTaskId: String? = null,
    val searchResultState: FlightSearchResultState? = null,
    val showResultsModal: Boolean = false,
    // Booking flow states
    val isBookingInProgress: Boolean = false,
    val bookingTaskId: String? = null,
    val currentBookingFlight: FlightDirectResult? = null,
    val extrasDialogData: List<ExtraOption>? = null,
    val paymentDialogData: PaymentSummary? = null,
    val showCredentialsDialog: Boolean = false,
    val screenshotBase64: String? = null,
    val showScreenshotModal: Boolean = false,
    val bookingMessage: String? = null,
    val isBookingSuccess: Boolean = false,
    val isBookingError: Boolean = false,
    // General notifications
    val userAlert: String? = null,
    val downloadedFilePath: String? = null
)

class FlightSearchViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val userPrefsRepo = UserPreferencesRepository(application)
    private val airportRepo = AirportRepository()
    private val searchRepo = FlightSearchRepository()
    private val bookingRepo = BookingRepository()

    private val _uiState = MutableStateFlow(FlightSearchUiState())
    val uiState: StateFlow<FlightSearchUiState> = _uiState.asStateFlow()

    val upcomingDates: List<DateOption> = DateUtils.getUpcomingDates(4)

    private var searchPollingJob: Job? = null
    private var bookingPollingJob: Job? = null

    init {
        // Load remembered credentials
        val savedUser = userPrefsRepo.getSavedUsername()
        val savedPass = userPrefsRepo.getSavedPassword()
        val isRemembered = userPrefsRepo.isRemembered()

        // Default initial selected date (today) for row 0 and with mode
        val firstDateDmy = upcomingDates.firstOrNull()?.dmy
        val firstDateIso = upcomingDates.firstOrNull()?.iso
        val initialRowDates = if (firstDateDmy != null) setOf(firstDateDmy) else emptySet()
        val initialWithDates = if (firstDateIso != null) setOf(firstDateIso) else emptySet()

        _uiState.update {
            it.copy(
                username = savedUser,
                password = savedPass,
                rememberMe = isRemembered,
                withSelectedIsoDates = initialWithDates,
                routeRows = listOf(RouteRowUiState(selectedDmyDates = initialRowDates))
            )
        }

        viewModelScope.launch {
            airportRepo.refreshAirportsFromServer()
        }
    }

    // --- User credentials & Connection Mode ---

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun onRememberMeChange(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
        val current = _uiState.value
        userPrefsRepo.saveCredentials(current.username, current.password, value)
    }

    fun onConnectionModeChange(mode: ConnectionMode) {
        _uiState.update { it.copy(connectionMode = mode) }
    }

    // --- With mode inputs ---

    fun onWithOriginChange(code: String) {
        _uiState.update { it.copy(withOriginCode = code) }
    }

    fun onWithDestinationChange(code: String) {
        _uiState.update { it.copy(withDestinationCode = code) }
    }

    fun onWithDateToggle(isoDate: String) {
        _uiState.update { current ->
            // In with-mode, radio behavior (single date) as in HTML
            current.copy(withSelectedIsoDates = setOf(isoDate))
        }
    }

    // --- None mode route rows management ---

    fun addRouteRow() {
        _uiState.update { current ->
            val lastDates = current.routeRows.lastOrNull()?.selectedDmyDates ?: emptySet()
            val newRow = RouteRowUiState(
                originCode = "TLV",
                selectedDmyDates = lastDates
            )
            current.copy(routeRows = current.routeRows + newRow)
        }
    }

    fun removeRouteRow(id: String) {
        _uiState.update { current ->
            if (current.routeRows.size <= 1) current
            else current.copy(routeRows = current.routeRows.filter { it.id != id })
        }
    }

    fun onRowFromAnywhereToggle(id: String, checked: Boolean) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) row.copy(fromAnywhere = checked) else row
            }
            current.copy(routeRows = updated)
        }
    }

    fun onRowOriginChange(id: String, originCode: String) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) {
                    // Reset destination selections if they don't match origin
                    val validDestinations = airportRepo.getDestinationsForOrigin(originCode).map { it.code }.toSet()
                    val filtered = row.destinationCodes.filter { it in validDestinations }.toSet()
                    row.copy(originCode = originCode, destinationCodes = filtered)
                } else row
            }
            current.copy(routeRows = updated)
        }
    }

    fun onRowDestinationsChange(id: String, destinationCodes: Set<String>) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) row.copy(destinationCodes = destinationCodes) else row
            }
            current.copy(routeRows = updated)
        }
    }

    fun onRowAnywhereDestinationChange(id: String, destinationCode: String) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) row.copy(anywhereDestinationCode = destinationCode) else row
            }
            current.copy(routeRows = updated)
        }
    }

    fun onRowDateToggle(id: String, dmyDate: String) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) {
                    val newDates = if (row.selectedDmyDates.contains(dmyDate)) {
                        row.selectedDmyDates - dmyDate
                    } else {
                        row.selectedDmyDates + dmyDate
                    }
                    row.copy(selectedDmyDates = newDates)
                } else row
            }
            current.copy(routeRows = updated)
        }
    }

    fun onRowSelectAllDates(id: String, selectAll: Boolean) {
        _uiState.update { current ->
            val updated = current.routeRows.map { row ->
                if (row.id == id) {
                    val newDates = if (selectAll) upcomingDates.map { it.dmy }.toSet() else emptySet()
                    row.copy(selectedDmyDates = newDates)
                } else row
            }
            current.copy(routeRows = updated)
        }
    }

    // --- Search Submission & Polling ---

    fun startSearch() {
        val state = _uiState.value

        // Validate credentials
        if (state.username.isBlank() || state.password.isBlank()) {
            showAlert("All fields are required. Please fill in your username and password.")
            return
        }

        // Save credentials if rememberMe is enabled
        userPrefsRepo.saveCredentials(state.username, state.password, state.rememberMe)

        val request: FlightSearchProcessRequest
        val mode = if (state.connectionMode == ConnectionMode.WITH) "with" else "none"

        if (state.connectionMode == ConnectionMode.WITH) {
            val from = state.withOriginCode.trim().uppercase()
            val to = state.withDestinationCode.trim().uppercase()
            val dates = state.withSelectedIsoDates.toList()

            if (from.isBlank() || to.isBlank() || dates.isEmpty()) {
                showAlert("Please choose origin, destination, and at least one date.")
                return
            }

            val description = "flights with connections from:$from to:$to at: ${dates.joinToString(",")}"
            val routes = listOf(RouteWithItem(origin = from, dest = to))

            request = FlightSearchProcessRequest(
                username = state.username,
                password = state.password,
                routes = routes,
                dates = dates,
                mode = mode,
                description = description
            )
        } else {
            // mode == "none"
            if (state.routeRows.isEmpty()) {
                showAlert("Please add at least one route.")
                return
            }

            val perRoute = mutableListOf<RouteNoneItem>()
            var missingDateFound = false

            state.routeRows.forEach { row ->
                if (row.selectedDmyDates.isEmpty()) {
                    missingDateFound = true
                }
                val isoDates = row.selectedDmyDates.map { DateUtils.dmyToIso(it) }

                if (row.fromAnywhere) {
                    val to = row.anywhereDestinationCode.trim().uppercase()
                    // Expand all origins that fly to this destination
                    val allAirports = airportRepo.getAllAirports()
                    allAirports.forEach { originAirport ->
                        if (originAirport.code != to) {
                            perRoute.add(
                                RouteNoneItem(
                                    origin = originAirport.code,
                                    dest = to,
                                    dates = isoDates
                                )
                            )
                        }
                    }
                } else {
                    val from = row.originCode.trim().uppercase()
                    if (row.destinationCodes.isEmpty()) {
                        // Default to first valid destination if none selected
                        val destinations = airportRepo.getDestinationsForOrigin(from)
                        val defaultDest = destinations.firstOrNull()?.code ?: "BUD"
                        perRoute.add(RouteNoneItem(origin = from, dest = defaultDest, dates = isoDates))
                    } else {
                        row.destinationCodes.forEach { destCode ->
                            perRoute.add(
                                RouteNoneItem(
                                    origin = from,
                                    dest = destCode.trim().uppercase(),
                                    dates = isoDates
                                )
                            )
                        }
                    }
                }
            }

            if (missingDateFound) {
                showAlert("Each route row must have at least one date selected.")
                return
            }

            if (perRoute.isEmpty()) {
                showAlert("Please select at least one origin and destination.")
                return
            }

            // Description logic matching HTML
            val uniqueOrigins = perRoute.map { it.origin.trim().uppercase() }.distinct()
            var fileOrigins = uniqueOrigins.take(5).joinToString(" ")
            if (uniqueOrigins.size > 5) fileOrigins += " etc"
            if (uniqueOrigins.size == 1) {
                val uniqueDests = perRoute.map { it.dest.trim().uppercase() }.distinct()
                fileOrigins += " to " + uniqueDests.take(5).joinToString(" ") + (if (uniqueDests.size > 5) " etc" else "")
            }

            request = FlightSearchProcessRequest(
                username = state.username,
                password = state.password,
                routes = perRoute,
                dates = null,
                mode = mode,
                description = fileOrigins
            )
        }

        // Cancel any existing polling
        searchPollingJob?.cancel()

        _uiState.update {
            it.copy(
                isSearching = true,
                searchTaskId = null,
                searchResultState = FlightSearchResultState.Scanning("", "Initiating flight scan..."),
                showResultsModal = true
            )
        }

        viewModelScope.launch {
            val result = searchRepo.startSearch(request)
            result.onSuccess { response ->
                val taskId = response.taskId ?: ""
                _uiState.update { it.copy(searchTaskId = taskId) }
                startSearchPollingLoop(taskId, mode)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResultState = FlightSearchResultState.Error("Error sending request: ${err.message}")
                    )
                }
                showAlert("Error sending request: ${err.message}")
            }
        }
    }

    private fun startSearchPollingLoop(taskId: String, mode: String) {
        searchPollingJob?.cancel()
        searchPollingJob = viewModelScope.launch {
            var isFirst = true
            while (isActive) {
                if (!isFirst) {
                    delay(20000) // Poll every 20 seconds
                }
                isFirst = false

                val pollResult = searchRepo.pollSearchStatus(taskId, mode)
                pollResult.onSuccess { statusState ->
                    _uiState.update { it.copy(searchResultState = statusState) }

                    when (statusState) {
                        is FlightSearchResultState.NoneModeResults -> {
                            if (statusState.isDone && !statusState.isPartial) {
                                _uiState.update { it.copy(isSearching = false) }
                                return@launch
                            }
                        }
                        is FlightSearchResultState.WithModeResults -> {
                            if (statusState.isDone && !statusState.isPartial) {
                                _uiState.update { it.copy(isSearching = false) }
                                return@launch
                            }
                        }
                        is FlightSearchResultState.Empty -> {
                            _uiState.update { it.copy(isSearching = false) }
                            return@launch
                        }
                        is FlightSearchResultState.Error -> {
                            _uiState.update { it.copy(isSearching = false) }
                            return@launch
                        }
                        is FlightSearchResultState.Scanning -> {
                            // Continue polling
                        }
                    }
                }.onFailure {
                    // Non-fatal poll failure, retry next cycle
                }
            }
        }
    }

    fun dismissResultsModal() {
        _uiState.update { it.copy(showResultsModal = false) }
    }

    fun openResultsModal() {
        _uiState.update { it.copy(showResultsModal = true) }
    }

    fun downloadResultsFile(context: Context) {
        val taskId = _uiState.value.searchTaskId ?: return
        viewModelScope.launch {
            val cacheDir = context.getExternalFilesDir(null) ?: context.cacheDir
            val targetFile = File(cacheDir, "wizz_search_results_$taskId.csv")
            val result = searchRepo.downloadResultsFile(taskId, targetFile)
            result.onSuccess { file ->
                _uiState.update { it.copy(downloadedFilePath = file.absolutePath) }
                showAlert("Results downloaded successfully to:\n${file.name}")
            }.onFailure { err ->
                showAlert("Failed to download results: ${err.message}")
            }
        }
    }

    // --- Booking Flow ---

    fun initiateBooking(row: FlightDirectResult) {
        if (_uiState.value.isBookingInProgress) {
            showAlert("A booking request is already in progress. Please wait for it to finish.")
            return
        }

        val origin = row.fromCode ?: ""
        val dest = row.toCode ?: ""
        val date = row.date ?: ""
        val flightCode = row.flightCode ?: ""

        if (origin.isBlank() || dest.isBlank() || date.isBlank()) {
            showAlert("Invalid flight details for booking.")
            return
        }

        _uiState.update {
            it.copy(
                isBookingInProgress = true,
                currentBookingFlight = row,
                bookingTaskId = null,
                extrasDialogData = null,
                paymentDialogData = null,
                showCredentialsDialog = false,
                screenshotBase64 = null,
                showScreenshotModal = false,
                isBookingSuccess = false,
                isBookingError = false,
                bookingMessage = "Initiating booking for $origin → $dest ($flightCode)..."
            )
        }

        viewModelScope.launch {
            val req = BuyFlightRequest(
                origin = origin,
                destination = dest,
                date = date,
                flightCode = flightCode
            )
            val result = bookingRepo.buyFlight(req)
            result.onSuccess { res ->
                val taskId = res.taskId ?: ""
                _uiState.update { it.copy(bookingTaskId = taskId) }
                startBookingPollingLoop(taskId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBookingInProgress = false,
                        isBookingError = true,
                        bookingMessage = "Booking failed: ${err.message}"
                    )
                }
                showAlert("Error initiating booking: ${err.message}")
            }
        }
    }

    private fun startBookingPollingLoop(taskId: String) {
        bookingPollingJob?.cancel()
        bookingPollingJob = viewModelScope.launch {
            while (isActive) {
                delay(20000) // Poll every 20s as in HTML

                val pollRes = bookingRepo.checkBookingStatus(taskId)
                pollRes.onSuccess { state ->
                    when (state) {
                        is BookingStatusState.WaitingForExtras -> {
                            _uiState.update {
                                it.copy(
                                    extrasDialogData = state.extras,
                                    bookingMessage = "Please select flight extras..."
                                )
                            }
                            return@launch // Pause loop until user confirms extras
                        }
                        is BookingStatusState.WaitingForPayment -> {
                            _uiState.update {
                                it.copy(
                                    paymentDialogData = state.summary,
                                    bookingMessage = "Payment details required..."
                                )
                            }
                            return@launch // Pause loop until user submits payment
                        }
                        is BookingStatusState.WaitingForCredentials -> {
                            _uiState.update {
                                it.copy(
                                    showCredentialsDialog = true,
                                    bookingMessage = "Authentication required..."
                                )
                            }
                            return@launch // Pause loop until user enters credentials
                        }
                        is BookingStatusState.Completed -> {
                            _uiState.update {
                                it.copy(
                                    isBookingInProgress = false,
                                    isBookingSuccess = true,
                                    screenshotBase64 = state.screenshotBase64,
                                    showScreenshotModal = state.screenshotBase64 != null,
                                    bookingMessage = "Booking completed successfully!"
                                )
                            }
                            showAlert("Booking completed successfully!")
                            return@launch
                        }
                        is BookingStatusState.Error -> {
                            _uiState.update {
                                it.copy(
                                    isBookingInProgress = false,
                                    isBookingError = true,
                                    screenshotBase64 = state.screenshotBase64,
                                    showScreenshotModal = state.screenshotBase64 != null,
                                    bookingMessage = "Booking failed: ${state.message}"
                                )
                            }
                            showAlert("Booking failed: ${state.message}")
                            return@launch
                        }
                        is BookingStatusState.InProgress -> {
                            _uiState.update { it.copy(bookingMessage = state.message) }
                        }
                    }
                }.onFailure {
                    // Continue retry next cycle
                }
            }
        }
    }

    fun submitExtras(selectedExtras: List<ExtraOption>) {
        val taskId = _uiState.value.bookingTaskId ?: return
        _uiState.update { it.copy(extrasDialogData = null, bookingMessage = "Submitting extras selection...") }
        viewModelScope.launch {
            bookingRepo.submitExtrasResponse(taskId, selectedExtras)
            startBookingPollingLoop(taskId)
        }
    }

    fun cancelExtras() {
        val taskId = _uiState.value.bookingTaskId ?: return
        _uiState.update { it.copy(extrasDialogData = null, bookingMessage = "Continuing without extras...") }
        viewModelScope.launch {
            bookingRepo.submitExtrasResponse(taskId, emptyList())
            startBookingPollingLoop(taskId)
        }
    }

    fun submitPayment(paymentDetails: PaymentDetails) {
        val taskId = _uiState.value.bookingTaskId ?: return
        _uiState.update { it.copy(paymentDialogData = null, bookingMessage = "Submitting payment...") }
        viewModelScope.launch {
            bookingRepo.submitPaymentResponse(taskId, paymentDetails)
            startBookingPollingLoop(taskId)
        }
    }

    fun cancelPayment() {
        val taskId = _uiState.value.bookingTaskId ?: return
        _uiState.update { it.copy(paymentDialogData = null, bookingMessage = "Payment cancelled.") }
        viewModelScope.launch {
            bookingRepo.submitPaymentResponse(taskId, null)
            startBookingPollingLoop(taskId)
        }
    }

    fun submitCredentials(username: String, pass: String, remember: Boolean) {
        val taskId = _uiState.value.bookingTaskId ?: return
        if (remember) {
            userPrefsRepo.saveCredentials(username, pass, true)
        }
        _uiState.update {
            it.copy(
                showCredentialsDialog = false,
                username = username,
                password = pass,
                rememberMe = remember,
                bookingMessage = "Authenticating with server..."
            )
        }
        viewModelScope.launch {
            bookingRepo.submitCredentialsResponse(taskId, AuthCredentials(username, pass))
            startBookingPollingLoop(taskId)
        }
    }

    fun dismissScreenshotModal() {
        _uiState.update { it.copy(showScreenshotModal = false) }
    }

    fun dismissUserAlert() {
        _uiState.update { it.copy(userAlert = null) }
    }

    private fun showAlert(msg: String) {
        _uiState.update { it.copy(userAlert = msg) }
    }

    fun getAirportRepository(): AirportRepository = airportRepo
}
