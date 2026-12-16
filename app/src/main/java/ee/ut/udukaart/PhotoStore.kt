package ee.ut.udukaart

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class PhotoStore(
    private val context: Context
) {

    fun photoDir(): File =
        File(context.filesDir, "photos")
            .apply { mkdirs() }

    fun thumbnailDir(): File =
        File(context.filesDir, "thumbnails")
            .apply { mkdirs() }

    fun shareDir(): File =
        File(context.cacheDir, "shared")
            .apply { mkdirs() }

    fun photoFile(name: String): File {

        require(
            File(name).name == name &&
                    name != "." &&
                    name != ".."
        )

        return File(photoDir(), name)
    }

    fun thumbnailFile(name: String): File {

        require(
            File(name).name == name &&
                    name != "." &&
                    name != ".."
        )

        return File(thumbnailDir(), name)
    }

    suspend fun readSize(
        file: File
    ): Pair<Int, Int> =
        withContext(Dispatchers.IO) {

            val options =
                BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

            BitmapFactory.decodeFile(
                file.path,
                options
            )

            options.outWidth to options.outHeight
        }

    suspend fun decodeScaled(
        file: File,
        maxSide: Int
    ): Bitmap? =
        withContext(Dispatchers.IO) {

            val (width, height) =
                readSize(file)

            val options =
                BitmapFactory.Options().apply {

                    inSampleSize =
                        sampleSizeFor(
                            width,
                            height,
                            maxSide
                        )

                    inPreferredConfig =
                        Bitmap.Config.ARGB_8888
                }

            BitmapFactory.decodeFile(
                file.path,
                options
            )
        }

    suspend fun rotateByExif(
        bitmap: Bitmap,
        file: File
    ): Bitmap =
        withContext(Dispatchers.Default) {

            val orientation =
                ExifInterface(file.absolutePath)
                    .getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ORIENTATION_NORMAL
                    )

            val degrees =
                exifRotationDegrees(orientation)

            val mirrored =
                exifIsMirrored(orientation)

            if (degrees == 0 && !mirrored) {
                return@withContext bitmap
            }

            val matrix = Matrix().apply {

                postRotate(
                    degrees.toFloat()
                )

                if (mirrored) {
                    postScale(-1f, 1f)
                }
            }

            Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )
        }

    suspend fun stripLocation(
        file: File
    ) =
        withContext(Dispatchers.IO) {

            val exif =
                ExifInterface(file.absolutePath)

            for (tag in GPS_TAGS) {
                exif.setAttribute(tag, null)
            }

            exif.saveAttributes()
        }

    suspend fun readTakenAt(
        file: File,
        pickedAtMillis: Long
    ): Long =
        withContext(Dispatchers.IO) {

            try {

                val exif =
                    ExifInterface(file.absolutePath)

                val date = exif.getAttribute(
                    ExifInterface.TAG_DATETIME_ORIGINAL
                ) ?: return@withContext pickedAtMillis

                val offset = exif.getAttribute(
                    ExifInterface.TAG_OFFSET_TIME_ORIGINAL
                )

                val parser =
                    if (offset.isNullOrBlank()) {

                        SimpleDateFormat(
                            "yyyy:MM:dd HH:mm:ss",
                            Locale.ROOT
                        ).apply {

                            timeZone =
                                TimeZone.getDefault()

                            isLenient = false
                        }

                    } else {

                        SimpleDateFormat(
                            "yyyy:MM:dd HH:mm:ssXXX",
                            Locale.ROOT
                        ).apply {

                            isLenient = false
                        }
                    }

                val input =
                    if (offset.isNullOrBlank()) {
                        date
                    } else {
                        date + offset
                    }

                val position =
                    java.text.ParsePosition(0)

                val millis = parser.parse(
                    input,
                    position
                )?.time

                if (
                    millis != null &&
                    position.index == input.length &&
                    millis > 0 &&
                    millis <= pickedAtMillis
                ) {

                    millis

                } else {

                    pickedAtMillis
                }

            } catch (e: Exception) {

                pickedAtMillis
            }
        }

    suspend fun writeThumbnail(
        source: File,
        name: String
    ): File =
        withContext(Dispatchers.IO) {

            val bitmap =
                decodeScaled(
                    source,
                    THUMBNAIL_MAX_SIDE
                ) ?: error("Pilti ei saa avada")

            var rotated = bitmap

            try {

                rotated =
                    rotateByExif(bitmap, source)

                val target = thumbnailFile(name)

                target.outputStream().use { out ->

                    check(
                        rotated.compress(
                            Bitmap.CompressFormat.JPEG,
                            85,
                            out
                        )
                    )
                }

                target

            } finally {

                if (rotated !== bitmap) {
                    rotated.recycle()
                }

                bitmap.recycle()
            }
        }

    suspend fun publish(
        pending: File
    ): File =
        withContext(Dispatchers.IO) {

            val target = File(
                pending.parentFile,
                finalFileName(pending.name)
            )

            if (!pending.renameTo(target)) {
                throw IOException(
                    "Faili ümbernimetamine ebaõnnestus"
                )
            }

            target
        }

    suspend fun clearStalePending(
        nowMillis: Long
    ): Int =
        withContext(Dispatchers.IO) {

            var deleted = 0

            for (
            dir in listOf(
                photoDir(),
                thumbnailDir()
            )
            ) {

                for (file in dir.listFiles().orEmpty()) {

                    if (
                        isStalePending(
                            file.name,
                            file.lastModified(),
                            nowMillis
                        ) &&
                        file.delete()
                    ) {
                        deleted++
                    }
                }
            }

            deleted
        }

    private companion object {

        val GPS_TAGS = listOf(
            "GPSLatitude",
            "GPSLatitudeRef",
            "GPSLongitude",
            "GPSLongitudeRef",
            "GPSAltitude",
            "GPSAltitudeRef",
            "GPSTimeStamp",
            "GPSDateStamp",
            "GPSProcessingMethod",
            "GPSAreaInformation",
            "GPSDestLatitude",
            "GPSDestLatitudeRef",
            "GPSDestLongitude",
            "GPSDestLongitudeRef",
            "GPSImgDirection",
            "GPSImgDirectionRef",
            "GPSMapDatum",
            "GPSSpeed",
            "GPSSpeedRef",
            "GPSTrack",
            "GPSTrackRef"
        )
    }
}