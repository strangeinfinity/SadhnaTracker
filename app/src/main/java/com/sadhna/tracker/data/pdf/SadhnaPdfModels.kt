package com.sadhna.tracker.data.pdf

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class PdfExportScope(val label: String) {
    ALL("All Entries"),
    TARGET_MET("Target Met"),
    PARTIAL("Partial")
}

enum class PdfSortOrder(val label: String) {
    CHRONOLOGICAL("Oldest → Newest"),
    NEWEST_FIRST("Newest → Oldest")
}

data class SadhnaPdfOptions(
    val scope: PdfExportScope = PdfExportScope.ALL,
    val sortOrder: PdfSortOrder = PdfSortOrder.CHRONOLOGICAL,
    val includeOverviewAndKpis: Boolean = true,
    val includeDailyChart: Boolean = true,
    val includeMonthlySummary: Boolean = true,
    val includeEntryLedger: Boolean = true
)

data class PdfMonthlySummary(
    val monthKey: String,
    val monthLabel: String,
    val daysLogged: Int,
    val targetMetDays: Int,
    val totalMalas: Int,
    val totalMantras: Long,
    val hitRatePercent: Float
)

data class SadhnaPdfReportData(
    val settings: SadhnaSettingsEntity,
    val generatedDate: LocalDate,
    val scope: PdfExportScope,
    val sortOrder: PdfSortOrder,
    val entries: List<SadhnaLogEntity>,
    val chronologicalChartEntries: List<SadhnaLogEntity>,
    val totalMalas: Int,
    val totalMantras: Long,
    val targetMetDays: Int,
    val dailyAvgMalas: Float,
    val hitRatePercent: Float,
    val goalPercent: Float,
    val remainingMalas: Int,
    val monthlySummaries: List<PdfMonthlySummary>
)

object SadhnaPdfConstants {
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN_H = 32f
    const val MARGIN_TOP = 26f
    const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2f)
    const val CONTENT_BOTTOM = PAGE_HEIGHT - 46f
    const val CONTINUATION_HEADER_HEIGHT = 34f
    const val HERO_HEADER_HEIGHT = 74f
    const val OVERVIEW_KPI_HEIGHT = 166f
    const val CHART_SECTION_HEIGHT = 172f
    const val SECTION_TITLE_HEIGHT = 22f
    const val TABLE_HEADER_HEIGHT = 22f
    const val MONTHLY_ROW_HEIGHT = 22f
    const val LEDGER_ROW_HEIGHT = 23f
    const val SECTION_GAP = 10f
    const val EMPTY_NOTICE_HEIGHT = 56f
    const val FOOTER_BRAND = "Sadhna Tracker"
}

sealed interface PdfPageBlock {
    val height: Float

    data object HeroHeader : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.HERO_HEADER_HEIGHT
    }

    data object ContinuationHeader : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.CONTINUATION_HEADER_HEIGHT
    }

    data object OverviewAndKpis : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.OVERVIEW_KPI_HEIGHT
    }

    data object DailyChart : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.CHART_SECTION_HEIGHT
    }

    data class MonthlySectionHeader(val isContinued: Boolean = false) : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.SECTION_TITLE_HEIGHT
    }

    data object MonthlyTableHeader : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.TABLE_HEADER_HEIGHT
    }

    data class MonthlyRow(val summary: PdfMonthlySummary, val isAlternate: Boolean) : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.MONTHLY_ROW_HEIGHT
    }

    data class LedgerSectionHeader(val isContinued: Boolean = false) : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.SECTION_TITLE_HEIGHT
    }

    data object LedgerTableHeader : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.TABLE_HEADER_HEIGHT
    }

    data class LedgerRow(val entry: SadhnaLogEntity, val isAlternate: Boolean) : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.LEDGER_ROW_HEIGHT
    }

    data class Spacer(override val height: Float) : PdfPageBlock

    data object EmptyNotice : PdfPageBlock {
        override val height: Float = SadhnaPdfConstants.EMPTY_NOTICE_HEIGHT
    }
}

data class PdfPlacedBlock(
    val topY: Float,
    val block: PdfPageBlock
)

data class PdfPagePlan(
    val pageNumber: Int,
    val totalPages: Int,
    val blocks: List<PdfPlacedBlock>
)

