package com.sadhna.tracker

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.data.pdf.PdfExportScope
import com.sadhna.tracker.data.pdf.PdfPageBlock
import com.sadhna.tracker.data.pdf.PdfSortOrder
import com.sadhna.tracker.data.pdf.SadhnaPdfConstants
import com.sadhna.tracker.data.pdf.SadhnaPdfOptions
import com.sadhna.tracker.data.pdf.planPdfPages
import com.sadhna.tracker.data.pdf.preparePdfReportData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SadhnaPdfPlannerTest {

    private val defaultSettings = SadhnaSettingsEntity(
        dailyTargetMalas = 11,
        beadsPerMala = 108,
        totalTargetMalas = 108,
        defaultMantra = "My Mantra",
        defaultGuru = "Sample Guide"
    )

    private fun buildSampleLogs(count: Int): List<SadhnaLogEntity> {
        val start = LocalDate.of(2026, 11, 1)
        return (0 until count).map { idx ->
            val d = start.plusDays(idx.toLong())
            val malas = if (idx % 4 == 0) 3 else 11
            SadhnaLogEntity(
                date = d.toString(),
                dayNumber = idx + 1,
                dayOfWeek = d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                mantra = "My Mantra",
                guru = "Sample Guide",
                malasCompleted = malas,
                totalMantras = malas * 108,
                targetStatus = SadhnaStatus.compute(malas, 11)
            )
        }
    }

    @Test
    fun a4PortraitDimensionsAndFooterBrand_matchSpecification() {
        assertEquals(595, SadhnaPdfConstants.PAGE_WIDTH)
        assertEquals(842, SadhnaPdfConstants.PAGE_HEIGHT)
        assertEquals("Sadhna Tracker", SadhnaPdfConstants.FOOTER_BRAND)
    }

    @Test
    fun preparePdfReportData_filtersScopesAndAggregatesMonthlySummaries() {
        val logs = buildSampleLogs(40)
        val options = SadhnaPdfOptions(
            scope = PdfExportScope.PARTIAL,
            sortOrder = PdfSortOrder.NEWEST_FIRST
        )
        val report = preparePdfReportData(
            settings = defaultSettings,
            allLogs = logs,
            options = options,
            generatedDate = LocalDate.of(2026, 12, 12)
        )

        assertEquals(10, report.entries.size)
        assertTrue(report.entries.all { it.targetStatus == SadhnaStatus.PARTIAL })
        assertTrue(report.entries.first().date > report.entries.last().date)
        assertEquals(30, report.totalMalas)
        assertEquals(2, report.monthlySummaries.size)
        assertEquals("December 2026", report.monthlySummaries.first().monthLabel)
    }

    @Test
    fun planPdfPages_paginatesCleanlyWithoutOverflowAndRepeatsHeaders() {
        val logs = buildSampleLogs(45)
        val options = SadhnaPdfOptions()
        val report = preparePdfReportData(defaultSettings, logs, options)
        val pages = planPdfPages(report, options)

        assertTrue("Expected multi-page PDF for 45 entries", pages.size >= 2)
        pages.forEachIndexed { idx, page ->
            assertEquals(idx + 1, page.pageNumber)
            assertEquals(pages.size, page.totalPages)
            page.blocks.forEach { placed ->
                assertTrue(
                    "Block ${placed.block} bottom exceeded CONTENT_BOTTOM on page ${page.pageNumber}",
                    placed.topY + placed.block.height <= SadhnaPdfConstants.CONTENT_BOTTOM
                )
            }
            if (idx > 0) {
                assertTrue(page.blocks.first().block is PdfPageBlock.ContinuationHeader)
                assertTrue(page.blocks.any { it.block is PdfPageBlock.LedgerTableHeader })
            }
        }
    }
}
