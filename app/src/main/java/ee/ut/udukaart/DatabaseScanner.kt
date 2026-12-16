package ee.ut.udukaart

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class CoordinateScanResult(
    val textFound: Boolean,
    val binaryFound: Boolean
) {
    val found: Boolean
        get() = textFound || binaryFound
}

private fun ByteArray.containsBytes(
    pattern: ByteArray
): Boolean {

    if (pattern.isEmpty()) return true

    if (pattern.size > size) return false

    for (start in 0..size - pattern.size) {

        var matches = true

        for (index in pattern.indices) {

            if (
                this[start + index] !=
                pattern[index]
            ) {

                matches = false
                break
            }
        }

        if (matches) return true
    }

    return false
}

fun scanCoordinate(
    database: File,
    coordinate: Double
): CoordinateScanResult {

    val files = listOf(
        database,
        File(database.path + "-wal"),
        File(database.path + "-shm"),
        File(database.path + "-journal")
    ).filter {
        it.exists()
    }

    val text =
        coordinate.toString()
            .toByteArray(Charsets.UTF_8)

    val bigEndian =
        ByteBuffer.allocate(8)
            .order(ByteOrder.BIG_ENDIAN)
            .putDouble(coordinate)
            .array()

    val littleEndian =
        ByteBuffer.allocate(8)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putDouble(coordinate)
            .array()

    var textFound = false
    var binaryFound = false

    for (file in files) {

        val bytes = file.readBytes()

        if (bytes.containsBytes(text)) {
            textFound = true
        }

        if (
            bytes.containsBytes(bigEndian) ||
            bytes.containsBytes(littleEndian)
        ) {
            binaryFound = true
        }
    }

    return CoordinateScanResult(
        textFound,
        binaryFound
    )
}