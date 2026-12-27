package com.sadhna.tracker.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.sadhna.tracker.data.local.SadhnaStatus
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Vector PDF & preview renderer using A4 portrait dimensions (595 x 842 pt).
 * Both the exported PdfDocument and the in-app preview bitmaps share the exact same draw calls.
 */
object SadhnaPdfRenderer {

    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)
    private val axisDateFmt = DateTimeFormatter.ofPattern("MM/dd", Locale.ENGLISH)
    private val intFormat: NumberFormat = NumberFormat.getIntegerInstance(Locale.US)

    private object Palette {
        const val PAGE_BG = 0xFFFFFFFF.toInt()
        const val MAROON = 0xFF6D2E1E.toInt()
        const val MAROON_DARK = 0xFF4B1E13.toInt()
        const val GOLD = 0xFFE6B86A.toInt()
        const val HEADER_TEXT = 0xFFFDF8F5.toInt()
        const val HEADER_SUBTEXT = 0xFFF3DDD6.toInt()
        const val PARCHMENT = 0xFFF5E9E0.toInt()
        const val SHEET = 0xFFFAF3EE.toInt()
        const val BORDER = 0xFFDECFC4.toInt()
        const val RULE = 0xFFE7D9CE.toInt()
        const val INK_PRIMARY = 0xFF2A1914.toInt()
        const val INK_SECONDARY = 0xFF685049.toInt()
        const val INK_MUTED = 0xFF947D75.toInt()
        const val KUMKUM = 0xFFC23F24.toInt()
        const val KUMKUM_BG = 0xFFFBEAE5.toInt()
        const val KUMKUM_TEXT = 0xFF6B1D0E.toInt()
        const val AMBER = 0xFFD99A2B.toInt()
        const val AMBER_BG = 0xFFFCF2DF.toInt()
        const val AMBER_TEXT = 0xFF5A3D08.toInt()
        const val BADGE_BG = 0xFFF3DDD6.toInt()
        const val BADGE_TEXT = 0xFF3E150B.toInt()
    }

    fun exportToStream(
        data: SadhnaPdfReportData,
        options: SadhnaPdfOptions,
        outputStream: OutputStream
    ): List<PdfPagePlan> {
        val pages = planPdfPages(data, options)
        val document = PdfDocument()
        try {
            pages.forEach { pagePlan ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    SadhnaPdfConstants.PAGE_WIDTH,
                    SadhnaPdfConstants.PAGE_HEIGHT,
                    pagePlan.pageNumber
                ).create()
                val page = document.startPage(pageInfo)
                drawPage(page.canvas, data, pagePlan)
                document.finishPage(page)
            }
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
        return pages
    }

    fun exportToCacheFile(
        context: Context,
        data: SadhnaPdfReportData,
        options: SadhnaPdfOptions,
        fileName: String
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val target = File(dir, fileName)
        FileOutputStream(target).use { out ->
            exportToStream(data, options, out)
        }
        return target
    }

    fun renderPreviewBitmap(
        data: SadhnaPdfReportData,
        pagePlan: PdfPagePlan,
        scale: Float = 1.6f
    ): Bitmap {
        val width = (SadhnaPdfConstants.PAGE_WIDTH * scale).roundToInt().coerceAtLeast(1)
        val height = (SadhnaPdfConstants.PAGE_HEIGHT * scale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        drawPage(canvas, data, pagePlan)
        return bitmap
    }

    private fun drawPage(
        canvas: Canvas,
        data: SadhnaPdfReportData,
        pagePlan: PdfPagePlan
    ) {
        val bgPaint = Paint().apply {
            color = Palette.PAGE_BG
            style = Paint.Style.FILL
        }
        canvas.drawRect(
            0f,
            0f,
            SadhnaPdfConstants.PAGE_WIDTH.toFloat(),
            SadhnaPdfConstants.PAGE_HEIGHT.toFloat(),
            bgPaint
        )

        pagePlan.blocks.forEach { placed ->
            when (val block = placed.block) {
                PdfPageBlock.HeroHeader -> drawHeroHeader(canvas, data, placed.topY)
                PdfPageBlock.ContinuationHeader -> drawContinuationHeader(canvas, data, placed.topY)
                PdfPageBlock.OverviewAndKpis -> drawOverviewAndKpis(canvas, data, placed.topY)
                PdfPageBlock.DailyChart -> drawDailyChart(canvas, data, placed.topY)
                is PdfPageBlock.MonthlySectionHeader ->
                    drawSectionTitle(
                        canvas,
                        if (block.isContinued) "Monthly Breakdown (Continued)" else "Monthly Breakdown",
                        placed.topY
                    )
                PdfPageBlock.MonthlyTableHeader -> drawMonthlyTableHeader(canvas, placed.topY)
                is PdfPageBlock.MonthlyRow -> drawMonthlyRow(canvas, block, placed.topY)
                is PdfPageBlock.LedgerSectionHeader ->
                    drawSectionTitle(
                        canvas,
                        if (block.isContinued) "Sadhna Entry Ledger (Continued)" else "Sadhna Entry Ledger",
                        placed.topY
                    )
                PdfPageBlock.LedgerTableHeader -> drawLedgerTableHeader(canvas, placed.topY)
                is PdfPageBlock.LedgerRow -> drawLedgerRow(canvas, block, placed.topY)
                is PdfPageBlock.Spacer -> Unit
                PdfPageBlock.EmptyNotice -> drawEmptyNotice(canvas, placed.topY)
            }
        }

        drawFooter(canvas, data, pagePlan.pageNumber, pagePlan.totalPages)
    }

    private fun drawHeroHeader(canvas: Canvas, data: SadhnaPdfReportData, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + SadhnaPdfConstants.HERO_HEADER_HEIGHT
        val rect = RectF(left, topY, right, bottom)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, 8f, 8f, fillPaint)

        val goldRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.GOLD
            strokeWidth = 2.2f
        }
        canvas.drawLine(left + 10f, bottom - 4f, right - 10f, bottom - 4f, goldRulePaint)

        // Simple lotus emblem on left
        drawLotusEmblem(canvas, left + 26f, topY + 35f, Palette.GOLD)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.HEADER_TEXT
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 17f
        }
        canvas.drawText("Sadhna Tracker", left + 48f, topY + 29f, titlePaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.HEADER_SUBTEXT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 9.5f
        }
        val practiceLabel = if (data.settings.defaultGuru.isNotBlank()) {
            "${data.settings.defaultMantra}  •  ${data.settings.defaultGuru}"
        } else {
            data.settings.defaultMantra
        }
        val practiceSub = ellipsize(
            practiceLabel,
            subPaint,
            265f
        )
        canvas.drawText(practiceSub, left + 48f, topY + 45f, subPaint)

        val spanText = if (data.chronologicalChartEntries.isNotEmpty()) {
            val first = formatDisplayDate(data.chronologicalChartEntries.first().date)
            val last = formatDisplayDate(data.chronologicalChartEntries.last().date)
            if (first == last) first else "$first – $last"
        } else {
            "No entries in selection"
        }
        val spanPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.GOLD
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8.5f
        }
        canvas.drawText("Practice Span: $spanText", left + 48f, topY + 59f, spanPaint)

        // Right meta pill
        val metaBoxW = 148f
        val metaRect = RectF(right - metaBoxW - 12f, topY + 13f, right - 12f, bottom - 15f)
        val metaBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON_DARK
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(metaRect, 6f, 6f, metaBgPaint)

        val metaLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.GOLD
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(data.scope.label.uppercase(Locale.ENGLISH), metaRect.right - 9f, metaRect.top + 15f, metaLabelPaint)

        val metaSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.HEADER_TEXT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${data.entries.size} entries", metaRect.right - 9f, metaRect.top + 28f, metaSubPaint)
        canvas.drawText(
            "Target: ${data.settings.dailyTargetMalas} malas/day",
            metaRect.right - 9f,
            metaRect.top + 40f,
            metaSubPaint
        )
    }

    private fun drawContinuationHeader(canvas: Canvas, data: SadhnaPdfReportData, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + SadhnaPdfConstants.CONTINUATION_HEADER_HEIGHT
        val rect = RectF(left, topY, right, bottom)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.PARCHMENT }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 6f, 6f, bgPaint)
        canvas.drawRoundRect(rect, 6f, 6f, borderPaint)

        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 11f
        }
        canvas.drawText("Sadhna Tracker — Ledger", left + 12f, topY + 21f, leftPaint)

        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "${data.scope.label} • ${data.settings.defaultMantra}",
            right - 12f,
            topY + 21f,
            rightPaint
        )
    }

    private fun drawOverviewAndKpis(canvas: Canvas, data: SadhnaPdfReportData, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val width = SadhnaPdfConstants.CONTENT_WIDTH

        // 1. Sankalpa Goal Card (74f)
        val goalHeight = 74f
        val goalRect = RectF(left, topY, left + width, topY + goalHeight)
        drawPaperCard(canvas, goalRect, Palette.PARCHMENT, Palette.GOLD, accentStripColor = Palette.MAROON)

        val goalTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 13.5f
        }
        canvas.drawText(
            "${intFormat.format(data.settings.totalTargetMalas)} Mala Sankalpa",
            left + 16f,
            topY + 21f,
            goalTitlePaint
        )

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.5f
        }
        canvas.drawText(
            "Daily Target: ${data.settings.dailyTargetMalas} malas  •  ${data.settings.beadsPerMala} beads/mala",
            left + 16f,
            topY + 34f,
            subPaint
        )

        val metricLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8f
        }
        val metricValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 11f
        }
        canvas.drawText("Completed", left + 16f, topY + 50f, metricLabelPaint)
        canvas.drawText("${intFormat.format(data.totalMalas)} malas", left + 16f, topY + 63f, metricValuePaint)

        canvas.drawText("Remaining", left + 135f, topY + 50f, metricLabelPaint)
        canvas.drawText("${intFormat.format(data.remainingMalas)} malas", left + 135f, topY + 63f, metricValuePaint)

        // Goal progress ring on right
        val ringCenterX = goalRect.right - 44f
        val ringCenterY = topY + goalHeight / 2f
        val ringRadius = 25f
        val ringRect = RectF(
            ringCenterX - ringRadius,
            ringCenterY - ringRadius,
            ringCenterX + ringRadius,
            ringCenterY + ringRadius
        )
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.BORDER
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
        }
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(ringRect, 0f, 360f, false, trackPaint)
        val sweep = (data.goalPercent / 100f).coerceIn(0f, 1f) * 360f
        canvas.drawArc(ringRect, -90f, sweep, false, progPaint)

        val ringTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            String.format(Locale.US, "%.1f%%", data.goalPercent),
            ringCenterX,
            ringCenterY + 3.5f,
            ringTextPaint
        )

        // 2. Four KPI Cards (50f)
        val kpiTop = topY + goalHeight + 8f
        val kpiGap = 8f
        val kpiW = (width - kpiGap * 3f) / 4f
        val kpiItems = listOf(
            "Days Logged" to intFormat.format(data.entries.size),
            "Total Malas" to intFormat.format(data.totalMalas),
            "Total Mantras" to intFormat.format(data.totalMantras),
            "Daily Average" to String.format(Locale.US, "%.1f malas", data.dailyAvgMalas)
        )
        val kpiTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8f
        }
        val kpiValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 13f
        }
        kpiItems.forEachIndexed { idx, (label, value) ->
            val boxLeft = left + idx * (kpiW + kpiGap)
            val boxRect = RectF(boxLeft, kpiTop, boxLeft + kpiW, kpiTop + 50f)
            drawPaperCard(canvas, boxRect, Palette.SHEET, Palette.BORDER)
            canvas.drawText(label, boxLeft + 10f, kpiTop + 17f, kpiTitlePaint)
            canvas.drawText(value, boxLeft + 10f, kpiTop + 38f, kpiValuePaint)
        }

        // 3. Target Hit Rate Bar (28f)
        val hitTop = kpiTop + 50f + 6f
        val hitRect = RectF(left, hitTop, left + width, hitTop + 28f)
        drawPaperCard(canvas, hitRect, Palette.SHEET, Palette.BORDER)

        val hitLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8.5f
        }
        canvas.drawText(
            "Target Hit Rate: ${data.targetMetDays} of ${data.entries.size} days met target (${String.format(Locale.US, "%.1f%%", data.hitRatePercent)})",
            left + 10f,
            hitTop + 13f,
            hitLabelPaint
        )

        val barLeft = left + 10f
        val barRight = hitRect.right - 10f
        val barRect = RectF(barLeft, hitTop + 18f, barRight, hitTop + 23f)
        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.RULE }
        canvas.drawRoundRect(barRect, 2.5f, 2.5f, barBgPaint)

        val hitFraction = (data.hitRatePercent / 100f).coerceIn(0f, 1f)
        val fillRight = barLeft + (barRight - barLeft) * hitFraction
        if (fillRight > barLeft) {
            val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.KUMKUM }
            canvas.drawRoundRect(RectF(barLeft, hitTop + 18f, fillRight, hitTop + 23f), 2.5f, 2.5f, barFillPaint)
        }
    }

    private fun drawDailyChart(canvas: Canvas, data: SadhnaPdfReportData, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val width = SadhnaPdfConstants.CONTENT_WIDTH
        val rect = RectF(left, topY, left + width, topY + SadhnaPdfConstants.CHART_SECTION_HEIGHT)
        drawPaperCard(canvas, rect, Palette.SHEET, Palette.BORDER)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 11f
        }
        canvas.drawText("Daily Malas Trend", left + 12f, topY + 18f, titlePaint)

        // Legend on top-right
        val legendPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 7.8f
        }
        val dotKumkum = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.KUMKUM }
        val dotAmber = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.AMBER }
        val legendRight = rect.right - 12f
        canvas.drawText("Target (${data.settings.dailyTargetMalas})", legendRight - 46f, topY + 17f, legendPaint)
        val legendDash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
        }
        canvas.drawLine(legendRight - 64f, topY + 14.5f, legendRight - 50f, topY + 14.5f, legendDash)

        canvas.drawCircle(legendRight - 108f, topY + 14.5f, 3f, dotAmber)
        canvas.drawText("Partial", legendRight - 102f, topY + 17f, legendPaint)

        canvas.drawCircle(legendRight - 166f, topY + 14.5f, 3f, dotKumkum)
        canvas.drawText("Target Met", legendRight - 160f, topY + 17f, legendPaint)

        val points = data.chronologicalChartEntries
        if (points.isEmpty()) return

        val plotLeft = left + 36f
        val plotRight = rect.right - 14f
        val plotTop = topY + 30f
        val plotBottom = topY + 142f
        val plotWidth = plotRight - plotLeft
        val plotHeight = plotBottom - plotTop

        val maxMalas = max(
            data.settings.dailyTargetMalas,
            points.maxOfOrNull { it.malasCompleted } ?: data.settings.dailyTargetMalas
        ).coerceAtLeast(1)
        val yMax = ((maxMalas + 2) / 2f).roundToInt() * 2f

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.RULE
            strokeWidth = 0.8f
        }
        val axisLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_MUTED
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 7.5f
            textAlign = Paint.Align.RIGHT
        }

        // Y-axis gridlines (0, mid, max)
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = plotBottom - frac * plotHeight
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint)
            val tickVal = (yMax * frac).roundToInt()
            canvas.drawText(tickVal.toString(), plotLeft - 5f, y + 3f, axisLabelPaint)
        }

        // Bars
        val count = points.size
        val step = plotWidth / count.toFloat()
        val barW = (step * 0.66f).coerceIn(2f, 16f)
        val corner = if (barW >= 5f) 2f else 0f

        points.forEachIndexed { idx, entry ->
            val frac = (entry.malasCompleted.toFloat() / yMax).coerceIn(0f, 1f)
            val barH = frac * plotHeight
            val centerX = plotLeft + (idx + 0.5f) * step
            val barLeft = centerX - barW / 2f
            val barRight = centerX + barW / 2f
            val barTop = plotBottom - barH
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (entry.targetStatus == SadhnaStatus.TARGET_MET) Palette.KUMKUM else Palette.AMBER
            }
            if (barH > 0.5f) {
                canvas.drawRoundRect(RectF(barLeft, barTop, barRight, plotBottom), corner, corner, barPaint)
            }
        }

        // Target dashed line on top of bars
        val targetFrac = (data.settings.dailyTargetMalas.toFloat() / yMax).coerceIn(0f, 1f)
        val targetY = plotBottom - targetFrac * plotHeight
        val targetLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            alpha = 180
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        canvas.drawLine(plotLeft, targetY, plotRight, targetY, targetLinePaint)

        // X-axis date ticks (up to 7 evenly spaced labels)
        val xLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_MUTED
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 7.2f
            textAlign = Paint.Align.CENTER
        }
        val tickIndices = selectChartTickIndices(count, maxTicks = 7)
        tickIndices.forEach { idx ->
            val centerX = plotLeft + (idx + 0.5f) * step
            val label = runCatching {
                LocalDate.parse(points[idx].date).format(axisDateFmt)
            }.getOrDefault(points[idx].date.takeLast(5))
            val clampedX = centerX.coerceIn(plotLeft + 14f, plotRight - 14f)
            canvas.drawText(label, clampedX, plotBottom + 13f, xLabelPaint)
        }
    }

    private fun drawSectionTitle(canvas: Canvas, title: String, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 11.5f
        }
        canvas.drawText(title, left, topY + 15f, paint)
    }

    private fun drawMonthlyTableHeader(canvas: Canvas, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + SadhnaPdfConstants.TABLE_HEADER_HEIGHT

        val bg = Paint().apply { color = Palette.PARCHMENT }
        val border = Paint().apply {
            color = Palette.BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRect(left, topY, right, bottom, bg)
        canvas.drawRect(left, topY, right, bottom, border)

        val hPaintLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8f
        }
        val hPaintRight = TextPaint(hPaintLeft).apply { textAlign = Paint.Align.RIGHT }
        val baseY = topY + 14.5f

        canvas.drawText("Month", left + 10f, baseY, hPaintLeft)
        canvas.drawText("Days", left + 222f, baseY, hPaintRight)
        canvas.drawText("Target Met", left + 297f, baseY, hPaintRight)
        canvas.drawText("Total Malas", left + 372f, baseY, hPaintRight)
        canvas.drawText("Total Mantras", left + 457f, baseY, hPaintRight)
        canvas.drawText("Hit Rate", left + 521f, baseY, hPaintRight)
    }

    private fun drawMonthlyRow(canvas: Canvas, row: PdfPageBlock.MonthlyRow, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + row.height
        val s = row.summary

        if (row.isAlternate) {
            val altPaint = Paint().apply { color = Palette.SHEET }
            canvas.drawRect(left, topY, right, bottom, altPaint)
        }
        val rulePaint = Paint().apply {
            color = Palette.RULE
            strokeWidth = 0.6f
        }
        canvas.drawLine(left, bottom, right, bottom, rulePaint)

        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8.5f
        }
        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        val accentRightPaint = TextPaint(rightPaint).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val baseY = topY + 14.5f

        canvas.drawText(s.monthLabel, left + 10f, baseY, leftPaint)
        canvas.drawText(intFormat.format(s.daysLogged), left + 222f, baseY, rightPaint)
        canvas.drawText(intFormat.format(s.targetMetDays), left + 297f, baseY, rightPaint)
        canvas.drawText(intFormat.format(s.totalMalas), left + 372f, baseY, accentRightPaint)
        canvas.drawText(intFormat.format(s.totalMantras), left + 457f, baseY, rightPaint)
        canvas.drawText(String.format(Locale.US, "%.1f%%", s.hitRatePercent), left + 521f, baseY, rightPaint)
    }

    private fun drawLedgerTableHeader(canvas: Canvas, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + SadhnaPdfConstants.TABLE_HEADER_HEIGHT

        val bg = Paint().apply { color = Palette.PARCHMENT }
        val border = Paint().apply {
            color = Palette.BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRect(left, topY, right, bottom, bg)
        canvas.drawRect(left, topY, right, bottom, border)

        val hLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8f
        }
        val hRight = TextPaint(hLeft).apply { textAlign = Paint.Align.RIGHT }
        val hCenter = TextPaint(hLeft).apply { textAlign = Paint.Align.CENTER }
        val baseY = topY + 14.5f

        canvas.drawText("Day", left + 10f, baseY, hLeft)
        canvas.drawText("Date", left + 42f, baseY, hLeft)
        canvas.drawText("Weekday", left + 114f, baseY, hLeft)
        canvas.drawText("Mantra", left + 172f, baseY, hLeft)
        canvas.drawText("Guru", left + 286f, baseY, hLeft)
        canvas.drawText("Malas", left + 414f, baseY, hRight)
        canvas.drawText("Mantras", left + 462f, baseY, hRight)
        canvas.drawText("Status", left + 498f, baseY, hCenter)
    }

    private fun drawLedgerRow(canvas: Canvas, row: PdfPageBlock.LedgerRow, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val bottom = topY + row.height
        val e = row.entry
        val isMet = e.targetStatus == SadhnaStatus.TARGET_MET

        if (row.isAlternate) {
            val altPaint = Paint().apply { color = Palette.SHEET }
            canvas.drawRect(left, topY, right, bottom, altPaint)
        }

        val stripPaint = Paint().apply {
            color = if (isMet) Palette.KUMKUM else Palette.AMBER
        }
        canvas.drawRect(left, topY + 2f, left + 2.5f, bottom - 2f, stripPaint)

        val rulePaint = Paint().apply {
            color = Palette.RULE
            strokeWidth = 0.6f
        }
        canvas.drawLine(left, bottom, right, bottom, rulePaint)

        val primaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_PRIMARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.2f
        }
        val secondaryPaint = TextPaint(primaryPaint).apply {
            color = Palette.INK_SECONDARY
        }
        val dayBadgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.BADGE_TEXT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 7.6f
            textAlign = Paint.Align.CENTER
        }
        val malasPaint = TextPaint(primaryPaint).apply {
            color = Palette.MAROON
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val mantrasPaint = TextPaint(secondaryPaint).apply {
            textAlign = Paint.Align.RIGHT
        }

        val baseY = topY + 15f

        // Day pill
        val dayPill = RectF(left + 6f, topY + 4.5f, left + 36f, bottom - 4.5f)
        val dayPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.BADGE_BG }
        canvas.drawRoundRect(dayPill, 4f, 4f, dayPillPaint)
        canvas.drawText("#${e.dayNumber}", dayPill.centerX(), baseY - 0.5f, dayBadgePaint)

        canvas.drawText(formatDisplayDate(e.date), left + 42f, baseY, primaryPaint)
        canvas.drawText(ellipsize(e.dayOfWeek, secondaryPaint, 54f), left + 114f, baseY, secondaryPaint)
        canvas.drawText(ellipsize(e.mantra, primaryPaint, 108f), left + 172f, baseY, primaryPaint)
        canvas.drawText(ellipsize(e.guru, secondaryPaint, 92f), left + 286f, baseY, secondaryPaint)
        canvas.drawText(intFormat.format(e.malasCompleted), left + 414f, baseY, malasPaint)
        canvas.drawText(intFormat.format(e.totalMantras), left + 462f, baseY, mantrasPaint)

        // Status pill
        val pillRect = RectF(left + 468f, topY + 4.5f, right - 4f, bottom - 4.5f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMet) Palette.KUMKUM_BG else Palette.AMBER_BG
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMet) Palette.KUMKUM else Palette.AMBER
            alpha = 95
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val pillText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMet) Palette.KUMKUM_TEXT else Palette.AMBER_TEXT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 7.3f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawRoundRect(pillRect, 4f, 4f, pillBg)
        canvas.drawRoundRect(pillRect, 4f, 4f, pillBorder)
        canvas.drawText(e.targetStatus, pillRect.centerX(), baseY - 0.5f, pillText)
    }

    private fun drawEmptyNotice(canvas: Canvas, topY: Float) {
        val left = SadhnaPdfConstants.MARGIN_H
        val rect = RectF(left, topY, left + SadhnaPdfConstants.CONTENT_WIDTH, topY + SadhnaPdfConstants.EMPTY_NOTICE_HEIGHT)
        drawPaperCard(canvas, rect, Palette.SHEET, Palette.BORDER)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "No Sadhna entries matched the selected export filters.",
            rect.centerX(),
            rect.centerY() + 3.5f,
            textPaint
        )
    }

    private fun drawFooter(
        canvas: Canvas,
        data: SadhnaPdfReportData,
        pageNumber: Int,
        totalPages: Int
    ) {
        val left = SadhnaPdfConstants.MARGIN_H
        val right = left + SadhnaPdfConstants.CONTENT_WIDTH
        val ruleY = SadhnaPdfConstants.PAGE_HEIGHT - 36f
        val textY = SadhnaPdfConstants.PAGE_HEIGHT - 20f

        val rulePaint = Paint().apply {
            color = Palette.BORDER
            strokeWidth = 0.8f
        }
        canvas.drawLine(left, ruleY, right, ruleY, rulePaint)

        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_MUTED
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 7.5f
        }
        canvas.drawText(
            "Generated ${data.generatedDate.format(shortDateFmt)} • ${data.scope.label}",
            left,
            textY,
            leftPaint
        )

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            SadhnaPdfConstants.FOOTER_BRAND,
            SadhnaPdfConstants.PAGE_WIDTH / 2f,
            textY,
            brandPaint
        )

        val pagePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Palette.INK_SECONDARY
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 7.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "Page $pageNumber of $totalPages",
            right,
            textY,
            pagePaint
        )
    }

    private fun drawPaperCard(
        canvas: Canvas,
        rect: RectF,
        fillColor: Int,
        borderColor: Int,
        accentStripColor: Int? = null
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(rect, 7f, 7f, fillPaint)
        if (accentStripColor != null) {
            val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentStripColor }
            val stripRect = RectF(rect.left, rect.top, rect.left + 4f, rect.bottom)
            canvas.drawRoundRect(stripRect, 4f, 4f, stripPaint)
        }
        canvas.drawRoundRect(rect, 7f, 7f, borderPaint)
    }

    private fun drawLotusEmblem(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            strokeJoin = Paint.Join.ROUND
        }
        val centerPetal = Path().apply {
            moveTo(cx, cy - 11f)
            quadTo(cx + 5.5f, cy - 2f, cx, cy + 7f)
            quadTo(cx - 5.5f, cy - 2f, cx, cy - 11f)
            close()
        }
        val leftPetal = Path().apply {
            moveTo(cx - 10f, cy - 6f)
            quadTo(cx - 2f, cy - 3f, cx - 1f, cy + 7f)
            quadTo(cx - 9f, cy + 3f, cx - 10f, cy - 6f)
            close()
        }
        val rightPetal = Path().apply {
            moveTo(cx + 10f, cy - 6f)
            quadTo(cx + 2f, cy - 3f, cx + 1f, cy + 7f)
            quadTo(cx + 9f, cy + 3f, cx + 10f, cy - 6f)
            close()
        }
        canvas.drawPath(centerPetal, paint)
        canvas.drawPath(leftPetal, paint)
        canvas.drawPath(rightPetal, paint)
        canvas.drawLine(cx - 11f, cy + 9.5f, cx + 11f, cy + 9.5f, paint)
    }

    private fun selectChartTickIndices(count: Int, maxTicks: Int): List<Int> {
        if (count <= 0) return emptyList()
        if (count <= maxTicks) return (0 until count).toList()
        val result = linkedSetOf(0)
        val step = (count - 1).toFloat() / (maxTicks - 1).toFloat()
        for (i in 1 until maxTicks - 1) {
            result.add((i * step).roundToInt().coerceIn(0, count - 1))
        }
        result.add(count - 1)
        return result.toList()
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private fun formatDisplayDate(isoDate: String): String {
        return runCatching { LocalDate.parse(isoDate).format(shortDateFmt) }
            .getOrDefault(isoDate)
    }
}
