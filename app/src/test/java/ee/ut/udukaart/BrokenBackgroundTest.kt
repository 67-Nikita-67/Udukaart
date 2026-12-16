package ee.ut.udukaart

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class BrokenBackgroundTest {

    @Test
    fun correctVisitEndTime() {

        val lastNew =
            (8 * 60L + 40) * 60_000L

        val check =
            (11 * 60L + 40) * 60_000L

        val visit =
            VisitEntity(
                startedAtMillis =
                    8 * 60L * 60_000L,

                lastNewAtMillis =
                    lastNew
            )

        assertTrue(
            isVisitOver(
                visit,
                check
            )
        )

        assertEquals(
            (8 * 60L + 55) * 60_000L,
            visitEnd(visit)
        )
    }

    @Test
    fun visitHasNotExpiredYet() {

        val visit =
            VisitEntity(
                startedAtMillis = 1000L,
                lastNewAtMillis = 2000L
            )

        assertFalse(
            isVisitOver(
                visit,
                2000L + VISIT_END_MS - 1
            )
        )
    }

    @Test
    fun eachReportHasItsOwnId() {

        assertNotEquals(
            visitReportId(1L),
            visitReportId(2L)
        )
    }

    @Test
    fun discoveryNotificationIsPrivate() {

        assertEquals(
            LockScreenVisibility.PRIVATE,
            visibilityFor(
                NotificationKind.DISCOVERY
            )
        )
    }

    @Test
    fun noNotificationAtNight() {

        assertFalse(
            shouldNotifyVisit(
                appInForeground = false,
                hourOfDay = 23,
                notificationsEnabled = true
            )
        )
    }

    @Test
    fun noNotificationInForeground() {

        assertFalse(
            shouldNotifyVisit(
                appInForeground = true,
                hourOfDay = 12,
                notificationsEnabled = true
            )
        )
    }

    private class FakeActions(
        var permission: Boolean
    ) : DiscoveryActions {

        val calls =
            mutableListOf<String>()

        override suspend fun save(
            enabled: Boolean
        ) {
            calls.add("save:$enabled")
        }

        override fun permissionsGranted() =
            permission

        override fun subscribe() {
            calls.add("subscribe")
        }

        override fun unsubscribe() {
            calls.add("unsubscribe")
        }

        override fun stopRecording() {
            calls.add("stop")
        }
    }

    @Test
    fun switchOffStopsEverything() =
        runTest {

            val actions =
                FakeActions(true)

            onDiscoverySwitch(
                false,
                actions
            )

            assertEquals(
                listOf(
                    "save:false",
                    "unsubscribe",
                    "stop"
                ),
                actions.calls
            )
        }

    @Test
    fun switchOnWithoutPermission() =
        runTest {

            val actions =
                FakeActions(false)

            onDiscoverySwitch(
                true,
                actions
            )

            assertFalse(
                "subscribe" in actions.calls
            )
        }

    @Test
    fun switchOnWithPermissions() =
        runTest {

            val actions =
                FakeActions(true)

            onDiscoverySwitch(
                true,
                actions
            )

            assertEquals(
                listOf(
                    "save:true",
                    "subscribe"
                ),
                actions.calls
            )
        }

    @Test
    fun allThreePermissionsRequired() {

        assertTrue(
            shouldWatchWalking(
                true,
                true,
                true,
                true
            )
        )

        assertFalse(
            shouldWatchWalking(
                true,
                true,
                true,
                false
            )
        )
    }
}