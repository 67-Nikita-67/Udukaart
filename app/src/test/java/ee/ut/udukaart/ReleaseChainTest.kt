package ee.ut.udukaart

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ReleaseChainTest {

    private val healthy =
        ReleaseVitals(
            crashRate = 0.004,
            anrRate = 0.001,
            users = 5000
        )

    private val baseline =
        ReleaseBaseline(
            versionCode = 100,
            vitals = healthy
        )

    private fun initial() =
        startRelease(
            versionCode = 101,
            baseline = baseline
        )

    @Test
    fun startsAtOnePercent() {

        val state = initial()

        assertEquals(1, state.percentage)

        assertEquals(
            baseline,
            state.baseline
        )
    }

    @Test
    fun completeReleasePath() {

        var state = initial()

        val shares =
            mutableListOf(
                state.percentage
            )

        repeat(4) {

            state =
                advanceRelease(
                    state,
                    healthy
                )

            shares.add(
                state.percentage
            )
        }

        assertEquals(
            listOf(1, 5, 20, 50, 100),
            shares
        )

        assertEquals(
            ReleaseStatus.COMPLETED,
            state.status
        )
    }

    @Test
    fun smallSampleDoesNotAdvance() {

        val state =
            advanceRelease(
                initial(),
                healthy.copy(users = 3)
            )

        assertEquals(
            1,
            state.percentage
        )

        assertEquals(
            ReleaseStatus.ACTIVE,
            state.status
        )
    }

    @Test
    fun crashRateStopsRelease() {

        val state =
            advanceRelease(

                initial(),

                healthy.copy(
                    crashRate = 0.02
                )
            )

        assertEquals(
            ReleaseStatus.HALTED,
            state.status
        )
    }

    @Test
    fun anrRateStopsRelease() {

        val state =
            advanceRelease(

                initial(),

                healthy.copy(
                    anrRate = 0.01
                )
            )

        assertEquals(
            ReleaseStatus.HALTED,
            state.status
        )
    }

    @Test
    fun regressionStopsBelowAbsoluteLimit() {

        val old = healthy.copy(
            crashRate = 0.002
        )

        val current = healthy.copy(
            crashRate = 0.008
        )

        assertEquals(

            ReleaseDecision.HALT,

            releaseDecision(
                current,
                old
            )
        )
    }

    @Test
    fun oldStateIsNotChanged() {

        val first = initial()

        val second =
            advanceRelease(
                first,
                healthy
            )

        assertEquals(1, first.percentage)

        assertEquals(5, second.percentage)

        assertEquals(1, first.history.size)

        assertEquals(2, second.history.size)
    }

    @Test
    fun stoppingKeepsCurrentPercentage() {

        var state = initial()

        repeat(3) {

            state =
                advanceRelease(
                    state,
                    healthy
                )
        }

        val halted =
            haltRelease(
                state,
                "Test"
            )

        assertEquals(
            50,
            halted.percentage
        )

        assertEquals(
            ReleaseStatus.HALTED,
            halted.status
        )
    }

    @Test
    fun haltedReleaseCannotAdvance() {

        val stopped =
            haltRelease(
                initial(),
                "Test"
            )

        assertEquals(

            stopped,

            advanceRelease(
                stopped,
                healthy
            )
        )
    }

    @Test
    fun recoveryNeedsNewVersion() {

        val stopped =
            haltRelease(
                initial(),
                "Test"
            )

        assertThrows(
            IllegalArgumentException::class.java
        ) {

            recoverRelease(
                stopped,
                101,
                baseline
            )
        }
    }

    @Test
    fun recoveryUsesNewBaseline() {

        val stopped =
            haltRelease(
                initial(),
                "Test"
            )

        val newBaseline =
            ReleaseBaseline(
                100,
                healthy.copy(users = 6000)
            )

        val recovered =
            recoverRelease(
                stopped,
                102,
                newBaseline
            )

        assertEquals(
            102,
            recovered.versionCode
        )

        assertEquals(
            1,
            recovered.percentage
        )

        assertEquals(
            newBaseline,
            recovered.baseline
        )

        assertEquals(
            ReleaseStatus.ACTIVE,
            recovered.status
        )
    }

    @Test
    fun everyStageCanStopAndRecover() {

        for (index in releaseSteps.indices) {

            var state = initial()

            repeat(index) {

                state =
                    advanceRelease(
                        state,
                        healthy
                    )
            }

            val stopped =
                haltRelease(
                    state,
                    "Test stage $index"
                )

            assertEquals(
                releaseSteps[index],
                stopped.percentage
            )

            var recovered =
                recoverRelease(
                    stopped,
                    102,
                    baseline
                )

            repeat(4) {

                recovered =
                    advanceRelease(
                        recovered,
                        healthy
                    )
            }

            assertEquals(
                ReleaseStatus.COMPLETED,
                recovered.status
            )

            assertTrue(
                hasNonDecreasingShares(
                    recovered.history
                )
            )
        }
    }

    @Test
    fun oneHundredRandomReleaseChains() {

        repeat(100) { seed ->

            val random = Random(seed)

            var state = initial()

            repeat(30) {

                val previous = state

                if (
                    state.status ==
                    ReleaseStatus.HALTED
                ) {

                    state = recoverRelease(
                        state,
                        state.versionCode + 1,
                        baseline
                    )

                } else {

                    val snapshot =
                        healthy.copy(

                            crashRate =
                                random.nextDouble(
                                    0.0,
                                    0.02
                                ),

                            users =
                                random.nextInt(
                                    1,
                                    6000
                                )
                        )

                    state =
                        advanceRelease(
                            state,
                            snapshot
                        )
                }

                assertTrue(
                    "Seed: $seed",
                    state.percentage in 1..100
                )

                if (
                    previous.versionCode ==
                    state.versionCode
                ) {

                    assertTrue(
                        "Seed: $seed",
                        state.percentage >=
                                previous.percentage
                    )
                }

                assertTrue(
                    "Seed: $seed",
                    state.versionCode >=
                            previous.versionCode
                )

                assertTrue(
                    "Seed: $seed",
                    hasNonDecreasingShares(
                        state.history
                    )
                )

                assertEquals(
                    "Seed: $seed",
                    previous.baseline,
                    state.baseline
                )
            }

            if (
                state.status ==
                ReleaseStatus.HALTED
            ) {

                state = recoverRelease(
                    state,
                    state.versionCode + 1,
                    baseline
                )
            }

            repeat(4) {

                state =
                    advanceRelease(
                        state,
                        healthy
                    )
            }

            assertEquals(
                "Seed: $seed",
                ReleaseStatus.COMPLETED,
                state.status
            )
        }
    }
}