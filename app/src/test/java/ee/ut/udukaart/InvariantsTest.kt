package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class InvariantsTest {

    private val network =
        invariantNetwork()

    @Test
    fun sameSeedProducesSameTrack() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            assertEquals(
                "Seed: $seed",

                generateWalkingTrack(seed),

                generateWalkingTrack(seed)
            )
        }
    }

    @Test
    fun generatedTracksAreDifferent() {

        assertNotEquals(
            generateWalkingTrack(1),
            generateWalkingTrack(2)
        )
    }

    @Test
    fun walkingStepsAreRealistic() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            track.zipWithNext().forEach {

                val distance =
                    metersBetween(
                        it.first,
                        it.second
                    )

                assertTrue(
                    "Seed: $seed, distance: $distance",

                    distance in 0.45..2.05
                )
            }
        }
    }

    @Test
    fun matchNeverReturnsUnknownSegment() {

        val knownIds =
            network.map {
                it.id
            }.toSet()

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            val matched =
                invariantMatches(
                    track,
                    network
                )

            assertTrue(

                "Seed: $seed, matches: $matched",

                knownIds.containsAll(matched)
            )
        }
    }

    @Test
    fun matchingIsDeterministic() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            val first =
                invariantMatches(
                    track,
                    network
                )

            val second =
                invariantMatches(
                    track,
                    network
                )

            assertEquals(

                "Seed: $seed",

                first,

                second
            )
        }
    }

    @Test
    fun coverageNeverDecreases() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            val history =
                coverageHistory(
                    track,
                    network
                )

            history.zipWithNext()
                .forEach { (before, after) ->

                    assertTrue(

                        "Seed: $seed, " +
                                "$before -> $after",

                        after + 1e-9 >= before
                    )
                }
        }
    }

    @Test
    fun coverageAlwaysBetweenZeroAndOne() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            coverageHistory(
                track,
                network
            ).forEach { fraction ->

                assertTrue(

                    "Seed: $seed, " +
                            "coverage: $fraction",

                    fraction in 0.0..1.0
                )
            }
        }
    }

    @Test
    fun repeatingTrackDoesNotIncreaseCoverage() {

        repeat(INVARIANT_SEED_COUNT) { seed ->

            val track =
                generateWalkingTrack(seed)

            val once =
                invariantMatches(
                    track,
                    network
                )

            val twice =
                invariantMatches(
                    track + track,
                    network
                )

            assertEquals(
                "Seed: $seed",
                once,
                twice
            )
        }
    }

    @Test
    fun emptyTrackIsSafe() {

        val track =
            generateWalkingTrack(
                seed = 1,
                count = 0
            )

        assertTrue(track.isEmpty())

        assertTrue(

            invariantMatches(
                track,
                network
            ).isEmpty()
        )

        assertEquals(

            listOf(0.0),

            coverageHistory(
                track,
                network
            )
        )
    }

    @Test
    fun emptyNetworkIsSafe() {

        val track =
            generateWalkingTrack(1)

        assertTrue(

            invariantMatches(
                track,
                emptyList()
            ).isEmpty()
        )

        assertEquals(

            0.0,

            invariantCoverage(
                emptySet(),
                emptyList()
            ),

            0.000001
        )
    }

    @Test
    fun knownPointReallyMatches() {

        val matched =
            invariantMatches(
                listOf(
                    Point(
                        59.438,
                        24.745
                    )
                ),
                network
            )

        assertEquals(
            setOf(1L),
            matched
        )
    }
}