package com.sadhna.tracker.data.model

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import kotlinx.serialization.Serializable

@Serializable
data class SadhnaBackupPayload(
    val settings: SadhnaSettingsDto = SadhnaSettingsDto(),
    val logs: List<SadhnaLogDto> = emptyList()
)

@Serializable
data class SadhnaSettingsDto(
    val dailyTargetMalas: Int = 1,
    val beadsPerMala: Int = 108,
    val totalTargetMalas: Int = 108,
    val defaultMantra: String = "My Mantra",
    val defaultGuru: String = ""
)

@Serializable
data class SadhnaLogDto(
    val dayNumber: Int,
    val date: String,
    val dayOfWeek: String = "",
    val mantra: String = "My Mantra",
    val guru: String = "",
    val malasCompleted: Int,
    val totalMantras: Int = 0,
    val targetStatus: String = ""
)

fun SadhnaSettingsEntity.toDto(): SadhnaSettingsDto = SadhnaSettingsDto(
    dailyTargetMalas = dailyTargetMalas,
    beadsPerMala = beadsPerMala,
    totalTargetMalas = totalTargetMalas,
    defaultMantra = defaultMantra,
    defaultGuru = defaultGuru
)

fun SadhnaSettingsDto.toEntity(): SadhnaSettingsEntity = SadhnaSettingsEntity(
    id = 1,
    dailyTargetMalas = dailyTargetMalas.coerceAtLeast(1),
    beadsPerMala = beadsPerMala.coerceAtLeast(1),
    totalTargetMalas = totalTargetMalas.coerceAtLeast(1),
    defaultMantra = defaultMantra.trim().ifEmpty { "My Mantra" },
    defaultGuru = defaultGuru.trim()
)

fun SadhnaLogEntity.toDto(): SadhnaLogDto = SadhnaLogDto(
    dayNumber = dayNumber,
    date = date,
    dayOfWeek = dayOfWeek,
    mantra = mantra,
    guru = guru,
    malasCompleted = malasCompleted,
    totalMantras = totalMantras,
    targetStatus = targetStatus
)
