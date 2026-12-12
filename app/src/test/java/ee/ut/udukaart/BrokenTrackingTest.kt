package ee.ut.udukaart
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.DetectedActivity
import org.junit.Assert.*
import org.junit.Test

class BrokenTrackingTest {

    @Test
    fun runningIsNotWalking() {

        assertFalse(
            brokenWalkingAfter(
                DetectedActivity.RUNNING,
                ActivityTransition.ACTIVITY_TRANSITION_ENTER
            )
        )
    }

    @Test
    fun walkingExitStopsTracking() {

        assertFalse(
            brokenWalkingAfter(
                DetectedActivity.WALKING,
                ActivityTransition.ACTIVITY_TRANSITION_EXIT
            )
        )
    }

    @Test
    fun walkingEnterStartsTracking() {

        assertTrue(
            brokenWalkingAfter(
                DetectedActivity.WALKING,
                ActivityTransition.ACTIVITY_TRANSITION_ENTER
            )
        )
    }
}