package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirplaneTicket
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AirportPickerBottomSheet
import com.example.ui.components.AirportSelectorButton
import com.example.ui.components.BookingCredentialsDialog
import com.example.ui.components.BookingExtrasDialog
import com.example.ui.components.BookingPaymentDialog
import com.example.ui.components.BookingScreenshotDialog
import com.example.ui.components.DateSelectorRow
import com.example.ui.components.ResultsDialog
import com.example.ui.components.RouteRowItem
import com.example.ui.theme.WizzBlue
import com.example.ui.theme.WizzMagenta
import com.example.ui.theme.WizzNavy
import com.example.ui.viewmodel.ConnectionMode
import com.example.ui.viewmodel.FlightSearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightSearchScreen(
    viewModel: FlightSearchViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val airportRepo = remember { viewModel.getAirportRepository() }
    val allAirports = remember { airportRepo.getAllAirports() }

    var passwordVisible by remember { mutableStateOf(false) }
    var showWithOriginPicker by remember { mutableStateOf(false) }
    var showWithDestinationPicker by remember { mutableStateOf(false) }

    val withOriginAirport = remember(uiState.withOriginCode) {
        airportRepo.getAirportByCode(uiState.withOriginCode)
    }
    val withDestinationAirport = remember(uiState.withDestinationCode) {
        airportRepo.getAirportByCode(uiState.withDestinationCode)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = WizzMagenta,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AirplaneTicket,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Wizz Flights Search",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Direct & Connecting Route Scanner",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.searchResultState != null) {
                        IconButton(
                            onClick = { viewModel.openResultsModal() },
                            modifier = Modifier.testTag("open_results_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "View Results",
                                tint = WizzMagenta
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // --- 1. User Credentials Card ---
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "User Credentials",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Username (Email):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.username,
                        onValueChange = { viewModel.onUsernameChange(it) },
                        placeholder = { Text("user@example.com") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = WizzBlue)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Password:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = { viewModel.onPasswordChange(it) },
                        placeholder = { Text("••••••••") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = WizzBlue)
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { viewModel.onRememberMeChange(!uiState.rememberMe) }
                            .padding(vertical = 2.dp)
                            .testTag("remember_me_toggle")
                    ) {
                        Checkbox(
                            checked = uiState.rememberMe,
                            onCheckedChange = { viewModel.onRememberMeChange(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = WizzMagenta,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remember credentials",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // --- 2. Connection Mode Toggle Card ---
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Connection Mode:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // None Option
                        Surface(
                            onClick = { viewModel.onConnectionModeChange(ConnectionMode.NONE) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (uiState.connectionMode == ConnectionMode.NONE) WizzBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.5.dp,
                                if (uiState.connectionMode == ConnectionMode.NONE) WizzBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("connection_mode_none")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = uiState.connectionMode == ConnectionMode.NONE,
                                    onClick = { viewModel.onConnectionModeChange(ConnectionMode.NONE) },
                                    colors = RadioButtonDefaults.colors(selectedColor = WizzBlue),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "None",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Direct Routes",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // With Option
                        Surface(
                            onClick = { viewModel.onConnectionModeChange(ConnectionMode.WITH) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (uiState.connectionMode == ConnectionMode.WITH) WizzMagenta.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.5.dp,
                                if (uiState.connectionMode == ConnectionMode.WITH) WizzMagenta else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("connection_mode_with")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = uiState.connectionMode == ConnectionMode.WITH,
                                    onClick = { viewModel.onConnectionModeChange(ConnectionMode.WITH) },
                                    colors = RadioButtonDefaults.colors(selectedColor = WizzMagenta),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "With",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Connections",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. Dynamic Routes / With-Mode Form ---
            if (uiState.connectionMode == ConnectionMode.WITH) {
                // With Mode: Single Origin, Single Destination, Global Dates
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "FROM (Origin Airport)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AirportSelectorButton(
                            label = withOriginAirport.displayName,
                            country = withOriginAirport.country,
                            icon = Icons.Default.FlightTakeoff,
                            iconTint = WizzBlue,
                            onClick = { showWithOriginPicker = true },
                            modifier = Modifier.testTag("with_origin_button")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "TO (Destination Airport)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AirportSelectorButton(
                            label = withDestinationAirport.displayName,
                            country = withDestinationAirport.country,
                            icon = Icons.Default.FlightLand,
                            iconTint = WizzMagenta,
                            onClick = { showWithDestinationPicker = true },
                            modifier = Modifier.testTag("with_destination_button")
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Global Dates Selector (Radio Mode for With Connections)
                        DateSelectorRow(
                            title = "Select Date:",
                            dates = viewModel.upcomingDates,
                            selectedDates = uiState.withSelectedIsoDates,
                            isRadioMode = true,
                            useIsoValues = true,
                            onDateToggle = { viewModel.onWithDateToggle(it) }
                        )
                    }
                }
            } else {
                // None Mode: Route Rows List + Add Route Button
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    uiState.routeRows.forEachIndexed { index, rowState ->
                        RouteRowItem(
                            index = index,
                            row = rowState,
                            airportRepo = airportRepo,
                            upcomingDates = viewModel.upcomingDates,
                            canRemove = uiState.routeRows.size > 1,
                            onRemove = { viewModel.removeRouteRow(rowState.id) },
                            onFromAnywhereToggle = { viewModel.onRowFromAnywhereToggle(rowState.id, it) },
                            onOriginChange = { viewModel.onRowOriginChange(rowState.id, it) },
                            onDestinationsChange = { viewModel.onRowDestinationsChange(rowState.id, it) },
                            onAnywhereDestinationChange = { viewModel.onRowAnywhereDestinationChange(rowState.id, it) },
                            onDateToggle = { viewModel.onRowDateToggle(rowState.id, it) },
                            onSelectAllDates = { viewModel.onRowSelectAllDates(rowState.id, it) }
                        )
                    }

                    // Add Route Button
                    OutlinedButton(
                        onClick = { viewModel.addRouteRow() },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, WizzBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WizzBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("add_route_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Add Route",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // --- 4. Submit / Start Button ---
            Button(
                onClick = { viewModel.startSearch() },
                enabled = !uiState.isSearching,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WizzMagenta,
                    disabledContainerColor = WizzMagenta.copy(alpha = 0.5f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_search_button")
            ) {
                if (uiState.isSearching) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Searching Flights...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = Color.White
                    )
                }
            }

            if (uiState.searchResultState != null && !uiState.showResultsModal) {
                OutlinedButton(
                    onClick = { viewModel.openResultsModal() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("view_results_button")
                ) {
                    Text("View Results", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // --- Modal Sheets & Dialogs ---

    // 1. With-Mode Pickers
    if (showWithOriginPicker) {
        AirportPickerBottomSheet(
            title = "Select Origin Airport",
            airports = allAirports,
            isMultiSelect = false,
            selectedCodes = setOf(uiState.withOriginCode),
            onSingleSelect = { airport ->
                viewModel.onWithOriginChange(airport.code)
                showWithOriginPicker = false
            },
            onDismiss = { showWithOriginPicker = false }
        )
    }

    if (showWithDestinationPicker) {
        AirportPickerBottomSheet(
            title = "Select Destination Airport",
            airports = allAirports,
            isMultiSelect = false,
            selectedCodes = setOf(uiState.withDestinationCode),
            onSingleSelect = { airport ->
                viewModel.onWithDestinationChange(airport.code)
                showWithDestinationPicker = false
            },
            onDismiss = { showWithDestinationPicker = false }
        )
    }

    // 2. Results Modal Sheet
    if (uiState.showResultsModal) {
        ResultsDialog(
            searchResultState = uiState.searchResultState,
            isSearching = uiState.isSearching,
            isBookingInProgress = uiState.isBookingInProgress,
            onDownloadResults = { viewModel.downloadResultsFile(context) },
            onBuyFlight = { flight -> viewModel.initiateBooking(flight) },
            onDismiss = { viewModel.dismissResultsModal() }
        )
    }

    // 3. Booking Extras Dialog
    if (uiState.extrasDialogData != null) {
        BookingExtrasDialog(
            extras = uiState.extrasDialogData!!,
            onConfirm = { selected -> viewModel.submitExtras(selected) },
            onCancel = { viewModel.cancelExtras() }
        )
    }

    // 4. Booking Payment Dialog
    if (uiState.paymentDialogData != null) {
        BookingPaymentDialog(
            summary = uiState.paymentDialogData!!,
            onPayNow = { details -> viewModel.submitPayment(details) },
            onCancel = { viewModel.cancelPayment() }
        )
    }

    // 5. Booking Credentials Dialog
    if (uiState.showCredentialsDialog) {
        BookingCredentialsDialog(
            initialUsername = uiState.username,
            initialPassword = uiState.password,
            initialRemember = uiState.rememberMe,
            onLogin = { u, p, rem -> viewModel.submitCredentials(u, p, rem) },
            onDismiss = { /* do nothing or keep dialog */ }
        )
    }

    // 6. Booking Screenshot Dialog
    if (uiState.showScreenshotModal && uiState.screenshotBase64 != null) {
        BookingScreenshotDialog(
            base64Data = uiState.screenshotBase64!!,
            onDismiss = { viewModel.dismissScreenshotModal() }
        )
    }

    // 7. General User Alert Dialog
    if (uiState.userAlert != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUserAlert() },
            title = {
                Text(
                    text = "Notification",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = uiState.userAlert!!,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissUserAlert() },
                    colors = ButtonDefaults.buttonColors(containerColor = WizzMagenta)
                ) {
                    Text("OK", color = Color.White)
                }
            }
        )
    }
}
