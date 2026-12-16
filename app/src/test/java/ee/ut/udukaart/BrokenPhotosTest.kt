package ee.ut.udukaart

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BrokenPhotosTest {

    private class Rows : PhotoRows {

        private var nextId = 1L

        private val data =
            mutableMapOf<Long, PhotoEntity>()

        override suspend fun insert(
            photo: PhotoEntity
        ): Long {

            val id = nextId++

            data[id] = photo.copy(id = id)

            return id
        }

        override suspend fun photo(
            id: Long
        ): PhotoEntity? =
            data[id]

        override suspend fun delete(id: Long) {

            data.remove(id)
        }
    }

    private lateinit var context: Context

    private lateinit var store: PhotoStore

    private lateinit var rows: Rows

    private lateinit var library: PhotoLibrary

    private lateinit var external: File

    @Before
    fun setup() {

        context =
            ApplicationProvider
                .getApplicationContext()

        store = PhotoStore(context)

        rows = Rows()

        external =
            File(context.cacheDir, "test-source")

        external.mkdirs()

        library =
            PhotoLibrary(
                context,
                rows,
                store,
                thumbnail = { photo ->

                    store.thumbnailFile(
                        thumbnailFileName(photo.name)
                    ).apply {

                        photo.copyTo(
                            this,
                            overwrite = true
                        )
                    }
                }
            )
    }

    @After
    fun cleanup() {

        store.photoDir().deleteRecursively()
        store.thumbnailDir().deleteRecursively()
        external.deleteRecursively()
    }

    private fun jpeg(
        name: String,
        date: String? = null
    ): File {

        val file = File(external, name)

        val bitmap =
            Bitmap.createBitmap(
                64,
                64,
                Bitmap.Config.ARGB_8888
            )

        try {

            file.outputStream().use { out ->

                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    90,
                    out
                )
            }

        } finally {

            bitmap.recycle()
        }

        if (date != null) {

            ExifInterface(
                file.absolutePath
            ).apply {

                setAttribute(
                    ExifInterface.TAG_DATETIME_ORIGINAL,
                    date
                )

                saveAttributes()
            }
        }

        return file
    }

    @Test
    fun pickedPhotoUsesExifTime() = runTest {

        val date = "2024:05:10 12:30:00"

        val source =
            jpeg("time.jpg", date)

        val expected =
            SimpleDateFormat(
                "yyyy:MM:dd HH:mm:ss",
                Locale.ROOT
            ).parse(date)!!.time

        val pickedAt =
            1760000000000L

        val id = library.addPicked(
            Uri.fromFile(source),
            pickedAt
        )

        assertEquals(
            expected,
            rows.photo(id)!!.takenAtMillis
        )

        println("Picked time: $pickedAt")
        println("EXIF time: $expected")
    }

    @Test
    fun missingExifUsesPickedTime() = runTest {

        val source =
            jpeg("missing.jpg")

        val time = 1760000000000L

        val id = library.addPicked(
            Uri.fromFile(source),
            time
        )

        assertEquals(
            time,
            rows.photo(id)!!.takenAtMillis
        )
    }

    @Test
    fun futureExifUsesPickedTime() = runTest {

        val source = jpeg(
            "future.jpg",
            "2099:01:01 12:00:00"
        )

        val time = 1760000000000L

        val id = library.addPicked(
            Uri.fromFile(source),
            time
        )

        assertEquals(
            time,
            rows.photo(id)!!.takenAtMillis
        )
    }

    @Test
    fun invalidExifUsesPickedTime() = runTest {

        val source = jpeg(
            "invalid.jpg",
            "2024:02:31 12:00:00"
        )

        val time = 1760000000000L

        val id = library.addPicked(
            Uri.fromFile(source),
            time
        )

        assertEquals(
            time,
            rows.photo(id)!!.takenAtMillis
        )
    }

    @Test
    fun pickedPhotoSurvivesSourceDeletion() =
        runTest {

            val source =
                jpeg("copy.jpg")

            val id = library.addPicked(
                Uri.fromFile(source),
                1760000000000L
            )

            assertTrue(source.delete())

            val photo = rows.photo(id)!!

            assertTrue(
                library.fileFor(photo).exists()
            )

            assertTrue(
                library.fileFor(photo).length() > 0
            )

            assertNull(photo.latitude)
            assertNull(photo.longitude)
        }

    @Test
    fun deletingPhotoDeletesBothFiles() =
        runTest {

            val source =
                jpeg("delete.jpg")

            val id = library.addPicked(
                Uri.fromFile(source),
                1760000000000L
            )

            library.deletePhoto(id)

            assertNull(rows.photo(id))

            assertEquals(
                0,
                store.photoDir()
                    .listFiles().orEmpty().size
            )

            assertEquals(
                0,
                store.thumbnailDir()
                    .listFiles().orEmpty().size
            )
        }

    @Test
    fun pickedPhotoHasNoGpsExif() = runTest {

        val source =
            jpeg("gps.jpg")

        ExifInterface(
            source.absolutePath
        ).apply {

            setLatLong(
                59.437,
                24.745
            )

            saveAttributes()
        }

        val id = library.addPicked(
            Uri.fromFile(source),
            1760000000000L
        )

        val photo = rows.photo(id)!!

        val exif =
            ExifInterface(
                library.fileFor(photo)
                    .absolutePath
            )

        assertNull(exif.latLong)

        assertNull(photo.latitude)
        assertNull(photo.longitude)
    }
}