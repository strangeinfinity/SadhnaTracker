package com.sadhna.tracker.data.model

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class ParsedBackup(
    val settings: SadhnaSettingsEntity,
    val logs: List<SadhnaLogEntity>
)

object SadhnaBackupSerializer {

    private const val MAX_IMPORT_LOGS = 50_000
    private const val MAX_MALAS_PER_DAY = 10_000
    private const val MAX_BEADS_PER_MALA = 10_000
    private const val MAX_TOTAL_TARGET = 1_000_000
    private const val MAX_TEXT_LENGTH = 120

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun decode(rawJson: String): Result<ParsedBackup> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "The selected JSON file is empty." }

        val payload = json.decodeFromString<SadhnaBackupPayload>(trimmed)
        require(payload.logs.size <= MAX_IMPORT_LOGS) {
            "Backup exceeds maximum supported limit of $MAX_IMPORT_LOGS entries."
        }

        val rawSettings = payload.settings.toEntity()
        val settingsEntity = rawSettings.copy(
            dailyTargetMalas = rawSettings.dailyTargetMalas.coerceIn(1, MAX_MALAS_PER_DAY),
            beadsPerMala = rawSettings.beadsPerMala.coerceIn(1, MAX_BEADS_PER_MALA),
            totalTargetMalas = rawSettings.totalTargetMalas.coerceIn(1, MAX_TOTAL_TARGET),
            defaultMantra = rawSettings.defaultMantra.take(MAX_TEXT_LENGTH),
            defaultGuru = rawSettings.defaultGuru.take(MAX_TEXT_LENGTH)
        )

        val normalizedLogs = payload.logs.mapIndexed { index, dto ->
            val trimmedDate = dto.date.trim()
            val parsedDate = runCatching { LocalDate.parse(trimmedDate) }
                .getOrElse {
                    throw IllegalArgumentException(
                        "Invalid ISO date '${dto.date}' at log index $index. Expected YYYY-MM-DD."
                    )
                }

            require(dto.malasCompleted in 0..MAX_MALAS_PER_DAY) {
                "Invalid malasCompleted (${dto.malasCompleted}) on $trimmedDate."
            }

            val dayOfWeek = dto.dayOfWeek.trim()
                .take(MAX_TEXT_LENGTH)
                .ifEmpty { parsedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH) }
            val mantra = dto.mantra.trim()
                .take(MAX_TEXT_LENGTH)
                .ifEmpty { settingsEntity.defaultMantra }
            val guru = dto.guru.trim()
                .take(MAX_TEXT_LENGTH)
                .ifEmpty { settingsEntity.defaultGuru }
            val totalMantras = if (dto.totalMantras > 0 || dto.malasCompleted == 0) {
                dto.totalMantras.coerceAtLeast(0)
            } else {
                dto.malasCompleted * settingsEntity.beadsPerMala
            }
            val targetStatus = dto.targetStatus.trim()
                .take(MAX_TEXT_LENGTH)
                .ifEmpty { SadhnaStatus.compute(dto.malasCompleted, settingsEntity.dailyTargetMalas) }
            val dayNumber = if (dto.dayNumber > 0) dto.dayNumber else index + 1

            SadhnaLogEntity(
                date = parsedDate.toString(),
                dayNumber = dayNumber,
                dayOfWeek = dayOfWeek,
                mantra = mantra,
                guru = guru,
                malasCompleted = dto.malasCompleted,
                totalMantras = totalMantras,
                targetStatus = targetStatus
            )
        }.associateBy { it.date }.values.toList()

        ParsedBackup(
            settings = settingsEntity,
            logs = normalizedLogs
        )
    }

    fun encode(
        settings: SadhnaSettingsEntity,
        logs: List<SadhnaLogEntity>
    ): String {
        val sortedLogs = logs.sortedWith(compareBy<SadhnaLogEntity> { it.date }.thenBy { it.dayNumber })
        val payload = SadhnaBackupPayload(
            settings = settings.toDto(),
            logs = sortedLogs.map { it.toDto() }
        )
        return json.encodeToString(payload)
    }
}
