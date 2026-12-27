package com.sadhna.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sadhna.tracker.R
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.data.local.ThemeMode
import com.sadhna.tracker.ui.theme.SadhnaTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SadhnaDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SadhnaTheme.colors
    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = colors.paperSheet),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val selected = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(selected)
                    }
                    onDismiss()
                }
            ) {
                Text("Select", color = colors.primaryAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = colors.paperSheet,
                titleContentColor = colors.inkSecondary,
                headlineContentColor = colors.inkPrimary,
                weekdayContentColor = colors.inkSecondary,
                subheadContentColor = colors.inkSecondary,
                navigationContentColor = colors.inkPrimary,
                yearContentColor = colors.inkPrimary,
                currentYearContentColor = colors.primaryAccent,
                selectedYearContainerColor = colors.actionButtonBg,
                selectedYearContentColor = colors.actionButtonText,
                dayContentColor = colors.inkPrimary,
                selectedDayContainerColor = colors.actionButtonBg,
                selectedDayContentColor = colors.actionButtonText,
                todayDateBorderColor = colors.primaryAccent,
                todayContentColor = colors.primaryAccent
            )
        )
    }
}

@Composable
fun SettingsDialog(
    currentSettings: SadhnaSettingsEntity,
    currentThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    onSave: (SadhnaSettingsEntity) -> Unit
) {
    val colors = SadhnaTheme.colors
    var dailyTargetText by remember(currentSettings) {
        mutableStateOf(currentSettings.dailyTargetMalas.toString())
    }
    var beadsPerMalaText by remember(currentSettings) {
        mutableStateOf(currentSettings.beadsPerMala.toString())
    }
    var totalTargetText by remember(currentSettings) {
        mutableStateOf(currentSettings.totalTargetMalas.toString())
    }
    var defaultMantra by remember(currentSettings) {
        mutableStateOf(currentSettings.defaultMantra)
    }
    var defaultGuru by remember(currentSettings) {
        mutableStateOf(currentSettings.defaultGuru)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSheet,
        title = {
            Text(
                text = "Sadhna Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.primaryAccent
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paper Appearance",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = currentThemeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) colors.actionButtonBg else colors.paperCanvas)
                                .border(
                                    1.dp,
                                    if (selected) colors.actionButtonBg else colors.paperBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectThemeMode(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.actionButtonText else colors.inkSecondary
                            )
                        }
                    }
                }

                NumericSettingField(
                    label = "Daily Target (Malas)",
                    value = dailyTargetText,
                    onValueChange = {
                        dailyTargetText = it.filter(Char::isDigit)
                        errorMessage = null
                    }
                )
                NumericSettingField(
                    label = "Beads per Mala",
                    value = beadsPerMalaText,
                    onValueChange = {
                        beadsPerMalaText = it.filter(Char::isDigit)
                        errorMessage = null
                    }
                )
                NumericSettingField(
                    label = "Total Goal (Malas)",
                    value = totalTargetText,
                    onValueChange = {
                        totalTargetText = it.filter(Char::isDigit)
                        errorMessage = null
                    }
                )
                OutlinedTextField(
                    value = defaultMantra,
                    onValueChange = { defaultMantra = it },
                    label = { Text("Default Mantra") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = settingsFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = defaultGuru,
                    onValueChange = { defaultGuru = it },
                    label = { Text("Default Guru / Guide (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = settingsFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.actionButtonBg,
                    contentColor = colors.actionButtonText
                ),
                shape = RoundedCornerShape(8.dp),
                onClick = {
                    val daily = dailyTargetText.toIntOrNull()
                    val beads = beadsPerMalaText.toIntOrNull()
                    val total = totalTargetText.toIntOrNull()
                    when {
                        daily == null || daily !in 1..10_000 ->
                            errorMessage = "Daily target must be between 1 and 10,000."
                        beads == null || beads !in 1..10_000 ->
                            errorMessage = "Beads per mala must be between 1 and 10,000."
                        total == null || total !in 1..1_000_000 ->
                            errorMessage = "Total goal must be between 1 and 1,000,000."
                        defaultMantra.isBlank() ->
                            errorMessage = "Default mantra cannot be empty."
                        else -> {
                            onSave(
                                SadhnaSettingsEntity(
                                    id = 1,
                                    dailyTargetMalas = daily,
                                    beadsPerMala = beads,
                                    totalTargetMalas = total,
                                    defaultMantra = defaultMantra.trim(),
                                    defaultGuru = defaultGuru.trim()
                                )
                            )
                            onDismiss()
                        }
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

/**
 * Confirmation dialog shown before deleting a Sadhna log entry so accidental taps cannot erase history.
 */
@Composable
fun DeleteLogConfirmationDialog(
    entry: SadhnaLogEntity,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SadhnaTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSheet,
        title = {
            Text(
                text = "Delete Sadhna Entry?",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.errorCrimson
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Are you sure you want to remove this entry from your Sadhna history?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                SadhnaCard(containerColor = colors.paperCanvas) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Day ${entry.dayNumber} • ${entry.date} (${entry.dayOfWeek})",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = "${entry.mantra} • ${formatMalaCount(entry.malasCompleted)} (${formatMantrasCount(entry.totalMantras)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorCrimson,
                    contentColor = colors.actionButtonText
                ),
                shape = RoundedCornerShape(8.dp),
                onClick = {
                    onConfirmDelete()
                    onDismiss()
                }
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Entry", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
fun EditLogDialog(
    entry: SadhnaLogEntity,
    settings: SadhnaSettingsEntity,
    mantraOptions: List<String>,
    guruOptions: List<String>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (
        date: LocalDate,
        mantra: String,
        guru: String,
        malasCompleted: Int,
        dayNumber: Int,
        oldDate: String
    ) -> Unit
) {
    val colors = SadhnaTheme.colors
    val initialDate = remember(entry.date) {
        runCatching { LocalDate.parse(entry.date) }.getOrElse { LocalDate.now() }
    }
    var selectedDate by remember(entry) { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var dayNumberText by remember(entry) { mutableStateOf(entry.dayNumber.toString()) }
    var mantra by remember(entry) { mutableStateOf(entry.mantra) }
    var guru by remember(entry) { mutableStateOf(entry.guru) }
    var malasText by remember(entry) { mutableStateOf(entry.malasCompleted.toString()) }

    val parsedMalas = (malasText.toIntOrNull() ?: 0).coerceIn(0, 10_000)
    val previewMantras = parsedMalas * settings.beadsPerMala
    val previewStatus = SadhnaStatus.compute(parsedMalas, settings.dailyTargetMalas)

    if (showDatePicker) {
        SadhnaDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = { selectedDate = it },
            onDismiss = { showDatePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSheet,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit Entry",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.primaryAccent
                )
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    }
                ) {
                    Text("Delete", color = colors.errorCrimson)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sadhna_calendar),
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = "$selectedDate • ${selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}",
                        color = colors.inkPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumericSettingField(
                        label = "Day #",
                        value = dayNumberText,
                        onValueChange = { dayNumberText = it.filter(Char::isDigit) },
                        modifier = Modifier.weight(1f)
                    )
                    NumericSettingField(
                        label = "Malas",
                        value = malasText,
                        onValueChange = { malasText = it.filter(Char::isDigit) },
                        modifier = Modifier.weight(1f)
                    )
                }

                EditableDropdownField(
                    label = "Mantra",
                    value = mantra,
                    options = mantraOptions,
                    onValueChange = { mantra = it }
                )
                EditableDropdownField(
                    label = "Guru / Guide (Optional)",
                    value = guru,
                    options = guruOptions,
                    onValueChange = { guru = it }
                )

                SadhnaCard(containerColor = colors.paperCanvas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            Text(
                                text = formatMantrasCount(previewMantras),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryAccent
                            )
                        }
                        StatusBadge(status = previewStatus)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.actionButtonBg,
                    contentColor = colors.actionButtonText
                ),
                shape = RoundedCornerShape(8.dp),
                onClick = {
                    val dayNum = (dayNumberText.toIntOrNull() ?: entry.dayNumber).coerceAtLeast(1)
                    onSave(
                        selectedDate,
                        mantra,
                        guru,
                        parsedMalas,
                        dayNum,
                        entry.date
                    )
                    onDismiss()
                }
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
private fun NumericSettingField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(10.dp),
        colors = settingsFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SadhnaTheme.colors.primaryAccent,
    unfocusedBorderColor = SadhnaTheme.colors.paperBorder,
    focusedLabelColor = SadhnaTheme.colors.primaryAccent,
    unfocusedLabelColor = SadhnaTheme.colors.inkSecondary,
    focusedTextColor = SadhnaTheme.colors.inkPrimary,
    unfocusedTextColor = SadhnaTheme.colors.inkPrimary,
    cursorColor = SadhnaTheme.colors.primaryAccent,
    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent
)
