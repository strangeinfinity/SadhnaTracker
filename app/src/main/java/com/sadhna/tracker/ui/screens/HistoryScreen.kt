package com.sadhna.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sadhna.tracker.R
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.ui.components.DeleteLogConfirmationDialog
import com.sadhna.tracker.ui.components.EditLogDialog
import com.sadhna.tracker.ui.components.SadhnaCard
import com.sadhna.tracker.ui.components.StatusBadge
import com.sadhna.tracker.ui.components.formatInt
import com.sadhna.tracker.ui.components.formatLong
import com.sadhna.tracker.ui.components.formatMalaCount
import com.sadhna.tracker.ui.components.formatMantrasCount
import com.sadhna.tracker.ui.state.HistoryFilter
import com.sadhna.tracker.ui.state.SadhnaUiState
import com.sadhna.tracker.ui.theme.SadhnaTheme
import java.time.LocalDate

@Composable
fun HistoryScreen(
    uiState: SadhnaUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onExportPdfClick: () -> Unit = {},
    onUpdateLog: (
        date: LocalDate,
        mantra: String,
        guru: String,
        malasCompleted: Int,
        dayNumber: Int,
        oldDate: String
    ) -> Unit,
    onDeleteLog: (SadhnaLogEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    var editingEntry by remember { mutableStateOf<SadhnaLogEntity?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<SadhnaLogEntity?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortOrder by rememberSaveable { mutableStateOf(HistorySortOrder.NEWEST_FIRST) }

    editingEntry?.let { entry ->
        EditLogDialog(
            entry = entry,
            settings = uiState.settings,
            mantraOptions = uiState.mantraOptions,
            guruOptions = uiState.guruOptions,
            onDismiss = { editingEntry = null },
            onDelete = { pendingDeleteEntry = entry },
            onSave = onUpdateLog
        )
    }

    pendingDeleteEntry?.let { entry ->
        DeleteLogConfirmationDialog(
            entry = entry,
            onConfirmDelete = { onDeleteLog(entry) },
            onDismiss = { pendingDeleteEntry = null }
        )
    }

    val allCount = uiState.allLogsDescending.size
    val metCount = remember(uiState.allLogsDescending) {
        uiState.allLogsDescending.count { it.targetStatus == SadhnaStatus.TARGET_MET }
    }
    val partialCount = allCount - metCount

    val sections = remember(uiState.filteredLogs, searchQuery, sortOrder) {
        buildHistorySections(
            logs = uiState.filteredLogs,
            query = searchQuery,
            sortOrder = sortOrder
        )
    }

    val visibleCount = remember(sections) { sections.sumOf { it.entries.size } }
    val visibleMalas = remember(sections) { sections.sumOf { it.totalMalas } }
    val visibleMantras = remember(sections) { sections.sumOf { it.totalMantras } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paperCanvas)
    ) {
        HistoryControlHeader(
            historyFilter = uiState.historyFilter,
            allCount = allCount,
            metCount = metCount,
            partialCount = partialCount,
            searchQuery = searchQuery,
            sortOrder = sortOrder,
            onSelectFilter = onSelectFilter,
            onSearchQueryChange = { searchQuery = it },
            onExportPdfClick = onExportPdfClick,
            onToggleSortOrder = {
                sortOrder = if (sortOrder == HistorySortOrder.NEWEST_FIRST) {
                    HistorySortOrder.OLDEST_FIRST
                } else {
                    HistorySortOrder.NEWEST_FIRST
                }
            }
        )

        if (visibleCount > 0) {
            HistorySummaryStrip(
                entryCount = visibleCount,
                totalMalas = visibleMalas,
                totalMantras = visibleMantras
            )
        }

        if (uiState.isLoaded && sections.isEmpty()) {
            HistoryEmptyState(
                allCount = allCount,
                hasSearch = searchQuery.isNotBlank(),
                filterLabel = uiState.historyFilter.label
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEach { section ->
                    item(
                        key = "month_header_${section.monthKey}",
                        contentType = "month_header"
                    ) {
                        MonthSectionHeader(section = section)
                    }
                    items(
                        items = section.entries,
                        key = { it.date },
                        contentType = { "sadhna_log_card" }
                    ) { entry ->
                        HistoryEntryCard(
                            entry = entry,
                            onEdit = { editingEntry = entry },
                            onRequestDelete = { pendingDeleteEntry = entry }
                        )
                    }
                }
                item(key = "history_footer_space") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryControlHeader(
    historyFilter: HistoryFilter,
    allCount: Int,
    metCount: Int,
    partialCount: Int,
    searchQuery: String,
    sortOrder: HistorySortOrder,
    onSelectFilter: (HistoryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExportPdfClick: () -> Unit,
    onToggleSortOrder: () -> Unit
) {
    val colors = SadhnaTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        HistoryFilter.ALL -> allCount
                        HistoryFilter.TARGET_MET -> metCount
                        HistoryFilter.PARTIAL -> partialCount
                    }
                    val selected = historyFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.actionButtonBg else colors.paperSheet)
                            .border(
                                width = 1.dp,
                                color = if (selected) colors.actionButtonBg else colors.paperBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.actionButtonText else colors.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.paperSheet)
                    .border(1.dp, colors.paperBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleSortOrder)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Sort order",
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = sortOrder.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkPrimary
                )
            }

            if (allCount > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primaryContainer)
                        .border(1.dp, colors.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onExportPdfClick)
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Export PDF",
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimaryContainer
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "Search date, day #, mantra, or guru...",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primaryAccent,
                unfocusedBorderColor = colors.paperBorder,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary,
                cursorColor = colors.primaryAccent,
                focusedContainerColor = colors.paperSheet,
                unfocusedContainerColor = colors.paperSheet
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HistorySummaryStrip(
    entryCount: Int,
    totalMalas: Int,
    totalMantras: Long
) {
    val colors = SadhnaTheme.colors
    val dayWord = if (entryCount == 1) "entry" else "entries"

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.paperParchment)
                .padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatInt(entryCount)} $dayWord",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary
            )
            Text(
                text = "${formatMalaCount(totalMalas)} • ${formatLong(totalMantras)} mantras",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
        }
        HorizontalDivider(color = colors.paperBorder, thickness = 1.dp)
    }
}

