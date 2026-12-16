package ee.ut.udukaart

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test
import kotlin.system.measureTimeMillis

class PasswordExportTest {

    private val password =
        "test-password-123".toCharArray()

    private val text =
        "Udukaart test export"

    private fun encrypted(): ByteArray {

        val output =
            ByteArrayOutputStream()

        passwordExport(
            ByteArrayInputStream(
                text.toByteArray()
            ),
            output,
            password
        )

        return output.toByteArray()
    }

    @Test
    fun roundTrip() {

        val output =
            ByteArrayOutputStream()

        passwordImport(
            ByteArrayInputStream(encrypted()),
            output,
            password
        )

        assertEquals(
            text,
            output.toString("UTF-8")
        )
    }

    @Test(
        expected =
            PasswordExportException::class
    )
    fun wrongPassword() {

        passwordImport(
            ByteArrayInputStream(encrypted()),
            ByteArrayOutputStream(),
            "wrong".toCharArray()
        )
    }

    @Test(
        expected =
            PasswordExportException::class
    )
    fun damagedFile() {

        val bytes = encrypted()

        val index =
            bytes.lastIndex - 5

        bytes[index] =
            (bytes[index].toInt() xor 1)
                .toByte()

        passwordImport(
            ByteArrayInputStream(bytes),
            ByteArrayOutputStream(),
            password
        )
    }

    @Test(
        expected =
            PasswordExportException::class
    )
    fun emptyPassword() {

        passwordExport(
            ByteArrayInputStream(
                text.toByteArray()
            ),
            ByteArrayOutputStream(),
            charArrayOf()
        )
    }

    @Test
    fun saltsAreDifferent() {

        val a = encrypted()
        val b = encrypted()

        assertFalse(
            a.copyOfRange(9, 25)
                .contentEquals(
                    b.copyOfRange(9, 25)
                )
        )
    }

    @Test
    fun measureKeyDerivation() {

        val elapsed = measureTimeMillis {

            deriveExportKey(
                password,
                ByteArray(16)
            )
        }

        println(
            "C12 PBKDF2: $elapsed ms"
        )

        println(
            "Iterations: $EXPORT_ITERATIONS"
        )
    }
}