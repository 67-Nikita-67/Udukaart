package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class CentreLineTest {

    @Test
    fun oneSideIsNotEnough() {

        assertTrue(
            intersectRanges(
                listOf(MeterRange(0.0, 50.0)),
                emptyList()
            ).isEmpty()
        )
    }

    @Test
    fun partialOverlap() {

        assertEquals(
            listOf(MeterRange(30.0, 60.0)),
            intersectRanges(
                listOf(MeterRange(0.0, 60.0)),
                listOf(MeterRange(30.0, 90.0))
            )
        )
    }

    @Test
    fun twoSeparatePieces() {

        assertEquals(
            listOf(
                MeterRange(10.0, 20.0),
                MeterRange(40.0, 50.0)
            ),
            intersectRanges(
                listOf(
                    MeterRange(0.0, 20.0),
                    MeterRange(40.0, 60.0)
                ),
                listOf(MeterRange(10.0, 50.0))
            )
        )
    }

    @Test
    fun touchingRangesMerge() {

        assertEquals(
            listOf(MeterRange(0.0, 30.0)),
            mergeRanges(
                listOf(
                    MeterRange(0.0, 10.0),
                    MeterRange(10.0, 30.0)
                )
            )
        )
    }

    @Test
    fun repeatedProcessingIsStable() {

        val ranges = listOf(
            MeterRange(0.0, 20.0),
            MeterRange(10.0, 30.0)
        )

        val result = mergeRanges(ranges)

        assertEquals(
            result,
            mergeRanges(result)
        )
    }

    @Test
    fun projectionStopsAtEndpoint() {

        val segment = Segment(
            id = 1,
            streetId = null,
            name = "Test",
            points = listOf(
                Point(59.0, 24.0),
                Point(59.001, 24.0)
            )
        )

        assertEquals(
            segment.lengthMeters,
            meterAlong(
                Point(59.002, 24.0),
                segment
            ),
            0.001
        )
    }
}