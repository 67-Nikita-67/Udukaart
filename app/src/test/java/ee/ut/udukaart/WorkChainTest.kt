package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class WorkChainTest {

    @Test
    fun correctOrder() {

        assertEquals(
            listOf(
                ChainStep.CHECK,
                ChainStep.DOWNLOAD,
                ChainStep.REPORT
            ),
            chainPlan()
        )
    }

    @Test
    fun beginningIsZero() {

        assertEquals(
            0,
            chainProgress(
                ChainStep.CHECK,
                0.0
            )
        )
    }

    @Test
    fun firstStepFinished() {

        assertEquals(
            33,
            chainProgress(
                ChainStep.CHECK,
                1.0
            )
        )
    }

    @Test
    fun halfwayThroughSecondStep() {

        assertEquals(
            50,
            chainProgress(
                ChainStep.DOWNLOAD,
                0.5
            )
        )
    }

    @Test
    fun secondStepFinished() {

        assertEquals(
            67,
            chainProgress(
                ChainStep.DOWNLOAD,
                1.0
            )
        )
    }

    @Test
    fun completedChain() {

        assertEquals(
            100,
            chainProgress(
                ChainStep.REPORT,
                1.0
            )
        )
    }

    @Test
    fun progressCannotExceedLimit() {

        assertEquals(
            100,
            chainProgress(
                ChainStep.REPORT,
                5.0
            )
        )
    }

    @Test
    fun progressCannotBeNegative() {

        assertEquals(
            0,
            chainProgress(
                ChainStep.CHECK,
                -1.0
            )
        )
    }

    @Test
    fun failedStepStopsNextStep() {

        assertFalse(
            canStartNextStep(
                previousSucceeded = false,
                cancelled = false
            )
        )
    }

    @Test
    fun cancelledChainStopsNextStep() {

        assertFalse(
            canStartNextStep(
                previousSucceeded = true,
                cancelled = true
            )
        )
    }

    @Test
    fun successfulStepAllowsNextStep() {

        assertTrue(
            canStartNextStep(
                previousSucceeded = true,
                cancelled = false
            )
        )
    }
}