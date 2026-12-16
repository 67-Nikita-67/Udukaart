package ee.ut.udukaart

import android.content.Intent
import org.junit.Assert.*
import org.junit.Test

class SharedImagesTest {

    @Test
    fun oneImage() {

        val result = parseSharedImages(
            Intent.ACTION_SEND,
            "image/jpeg",
            listOf(
                "content://gallery/photo/1"
            )
        )

        assertEquals(
            ShareImagesResult.Accepted(
                listOf(
                    "content://gallery/photo/1"
                )
            ),
            result
        )
    }

    @Test
    fun multipleImages() {

        val addresses = listOf(
            "content://gallery/photo/1",
            "content://gallery/photo/2"
        )

        assertEquals(
            ShareImagesResult.Accepted(
                addresses
            ),
            parseSharedImages(
                Intent.ACTION_SEND_MULTIPLE,
                "image/*",
                addresses
            )
        )
    }

    @Test
    fun wrongType() {

        assertEquals(
            ShareImagesResult.Rejected(
                ShareError.WRONG_TYPE
            ),
            parseSharedImages(
                Intent.ACTION_SEND,
                "text/plain",
                listOf(
                    "content://gallery/photo/1"
                )
            )
        )
    }

    @Test
    fun fileAddressIsRejected() {

        assertEquals(
            ShareImagesResult.Rejected(
                ShareError.UNSAFE_URI
            ),
            parseSharedImages(
                Intent.ACTION_SEND,
                "image/jpeg",
                listOf(
                    "file:///sdcard/photo.jpg"
                )
            )
        )
    }

    @Test
    fun emptyIntent() {

        assertEquals(
            ShareImagesResult.Rejected(
                ShareError.EMPTY_STREAM
            ),
            parseSharedImages(
                Intent.ACTION_SEND,
                "image/jpeg",
                emptyList()
            )
        )
    }

    @Test
    fun wrongAction() {

        assertEquals(
            ShareImagesResult.Rejected(
                ShareError.WRONG_ACTION
            ),
            parseSharedImages(
                Intent.ACTION_VIEW,
                "image/jpeg",
                listOf(
                    "content://gallery/photo/1"
                )
            )
        )
    }

    @Test
    fun tooManyImages() {

        val addresses =
            (1..21).map {

                "content://gallery/photo/$it"
            }

        assertEquals(
            ShareImagesResult.Rejected(
                ShareError.TOO_MANY_IMAGES
            ),
            parseSharedImages(
                Intent.ACTION_SEND_MULTIPLE,
                "image/jpeg",
                addresses
            )
        )
    }

    @Test
    fun duplicateImagesAreRemoved() {

        val address =
            "content://gallery/photo/1"

        assertEquals(
            ShareImagesResult.Accepted(
                listOf(address)
            ),
            parseSharedImages(
                Intent.ACTION_SEND_MULTIPLE,
                "image/jpeg",
                listOf(address, address)
            )
        )
    }
}