private val pdfMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

fun preparePdfReportData(
    settings: SadhnaSettingsEntity,
    allLogs: List<SadhnaLogEntity>,
    options: SadhnaPdfOptions,
    generatedDate: LocalDate = LocalDate.now()
): SadhnaPdfReportData {
    val scopedLogs = when (options.scope) {
        PdfExportScope.ALL -> allLogs
        PdfExportScope.TARGET_MET -> allLogs.filter { it.targetStatus == SadhnaStatus.TARGET_MET }
        PdfExportScope.PARTIAL -> allLogs.filter { it.targetStatus != SadhnaStatus.TARGET_MET }
    }

    val chronological = scopedLogs.sortedWith(
        compareBy<SadhnaLogEntity> { it.date }.thenBy { it.dayNumber }
    )
    val orderedEntries = when (options.sortOrder) {
        PdfSortOrder.CHRONOLOGICAL -> chronological
        PdfSortOrder.NEWEST_FIRST -> chronological.reversed()
    }

    val totalDays = orderedEntries.size
    val totalMalas = orderedEntries.sumOf { it.malasCompleted }
    val totalMantras = orderedEntries.sumOf { it.totalMantras.toLong() }
    val targetMetDays = orderedEntries.count { it.targetStatus == SadhnaStatus.TARGET_MET }
    val dailyAvg = if (totalDays > 0) totalMalas.toFloat() / totalDays.toFloat() else 0f
    val hitRate = if (totalDays > 0) (targetMetDays.toFloat() / totalDays.toFloat()) * 100f else 0f

    val allTotalMalas = allLogs.sumOf { it.malasCompleted }
    val goalTarget = settings.totalTargetMalas.coerceAtLeast(1)
    val goalBaseMalas = if (options.scope == PdfExportScope.ALL) allTotalMalas else totalMalas
    val goalPercent = (goalBaseMalas.toFloat() / goalTarget.toFloat()) * 100f
    val remainingMalas = (goalTarget - goalBaseMalas).coerceAtLeast(0)

    val monthOrder = when (options.sortOrder) {
        PdfSortOrder.CHRONOLOGICAL -> chronological
        PdfSortOrder.NEWEST_FIRST -> chronological.reversed()
    }
    val grouped = linkedMapOf<String, MutableList<SadhnaLogEntity>>()
    monthOrder.forEach { log ->
        grouped.getOrPut(log.date.take(7)) { mutableListOf() }.add(log)
    }
    val monthlySummaries = grouped.map { (monthKey, items) ->
        val days = items.size
        val met = items.count { it.targetStatus == SadhnaStatus.TARGET_MET }
        val malas = items.sumOf { it.malasCompleted }
        val mantras = items.sumOf { it.totalMantras.toLong() }
        val rate = if (days > 0) (met.toFloat() / days.toFloat()) * 100f else 0f
        val label = runCatching {
            YearMonth.from(LocalDate.parse(items.first().date)).format(pdfMonthFormatter)
        }.getOrDefault(monthKey)
        PdfMonthlySummary(
            monthKey = monthKey,
            monthLabel = label,
            daysLogged = days,
            targetMetDays = met,
            totalMalas = malas,
            totalMantras = mantras,
            hitRatePercent = rate
        )
    }

    return SadhnaPdfReportData(
        settings = settings,
        generatedDate = generatedDate,
        scope = options.scope,
        sortOrder = options.sortOrder,
        entries = orderedEntries,
        chronologicalChartEntries = chronological,
        totalMalas = totalMalas,
        totalMantras = totalMantras,
        targetMetDays = targetMetDays,
        dailyAvgMalas = dailyAvg,
        hitRatePercent = hitRate,
        goalPercent = goalPercent,
        remainingMalas = remainingMalas,
        monthlySummaries = monthlySummaries
    )
}

