package com.sadhna.tracker.ui.screens

import com.sadhna.tracker.data.local.SadhnaLogEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HistorySortOrder(val label: String) {
    NEWEST_FIRST("Newest"),
    OLDEST_FIRST("Oldest")
}

data class HistoryMonthSection(
    val monthKey: String,
    val monthLabel: String,
    val totalMalas: Int,
    val totalMantras: Long,
    val entries: List<SadhnaLogEntity>
)

private val monthHeaderFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val cardDateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)

fun formatHistoryDisplayDate(isoDate: String): String {
    return runCatching { LocalDate.parse(isoDate).format(cardDateFormatter) }
        .getOrDefault(isoDate)
}

fun buildHistorySections(
    logs: List<SadhnaLogEntity>,
    query: String,
    sortOrder: HistorySortOrder
): List<HistoryMonthSection> {
    val normalizedQuery = query.trim().lowercase(Locale.ENGLISH)

    val matchingLogs = if (normalizedQuery.isEmpty()) {
        logs
    } else {
        logs.filter { entry ->
            val monthLabel = monthLabelForDate(entry.date).lowercase(Locale.ENGLISH)
            val displayDate = formatHistoryDisplayDate(entry.date).lowercase(Locale.ENGLISH)
            entry.date.lowercase(Locale.ENGLISH).contains(normalizedQuery) ||
                displayDate.contains(normalizedQuery) ||
                monthLabel.contains(normalizedQuery) ||
                entry.dayOfWeek.lowercase(Locale.ENGLISH).contains(normalizedQuery) ||
                entry.mantra.lowercase(Locale.ENGLISH).contains(normalizedQuery) ||
                entry.guru.lowercase(Locale.ENGLISH).contains(normalizedQuery) ||
                "day ${entry.dayNumber}".contains(normalizedQuery) ||
                entry.dayNumber.toString() == normalizedQuery
        }
    }

    val comparator = when (sortOrder) {
        HistorySortOrder.NEWEST_FIRST ->
            compareByDescending<SadhnaLogEntity> { it.date }.thenByDescending { it.dayNumber }
        HistorySortOrder.OLDEST_FIRST ->
            compareBy<SadhnaLogEntity> { it.date }.thenBy { it.dayNumber }
    }

    val sorted = matchingLogs.sortedWith(comparator)
    val grouped = linkedMapOf<String, MutableList<SadhnaLogEntity>>()
    sorted.forEach { entry ->
        val key = entry.date.take(7)
        grouped.getOrPut(key) { mutableListOf() }.add(entry)
    }

    return grouped.map { (monthKey, entries) ->
        HistoryMonthSection(
            monthKey = monthKey,
            monthLabel = monthLabelForDate(entries.first().date),
            totalMalas = entries.sumOf { it.malasCompleted },
            totalMantras = entries.sumOf { it.totalMantras.toLong() },
            entries = entries
        )
    }
}

private fun monthLabelForDate(isoDate: String): String {
    return runCatching {
        YearMonth.from(LocalDate.parse(isoDate)).format(monthHeaderFormatter)
    }.getOrDefault(isoDate.take(7))
}
