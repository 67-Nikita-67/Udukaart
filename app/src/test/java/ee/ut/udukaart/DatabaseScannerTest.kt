package ee.ut.udukaart

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class DatabaseScannerTest {

    private val coordinate = 59.437123

    @Test
    fun detectsPlainText() {

        val file = File.createTempFile(
            "coordinate",
            ".db"
        )

        try {

            file.writeText(
                "Test coordinate: $coordinate"
            )

            val result =
                scanCoordinate(file, coordinate)

            assertTrue(result.textFound)

        } finally {

            file.delete()
        }
    }

    @Test
    fun detectsBinaryDouble() {

        val file = File.createTempFile(
            "coordinate",
            ".db"
        )

        try {

            val bytes =
                ByteBuffer.allocate(8)
                    .order(ByteOrder.BIG_ENDIAN)
                    .putDouble(coordinate)
                    .array()

            file.writeBytes(bytes)

            val result =
                scanCoordinate(file, coordinate)

            assertTrue(result.binaryFound)

        } finally {

            file.delete()
        }
    }

    @Test
    fun missingCoordinateIsNotFound() {

        val file = File.createTempFile(
            "coordinate",
            ".db"
        )

        try {

            file.writeText(
                "No coordinates here"
            )

            val result =
                scanCoordinate(file, coordinate)

            assertFalse(result.found)

        } finally {

            file.delete()
        }
    }
}