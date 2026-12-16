package ee.ut.udukaart

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

const val THUMBNAIL_MAX_SIDE = 300
const val SHARE_MAX_SIDE = 1080
const val LOCATION_MAX_AGE_MS = 120_000L

fun sampleSizeFor(
    width: Int,
    height: Int,
    maxSide: Int
): Int {

    if (
        width <= 0 ||
        height <= 0 ||
        maxSide <= 0
    ) return 1

    var sample = 1

    while (
        width / sample > maxSide ||
        height / sample > maxSide
    ) {
        sample *= 2
    }

    return sample
}

fun scaledSize(
    width: Int,
    height: Int,
    maxSide: Int
): Pair<Int, Int> {

    if (
        width <= 0 ||
        height <= 0 ||
        maxSide <= 0
    ) return 0 to 0

    val longest = max(width, height)

    if (longest <= maxSide) {
        return width to height
    }

    val factor =
        maxSide.toDouble() / longest

    return max(
        1,
        (width * factor).roundToInt()
    ) to max(
        1,
        (height * factor).roundToInt()
    )
}

fun bitmapBytes(
    width: Int,
    height: Int
): Long =
    width.toLong() * height * 4L

const val ORIENTATION_NORMAL = 1
const val ORIENTATION_FLIP_HORIZONTAL = 2
const val ORIENTATION_ROTATE_180 = 3
const val ORIENTATION_FLIP_VERTICAL = 4
const val ORIENTATION_TRANSPOSE = 5
const val ORIENTATION_ROTATE_90 = 6
const val ORIENTATION_TRANSVERSE = 7
const val ORIENTATION_ROTATE_270 = 8

fun exifRotationDegrees(
    orientation: Int
): Int = when (orientation) {

    ORIENTATION_ROTATE_90,
    ORIENTATION_TRANSPOSE -> 90

    ORIENTATION_ROTATE_180,
    ORIENTATION_FLIP_VERTICAL -> 180

    ORIENTATION_ROTATE_270,
    ORIENTATION_TRANSVERSE -> 270

    else -> 0
}

fun exifIsMirrored(
    orientation: Int
): Boolean = orientation in setOf(
    ORIENTATION_FLIP_HORIZONTAL,
    ORIENTATION_FLIP_VERTICAL,
    ORIENTATION_TRANSPOSE,
    ORIENTATION_TRANSVERSE
)

fun rotatedSize(
    width: Int,
    height: Int,
    degrees: Int
): Pair<Int, Int> =
    if (degrees == 90 || degrees == 270) {
        height to width
    } else {
        width to height
    }

fun captureStamp(
    millis: Long
): String =
    SimpleDateFormat(
        "yyyy-MM-dd-HHmmss",
        Locale.ROOT
    ).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(millis))

fun photoFileName(
    stamp: String,
    sequence: Int = 0
): String {

    val suffix =
        if (sequence > 0) "-$sequence"
        else ""

    return "udukaart-$stamp$suffix.jpg"
}

fun freePhotoFileName(
    stamp: String,
    taken: (String) -> Boolean
): String {

    var sequence = 0

    while (
        taken(photoFileName(stamp, sequence))
    ) {
        sequence++
    }

    return photoFileName(stamp, sequence)
}

fun thumbnailFileName(
    photoFileName: String
): String =
    "thumb-$photoFileName"

const val PENDING_SUFFIX = ".part"
const val PENDING_MAX_AGE_MS = 86_400_000L

fun pendingFileName(
    finalName: String
): String =
    finalName + PENDING_SUFFIX

fun finalFileName(
    pendingName: String
): String =
    pendingName.removeSuffix(PENDING_SUFFIX)

fun isStalePending(
    name: String,
    lastModifiedMillis: Long,
    nowMillis: Long
): Boolean =
    name.endsWith(PENDING_SUFFIX) &&
            nowMillis - lastModifiedMillis >
            PENDING_MAX_AGE_MS

enum class LocationConfidence {
    FRESH,
    STALE,
    UNKNOWN
}

fun locationConfidence(
    locationTimeMillis: Long?,
    photoTimeMillis: Long,
    maxAgeMs: Long = LOCATION_MAX_AGE_MS
): LocationConfidence = when {

    locationTimeMillis == null ->
        LocationConfidence.UNKNOWN

    photoTimeMillis - locationTimeMillis
            in 0..maxAgeMs ->
        LocationConfidence.FRESH

    else ->
        LocationConfidence.STALE
}

data class PhotoPlace(
    val point: Point?,
    val confidence: LocationConfidence
)

fun photoPlace(
    lastPoint: Point?,
    lastPointMillis: Long?,
    photoTimeMillis: Long
): PhotoPlace {

    if (lastPoint == null) {
        return PhotoPlace(
            null,
            LocationConfidence.UNKNOWN
        )
    }

    return PhotoPlace(
        lastPoint,
        locationConfidence(
            lastPointMillis,
            photoTimeMillis
        )
    )
}