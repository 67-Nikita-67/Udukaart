package ee.ut.udukaart
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.system.measureNanoTime
import kotlin.time.Duration.Companion.seconds
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class SpatialIndexTest {

    private val dispatcher =
        UnconfinedTestDispatcher()
    private val executor =
        Executors.newSingleThreadExecutor()
    private lateinit var db: UdukaartDatabase
    private lateinit var index: SpatialIndex
    private val point =
        Point(59.4, 24.7)
    @Before
    fun setup() = runTest(dispatcher) {

        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider
                .getApplicationContext<Context>(),
            UdukaartDatabase::class.java
        )
            .addTypeConverter(testSecretConverters())
            .setQueryExecutor(executor)
            .setTransactionExecutor(executor)
            .allowMainThreadQueries()
            .build()

        index = SpatialIndex(db)

        val city = db.cityDao().insert(
            CityEntity(
                name = "Tallinn",
                bounds = BoundingBox(
                    59.0, 60.0,
                    24.0, 25.0
                )
            )
        )

        db.wayDao().insertAll(
            listOf(
                WayEntity(
                    1L,
                    city,
                    null,
                    "footway"
                )
            )
        )
    }

    @After
    fun close() {
        executor.shutdown()

        executor.awaitTermination(
            5,
            TimeUnit.SECONDS
        )

        db.close()
    }

    private fun segment(
        seq: Int,
        lat: Double,
        lon: Double
    ) = SegmentEntity(
        wayId = 1,
        seq = seq,

        startLat = lat,
        startLon = lon,

        endLat = lat + 0.0001,
        endLon = lon + 0.0001,

        startNode = seq.toLong() * 2,
        endNode = seq.toLong() * 2 + 1,

        lengthMeters = 12.5
    )

    @Test
    fun boundingBoxContainsBothEndpoints() {

        val s = segment(
            0, 59.4, 24.7
        )

        val b = boundsOf(
            s.copy(
                startLat = s.endLat,
                endLat = s.startLat,
                startLon = s.endLon,
                endLon = s.startLon
            )
        )

        assertEquals(
            s.startLat,
            b.minLat,
            1e-10
        )

        assertEquals(
            s.endLat,
            b.maxLat,
            1e-10
        )

        assertEquals(
            s.startLon,
            b.minLon,
            1e-10
        )

        assertEquals(
            s.endLon,
            b.maxLon,
            1e-10
        )
    }

    @Test
    fun searchBoxConvertsMetersToDegrees() {

        val b = searchBox(
            point,
            100.0
        )

        assertEquals(
            100.0,
            (b.maxLat - point.lat) *
                    111320.0,
            0.001
        )

        assertEquals(
            100.0,
            (b.maxLon - point.lon) *
                    111320.0 *
                    kotlin.math.cos(
                        Math.toRadians(point.lat)
                    ),
            0.001
        )
    }

    @Test
    fun farSegmentExcludedAndExactDistanceChecked() =
        runTest(dispatcher) {

            val ids = index.insertAll(
                listOf(
                    segment(0, 59.4, 24.7),
                    segment(1, 59.5, 24.8)
                )
            )

            assertEquals(
                listOf(ids[0]),
                index.candidates(point, 30.0)
                    .map { it.id }
            )

            assertEquals(
                listOf(ids[0]),
                index.nearby(point, 30.0)
                    .map { it.id }
            )

            assertEquals(
                0.0,
                distanceMeters(
                    point,
                    segment(0, 59.4, 24.7)
                ),
                1e-8
            )
        }

    @Test
    fun deletionCascadesToIndex() =
        runTest(dispatcher) {

            val ids = index.insertAll(
                listOf(
                    segment(0, 59.4, 24.7),
                    segment(1, 59.5, 24.8)
                )
            )

            assertEquals(
                2,
                db.spatialDao().count()
            )

            index.delete(ids.first())

            assertEquals(
                1,
                db.segmentDao().count()
            )

            assertEquals(
                1,
                db.spatialDao().count()
            )

            assertTrue(
                index.candidates(
                    point,
                    30.0
                ).isEmpty()
            )
        }

    @Test
    fun benchmark10000Segments() =
        runTest(
            dispatcher,
            timeout = 120.seconds
        ) {

            val segments =
                (0 until 10000).map { i ->

                    segment(
                        i,
                        59.4 +
                                (i / 100) * 0.001,
                        24.7 +
                                (i % 100) * 0.001
                    )
                }

            index.insertAll(segments)

            val candidates =
                index.candidates(
                    point,
                    50.0
                ).size

            index.naive(point, 50.0)
            index.nearby(point, 50.0)

            var a =
                emptyList<SegmentEntity>()

            var b =
                emptyList<SegmentEntity>()

            val naive =
                measureNanoTime {

                    repeat(5) {
                        a = index.naive(
                            point,
                            50.0
                        )
                    }

                } / 5.0 / 1000000.0

            val indexed =
                measureNanoTime {

                    repeat(5) {
                        b = index.nearby(
                            point,
                            50.0
                        )
                    }

                } / 5.0 / 1000000.0

            assertEquals(
                a.map { it.id }.toSet(),
                b.map { it.id }.toSet()
            )

            println(
                "C08 BENCHMARK: " +
                        "N=10000, " +
                        "candidates=$candidates, " +
                        "matches=${a.size}, " +
                        "naive=$naive ms, " +
                        "indexed=$indexed ms"
            )
        }
}