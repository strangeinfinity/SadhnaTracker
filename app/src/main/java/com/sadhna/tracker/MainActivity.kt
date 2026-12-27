package com.sadhna.tracker

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sadhna.tracker.data.local.ThemeMode
import com.sadhna.tracker.data.pdf.PdfExportScope
import com.sadhna.tracker.data.pdf.SadhnaPdfOptions
import com.sadhna.tracker.data.pdf.SadhnaPdfRenderer
import com.sadhna.tracker.data.pdf.preparePdfReportData
import com.sadhna.tracker.ui.components.PdfExportDialog
import com.sadhna.tracker.ui.components.SettingsDialog
import com.sadhna.tracker.ui.state.HistoryFilter
import com.sadhna.tracker.ui.screens.DashboardScreen
import com.sadhna.tracker.ui.screens.HistoryScreen
import com.sadhna.tracker.ui.screens.QuickLogScreen
import com.sadhna.tracker.ui.theme.DarkPaperColors
import com.sadhna.tracker.ui.theme.LightPaperColors
import com.sadhna.tracker.ui.theme.SadhnaTheme
import com.sadhna.tracker.ui.theme.SadhnaTrackerTheme
import com.sadhna.tracker.ui.viewmodel.SadhnaViewModel
import com.sadhna.tracker.ui.viewmodel.UiMessageEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate

private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

