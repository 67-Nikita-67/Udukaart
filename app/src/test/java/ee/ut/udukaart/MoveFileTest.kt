package ee.ut.udukaart

import java.io.ByteArrayInputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.Cipher
import javax.crypto.KeyGenerator

@RunWith(RobolectricTestRunner::class)
class MoveFileTest {

    private val now = 1760000000000L

    private val network =
        mapOf(
            MoveSegmentKey(100L, 0) to
                    MoveNetworkSegment(1L, 100.0)
        )

    private fun validXml(): String =
        buildString {

            writeMoveFile(
                this,
                "Tallinn",
                now,
                listOf(
                    MovedSpan(
                        100L,
                        0,
                        100.0,
                        10.0,
                        30.0,
                        now - 1000
                    )
                ),
                listOf(
                    TrackPoint(
                        latitude = 59.437123,
                        longitude = 24.753456,
                        accuracyMeters = 0f,
                        timeMillis = now - 1000
                    )
                )
            )
        }

    private fun read(
        xml: String,
        limit: Int = 100
    ): MoveReadResult {

        val bytes =
            xml.toByteArray()

        return readMoveFile(
            size = bytes.size.toLong(),
            openInput = {
                ByteArrayInputStream(bytes)
            },
            expectedCity = "Tallinn",
            network = network,
            nowMillis = now,
            maxRecords = limit
        )
    }

    @Test
    fun validFileIsAccepted() {

        val result =
            read(validXml())

        assertTrue(
            result is MoveReadResult.Accepted
        )
    }

    @Test
    fun wrongCityIsRejected() {

        val xml =
            validXml().replace(
                "Tallinn",
                "Tartu"
            )

        assertEquals(
            MoveReadResult.Rejected(
                MoveRejection.WrongCity
            ),
            read(xml)
        )
    }

    @Test
    fun wrongVersionIsRejected() {

        val xml =
            validXml().replace(
                "version=\"1\"",
                "version=\"9\""
            )

        assertEquals(
            MoveReadResult.Rejected(
                MoveRejection.WrongVersion
            ),
            read(xml)
        )
    }

    @Test
    fun invalidMetersAreRejected() {

        val xml =
            validXml().replace(
                "toM=\"30.00\"",
                "toM=\"300.00\""
            )

        assertEquals(
            MoveReadResult.Rejected(
                MoveRejection.InvalidField(
                    1,
                    "meters"
                )
            ),
            read(xml)
        )
    }

    @Test
    fun invalidCoordinatesAreRejected() {

        val xml =
            validXml().replace(
                "59.437123",
                "999.000000"
            )

        assertTrue(
            read(xml)
                    is MoveReadResult.Rejected
        )
    }

    @Test
    fun tooLargeFileIsNotOpened() {

        var opened = false

        val result = readMoveFile(
            MOVE_MAX_BYTES + 1,
            openInput = {

                opened = true

                ByteArrayInputStream(
                    byteArrayOf()
                )
            },
            expectedCity = "Tallinn",
            network = network
        )

        assertFalse(opened)

        assertEquals(
            MoveReadResult.Rejected(
                MoveRejection.TooLarge
            ),
            result
        )
    }

    @Test
    fun recordLimitIsEnforced() {

        assertEquals(
            MoveReadResult.Rejected(
                MoveRejection.TooManyRecords
            ),
            read(validXml(), limit = 1)
        )
    }

    @Test
    fun nestedStructureIsRejected() {

        val xml =
            validXml().replace(
                "</udukaart-move>",
                "<unknown><nested/></unknown></udukaart-move>"
            )

        assertTrue(
            read(xml)
                    is MoveReadResult.Rejected
        )
    }

    @Test
    fun cancelledAuthenticationWritesNothing() = runTest {

        val data =
            (read(validXml())
                    as MoveReadResult.Accepted).data

        var writes = 0

        val lock = object : MoveLock {

            override fun state() =
                MoveLockState.READY

            override suspend fun authenticate() =
                MoveAuthOutcome.Cancelled
        }

        val store = object : MoveStore {

            override suspend fun restoreAtomically(
                data: ValidatedMove,
                sealedArchive: ByteArray
            ) {
                writes++
            }
        }

        assertEquals(
            MoveRestoreResult.AUTH_CANCELLED,
            restoreMove(data, lock, store)
        )

        assertEquals(0, writes)
    }

    @Test
    fun unavailableLocksWriteNothing() = runTest {

        val data =
            (read(validXml())
                    as MoveReadResult.Accepted).data

        for (
        state in MoveLockState.values()
            .filter {
                it != MoveLockState.READY
            }
        ) {

            var writes = 0

            val lock = object : MoveLock {

                override fun state() =
                    state

                override suspend fun authenticate():
                        MoveAuthOutcome =
                    error("Must not authenticate")
            }

            val store = object : MoveStore {

                override suspend fun restoreAtomically(
                    data: ValidatedMove,
                    sealedArchive: ByteArray
                ) {
                    writes++
                }
            }

            assertEquals(
                MoveRestoreResult.LOCK_UNAVAILABLE,
                restoreMove(data, lock, store)
            )

            assertEquals(0, writes)
        }
    }

    @Test
    fun confirmedCipherAllowsRestore() = runTest {

        val data =
            (read(validXml())
                    as MoveReadResult.Accepted).data

        val key =
            KeyGenerator.getInstance("AES")
                .generateKey()

        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.ENCRYPT_MODE,
            key
        )

        var writes = 0

        val lock = object : MoveLock {

            override fun state() =
                MoveLockState.READY

            override suspend fun authenticate() =
                MoveAuthOutcome.Unlocked(cipher)
        }

        val store = object : MoveStore {

            override suspend fun restoreAtomically(
                data: ValidatedMove,
                sealedArchive: ByteArray
            ) {

                assertTrue(
                    sealedArchive.isNotEmpty()
                )

                writes++
            }
        }

        assertEquals(
            MoveRestoreResult.RESTORED,
            restoreMove(data, lock, store)
        )

        assertEquals(1, writes)

        assertEquals(
            MoveRestoreResult.INVALID_CIPHER,
            restoreMove(data, lock, store)
        )

        assertEquals(1, writes)
    }
}