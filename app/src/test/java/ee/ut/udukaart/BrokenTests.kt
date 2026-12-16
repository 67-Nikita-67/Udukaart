package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class BrokenTests {

    // Kontrollib päris sobitamise tulemust.

    @Test
    fun matchingReturnsCorrectSegment() {

        val near = Segment(
            id = 1L,
            streetId = 1L,
            name = "Rüütli tänav",
            points = listOf(
                Point(58.3800, 26.7220),
                Point(58.3800, 26.7240)
            )
        )

        val far = Segment(
            id = 2L,
            streetId = 2L,
            name = "Teine tänav",
            points = listOf(
                Point(58.4000, 26.7220),
                Point(58.4000, 26.7240)
            )
        )

        val result =
            matchPoint(
                Point(58.3801, 26.7230),
                listOf(far, near)
            )

        assertNotNull(result)

        assertEquals(
            1L,
            result!!.segmentId
        )

        assertTrue(
            result.distanceMeters < 25.0
        )

        assertNull(
            matchPoint(
                Point(59.0, 27.0),
                listOf(near, far)
            )
        )
    }

    // Kontrollib vähendusteguri täpset väärtust.

    @Test
    fun sampleSizeReturnsCorrectFactor() {

        assertEquals(
            16,
            sampleSizeFor(
                4000,
                3000,
                300
            )
        )

        assertEquals(
            1,
            sampleSizeFor(
                200,
                100,
                300
            )
        )
    }

    // Kontrollib rakenduse kaugusarvutust,
    // mitte võltsobjekti olemasolu.

    @Test
    fun walkingDistanceIsCorrect() {

        val first =
            Point(59.0, 24.0)

        val second =
            Point(
                59.0 + 10.0 / 111320.0,
                24.0
            )

        assertEquals(
            10.0,
            metersBetween(
                first,
                second
            ),
            0.2
        )

        assertEquals(
            0.0,
            metersBetween(
                first,
                first
            ),
            0.000001
        )

        assertEquals(
            metersBetween(first, second),
            metersBetween(second, first),
            0.000001
        )
    }

    // Kontrollib kindlat aega ja piirjuhtumeid.

    @Test
    fun locationConfidenceUsesCorrectAge() {

        val now =
            1800000000000L

        assertEquals(
            LocationConfidence.FRESH,
            locationConfidence(
                now - 30_000,
                now
            )
        )

        assertEquals(
            LocationConfidence.STALE,
            locationConfidence(
                now - 600_000,
                now
            )
        )

        assertEquals(
            LocationConfidence.UNKNOWN,
            locationConfidence(
                null,
                now
            )
        )
    }

    // Kontrollib täpset teksti kahes lokaadis.

    @Test
    fun distanceFormattingUsesLocale() {

        assertEquals(
            "1.5 km",
            formatDistance(
                1500.0,
                Locale.US,
                DistanceUnit.METRIC
            )
        )

        assertEquals(
            "1,5 km",
            formatDistance(
                1500.0,
                Locale.forLanguageTag("et-EE"),
                DistanceUnit.METRIC
            )
        )

        assertEquals(
            "500 m",
            formatDistance(
                500.0,
                Locale.US,
                DistanceUnit.METRIC
            )
        )
    }
}