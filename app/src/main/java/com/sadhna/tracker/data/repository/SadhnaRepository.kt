package com.sadhna.tracker.data.repository

import com.sadhna.tracker.data.local.SadhnaDao
import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.data.model.SadhnaBackupSerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class ImportResultSummary(
    val logsImported: Int,
    val settingsUpdated: Boolean
)

class SadhnaRepository(
    private val dao: SadhnaDao
) {
    val settingsFlow: Flow<SadhnaSettingsEntity> =
        dao.observeSettings().map { it ?: SadhnaSettingsEntity() }

    val logsFlow: Flow<List<SadhnaLogEntity>> = dao.observeAllLogs()

    suspend fun getSettings(): SadhnaSettingsEntity =
        dao.getSettingsOnce() ?: SadhnaSettingsEntity()

    suspend fun saveSettings(settings: SadhnaSettingsEntity) {
        dao.upsertSettings(
            settings.copy(
                id = 1,
                dailyTargetMalas = settings.dailyTargetMalas.coerceAtLeast(1),
                beadsPerMala = settings.beadsPerMala.coerceAtLeast(1),
                totalTargetMalas = settings.totalTargetMalas.coerceAtLeast(1),
                defaultMantra = settings.defaultMantra.trim().ifEmpty { "My Mantra" },
                defaultGuru = settings.defaultGuru.trim()
            )
        )
    }

    suspend fun saveManualLog(
        date: LocalDate,
        mantra: String,
        guru: String,
        malasCompleted: Int,
        explicitDayNumber: Int? = null,
        replacingOldDate: String? = null
    ) {
        val settings = getSettings()
        val isoDate = date.toString()
        val existingForDate = dao.getLogByDate(isoDate)
        val allLogs = dao.getAllLogsAscendingOnce()

        val computedDayNumber = explicitDayNumber?.takeIf { it > 0 }
            ?: existingForDate?.dayNumber
            ?: computeNextDayNumber(allLogs, isoDate)

        val safeMalas = malasCompleted.coerceAtLeast(0)
        val entry = SadhnaLogEntity(
            date = isoDate,
            dayNumber = computedDayNumber,
            dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
            mantra = mantra.trim().ifEmpty { settings.defaultMantra },
            guru = guru.trim().ifEmpty { settings.defaultGuru },
            malasCompleted = safeMalas,
            totalMantras = safeMalas * settings.beadsPerMala,
            targetStatus = SadhnaStatus.compute(safeMalas, settings.dailyTargetMalas)
        )
        dao.replaceLog(oldDate = replacingOldDate, newLog = entry)
    }

    suspend fun deleteLog(date: String) {
        dao.deleteLogByDate(date)
    }

    suspend fun restoreLog(entry: SadhnaLogEntity) {
        dao.upsertLog(entry)
    }

    suspend fun importJsonBackup(rawJson: String): Result<ImportResultSummary> {
        return SadhnaBackupSerializer.decode(rawJson).mapCatching { parsed ->
            dao.importBackup(
                settings = parsed.settings,
                logs = parsed.logs
            )
            ImportResultSummary(
                logsImported = parsed.logs.size,
                settingsUpdated = true
            )
        }
    }

    suspend fun exportJsonBackup(): String {
        val settings = getSettings()
        val logs = dao.getAllLogsAscendingOnce()
        return SadhnaBackupSerializer.encode(settings, logs)
    }

    private fun computeNextDayNumber(
        ascendingLogs: List<SadhnaLogEntity>,
        targetIsoDate: String
    ): Int {
        if (ascendingLogs.isEmpty()) return 1
        val maxDate = ascendingLogs.maxOf { it.date }
        val maxDayNumber = ascendingLogs.maxOf { it.dayNumber }
        return if (targetIsoDate > maxDate) {
            maxDayNumber + 1
        } else {
            ascendingLogs.count { it.date < targetIsoDate } + 1
        }
    }
}