fun planPdfPages(
    data: SadhnaPdfReportData,
    options: SadhnaPdfOptions
): List<PdfPagePlan> {
    val rawPages = mutableListOf<List<PdfPlacedBlock>>()
    var currentBlocks = mutableListOf<PdfPlacedBlock>()
    var cursorY = SadhnaPdfConstants.MARGIN_TOP

    fun flushPage() {
        if (currentBlocks.isNotEmpty()) {
            rawPages.add(currentBlocks)
            currentBlocks = mutableListOf()
        }
        cursorY = SadhnaPdfConstants.MARGIN_TOP
    }

    fun startContinuationPage() {
        flushPage()
        currentBlocks.add(PdfPlacedBlock(cursorY, PdfPageBlock.ContinuationHeader))
        cursorY += PdfPageBlock.ContinuationHeader.height + SadhnaPdfConstants.SECTION_GAP
    }

    fun ensureSpace(requiredHeight: Float, onNewPage: (() -> Unit)? = null) {
        if (cursorY + requiredHeight > SadhnaPdfConstants.CONTENT_BOTTOM) {
            startContinuationPage()
            onNewPage?.invoke()
        }
    }

    fun addBlock(block: PdfPageBlock) {
        currentBlocks.add(PdfPlacedBlock(cursorY, block))
        cursorY += block.height
    }

    addBlock(PdfPageBlock.HeroHeader)
    cursorY += SadhnaPdfConstants.SECTION_GAP

    if (options.includeOverviewAndKpis) {
        ensureSpace(PdfPageBlock.OverviewAndKpis.height)
        addBlock(PdfPageBlock.OverviewAndKpis)
        cursorY += SadhnaPdfConstants.SECTION_GAP
    }

    if (options.includeDailyChart && data.chronologicalChartEntries.isNotEmpty()) {
        ensureSpace(PdfPageBlock.DailyChart.height)
        addBlock(PdfPageBlock.DailyChart)
        cursorY += SadhnaPdfConstants.SECTION_GAP
    }

    if (options.includeMonthlySummary && data.monthlySummaries.isNotEmpty()) {
        val minMonthlyHeight = SadhnaPdfConstants.SECTION_TITLE_HEIGHT +
            SadhnaPdfConstants.TABLE_HEADER_HEIGHT +
            SadhnaPdfConstants.MONTHLY_ROW_HEIGHT
        ensureSpace(minMonthlyHeight)
        addBlock(PdfPageBlock.MonthlySectionHeader(isContinued = false))
        addBlock(PdfPageBlock.MonthlyTableHeader)

        data.monthlySummaries.forEachIndexed { index, summary ->
            ensureSpace(SadhnaPdfConstants.MONTHLY_ROW_HEIGHT) {
                addBlock(PdfPageBlock.MonthlySectionHeader(isContinued = true))
                addBlock(PdfPageBlock.MonthlyTableHeader)
            }
            addBlock(PdfPageBlock.MonthlyRow(summary = summary, isAlternate = index % 2 == 1))
        }
        cursorY += SadhnaPdfConstants.SECTION_GAP
    }

    if (options.includeEntryLedger) {
        if (data.entries.isEmpty()) {
            ensureSpace(SadhnaPdfConstants.EMPTY_NOTICE_HEIGHT)
            addBlock(PdfPageBlock.EmptyNotice)
        } else {
            val minLedgerHeight = SadhnaPdfConstants.SECTION_TITLE_HEIGHT +
                SadhnaPdfConstants.TABLE_HEADER_HEIGHT +
                SadhnaPdfConstants.LEDGER_ROW_HEIGHT
            ensureSpace(minLedgerHeight)
            addBlock(PdfPageBlock.LedgerSectionHeader(isContinued = false))
            addBlock(PdfPageBlock.LedgerTableHeader)

            data.entries.forEachIndexed { index, entry ->
                ensureSpace(SadhnaPdfConstants.LEDGER_ROW_HEIGHT) {
                    addBlock(PdfPageBlock.LedgerSectionHeader(isContinued = true))
                    addBlock(PdfPageBlock.LedgerTableHeader)
                }
                addBlock(PdfPageBlock.LedgerRow(entry = entry, isAlternate = index % 2 == 1))
            }
        }
    } else if (!options.includeOverviewAndKpis && !options.includeDailyChart && !options.includeMonthlySummary) {
        addBlock(PdfPageBlock.EmptyNotice)
    }

    flushPage()

    val total = rawPages.size.coerceAtLeast(1)
    return rawPages.mapIndexed { index, blocks ->
        PdfPagePlan(
            pageNumber = index + 1,
            totalPages = total,
            blocks = blocks
        )
    }
}
