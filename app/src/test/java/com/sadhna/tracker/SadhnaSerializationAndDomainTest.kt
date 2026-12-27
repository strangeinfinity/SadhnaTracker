package com.sadhna.tracker

import com.sadhna.tracker.data.local.SadhnaLogEntity
import com.sadhna.tracker.data.local.SadhnaSettingsEntity
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.data.model.SadhnaBackupSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SadhnaSerializationAndDomainTest {

    @Test
    fun decodeExactSchemaJson_parsesSettingsAndLogsAccurately() {
        val sampleJson = """
            {
              "settings": {
                "dailyTargetMalas": 11,
                "beadsPerMala": 108,
                "totalTargetMalas": 108,
                "defaultMantra": "My Mantra",
                "defaultGuru": "Sample Guide"
              },
              "logs": [
                {
                  "dayNumber": 1,
                  "date": "2026-12-01",
                  "dayOfWeek": "Tuesday",
                  "mantra": "My Mantra",
                  "guru": "Sample Guide",
                  "malasCompleted": 11,
                  "totalMantras": 1188,
                  "targetStatus": "Target Met"
                },
                {
                  "dayNumber": 2,
                  "date": "2026-12-02",
                  "dayOfWeek": "Wednesday",
                  "mantra": "My Mantra",
                  "guru": "Sample Guide",
                  "malasCompleted": 7,
                  "totalMantras": 756,
                  "targetStatus": "Partial"
                }
              ]
            }
        """.trimIndent()

        val result = SadhnaBackupSerializer.decode(sampleJson)
        assertTrue(result.isSuccess)

        val parsed = result.getOrThrow()
        assertEquals(11, parsed.settings.dailyTargetMalas)
        assertEquals(108, parsed.settings.beadsPerMala)
        assertEquals(108, parsed.settings.totalTargetMalas)
        assertEquals("My Mantra", parsed.settings.defaultMantra)
        assertEquals("Sample Guide", parsed.settings.defaultGuru)

        assertEquals(2, parsed.logs.size)
        assertEquals(1188, parsed.logs[0].totalMantras)
        assertEquals(SadhnaStatus.TARGET_MET, parsed.logs[0].targetStatus)
        assertEquals(756, parsed.logs[1].totalMantras)
        assertEquals(SadhnaStatus.PARTIAL, parsed.logs[1].targetStatus)
    }

    @Test
    fun encodeAndDecodeRoundTrip_preservesAllFields() {
        val settings = SadhnaSettingsEntity(
            dailyTargetMalas = 12,
            beadsPerMala = 108,
            totalTargetMalas = 108,
            defaultMantra = "My Mantra",
            defaultGuru = "Sample Guide"
        )
        val logs = listOf(
            SadhnaLogEntity(
                date = "2026-12-10",
                dayNumber = 2,
                dayOfWeek = "Thursday",
                mantra = "My Mantra",
                guru = "Sample Guide",
                malasCompleted = 14,
                totalMantras = 1512,
                targetStatus = SadhnaStatus.TARGET_MET
            ),
            SadhnaLogEntity(
                date = "2026-12-09",
                dayNumber = 1,
                dayOfWeek = "Wednesday",
                mantra = "My Mantra",
                guru = "Sample Guide",
                malasCompleted = 9,
                totalMantras = 972,
                targetStatus = SadhnaStatus.PARTIAL
            )
        )

        val encoded = SadhnaBackupSerializer.encode(settings, logs)
        val decoded = SadhnaBackupSerializer.decode(encoded).getOrThrow()

        assertEquals(settings, decoded.settings)
        assertEquals(2, decoded.logs.size)
        // Encoder sorts chronologically
        assertEquals("2026-12-09", decoded.logs[0].date)
        assertEquals("2026-12-10", decoded.logs[1].date)
    }

    @Test
    fun decodeInvalidDate_failsGracefully() {
        val badJson = """
            {
              "settings": { "dailyTargetMalas": 11 },
              "logs": [
                {
                  "dayNumber": 1,
                  "date": "11-12-2026",
                  "dayOfWeek": "Friday",
                  "mantra": "My Mantra",
                  "guru": "Sample Guide",
                  "malasCompleted": 11,
                  "totalMantras": 1188,
                  "targetStatus": "Target Met"
                }
              ]
            }
        """.trimIndent()

        val result = SadhnaBackupSerializer.decode(badJson)
        assertTrue(result.isFailure)
    }

    @Test
    fun targetStatusComputation_respectsThreshold() {
        assertEquals(SadhnaStatus.TARGET_MET, SadhnaStatus.compute(11, 11))
        assertEquals(SadhnaStatus.TARGET_MET, SadhnaStatus.compute(15, 11))
        assertEquals(SadhnaStatus.PARTIAL, SadhnaStatus.compute(10, 11))
        assertEquals(SadhnaStatus.PARTIAL, SadhnaStatus.compute(0, 11))
    }

    @Test
    fun decodeExcessiveMalas_failsSafetyValidation() {
        val excessiveJson = """
            {
              "settings": { "dailyTargetMalas": 11 },
              "logs": [
                {
                  "dayNumber": 1,
                  "date": "2026-12-11",
                  "dayOfWeek": "Friday",
                  "mantra": "My Mantra",
                  "guru": "Sample Guide",
                  "malasCompleted": 999999,
                  "totalMantras": 999999,
                  "targetStatus": "Target Met"
                }
              ]
            }
        """.trimIndent()

        assertTrue(SadhnaBackupSerializer.decode(excessiveJson).isFailure)
    }

    @Test
    fun decodeDuplicateDates_deduplicatesCleanly() {
        val dupJson = """
            {
              "settings": { "dailyTargetMalas": 11 },
              "logs": [
                { "dayNumber": 1, "date": "2026-12-11", "malasCompleted": 5 },
                { "dayNumber": 2, "date": "2026-12-11", "malasCompleted": 11 }
              ]
            }
        """.trimIndent()

        val parsed = SadhnaBackupSerializer.decode(dupJson).getOrThrow()
        assertEquals(1, parsed.logs.size)
        assertEquals(11, parsed.logs.first().malasCompleted)
    }
}