private enum class SadhnaTab(
    val label: String,
    @param:DrawableRes val iconRes: Int
) {
    DASHBOARD("Dashboard", R.drawable.ic_nav_dashboard),
    QUICK_LOG("Quick Log", R.drawable.ic_nav_log),
    HISTORY("History", R.drawable.ic_nav_history)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SadhnaApplication
        setContent {
            val sadhnaViewModel: SadhnaViewModel = viewModel(
                factory = SadhnaViewModel.Factory(
                    repository = app.repository,
                    themePreferences = app.themePreferences
                )
            )
            val uiState by sadhnaViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(useDark) {
                val activeColors = if (useDark) DarkPaperColors else LightPaperColors
                val navStyle = if (useDark) {
                    SystemBarStyle.dark(activeColors.paperSheet.toArgb())
                } else {
                    SystemBarStyle.light(
                        activeColors.paperSheet.toArgb(),
                        activeColors.paperSheet.toArgb()
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(activeColors.headerBg.toArgb()),
                    navigationBarStyle = navStyle
                )
            }

            SadhnaTrackerTheme(themeMode = uiState.themeMode) {
                SadhnaTrackerApp(viewModel = sadhnaViewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SadhnaTrackerApp(viewModel: SadhnaViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SadhnaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val stateHolder = rememberSaveableStateHolder()

    var activeTab by rememberSaveable { mutableStateOf(SadhnaTab.DASHBOARD) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var pdfExportInitialScope by remember { mutableStateOf<PdfExportScope?>(null) }
    var pendingPdfOptions by remember { mutableStateOf<SadhnaPdfOptions?>(null) }
    var isPdfBusy by remember { mutableStateOf(false) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val options = pendingPdfOptions ?: SadhnaPdfOptions()
        pendingPdfOptions = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isPdfBusy = true
            val result = runCatching {
                val reportData = withContext(Dispatchers.Default) {
                    preparePdfReportData(
                        settings = uiState.settings,
                        allLogs = uiState.allLogsDescending,
                        options = options
                    )
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        SadhnaPdfRenderer.exportToStream(reportData, options, out)
                    } ?: error("Unable to write to destination PDF file.")
                }
            }
            isPdfBusy = false
            result
                .onSuccess { pages ->
                    pdfExportInitialScope = null
                    viewModel.notifyMessage(
                        "Exported A4 PDF (${pages.size} ${if (pages.size == 1) "page" else "pages"})"
                    )
                }
                .onFailure { err ->
                    viewModel.notifyMessage("PDF export failed: ${err.message}")
                }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = withContext(Dispatchers.IO) {
                readBoundedText(context.contentResolver, uri, MAX_IMPORT_BYTES)
            }
            readResult
                .onSuccess { rawJson -> viewModel.importBackupJson(rawJson) }
                .onFailure { err -> viewModel.notifyMessage("Import failed: ${err.message}") }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val exportResult = runCatching {
                val payload = viewModel.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(payload)
                    } ?: error("Unable to write to destination file.")
                }
            }
            exportResult
                .onSuccess {
                    viewModel.notifyMessage("Exported Sadhna backup JSON")
                }
                .onFailure { err ->
                    viewModel.notifyMessage("Export failed: ${err.message}")
                }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiMessageEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiMessageEvent.ShowUndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted entry for ${event.deletedLog.date}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.deletedLog)
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentSettings = uiState.settings,
            currentThemeMode = uiState.themeMode,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onDismiss = { showSettingsDialog = false },
            onSave = { updated -> viewModel.updateSettings(updated) }
        )
    }

    pdfExportInitialScope?.let { initialScope ->
        PdfExportDialog(
            settings = uiState.settings,
            allLogs = uiState.allLogsDescending,
            initialScope = initialScope,
            isBusy = isPdfBusy,
            onDismiss = { if (!isPdfBusy) pdfExportInitialScope = null },
            onSavePdf = { options ->
                pendingPdfOptions = options
                pdfExportLauncher.launch("sadhna-tracker-${LocalDate.now()}.pdf")
            },
            onSharePdf = { options ->
                scope.launch {
                    isPdfBusy = true
                    val shareResult = runCatching {
                        val fileName = "sadhna-tracker-${LocalDate.now()}.pdf"
                        val pdfFile = withContext(Dispatchers.IO) {
                            val reportData = preparePdfReportData(
                                settings = uiState.settings,
                                allLogs = uiState.allLogsDescending,
                                options = options
                            )
                            SadhnaPdfRenderer.exportToCacheFile(
                                context = context,
                                data = reportData,
                                options = options,
                                fileName = fileName
                            )
                        }
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            pdfFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Sadhna Tracker Report")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Share Sadhna PDF")
                        )
                    }
                    isPdfBusy = false
                    shareResult.onFailure { err ->
                        viewModel.notifyMessage("PDF share failed: ${err.message}")
                    }
                }
            }
        )
    }

    val launchImport = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }
    val launchExport = {
        exportLauncher.launch("sadhna-tracker-${LocalDate.now()}.json")
    }

    Scaffold(
        containerColor = colors.paperCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_lotus),
                                contentDescription = null,
                                tint = colors.headerGoldRule,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.headerBg,
                        titleContentColor = colors.headerContent,
                        actionIconContentColor = colors.headerContent
                    ),
                    actions = {
                        IconButton(onClick = { viewModel.cycleThemeMode() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_theme_mode),
                                contentDescription = "Switch Theme",
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { showSettingsDialog = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_sliders),
                                contentDescription = "Settings",
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Import or Export JSON"
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = colors.paperSheet
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Import JSON (.json)",
                                            color = colors.inkPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_import_tray),
                                            contentDescription = null,
                                            tint = colors.primaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        launchImport()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Export JSON (.json)",
                                            color = colors.inkPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_export_tray),
                                            contentDescription = null,
                                            tint = colors.primaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        launchExport()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Export PDF Report (.pdf)",
                                            color = colors.inkPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = colors.primaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        pdfExportInitialScope = PdfExportScope.ALL
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = colors.headerGoldRule, thickness = 1.5.dp)
            }
        },
        bottomBar = {
            PaperBottomDock(
                activeTab = activeTab,
                onSelectTab = { activeTab = it }
            )
        }
    ) { innerPadding ->
        Crossfade(
            targetState = activeTab,
            animationSpec = tween(durationMillis = 180),
            label = "tab_crossfade",
            modifier = Modifier.padding(innerPadding)
        ) { tab ->
            stateHolder.SaveableStateProvider(key = tab.name) {
                when (tab) {
                    SadhnaTab.DASHBOARD -> DashboardScreen(
                        uiState = uiState,
                        onImportJsonClick = launchImport,
                        onQuickLogClick = { activeTab = SadhnaTab.QUICK_LOG }
                    )
                    SadhnaTab.QUICK_LOG -> QuickLogScreen(
                        uiState = uiState,
                        onSaveManualLog = { date, mantra, guru, malas ->
                            viewModel.saveManualLog(date, mantra, guru, malas)
                        }
                    )
                    SadhnaTab.HISTORY -> HistoryScreen(
                        uiState = uiState,
                        onSelectFilter = { viewModel.setHistoryFilter(it) },
                        onExportPdfClick = {
                            pdfExportInitialScope = when (uiState.historyFilter) {
                                HistoryFilter.ALL -> PdfExportScope.ALL
                                HistoryFilter.TARGET_MET -> PdfExportScope.TARGET_MET
                                HistoryFilter.PARTIAL -> PdfExportScope.PARTIAL
                            }
                        },
                        onUpdateLog = { date, mantra, guru, malas, dayNumber, oldDate ->
                            viewModel.saveManualLog(
                                date = date,
                                mantra = mantra,
                                guru = guru,
                                malasCompleted = malas,
                                explicitDayNumber = dayNumber,
                                replacingOldDate = oldDate
                            )
                        },
                        onDeleteLog = { viewModel.deleteLog(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PaperBottomDock(
    activeTab: SadhnaTab,
    onSelectTab: (SadhnaTab) -> Unit
) {
    val colors = SadhnaTheme.colors
    Surface(
        color = colors.paperSheet,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 6.dp)
        ) {
            HorizontalDivider(color = colors.paperBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SadhnaTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) colors.primaryAccent else Color.Transparent)
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = tab.label,
                            tint = if (selected) colors.primaryAccent else colors.inkMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.primaryAccent else colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

private fun readBoundedText(
    resolver: ContentResolver,
    uri: Uri,
    maxBytes: Int
): Result<String> = runCatching {
    val input = resolver.openInputStream(uri)
        ?: error("Unable to open selected file.")
    input.use { stream ->
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var totalRead = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            totalRead += read
            require(totalRead <= maxBytes) {
                "File is larger than ${maxBytes / (1024 * 1024)} MB."
            }
            out.write(buffer, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    }
}
