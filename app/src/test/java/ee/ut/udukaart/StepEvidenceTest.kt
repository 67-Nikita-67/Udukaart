package ee.ut.udukaart
import org.junit.Assert.*
import org.junit.Test

class StepEvidenceTest {

    @Test
    fun fourStatesAreDifferent() {

        val states = setOf(
            StepEvidence.NoSensor,
            StepEvidence.NoPermission,
            StepEvidence.Waiting,
            StepEvidence.Counting(10)
        )

        assertEquals(4, states.size)
    }

    @Test
    fun firstReadingStartsAtZero() {

        val counter = StepAccumulator()

        assertEquals(
            0,
            counter.update(1000)
        )
    }

    @Test
    fun stepsAreAccumulated() {

        val counter = StepAccumulator()

        counter.update(1000)

        assertEquals(
            15,
            counter.update(1015)
        )
    }

    @Test
    fun resetPreservesPreviousSteps() {

        val counter = StepAccumulator()

        counter.update(1000)
        counter.update(1020)

        assertEquals(
            25,
            counter.update(5)
        )
    }

    @Test
    fun stepsBetweenAcceptedPoints() {

        val counter = StepAccumulator()

        counter.update(1000)
        counter.update(1012)

        assertEquals(
            12,
            counter.sinceAccepted()
        )

        counter.markAccepted()
        counter.update(1017)

        assertEquals(
            5,
            counter.sinceAccepted()
        )
    }

    @Test
    fun stepsAloneAreNotEnough() {

        assertFalse(
            isWalking(
                Movement.UNKNOWN,
                0,
                20,
                null
            )
        )
    }

    @Test
    fun vehicleOverridesOtherEvidence() {

        assertFalse(
            isWalking(
                Movement.IN_VEHICLE,
                90,
                20,
                1.4
            )
        )
    }

    @Test
    fun walkingWorksWithoutSensor() {

        assertTrue(
            isWalking(
                Movement.WALKING,
                90,
                0,
                1.4
            )
        )
    }
}