@Composable
private fun MonthSectionHeader(section: HistoryMonthSection) {
    val colors = SadhnaTheme.colors
    val dayWord = if (section.entries.size == 1) "day" else "days"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = section.monthLabel,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryAccent
            )
            Text(
                text = "${section.entries.size} $dayWord • ${formatMalaCount(section.totalMalas)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = colors.paperRule, thickness = 1.dp)
    }
}

@Composable
private fun HistoryEmptyState(
    allCount: Int,
    hasSearch: Boolean,
    filterLabel: String
) {
    val colors = SadhnaTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(R.drawable.ic_nav_history),
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = when {
                    allCount == 0 -> "No Sadhna entries logged yet."
                    hasSearch -> "No entries match your search."
                    else -> "No entries match '$filterLabel'."
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap any entry to edit, or use the menu to delete safely.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: SadhnaLogEntity,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val colors = SadhnaTheme.colors
    val stripColor = if (entry.targetStatus == SadhnaStatus.TARGET_MET) {
        colors.kumkumMet
    } else {
        colors.warmAmber
    }
    var showMenu by remember { mutableStateOf(false) }

    SadhnaCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        accentStripColor = stripColor,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Day ${entry.dayNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }

                Column {
                    Text(
                        text = formatHistoryDisplayDate(entry.date),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "${entry.dayOfWeek} • ${entry.date}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(status = entry.targetStatus)
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Entry actions",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = colors.paperSheet
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit entry", color = colors.inkPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete entry", color = colors.errorCrimson) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.errorCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMenu = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            color = colors.paperRule,
            thickness = 1.dp,
            modifier = Modifier.padding(end = 8.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.mantra,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.guru.isNotBlank()) {
                    Text(
                        text = entry.guru,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMalaCount(entry.malasCompleted),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatMantrasCount(entry.totalMantras),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}
