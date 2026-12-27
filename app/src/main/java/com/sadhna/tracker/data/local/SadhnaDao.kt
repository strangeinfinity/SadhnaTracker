package com.sadhna.tracker.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SadhnaDao {

    @Query("SELECT * FROM sadhna_settings WHERE id = 1")
    fun observeSettings(): Flow<SadhnaSettingsEntity?>

    @Query("SELECT * FROM sadhna_settings WHERE id = 1")
    suspend fun getSettingsOnce(): SadhnaSettingsEntity?

    @Upsert
    suspend fun upsertSettings(settings: SadhnaSettingsEntity)

    @Query("SELECT * FROM sadhna_logs ORDER BY date DESC, dayNumber DESC")
    fun observeAllLogs(): Flow<List<SadhnaLogEntity>>

    @Query("SELECT * FROM sadhna_logs ORDER BY date ASC, dayNumber ASC")
    suspend fun getAllLogsAscendingOnce(): List<SadhnaLogEntity>

    @Query("SELECT * FROM sadhna_logs WHERE date = :date LIMIT 1")
    suspend fun getLogByDate(date: String): SadhnaLogEntity?

    @Upsert
    suspend fun upsertLog(log: SadhnaLogEntity)

    @Upsert
    suspend fun upsertLogs(logs: List<SadhnaLogEntity>)

    @Query("DELETE FROM sadhna_logs WHERE date = :date")
    suspend fun deleteLogByDate(date: String)

    @Transaction
    suspend fun importBackup(
        settings: SadhnaSettingsEntity,
        logs: List<SadhnaLogEntity>
    ) {
        upsertSettings(settings)
        if (logs.isNotEmpty()) {
            upsertLogs(logs)
        }
    }

    @Transaction
    suspend fun replaceLog(
        oldDate: String?,
        newLog: SadhnaLogEntity
    ) {
        if (oldDate != null && oldDate != newLog.date) {
            deleteLogByDate(oldDate)
        }
        upsertLog(newLog)
    }
}
