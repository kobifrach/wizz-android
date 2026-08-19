package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Airport
import com.example.data.repository.AirportRepository
import com.example.ui.theme.WizzBlue
import com.example.ui.theme.WizzMagenta
import com.example.ui.theme.WizzRed
import com.example.ui.viewmodel.RouteRowUiState
import com.example.util.DateOption

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RouteRowItem(
    index: Int,
    row: RouteRowUiState,
    airportRepo: AirportRepository,
    upcomingDates: List<DateOption>,
    canRemove: Boolean,
    onRemove: () -> Unit,
    onFromAnywhereToggle: (Boolean) -> Unit,
    onOriginChange: (String) -> Unit,
    onDestinationsChange: (Set<String>) -> Unit,
    onAnywhereDestinationChange: (String) -> Unit,
    onDateToggle: (String) -> Unit,
    onSelectAllDates: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showOriginPicker by remember { mutableStateOf(false) }
    var showDestinationPicker by remember { mutableStateOf(false) }
    var showAnywherePicker by remember { mutableStateOf(false) }

    val originAirport = remember(row.originCode) {
        airportRepo.getAirportByCode(row.originCode)
    }

    val anywhereAirport = remember(row.anywhereDestinationCode) {
        airportRepo.getAirportByCode(row.anywhereDestinationCode)
    }

    val allAirports = remember { airportRepo.getAllAirports() }
    val destinationAirports = remember(row.originCode) {
        airportRepo.getDestinationsForOrigin(row.originCode)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("route_row_$index"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header Row: Route Number, From Anywhere checkbox, and Delete Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = WizzMagenta.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Route ${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = WizzMagenta
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // From Anywhere checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onFromAnywhereToggle(!row.fromAnywhere) }
                            .padding(4.dp)
                            .testTag("from_anywhere_toggle_$index")
                    ) {
                        Checkbox(
                            checked = row.fromAnywhere,
                            onCheckedChange = { onFromAnywhereToggle(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = WizzBlue,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "From Anywhere",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (canRemove) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(WizzRed)
                            .clickable { onRemove() }
                            .testTag("remove_route_button_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Remove Route",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (row.fromAnywhere) {
                // Only TO Selector (Anywhere destination)
                Text(
                    text = "TO (Destination)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                AirportSelectorButton(
                    label = anywhereAirport.displayName,
                    country = anywhereAirport.country,
                    icon = Icons.Default.FlightLand,
                    iconTint = WizzMagenta,
                    onClick = { showAnywherePicker = true },
                    modifier = Modifier.testTag("anywhere_dest_button_$index")
                )
            } else {
                // FROM and TO selectors
                Text(
                    text = "FROM (Origin)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                AirportSelectorButton(
                    label = originAirport.displayName,
                    country = originAirport.country,
                    icon = Icons.Default.FlightTakeoff,
                    iconTint = WizzBlue,
                    onClick = { showOriginPicker = true },
                    modifier = Modifier.testTag("origin_button_$index")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "TO (Destinations - Multi-Select)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                val destLabel = if (row.destinationCodes.isEmpty()) {
                    "Select destinations (Default: All)"
                } else {
                    "${row.destinationCodes.size} destination(s) selected"
                }

                AirportSelectorButton(
                    label = destLabel,
                    country = if (row.destinationCodes.isNotEmpty()) row.destinationCodes.joinToString(", ") else "Tap to choose",
                    icon = Icons.Default.FlightLand,
                    iconTint = WizzMagenta,
                    badgeCount = if (row.destinationCodes.isNotEmpty()) row.destinationCodes.size else null,
                    onClick = { showDestinationPicker = true },
                    modifier = Modifier.testTag("destination_button_$index")
                )

                // Chips preview of selected destinations
                if (row.destinationCodes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.destinationCodes.take(8).forEach { code ->
                            Surface(
                                color = WizzMagenta.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, WizzMagenta.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = WizzMagenta
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $code",
                                        tint = WizzMagenta,
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clickable {
                                                onDestinationsChange(row.destinationCodes - code)
                                            }
                                    )
                                }
                            }
                        }
                        if (row.destinationCodes.size > 8) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "+${row.destinationCodes.size - 8} more",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(10.dp))

            // Per-Row Date Selector
            DateSelectorRow(
                title = "Select Dates for Route ${index + 1}:",
                dates = upcomingDates,
                selectedDates = row.selectedDmyDates,
                isRadioMode = false,
                useIsoValues = false,
                onDateToggle = onDateToggle,
                onSelectAllToggle = onSelectAllDates
            )
        }
    }

    // Pickers Bottom Sheets
    if (showOriginPicker) {
        AirportPickerBottomSheet(
            title = "Select Origin Airport",
            airports = allAirports,
            isMultiSelect = false,
            selectedCodes = setOf(row.originCode),
            onSingleSelect = { airport ->
                onOriginChange(airport.code)
                showOriginPicker = false
            },
            onDismiss = { showOriginPicker = false }
        )
    }

    if (showDestinationPicker) {
        AirportPickerBottomSheet(
            title = "Select Destinations (From ${row.originCode})",
            airports = destinationAirports,
            isMultiSelect = true,
            selectedCodes = row.destinationCodes,
            onMultiSelectConfirm = { selected ->
                onDestinationsChange(selected)
                showDestinationPicker = false
            },
            onDismiss = { showDestinationPicker = false }
        )
    }

    if (showAnywherePicker) {
        AirportPickerBottomSheet(
            title = "Select Destination Airport",
            airports = allAirports,
            isMultiSelect = false,
            selectedCodes = setOf(row.anywhereDestinationCode),
            onSingleSelect = { airport ->
                onAnywhereDestinationChange(airport.code)
                showAnywherePicker = false
            },
            onDismiss = { showAnywherePicker = false }
        )
    }
}

@Composable
fun AirportSelectorButton(
    label: String,
    country: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    badgeCount: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (country.isNotBlank()) {
                        Text(
                            text = country,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (badgeCount != null) {
                    Surface(
                        color = WizzMagenta,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$badgeCount",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
