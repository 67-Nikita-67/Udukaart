package ee.ut.udukaart

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

interface PhotoRows {

    suspend fun insert(
        photo: PhotoEntity
    ): Long

    suspend fun photo(
        id: Long
    ): PhotoEntity?

    suspend fun delete(id: Long)
}

class PhotoLibrary(
    private val context: Context,
    private val rows: PhotoRows,
    private val store: PhotoStore =
        PhotoStore(context),
    private val thumbnail: suspend (File) -> File = {
        store.writeThumbnail(
            it,
            thumbnailFileName(it.name)
        )
    }
) {

    suspend fun addTaken(
        source: File,
        takenAtMillis: Long,
        place: Point?
    ): Long =
        withContext(Dispatchers.IO) {

            var thumb: File? = null

            try {

                store.stripLocation(source)

                thumb = thumbnail(source)

                rows.insert(
                    PhotoEntity(
                        fileName = source.name,
                        thumbnailName = thumb.name,
                        takenAtMillis = takenAtMillis,
                        latitude = place?.lat,
                        longitude = place?.lon,
                        streetId = null,
                        confidence =
                            if (place != null) {
                                LocationConfidence.FRESH.name
                            } else {
                                LocationConfidence.UNKNOWN.name
                            }
                    )
                )

            } catch (e: Exception) {

                source.delete()
                thumb?.delete()

                throw e
            }
        }

    suspend fun addPicked(
        uri: Uri,
        pickedAtMillis: Long
    ): Long =
        withContext(Dispatchers.IO) {

            val name =
                "picked-${UUID.randomUUID()}.jpg"

            val target = store.photoFile(name)

            var thumb: File? = null

            try {

                val input =
                    context.contentResolver
                        .openInputStream(uri)
                        ?: throw IOException(
                            "Pilti ei saa avada"
                        )

                input.use { source ->

                    target.outputStream().use { out ->

                        val buffer = ByteArray(8192)

                        var total = 0L

                        while (true) {

                            val count =
                                source.read(buffer)

                            if (count < 0) break

                            total += count

                            require(
                                total <= 40L * 1024 * 1024
                            ) {
                                "Pilt on liiga suur"
                            }

                            out.write(
                                buffer,
                                0,
                                count
                            )
                        }
                    }
                }

                val takenAt =
                    store.readTakenAt(
                        target,
                        pickedAtMillis
                    )

                store.stripLocation(target)

                thumb = thumbnail(target)

                rows.insert(
                    PhotoEntity(
                        fileName = target.name,
                        thumbnailName = thumb.name,
                        takenAtMillis = takenAt,
                        latitude = null,
                        longitude = null,
                        streetId = null,
                        confidence =
                            LocationConfidence.UNKNOWN.name
                    )
                )

            } catch (e: Exception) {

                target.delete()
                thumb?.delete()

                throw e
            }
        }

    suspend fun deletePhoto(
        id: Long
    ) =
        withContext(Dispatchers.IO) {

            val photo =
                rows.photo(id)
                    ?: return@withContext

            val original =
                store.photoFile(
                    photo.fileName
                )

            val thumb =
                store.thumbnailFile(
                    photo.thumbnailName
                )

            if (
                original.exists() &&
                !original.delete()
            ) {
                throw IOException(
                    "Foto kustutamine ebaõnnestus"
                )
            }

            if (
                thumb.exists() &&
                !thumb.delete()
            ) {
                throw IOException(
                    "Pisipildi kustutamine ebaõnnestus"
                )
            }

            rows.delete(id)
        }

    fun fileFor(
        photo: PhotoEntity
    ): File =
        store.photoFile(
            photo.fileName
        )
}