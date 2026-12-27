package com.sadhna.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sadhna.tracker.R
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.ui.components.EditableDropdownField
import com.sadhna.tracker.ui.components.PaperIconBadge
import com.sadhna.tracker.ui.components.SadhnaCard
import com.sadhna.tracker.ui.components.SadhnaDatePickerDialog
import com.sadhna.tracker.ui.components.StatusBadge
import com.sadhna.tracker.ui.components.formatInt
import com.sadhna.tracker.ui.components.formatMalaCount
import com.sadhna.tracker.ui.components.formatMantrasCount
import com.sadhna.tracker.ui.state.SadhnaUiState
import com.sadhna.tracker.ui.theme.SadhnaTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun QuickLogScreen(
    uiState: SadhnaUiState,
    onSaveManualLog: (date: LocalDate, mantra: String, guru: String, malas: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    val settings = uiState.settings

    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
    }

    var mantra by rememberSaveable(settings.defaultMantra) { mutableStateOf(settings.defaultMantra) }
    var guru by rememberSaveable(settings.defaultGuru) { mutableStateOf(settings.defaultGuru) }
    var manualMalas by rememberSaveable(settings.dailyTargetMalas) {
        mutableIntStateOf(settings.dailyTargetMalas)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val existingForDate = remember(uiState.allLogsDescending, selectedDateIso) {
        uiState.allLogsDescending.firstOrNull { it.date == selectedDateIso }
    }

    if (showDatePicker) {
        SadhnaDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = { picked ->
                selectedDateIso = picked.toString()
                val match = uiState.allLogsDescending.firstOrNull { it.date == picked.toString() }
                if (match != null) {
                    manualMalas = match.malasCompleted
                    mantra = match.mantra
                    guru = match.guru
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paperCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "quick_log_card") {
            ManualQuickLogCard(
                selectedDate = selectedDate,
                existingMalasForDate = existingForDate?.malasCompleted,
                mantra = mantra,
                guru = guru,
                mantraOptions = uiState.mantraOptions,
                guruOptions = uiState.guruOptions,
                manualMalas = manualMalas,
                beadsPerMala = settings.beadsPerMala,
                dailyTargetMalas = settings.dailyTargetMalas,
                onOpenDatePicker = { showDatePicker = true },
                onMantraChange = { mantra = it },
                onGuruChange = { guru = it },
                onMalasChange = { manualMalas = it.coerceIn(0, 10_000) },
                onSaveManualLog = {
                    onSaveManualLog(selectedDate, mantra, guru, manualMalas)
                }
            )
        }
    }
}

@Composable
private fun ManualQuickLogCard(
    selectedDate: LocalDate,
    existingMalasForDate: Int?,
    mantra: String,
    guru: String,
    mantraOptions: List<String>,
    guruOptions: List<String>,
    manualMalas: Int,
    beadsPerMala: Int,
    dailyTargetMalas: Int,
    onOpenDatePicker: () -> Unit,
    onMantraChange: (String) -> Unit,
    onGuruChange: (String) -> Unit,
    onMalasChange: (Int) -> Unit,
    onSaveManualLog: () -> Unit
) {
    val colors = SadhnaTheme.colors
    val previewTotalMantras = manualMalas * beadsPerMala
    val previewStatus = SadhnaStatus.compute(manualMalas, dailyTargetMalas)
    val dayOfWeekFull = selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    SadhnaCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripColor = colors.primaryAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Log Daily Sadhna",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryAccent
                )
                Text(
                    text = "Record or update an entry",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
            PaperIconBadge(iconRes = R.drawable.ic_mala_beads)
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = colors.paperRule, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onOpenDatePicker,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sadhna_calendar),
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$selectedDate • $dayOfWeekFull",
                style = MaterialTheme.typography.labelLarge,
                color = colors.inkPrimary
            )
        }

        if (existingMalasForDate != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Existing log: ${formatMalaCount(existingMalasForDate)} (saving updates this day)",
                style = MaterialTheme.typography.bodySmall,
                color = colors.primaryAccent
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        EditableDropdownField(
            label = "Mantra",
            value = mantra,
            options = mantraOptions,
            onValueChange = onMantraChange
        )

        Spacer(modifier = Modifier.height(10.dp))

        EditableDropdownField(
            label = "Guru / Guide (Optional)",
            value = guru,
            options = guruOptions,
            onValueChange = onGuruChange
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Malas Completed",
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onMalasChange(manualMalas - 5) }) {
                    Text("-5", color = colors.primaryAccent)
                }
                FilledTonalIconButton(
                    onClick = { onMalasChange(manualMalas - 1) },
                    shape = RoundedCornerShape(8.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease malas")
                }
            }

            Text(
                text = formatInt(manualMalas),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryAccent
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { onMalasChange(manualMalas + 1) },
                    shape = RoundedCornerShape(8.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase malas")
                }
                TextButton(onClick = { onMalasChange(manualMalas + 5) }) {
                    Text("+5", color = colors.primaryAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.paperCanvas)
                .border(1.dp, colors.paperBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Total Mantras",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = formatMantrasCount(previewTotalMantras),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary
                )
            }
            StatusBadge(status = previewStatus)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onSaveManualLog,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.actionButtonBg,
                contentColor = colors.actionButtonText
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (existingMalasForDate != null) "Update Entry" else "Save Entry")
        }
    }
}
