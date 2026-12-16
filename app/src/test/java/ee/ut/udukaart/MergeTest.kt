package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class MergeTest {

    private val a = MergeState(
        spans = setOf(
            MergeSpan(
                1L,
                0.0,
                60.0,
                1000L
            )
        )
    )

    private val b = MergeState(
        spans = setOf(
            MergeSpan(
                1L,
                40.0,
                90.0,
                2000L
            )
        )
    )

    private val c = MergeState(
        spans = setOf(
            MergeSpan(
                1L,
                80.0,
                100.0,
                3000L
            )
        )
    )

    @Test
    fun idempotent() {

        assertEquals(
            a,
            mergeStates(a, a)
        )
    }

    @Test
    fun commutative() {

        assertEquals(
            mergeStates(a, b),
            mergeStates(b, a)
        )
    }

    @Test
    fun associative() {

        assertEquals(
            mergeStates(
                mergeStates(a, b),
                c
            ),
            mergeStates(
                a,
                mergeStates(b, c)
            )
        )
    }

    @Test
    fun overlapIsNotCountedTwice() {

        assertEquals(
            90.0,
            mergedMeters(
                mergeStates(a, b)
            ),
            0.001
        )
    }

    @Test
    fun earliestTimeWins() {

        val result =
            visibleMergedSpans(
                mergeStates(a, b)
            )

        assertEquals(

            listOf(
                MergeSpan(
                    1L,
                    0.0,
                    60.0,
                    1000L
                ),
                MergeSpan(
                    1L,
                    60.0,
                    90.0,
                    2000L
                )
            ),

            result
        )
    }

    @Test
    fun deletionPreservesNewOpening() {

        val deleted =
            deleteSegments(
                mergeStates(a, b),
                setOf(1L),
                1500L
            )

        assertEquals(
            50.0,
            mergedMeters(deleted),
            0.001
        )
    }

    @Test
    fun sameMeterOpenedAfterDeletion() {

        val old = MergeState(
            spans = setOf(
                MergeSpan(
                    1L,
                    0.0,
                    20.0,
                    1000L
                )
            )
        )

        val new = MergeState(
            spans = setOf(
                MergeSpan(
                    1L,
                    0.0,
                    20.0,
                    3000L
                )
            )
        )

        val result =
            mergeStates(
                deleteSegments(
                    old,
                    setOf(1L),
                    2000L
                ),
                new
            )

        assertEquals(
            3000L,
            visibleMergedSpans(result)
                .single().openedAtMillis
        )
    }

    @Test
    fun expiredMarkerDoesNotRestoreLocalData() {

        val deleted =
            deleteSegments(
                a,
                setOf(1L),
                1500L
            )

        val expired =
            expireDeleteMarkers(
                deleted,
                1500L + DELETE_RETENTION_MS
            )

        assertTrue(
            expired.deletions.isEmpty()
        )

        assertTrue(
            expired.spans.isEmpty()
        )
    }

    @Test
    fun threeDevices() {

        val result =
            mergeStates(
                mergeStates(a, b),
                c
            )

        assertEquals(
            100.0,
            mergedMeters(result),
            0.001
        )
    }

    @Test
    fun oldDeviceCanRestoreAfterExpiry() {

        val deleted =
            deleteSegments(
                a,
                setOf(1L),
                1500L
            )

        val expired =
            expireDeleteMarkers(
                deleted,
                1500L + DELETE_RETENTION_MS
            )

        val restored =
            mergeStates(
                expired,
                a
            )

        assertEquals(
            60.0,
            mergedMeters(restored),
            0.001
        )
    }
}