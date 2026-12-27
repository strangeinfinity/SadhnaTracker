package com.sadhna.tracker.ui.state

import androidx.compose.runtime.Immutable
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.ThemeMode

enum class HistoryFilter(val label: String) {
    ALL("All"),
    TARGET_MET("Target Met"),
    PARTIAL("Partial")
}

@Immutable
data class DashboardKpis(
    val totalDaysLogged: Int = 0,
    val totalMalas: Int = 0,
    val remainingMalas: Int = 108,
    val goalProgressFraction: Float = 0f,
    val goalPercent: Float = 0f,
    val totalMantras: Long = 0L,
    val dailyAverageMalas: Float = 0f,
    val targetMetDays: Int = 0,
    val targetHitRatePercent: Float = 0f
)

@Immutable
data class ChartBarPoint(
    val date: String,
    val shortDate: String,
    val shortDayOfWeek: String,
    val dayNumber: Int,
    val malasCompleted: Int,
    val totalMantras: Int,
    val targetStatus: String
)

@Immutable
data class SadhnaUiState(
    val settings: SadhnaSettingsEntity = SadhnaSettingsEntity(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val allLogsDescending: List<SadhnaLogEntity> = emptyList(),
    val chartPoints: List<ChartBarPoint> = emptyList(),
    val filteredLogs: List<SadhnaLogEntity> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val kpis: DashboardKpis = DashboardKpis(),
    val mantraOptions: List<String> = listOf("My Mantra"),
    val guruOptions: List<String> = emptyList(),
    val isImportingOrExporting: Boolean = false,
    val isLoaded: Boolean = false
)
