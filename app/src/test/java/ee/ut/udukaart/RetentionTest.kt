package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class RetentionTest {

    private val now =
        1800000000000L

    private val old =
        now - RAW_POINT_RETENTION_MS - 1

    private val fresh =
        now - 60_000L

    private val tallinn =
        BoundingBox(
            minLat = 59.3,
            maxLat = 59.6,
            minLon = 24.5,
            maxLon = 25.0
        )

    private val oldPoint =
        RetentionCandidate(

            id = 1L,

            latitude = 59.437,

            longitude = 24.745,

            timeMillis = old
        )

    @Test
    fun oldPointInCityExpires() {

        assertEquals(

            listOf(1L),

            expiredPointIds(
                listOf(oldPoint),
                listOf(tallinn),
                now
            )
        )
    }

    @Test
    fun freshPointIsKept() {

        val point =
            oldPoint.copy(
                timeMillis = fresh
            )

        assertTrue(

            expiredPointIds(
                listOf(point),
                listOf(tallinn),
                now
            ).isEmpty()
        )
    }

    @Test
    fun oldPointOutsideCityIsKept() {

        val point =
            oldPoint.copy(

                latitude = 59.37,

                longitude = 28.19
            )

        assertTrue(

            expiredPointIds(
                listOf(point),
                listOf(tallinn),
                now
            ).isEmpty()
        )
    }

    @Test
    fun noDownloadedCitiesKeepsPoints() {

        assertTrue(

            expiredPointIds(
                listOf(oldPoint),
                emptyList(),
                now
            ).isEmpty()
        )
    }

    @Test
    fun emptyDatabaseIsSafe() {

        assertTrue(

            expiredPointIds(
                emptyList(),
                listOf(tallinn),
                now
            ).isEmpty()
        )
    }

    @Test
    fun boundaryPointIsKept() {

        val point =
            oldPoint.copy(

                timeMillis =
                    now - RAW_POINT_RETENTION_MS
            )

        assertTrue(

            expiredPointIds(
                listOf(point),
                listOf(tallinn),
                now
            ).isEmpty()
        )
    }

    @Test
    fun retentionIsRepeatable() {

        val points = listOf(

            oldPoint,

            oldPoint.copy(

                id = 2L,

                timeMillis = fresh
            )
        )

        val deleted =
            expiredPointIds(
                points,
                listOf(tallinn),
                now
            )

        val remaining =
            points.filter {

                it.id !in deleted
            }

        assertEquals(
            listOf(1L),
            deleted
        )

        assertTrue(

            expiredPointIds(
                remaining,
                listOf(tallinn),
                now
            ).isEmpty()
        )
    }
}