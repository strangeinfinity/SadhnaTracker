package com.sadhna.tracker.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.pdf.PdfExportScope
import com.sadhna.tracker.data.pdf.PdfSortOrder
import com.sadhna.tracker.data.pdf.SadhnaPdfConstants
import com.sadhna.tracker.data.pdf.SadhnaPdfOptions
import com.sadhna.tracker.data.pdf.SadhnaPdfRenderer
import com.sadhna.tracker.data.pdf.planPdfPages
import com.sadhna.tracker.data.pdf.preparePdfReportData
import com.sadhna.tracker.ui.theme.SadhnaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfExportDialog(
    settings: SadhnaSettingsEntity,
    allLogs: List<SadhnaLogEntity>,
    initialScope: PdfExportScope = PdfExportScope.ALL,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSavePdf: (SadhnaPdfOptions) -> Unit,
    onSharePdf: (SadhnaPdfOptions) -> Unit
) {
    val colors = SadhnaTheme.colors
    var options by remember(initialScope) {
        mutableStateOf(SadhnaPdfOptions(scope = initialScope))
    }
    var pageIndex by remember { mutableIntStateOf(0) }

    val reportData = remember(settings, allLogs, options) {
        preparePdfReportData(settings = settings, allLogs = allLogs, options = options)
    }
    val pagePlans = remember(reportData, options) {
        planPdfPages(data = reportData, options = options)
    }
    val safePageIndex = pageIndex.coerceIn(0, (pagePlans.size - 1).coerceAtLeast(0))
    if (safePageIndex != pageIndex) {
        pageIndex = safePageIndex
    }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingPreview by remember { mutableStateOf(true) }

    LaunchedEffect(reportData, pagePlans, safePageIndex) {
        isRenderingPreview = true
        val targetPlan = pagePlans[safePageIndex]
        val rendered = withContext(Dispatchers.Default) {
            SadhnaPdfRenderer.renderPreviewBitmap(
                data = reportData,
                pagePlan = targetPlan,
                scale = 1.6f
            )
        }
        previewBitmap = rendered
        isRenderingPreview = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.paperSheet,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.headerBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = colors.headerGoldRule,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Export PDF Report",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.headerContent
                            )
                            Text(
                                text = "A4 Portrait • ${reportData.entries.size} entries • ${pagePlans.size} ${if (pagePlans.size == 1) "page" else "pages"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.headerGoldRule
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.headerContent
                        )
                    }
                }
                HorizontalDivider(color = colors.headerGoldRule, thickness = 1.5.dp)

                // Scrollable preview & options
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live A4 Page Preview Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.paperCanvas)
                            .border(1.dp, colors.paperBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Live A4 Preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (safePageIndex > 0) pageIndex = safePageIndex - 1 },
                                    enabled = safePageIndex > 0,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Previous page",
                                        tint = if (safePageIndex > 0) colors.primaryAccent else colors.inkMuted
                                    )
                                }
                                Text(
                                    text = "Page ${safePageIndex + 1} / ${pagePlans.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkPrimary
                                )
                                IconButton(
                                    onClick = {
                                        if (safePageIndex < pagePlans.lastIndex) pageIndex = safePageIndex + 1
                                    },
                                    enabled = safePageIndex < pagePlans.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Next page",
                                        tint = if (safePageIndex < pagePlans.lastIndex) colors.primaryAccent else colors.inkMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.74f)
                                .aspectRatio(
                                    SadhnaPdfConstants.PAGE_WIDTH.toFloat() /
                                        SadhnaPdfConstants.PAGE_HEIGHT.toFloat()
                                )
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, colors.paperBorder, RoundedCornerShape(4.dp))
                                .background(androidx.compose.ui.graphics.Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            previewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF A4 page preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isRenderingPreview && previewBitmap == null) {
                                CircularProgressIndicator(
                                    color = colors.primaryAccent,
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }

                    // Scope Selector
                    OptionSectionTitle("Entries to Include")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PdfExportScope.entries.forEach { scope ->
                            PdfOptionPill(
                                label = scope.label,
                                selected = options.scope == scope,
                                onClick = {
                                    pageIndex = 0
                                    options = options.copy(scope = scope)
                                }
                            )
                        }
                    }

                    // Sort Order Selector
                    OptionSectionTitle("Entry Order")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PdfSortOrder.entries.forEach { order ->
                            PdfOptionPill(
                                label = order.label,
                                selected = options.sortOrder == order,
                                onClick = {
                                    pageIndex = 0
                                    options = options.copy(sortOrder = order)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Sections Checklist
                    OptionSectionTitle("Report Sections")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PdfSectionToggleChip(
                                label = "Goal & KPIs",
                                checked = options.includeOverviewAndKpis,
                                onToggle = {
                                    pageIndex = 0
                                    options = options.copy(includeOverviewAndKpis = !options.includeOverviewAndKpis)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PdfSectionToggleChip(
                                label = "Trend Chart",
                                checked = options.includeDailyChart,
                                onToggle = {
                                    pageIndex = 0
                                    options = options.copy(includeDailyChart = !options.includeDailyChart)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PdfSectionToggleChip(
                                label = "Monthly Summary",
                                checked = options.includeMonthlySummary,
                                onToggle = {
                                    pageIndex = 0
                                    options = options.copy(includeMonthlySummary = !options.includeMonthlySummary)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PdfSectionToggleChip(
                                label = "Entry Ledger",
                                checked = options.includeEntryLedger,
                                onToggle = {
                                    pageIndex = 0
                                    options = options.copy(includeEntryLedger = !options.includeEntryLedger)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.paperBorder, thickness = 1.dp)

                // Footer Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSharePdf(options) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", color = colors.primaryAccent)
                    }

                    Button(
                        onClick = { onSavePdf(options) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.actionButtonBg,
                            contentColor = colors.actionButtonText
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = SadhnaTheme.colors.inkSecondary
    )
}

@Composable
private fun PdfOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.actionButtonBg else colors.paperCanvas)
            .border(
                width = 1.dp,
                color = if (selected) colors.actionButtonBg else colors.paperBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.actionButtonText else colors.inkSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun PdfSectionToggleChip(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) colors.primaryContainer else colors.paperCanvas)
            .border(
                width = 1.dp,
                color = if (checked) colors.primaryAccent.copy(alpha = 0.5f) else colors.paperBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) colors.primaryAccent else colors.paperSheet)
                .border(
                    1.dp,
                    if (checked) colors.primaryAccent else colors.paperBorder,
                    RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.actionButtonText,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (checked) colors.onPrimaryContainer else colors.inkSecondary,
            maxLines = 1
        )
    }
}
