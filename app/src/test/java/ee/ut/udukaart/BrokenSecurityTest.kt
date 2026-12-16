package ee.ut.udukaart

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class BrokenSecurityTest {

    private class Consent(
        var allowed: Boolean? = null
    ) : BackupConsent {

        override suspend fun answer() =
            allowed

        override suspend fun setAnswer(
            allowed: Boolean
        ) {
            this.allowed = allowed
        }
    }

    private class Cloud : BackupCloud {

        val documents =
            mutableMapOf<String, Map<String, Any>>()

        var writes = 0

        var gate: CompletableDeferred<Unit>? =
            null

        override suspend fun put(
            uid: String,
            collection: String,
            id: String,
            fields: Map<String, Any>
        ) {

            gate?.await()

            writes++

            documents[
                "$uid/$collection/$id"
            ] = fields
        }

        override suspend fun deleteAll(
            uid: String
        ) {

            documents.keys.removeAll {
                it.startsWith("$uid/")
            }
        }
    }

    private val history =
        object : LocalHistory {

            override suspend fun openedSpans() =
                listOf(
                    BackupSpan(
                        12345L,
                        0,
                        0.0,
                        20.0,
                        1760000000000L
                    ),
                    BackupSpan(
                        67890L,
                        0,
                        10.0,
                        30.0,
                        1760000001000L
                    )
                )

            override suspend fun points() =
                listOf(
                    TrackPoint(
                        latitude = 59.437123,
                        longitude = 24.753456,
                        accuracyMeters = 5f,
                        timeMillis = 1760000000000L
                    )
                )
        }

    @Test
    fun unansweredIsNotConsent() = runTest {

        val cloud = Cloud()

        val backup = CloudBackup(
            cloud,
            Consent(null),
            history
        ) { "user" }

        backup.backUpAll()

        assertTrue(cloud.documents.isEmpty())
    }

    @Test
    fun onlySpansAreUploaded() = runTest {

        val cloud = Cloud()

        val backup = CloudBackup(
            cloud,
            Consent(true),
            history
        ) { "user" }

        backup.backUpAll()

        assertEquals(
            2,
            cloud.documents.size
        )

        for ((path, fields) in cloud.documents) {

            assertTrue("/spans/" in path)

            assertEquals(
                setOf(
                    "wayId",
                    "seq",
                    "fromM",
                    "toM",
                    "openedAtMillis"
                ),
                fields.keys
            )
        }
    }

    @Test
    fun turningOffDeletesCloud() = runTest {

        val cloud = Cloud()

        val backup = CloudBackup(
            cloud,
            Consent(true),
            history
        ) { "user" }

        backup.backUpAll()
        backup.turnOff()

        assertTrue(cloud.documents.isEmpty())
    }

    @Test
    fun turnOffDuringUpload() = runTest {

        val cloud = Cloud()

        val gate =
            CompletableDeferred<Unit>()

        cloud.gate = gate

        val consent = Consent(true)

        val backup = CloudBackup(
            cloud,
            consent,
            history
        ) { "user" }

        val upload = launch {
            backup.backUpAll()
        }

        runCurrent()

        val stopping = launch {
            backup.turnOff()
        }

        runCurrent()

        assertEquals(
            false,
            consent.allowed
        )

        gate.complete(Unit)

        upload.join()
        stopping.join()

        assertEquals(
            1,
            cloud.writes
        )

        assertTrue(
            cloud.documents.isEmpty()
        )
    }

    @Test
    fun logsDoNotRevealHistory() = runTest {

        ShadowLog.clear()

        val backup = CloudBackup(
            Cloud(),
            Consent(true),
            history
        ) { "user" }

        backup.backUpAll()

        val logs = ShadowLog.getLogs()
            .joinToString("\n") {
                it.msg
            }

        assertFalse(
            logs.contains("12345")
        )

        assertFalse(
            logs.contains("1760000000000")
        )

        assertFalse(
            logs.contains("59.437123")
        )

        assertFalse(
            logs.contains("24.753456")
        )
    }

    @Test
    fun noAccountMeansNoBackup() = runTest {

        val cloud = Cloud()

        val backup = CloudBackup(
            cloud,
            Consent(true),
            history
        ) { null }

        backup.backUpAll()

        assertTrue(
            cloud.documents.isEmpty()
        )
    }
}