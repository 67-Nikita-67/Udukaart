package ee.ut.udukaart
import org.junit.Assert.*
import org.junit.Test

class WindowFilterTest {

    private fun point(
        x: Double,
        y: Double,
        seconds: Long
    ) = TrackPoint(
        latitude = 59.4 + y / 111320.0,
        longitude = 24.7 +
                x / (
                111320.0 *
                        kotlin.math.cos(
                            Math.toRadians(59.4)
                        )
                ),
        accuracyMeters = 5f,
        timeMillis = seconds * 1000,
        speedMs = 1.4f
    )

    private val a = point(0.0, 0.0, 0)

    private val b = point(10.0, 70.0, 30)

    private val c = point(20.0, 0.0, 60)

    @Test
    fun oldFilterAcceptsJump() {

        assertEquals(
            3,
            pairwiseFilter(
                listOf(a, b, c)
            ).size
        )
    }

    @Test
    fun windowRemovesJump() {

        assertEquals(
            listOf(a, c),
            windowFilter(
                listOf(a, b, c)
            )
        )
    }

    @Test
    fun emptyTrack() {

        assertTrue(
            windowFilter(
                emptyList()
            ).isEmpty()
        )
    }

    @Test
    fun onePointTrack() {

        assertEquals(
            listOf(a),
            windowFilter(listOf(a))
        )
    }

    @Test
    fun twoPointTrack() {

        assertEquals(
            listOf(a, c),
            windowFilter(listOf(a, c))
        )
    }

    @Test
    fun endpointsRemain() {

        val result =
            windowFilter(listOf(a, b, c))

        assertEquals(a, result.first())
        assertEquals(c, result.last())
    }

    @Test
    fun straightTrackRemains() {

        val track = listOf(
            point(0.0, 0.0, 0),
            point(20.0, 0.0, 20),
            point(40.0, 0.0, 40),
            point(60.0, 0.0, 60)
        )

        assertEquals(
            track,
            windowFilter(track)
        )
    }

    @Test
    fun inaccuratePointIsRejected() {

        val bad =
            b.copy(accuracyMeters = 100f)

        assertFalse(
            windowFilter(
                listOf(a, bad, c)
            ).contains(bad)
        )
    }

    @Test
    fun tooClosePointIsRejected() {

        val near =
            point(1.0, 0.0, 10)

        assertEquals(
            listOf(a, c),
            windowFilter(
                listOf(a, near, c)
            )
        )
    }

    @Test
    fun replayComparison() {

        val track = listOf(a, b, c)

        val old = pairwiseFilter(track)

        val improved = windowFilter(track)

        println(
            "C10 WINDOW: old=${old.size}, " +
                    "new=${improved.size}"
        )

        assertEquals(3, old.size)
        assertEquals(2, improved.size)
    }
}