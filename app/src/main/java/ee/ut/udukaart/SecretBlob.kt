package ee.ut.udukaart

const val BLOB_VERSION: Byte = 1
const val IV_BYTES = 12
const val GCM_TAG_BITS = 128

data class SecretBlob(
    val version: Byte,
    val iv: ByteArray,
    val payload: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SecretBlob) return false

        return version == other.version &&
                iv.contentEquals(other.iv) &&
                payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int =
        (version.toInt() * 31 +
                iv.contentHashCode()) * 31 +
                payload.contentHashCode()
}

sealed class BlobFormatException(
    message: String
) : IllegalArgumentException(message) {

    class WrongIvSize(
        val actual: Int,
        val expected: Int
    ) : BlobFormatException(
        "IV peab olema $expected baiti, oli $actual"
    )

    class EmptyPayload :
        BlobFormatException("Krüptogramm on tühi")

    class TooShort(
        val size: Int,
        val minimum: Int
    ) : BlobFormatException(
        "Plokk on liiga lühike: $size < $minimum"
    )

    class UnknownVersion(
        val version: Byte
    ) : BlobFormatException(
        "Tundmatu versioon: $version"
    )
}

fun packBlob(
    iv: ByteArray,
    payload: ByteArray
): ByteArray {

    if (iv.size != IV_BYTES) {
        throw BlobFormatException.WrongIvSize(
            iv.size,
            IV_BYTES
        )
    }

    if (payload.isEmpty()) {
        throw BlobFormatException.EmptyPayload()
    }

    return byteArrayOf(BLOB_VERSION) +
            iv + payload
}

fun unpackBlob(blob: ByteArray): SecretBlob {

    val minimum = 1 + IV_BYTES + 1

    if (blob.size < minimum) {
        throw BlobFormatException.TooShort(
            blob.size,
            minimum
        )
    }

    val version = blob[0]

    if (version != BLOB_VERSION) {
        throw BlobFormatException.UnknownVersion(
            version
        )
    }

    return SecretBlob(
        version = version,
        iv = blob.copyOfRange(
            1,
            1 + IV_BYTES
        ),
        payload = blob.copyOfRange(
            1 + IV_BYTES,
            blob.size
        )
    )
}

fun sharesIv(
    a: ByteArray,
    b: ByteArray
): Boolean =
    unpackBlob(a).iv.contentEquals(
        unpackBlob(b).iv
    )