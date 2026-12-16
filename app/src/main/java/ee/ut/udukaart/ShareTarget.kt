package ee.ut.udukaart

import android.content.Intent
import android.net.Uri
import android.os.Build
import java.net.URI

const val MAX_SHARED_IMAGES = 20

enum class ShareError {

    WRONG_ACTION,

    WRONG_TYPE,

    EMPTY_STREAM,

    TOO_MANY_IMAGES,

    UNSAFE_URI,

    MALFORMED
}

sealed interface ShareImagesResult {

    data class Accepted(
        val addresses: List<String>
    ) : ShareImagesResult

    data class Rejected(
        val error: ShareError
    ) : ShareImagesResult
}

fun readSharedText(
    intent: Intent?
): String? {

    if (
        intent?.action != Intent.ACTION_SEND ||
        intent.type != "text/plain"
    ) {
        return null
    }

    return intent
        .getCharSequenceExtra(
            Intent.EXTRA_TEXT
        )
        ?.toString()
        ?.trim()
        ?.takeIf {
            it.isNotEmpty()
        }
}

fun parseSharedImages(
    action: String?,
    mimeType: String?,
    addresses: List<String>
): ShareImagesResult {

    fun reject(error: ShareError) =
        ShareImagesResult.Rejected(error)

    if (
        action != Intent.ACTION_SEND &&
        action != Intent.ACTION_SEND_MULTIPLE
    ) {
        return reject(
            ShareError.WRONG_ACTION
        )
    }

    if (
        mimeType == null ||
        !mimeType.startsWith("image/") ||
        mimeType.length <= 6
    ) {
        return reject(
            ShareError.WRONG_TYPE
        )
    }

    if (addresses.isEmpty()) {

        return reject(
            ShareError.EMPTY_STREAM
        )
    }

    if (
        addresses.size >
        MAX_SHARED_IMAGES
    ) {
        return reject(
            ShareError.TOO_MANY_IMAGES
        )
    }

    if (
        action == Intent.ACTION_SEND &&
        addresses.size != 1
    ) {
        return reject(
            ShareError.MALFORMED
        )
    }

    for (address in addresses) {

        val uri = try {

            URI(address)

        } catch (e: Exception) {

            return reject(
                ShareError.MALFORMED
            )
        }

        if (
            uri.scheme != "content" ||
            uri.rawAuthority.isNullOrBlank()
        ) {
            return reject(
                ShareError.UNSAFE_URI
            )
        }
    }

    return ShareImagesResult.Accepted(
        addresses.distinct()
    )
}

@Suppress("DEPRECATION")
fun readSharedImages(
    intent: Intent?
): ShareImagesResult {

    if (intent == null) {

        return ShareImagesResult.Rejected(
            ShareError.WRONG_ACTION
        )
    }

    try {

        val addresses =
            mutableListOf<String>()

        when (intent.action) {

            Intent.ACTION_SEND -> {

                val uri =
                    if (
                        Build.VERSION.SDK_INT >= 33
                    ) {

                        intent.getParcelableExtra(
                            Intent.EXTRA_STREAM,
                            Uri::class.java
                        )

                    } else {

                        intent.getParcelableExtra<Uri>(
                            Intent.EXTRA_STREAM
                        )
                    }

                uri?.let {
                    addresses.add(it.toString())
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {

                val uris =
                    if (
                        Build.VERSION.SDK_INT >= 33
                    ) {

                        intent.getParcelableArrayListExtra(
                            Intent.EXTRA_STREAM,
                            Uri::class.java
                        )

                    } else {

                        intent.getParcelableArrayListExtra<Uri>(
                            Intent.EXTRA_STREAM
                        )
                    }

                uris.orEmpty().forEach {

                    addresses.add(
                        it.toString()
                    )
                }
            }
        }

        return parseSharedImages(
            action = intent.action,
            mimeType = intent.type,
            addresses = addresses
        )

    } catch (e: Exception) {

        return ShareImagesResult.Rejected(
            ShareError.MALFORMED
        )
    }
}

fun shareErrorMessage(
    error: ShareError
): String = when (error) {

    ShareError.WRONG_ACTION ->
        "Vale tegevus"

    ShareError.WRONG_TYPE ->
        "Vale failitüüp"

    ShareError.EMPTY_STREAM ->
        "Pilte ei leitud"

    ShareError.TOO_MANY_IMAGES ->
        "Liiga palju pilte"

    ShareError.UNSAFE_URI ->
        "Ebaturvaline faili aadress"

    ShareError.MALFORMED ->
        "Vigane kavatsus"
}