package com.sadhna.tracker

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.ui.screens.HistorySortOrder
import com.sadhna.tracker.ui.screens.buildHistorySections
import com.sadhna.tracker.ui.screens.formatHistoryDisplayDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryQueryHelperTest {

    private val sampleLogs = listOf(
        SadhnaLogEntity(
            date = "2026-11-22",
            dayNumber = 17,
            dayOfWeek = "Sunday",
            mantra = "My Mantra",
            guru = "Sample Guide",
            malasCompleted = 1,
            totalMantras = 108,
            targetStatus = SadhnaStatus.PARTIAL
        ),
        SadhnaLogEntity(
            date = "2026-12-07",
            dayNumber = 32,
            dayOfWeek = "Monday",
            mantra = "My Mantra",
            guru = "Sample Guide",
            malasCompleted = 11,
            totalMantras = 1188,
            targetStatus = SadhnaStatus.TARGET_MET
        ),
        SadhnaLogEntity(
            date = "2026-12-12",
            dayNumber = 37,
            dayOfWeek = "Saturday",
            mantra = "Om Namah Shivaya",
            guru = "Sample Guide",
            malasCompleted = 11,
            totalMantras = 1188,
            targetStatus = SadhnaStatus.TARGET_MET
        )
    )

    @Test
    fun buildHistorySections_groupsByMonthAndRespectsSortOrder() {
        val newestFirst = buildHistorySections(sampleLogs, "", HistorySortOrder.NEWEST_FIRST)
        assertEquals(2, newestFirst.size)
        assertEquals("December 2026", newestFirst[0].monthLabel)
        assertEquals(22, newestFirst[0].totalMalas)
        assertEquals(listOf("2026-12-12", "2026-12-07"), newestFirst[0].entries.map { it.date })
        assertEquals("November 2026", newestFirst[1].monthLabel)

        val oldestFirst = buildHistorySections(sampleLogs, "", HistorySortOrder.OLDEST_FIRST)
        assertEquals("November 2026", oldestFirst[0].monthLabel)
        assertEquals("December 2026", oldestFirst[1].monthLabel)
        assertEquals(listOf("2026-12-07", "2026-12-12"), oldestFirst[1].entries.map { it.date })
    }

    @Test
    fun buildHistorySections_searchesByDayNumberDateMonthAndMantra() {
        val byDay = buildHistorySections(sampleLogs, "day 17", HistorySortOrder.NEWEST_FIRST)
        assertEquals(1, byDay.size)
        assertEquals("2026-11-22", byDay[0].entries.single().date)

        val byMantra = buildHistorySections(sampleLogs, "shivaya", HistorySortOrder.NEWEST_FIRST)
        assertEquals(1, byMantra.size)
        assertEquals("2026-12-12", byMantra[0].entries.single().date)

        val byMonth = buildHistorySections(sampleLogs, "November", HistorySortOrder.NEWEST_FIRST)
        assertEquals(1, byMonth.size)
        assertEquals(1, byMonth[0].entries.size)
    }

    @Test
    fun formatHistoryDisplayDate_formatsIsoDateAndFallsBackSafely() {
        assertEquals("Dec 12, 2026", formatHistoryDisplayDate("2026-12-12"))
        assertEquals("invalid-date", formatHistoryDisplayDate("invalid-date"))
    }
}
