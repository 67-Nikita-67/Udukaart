package ee.ut.udukaart

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.KeyGenerator
import kotlin.system.measureTimeMillis

@RunWith(RobolectricTestRunner::class)
class EncryptedPointsTest {

    private lateinit var db:
            EncryptedPointsDatabase

    private lateinit var repository:
            EncryptedPointRepository

    private val key =
        KeyGenerator.getInstance("AES").apply {
            init(256)
        }.generateKey()

    private val cipher =
        AesSecretCipher(key)

    private val point = PointEntity(
        latitude = 59.437123,
        longitude = 24.753456,
        accuracyMeters = 5f,
        timeMillis = 1760000000000L,
        speedMs = 1.4f,
        bearing = 90f
    )

    @Before
    fun setup() {

        val context =
            ApplicationProvider
                .getApplicationContext<Context>()

        db = Room.inMemoryDatabaseBuilder(
            context,
            EncryptedPointsDatabase::class.java
        )
            .addTypeConverter(
                SecretConverters(cipher)
            )
            .allowMainThreadQueries()
            .build()

        repository =
            EncryptedPointRepository(
                db.points()
            )
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun pointRoundTrip() = runTest {

        val id =
            repository.insert(point)

        val result =
            repository.all().single()

        assertEquals(
            point.copy(id = id),
            result
        )
    }

    @Test
    fun coordinateIsEncryptedInSql() = runTest {

        repository.insert(point)

        db.openHelper.readableDatabase.query(
            "SELECT latitude, longitude FROM encrypted_points"
        ).use { cursor ->

            assertTrue(cursor.moveToFirst())

            assertNotEquals(
                point.latitude.toString(),
                cursor.getString(0)
            )

            assertNotEquals(
                point.longitude.toString(),
                cursor.getString(1)
            )

            assertEquals(
                point.latitude.toString(),
                cipher.decryptFromBase64(
                    cursor.getString(0)
                )
            )
        }
    }

    @Test
    fun boxQueryReturnsCorrectPoints() = runTest {

        repository.insert(point)

        repository.insert(
            point.copy(
                latitude = 58.0,
                longitude = 26.0
            )
        )

        val result =
            repository.inBox(
                south = 59.4,
                north = 59.5,
                west = 24.7,
                east = 24.8
            )

        assertEquals(1, result.size)

        assertEquals(
            point.latitude,
            result.single().latitude,
            0.000000001
        )
    }

    @Test
    fun cellQueryIsRefinedInMemory() = runTest {

        repository.insert(point)

        repository.insert(
            point.copy(
                latitude = 59.439999
            )
        )

        val result =
            repository.inBox(
                south = 59.437,
                north = 59.438,
                west = 24.75,
                east = 24.76
            )

        assertEquals(
            1,
            result.size
        )
    }

    @Test
    fun negativeCell() {

        assertEquals(
            -124,
            coordinateCell(-1.234)
        )
    }

    @Test
    fun sameCoordinateUsesDifferentIv() {

        val first =
            cipher.encryptToBase64("59.437123")

        val second =
            cipher.encryptToBase64("59.437123")

        assertNotEquals(first, second)
    }

    @Test
    fun measureThousandWrites() = runTest {

        val points =
            (0 until 1000).map {

                point.copy(
                    latitude =
                        point.latitude + it * 0.000001,
                    timeMillis =
                        point.timeMillis + it
                ).toEncryptedPoint()
            }

        val time = measureTimeMillis {

            db.points().insertAll(points)
        }

        println(
            "C12: 1000 encrypted writes: $time ms"
        )

        assertEquals(
            1000,
            db.points().count()
        )
    }
}