package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class ReplayTest {

    private val point = TrackPoint(
        latitude = 59.4,
        longitude = 24.7,
        accuracyMeters = 35f,
        timeMillis = 1000L,
        speedMs = 1.4f
    )

    @Test
    fun badAccuracyIsRejected() {

        val entry = evaluatePoint(
            null,
            point,
            true,
            0,
            ReplayThresholds()
        )

        assertFalse(entry.accepted)

        assertEquals(
            "TooInaccurate",
            entry.reason
        )
    }

    @Test
    fun changedThresholdAcceptsPoint() {

        val entry = evaluatePoint(
            null,
            point,
            true,
            0,
            ReplayThresholds(
                maxAccuracy = 40f
            )
        )

        assertTrue(entry.accepted)
    }

    @Test
    fun replayUsesNewThreshold() {

        val old = evaluatePoint(
            null,
            point,
            true,
            0,
            ReplayThresholds()
        )

        val result = replay(
            listOf(old),
            ReplayThresholds(
                maxAccuracy = 40f
            )
        )

        assertTrue(
            result.single().accepted
        )
    }

    @Test
    fun nonWalkingPointIsRejected() {

        val entry = evaluatePoint(
            null,
            point.copy(
                accuracyMeters = 5f
            ),
            false,
            20,
            ReplayThresholds()
        )

        assertFalse(entry.accepted)
    }

    @Test
    fun rejectedPointIsWrittenToDisk() {

        val file =
            kotlin.io.path
                .createTempFile(
                    "replay",
                    ".csv"
                ).toFile()

        try {

            val recorder =
                ReplayRecorder(file)

            val entry = evaluatePoint(
                null,
                point,
                true,
                0,
                ReplayThresholds()
            )

            recorder.append(entry)

            assertEquals(
                entry,
                recorder.read().single()
            )

        } finally {
            file.delete()
        }
    }
}