package com.sadhna.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SadhnaStatus {
    const val TARGET_MET = "Target Met"
    const val PARTIAL = "Partial"

    fun compute(malasCompleted: Int, dailyTargetMalas: Int): String =
        if (malasCompleted >= dailyTargetMalas) TARGET_MET else PARTIAL
}

@Entity(tableName = "sadhna_settings")
data class SadhnaSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val dailyTargetMalas: Int = 1,
    val beadsPerMala: Int = 108,
    val totalTargetMalas: Int = 108,
    val defaultMantra: String = "My Mantra",
    val defaultGuru: String = ""
)

@Entity(tableName = "sadhna_logs")
data class SadhnaLogEntity(
    @PrimaryKey
    val date: String,
    val dayNumber: Int,
    val dayOfWeek: String,
    val mantra: String,
    val guru: String,
    val malasCompleted: Int,
    val totalMantras: Int,
    val targetStatus: String
)
