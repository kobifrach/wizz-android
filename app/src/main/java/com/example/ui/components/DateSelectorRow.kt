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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.WizzBlue
import com.example.ui.theme.WizzMagenta
import com.example.util.DateOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateSelectorRow(
    title: String = "Select Dates:",
    dates: List<DateOption>,
    selectedDates: Set<String>, // Can be DMY or ISO depending on mode
    isRadioMode: Boolean = false,
    useIsoValues: Boolean = false,
    onDateToggle: (String) -> Unit,
    onSelectAllToggle: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val allSelected = dates.isNotEmpty() && dates.all { dateOpt ->
        val key = if (useIsoValues) dateOpt.iso else dateOpt.dmy
        selectedDates.contains(key)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!isRadioMode && onSelectAllToggle != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onSelectAllToggle(!allSelected) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("date_select_all_toggle")
                ) {
                    Text(
                        text = if (allSelected) "Deselect all" else "Select all",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = WizzBlue
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dates.forEach { dateOpt ->
                val key = if (useIsoValues) dateOpt.iso else dateOpt.dmy
                val isSelected = selectedDates.contains(key)

                Surface(
                    onClick = { onDateToggle(key) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        if (isRadioMode) WizzMagenta.copy(alpha = 0.12f) else WizzBlue.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            if (isRadioMode) WizzMagenta else WizzBlue
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.testTag("date_chip_${dateOpt.shortDisplay}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isRadioMode) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onDateToggle(key) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WizzMagenta
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onDateToggle(key) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = WizzBlue,
                                    checkmarkColor = Color.White
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column {
                            Text(
                                text = dateOpt.shortDisplay,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    if (isRadioMode) WizzMagenta else WizzBlue
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
