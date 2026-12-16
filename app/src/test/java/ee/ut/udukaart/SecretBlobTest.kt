package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class SecretBlobTest {

    private val iv = ByteArray(12) {
        (it + 10).toByte()
    }

    private val payload =
        "test data".toByteArray()

    @Test
    fun roundTrip() {

        val restored =
            unpackBlob(packBlob(iv, payload))

        assertEquals(
            BLOB_VERSION,
            restored.version
        )

        assertArrayEquals(
            iv,
            restored.iv
        )

        assertArrayEquals(
            payload,
            restored.payload
        )
    }

    @Test
    fun versionIsFirstByte() {

        val bytes = packBlob(iv, payload)

        assertEquals(
            BLOB_VERSION,
            bytes[0]
        )
    }

    @Test
    fun ivFollowsVersion() {

        val bytes = packBlob(iv, payload)

        assertArrayEquals(
            iv,
            bytes.copyOfRange(1, 13)
        )
    }

    @Test(
        expected =
            BlobFormatException.UnknownVersion::class
    )
    fun wrongVersionIsRejected() {

        val bytes = packBlob(iv, payload)

        bytes[0] = 9

        unpackBlob(bytes)
    }

    @Test(
        expected =
            BlobFormatException.TooShort::class
    )
    fun shortBlobIsRejected() {

        unpackBlob(ByteArray(5))
    }

    @Test(
        expected =
            BlobFormatException.WrongIvSize::class
    )
    fun wrongIvSizeIsRejected() {

        packBlob(
            ByteArray(5),
            payload
        )
    }

    @Test(
        expected =
            BlobFormatException.EmptyPayload::class
    )
    fun emptyPayloadIsRejected() {

        packBlob(
            iv,
            ByteArray(0)
        )
    }

    @Test
    fun sameIvCanBeDetected() {

        val first =
            packBlob(iv, payload)

        val second =
            packBlob(
                iv,
                "other".toByteArray()
            )

        assertTrue(
            sharesIv(first, second)
        )
    }
}