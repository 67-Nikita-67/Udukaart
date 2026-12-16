package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class BenchmarkStatsTest {

    @Test
    fun medianOfOddList() {

        assertEquals(

            20.0,

            benchmarkMedian(
                listOf(
                    30.0,
                    10.0,
                    20.0
                )
            ),

            0.000001
        )
    }

    @Test
    fun medianOfEvenList() {

        assertEquals(

            25.0,

            benchmarkMedian(
                listOf(
                    40.0,
                    10.0,
                    20.0,
                    30.0
                )
            ),

            0.000001
        )
    }

    @Test
    fun percentile95() {

        val values =
            (1..100).map {
                it.toDouble()
            }

        assertEquals(

            95.0,

            benchmarkPercentile(
                values,
                95.0
            ),

            0.000001
        )
    }

    @Test
    fun percentileWithTenMeasurements() {

        val values =
            (1..10).map {

                it * 100.0
            }

        assertEquals(

            1000.0,

            benchmarkPercentile(
                values,
                95.0
            ),

            0.000001
        )
    }

    @Test
    fun summaryIsCorrect() {

        val values = listOf(
            10.0,
            20.0,
            30.0,
            40.0,
            50.0
        )

        val summary =
            benchmarkSummary(values)

        assertEquals(5, summary.count)

        assertEquals(
            10.0,
            summary.minimum,
            0.000001
        )

        assertEquals(
            50.0,
            summary.maximum,
            0.000001
        )

        assertEquals(
            30.0,
            summary.median,
            0.000001
        )

        assertEquals(
            50.0,
            summary.p95,
            0.000001
        )
    }

    @Test
    fun twentyPercentImprovement() {

        assertEquals(

            20.0,

            benchmarkImprovement(
                1000.0,
                800.0
            ),

            0.000001
        )
    }

    @Test
    fun noImprovement() {

        assertEquals(

            0.0,

            benchmarkImprovement(
                500.0,
                500.0
            ),

            0.000001
        )
    }

    @Test
    fun slowerResultIsNegative() {

        assertEquals(

            -20.0,

            benchmarkImprovement(
                1000.0,
                1200.0
            ),

            0.000001
        )
    }

    @Test(
        expected = IllegalArgumentException::class
    )
    fun emptyMeasurementsAreRejected() {

        benchmarkMedian(
            emptyList()
        )
    }
}