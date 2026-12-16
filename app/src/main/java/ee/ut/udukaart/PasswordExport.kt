package ee.ut.udukaart

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

const val EXPORT_ITERATIONS = 600_000

const val EXPORT_SALT_BYTES = 16

const val EXPORT_VERSION = 1

private const val EXPORT_MAGIC = "UDUK"

class PasswordExportException(
    message: String,
    cause: Throwable? = null
) : IllegalArgumentException(
    message,
    cause
)

fun deriveExportKey(
    password: CharArray,
    salt: ByteArray,
    iterations: Int = EXPORT_ITERATIONS
): SecretKey {

    require(password.isNotEmpty())

    require(iterations in
            100_000..2_000_000)

    val spec = PBEKeySpec(
        password,
        salt,
        iterations,
        256
    )

    try {

        val factory =
            SecretKeyFactory.getInstance(
                "PBKDF2WithHmacSHA256"
            )

        val bytes =
            factory.generateSecret(spec)
                .encoded

        return try {

            SecretKeySpec(bytes, "AES")

        } finally {

            bytes.fill(0)
        }

    } finally {

        spec.clearPassword()
    }
}

fun passwordExport(
    input: InputStream,
    output: OutputStream,
    password: CharArray
) {

    if (password.isEmpty()) {

        throw PasswordExportException(
            "Password must not be empty"
        )
    }

    val salt =
        ByteArray(EXPORT_SALT_BYTES)

    SecureRandom().nextBytes(salt)

    val key = deriveExportKey(
        password,
        salt
    )

    val header =
        DataOutputStream(output)

    header.writeBytes(EXPORT_MAGIC)

    header.writeByte(EXPORT_VERSION)

    header.writeInt(EXPORT_ITERATIONS)

    header.write(salt)

    header.flush()

    encryptStream(
        input,
        header,
        key
    )
}

fun passwordImport(
    input: InputStream,
    output: OutputStream,
    password: CharArray
) {

    if (password.isEmpty()) {

        throw PasswordExportException(
            "Password must not be empty"
        )
    }

    try {

        val data =
            DataInputStream(input)

        val magic = ByteArray(4)

        data.readFully(magic)

        if (
            String(magic, Charsets.US_ASCII)
            != EXPORT_MAGIC
        ) {

            throw PasswordExportException(
                "Unknown file format"
            )
        }

        val version =
            data.readUnsignedByte()

        if (version != EXPORT_VERSION) {

            throw PasswordExportException(
                "Unsupported export version"
            )
        }

        val iterations = data.readInt()

        if (
            iterations !in
            100_000..2_000_000
        ) {

            throw PasswordExportException(
                "Invalid iteration count"
            )
        }

        val salt =
            ByteArray(EXPORT_SALT_BYTES)

        data.readFully(salt)

        val key = deriveExportKey(
            password,
            salt,
            iterations
        )

        decryptStream(
            data,
            output,
            key
        )

    } catch (e: PasswordExportException) {

        throw e

    } catch (e: Exception) {

        throw PasswordExportException(
            "Wrong password or damaged file",
            e
        )
    }
}