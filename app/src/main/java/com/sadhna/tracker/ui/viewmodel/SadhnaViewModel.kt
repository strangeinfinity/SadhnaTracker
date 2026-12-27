package com.sadhna.tracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.data.local.ThemeMode
import com.sadhna.tracker.data.local.ThemePreferences
import com.sadhna.tracker.data.repository.SadhnaRepository
import com.sadhna.tracker.ui.state.ChartBarPoint
import com.sadhna.tracker.ui.state.DashboardKpis
import com.sadhna.tracker.ui.state.HistoryFilter
import com.sadhna.tracker.ui.state.SadhnaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface UiMessageEvent {
    data class ShowMessage(val text: String) : UiMessageEvent
    data class ShowUndoDelete(val deletedLog: SadhnaLogEntity) : UiMessageEvent
}

class SadhnaViewModel(
    private val repository: SadhnaRepository,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private val historyFilterFlow = MutableStateFlow(HistoryFilter.ALL)
    private val themeModeFlow = MutableStateFlow(themePreferences.load())
    private val busyFlow = MutableStateFlow(false)
    private val chartDateFormatter = DateTimeFormatter.ofPattern("MM/dd")

    private val _events = MutableSharedFlow<UiMessageEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiMessageEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SadhnaUiState> = combine(
        repository.settingsFlow,
        repository.logsFlow,
        historyFilterFlow,
        themeModeFlow,
        busyFlow
    ) { settings, logsDescending, filter, themeMode, busy ->
        val chronological = logsDescending.sortedWith(
            compareBy<SadhnaLogEntity> { it.date }.thenBy { it.dayNumber }
        )

        val chartPoints = chronological.map { log ->
            val shortDate = runCatching {
                LocalDate.parse(log.date).format(chartDateFormatter)
            }.getOrDefault(log.date.takeLast(5))
            ChartBarPoint(
                date = log.date,
                shortDate = shortDate,
                shortDayOfWeek = log.dayOfWeek.take(3),
                dayNumber = log.dayNumber,
                malasCompleted = log.malasCompleted,
                totalMantras = log.totalMantras,
                targetStatus = log.targetStatus
            )
        }

        val totalDays = logsDescending.size
        val totalMalas = logsDescending.sumOf { it.malasCompleted }
        val totalMantras = logsDescending.sumOf { it.totalMantras.toLong() }
        val targetTotal = settings.totalTargetMalas.coerceAtLeast(1)
        val remainingMalas = (targetTotal - totalMalas).coerceAtLeast(0)
        val goalPercent = (totalMalas.toFloat() / targetTotal.toFloat()) * 100f
        val goalFraction = (totalMalas.toFloat() / targetTotal.toFloat()).coerceIn(0f, 1f)
        val dailyAvg = if (totalDays > 0) totalMalas.toFloat() / totalDays.toFloat() else 0f
        val targetMetDays = logsDescending.count { it.targetStatus == SadhnaStatus.TARGET_MET }
        val hitRate = if (totalDays > 0) (targetMetDays.toFloat() / totalDays.toFloat()) * 100f else 0f

        val filtered = when (filter) {
            HistoryFilter.ALL -> logsDescending
            HistoryFilter.TARGET_MET -> logsDescending.filter { it.targetStatus == SadhnaStatus.TARGET_MET }
            HistoryFilter.PARTIAL -> logsDescending.filter { it.targetStatus != SadhnaStatus.TARGET_MET }
        }

        val mantraOptions = buildList {
            add(settings.defaultMantra)
            addAll(logsDescending.map { it.mantra })
            addAll(
                listOf(
                    "My Mantra",
                    "Om",
                    "Om Namah Shivaya",
                    "Gayatri Mantra",
                    "Om Namo Bhagavate Vasudevaya"
                )
            )
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        val guruOptions = buildList {
            add(settings.defaultGuru)
            addAll(logsDescending.map { it.guru })
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        SadhnaUiState(
            settings = settings,
            themeMode = themeMode,
            allLogsDescending = logsDescending,
            chartPoints = chartPoints,
            filteredLogs = filtered,
            historyFilter = filter,
            kpis = DashboardKpis(
                totalDaysLogged = totalDays,
                totalMalas = totalMalas,
                remainingMalas = remainingMalas,
                goalProgressFraction = goalFraction,
                goalPercent = goalPercent,
                totalMantras = totalMantras,
                dailyAverageMalas = dailyAvg,
                targetMetDays = targetMetDays,
                targetHitRatePercent = hitRate
            ),
            mantraOptions = mantraOptions,
            guruOptions = guruOptions,
            isImportingOrExporting = busy,
            isLoaded = true
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SadhnaUiState(themeMode = themePreferences.load())
        )

    fun setHistoryFilter(filter: HistoryFilter) {
        historyFilterFlow.value = filter
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferences.save(mode)
        themeModeFlow.value = mode
    }

    fun cycleThemeMode() {
        val next = when (themeModeFlow.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        _events.tryEmit(UiMessageEvent.ShowMessage("Theme: ${next.label}"))
    }

    fun saveManualLog(
        date: LocalDate,
        mantra: String,
        guru: String,
        malasCompleted: Int,
        explicitDayNumber: Int? = null,
        replacingOldDate: String? = null
    ) {
        viewModelScope.launch {
            repository.saveManualLog(
                date = date,
                mantra = mantra,
                guru = guru,
                malasCompleted = malasCompleted,
                explicitDayNumber = explicitDayNumber,
                replacingOldDate = replacingOldDate
            )
            val action = if (replacingOldDate != null) "Updated" else "Saved"
            val unit = if (malasCompleted == 1) "mala" else "malas"
            _events.emit(
                UiMessageEvent.ShowMessage("$action entry for $date ($malasCompleted $unit)")
            )
        }
    }

    fun deleteLog(log: SadhnaLogEntity) {
        viewModelScope.launch {
            repository.deleteLog(log.date)
            _events.emit(UiMessageEvent.ShowUndoDelete(log))
        }
    }

    fun undoDelete(log: SadhnaLogEntity) {
        viewModelScope.launch {
            repository.restoreLog(log)
            _events.emit(UiMessageEvent.ShowMessage("Restored entry for ${log.date}"))
        }
    }

    fun updateSettings(settings: SadhnaSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            _events.emit(UiMessageEvent.ShowMessage("Settings saved"))
        }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            busyFlow.value = true
            try {
                val result = repository.importJsonBackup(rawJson)
                result.onSuccess { summary ->
                    _events.emit(
                        UiMessageEvent.ShowMessage(
                            "Imported ${summary.logsImported} log${if (summary.logsImported == 1) "" else "s"} & settings"
                        )
                    )
                }.onFailure { err ->
                    _events.emit(
                        UiMessageEvent.ShowMessage(
                            "Import failed: ${err.message ?: "Invalid JSON format"}"
                        )
                    )
                }
            } finally {
                busyFlow.value = false
            }
        }
    }

    suspend fun exportBackupJson(): String {
        busyFlow.value = true
        return try {
            repository.exportJsonBackup()
        } finally {
            busyFlow.value = false
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(UiMessageEvent.ShowMessage(message))
    }

    class Factory(
        private val repository: SadhnaRepository,
        private val themePreferences: ThemePreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SadhnaViewModel::class.java)) {
                return SadhnaViewModel(repository, themePreferences) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
