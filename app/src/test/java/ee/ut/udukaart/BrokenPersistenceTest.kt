package ee.ut.udukaart
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.seconds
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class BrokenPersistenceTest {

    private val dispatcher =
        UnconfinedTestDispatcher()

    private val executor =
        Executors.newSingleThreadExecutor()

    private lateinit var db: UdukaartDatabase

    private var cityId = 0L

    @Before
    fun setup() = runTest(dispatcher) {
        val context =
            ApplicationProvider
                .getApplicationContext<Context>()

        db = Room.inMemoryDatabaseBuilder(
            context,
            UdukaartDatabase::class.java
        )
            .addTypeConverter(testSecretConverters())
            .setQueryExecutor(executor)
            .setTransactionExecutor(executor)
            .allowMainThreadQueries()
            .build()

        cityId = db.cityDao().insert(
            CityEntity(
                name = "Tallinn",
                bounds = BoundingBox(
                    59.0, 60.0, 24.0, 25.0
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

    private suspend fun segment(
        wayId: Long,
        district: String?,
        meters: Double
    ): Long {
        db.wayDao().insertAll(
            listOf(
                WayEntity(
                    wayId,
                    cityId,
                    null,
                    "footway"
                )
            )
        )

        return db.segmentDao().insertAll(
            listOf(
                SegmentEntity(
                    wayId = wayId,
                    seq = 0,
                    startLat = 59.4,
                    startLon = 24.7,
                    endLat = 59.401,
                    endLon = 24.7,
                    startNode = wayId * 2,
                    endNode = wayId * 2 + 1,
                    lengthMeters = meters,
                    district = district
                )
            )
        ).single()
    }

    private suspend fun open(
        id: Long,
        from: Double,
        to: Double,
        day: String = "2026-01-31"
    ) {
        val time =
            LocalDateTime.parse("${day}T12:00:00")
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

        db.openedSpanDao().insertAll(
            listOf(
                OpenedSpanEntity(
                    segmentId = id,
                    fromM = from,
                    toM = to,
                    openedAtMillis = time
                )
            )
        )
    }

    @Test
    fun segmentLengthCountedOnce() =
        runTest(dispatcher) {

            val id = segment(
                1, "Vanalinn", 100.0
            )

            open(id, 0.0, 20.0)
            open(id, 40.0, 60.0)

            val row =
                db.brokenStatsDao()
                    .districtsInCity("Tallinn")
                    .first()
                    .single()

            assertEquals(
                40.0,
                row.walkedMeters,
                0.001
            )

            assertEquals(
                100.0,
                row.meters,
                0.001
            )
        }

    @Test
    fun unknownDistrictIncluded() =
        runTest(dispatcher) {

            segment(1, "Vanalinn", 100.0)
            segment(2, null, 70.0)

            val rows =
                db.brokenStatsDao()
                    .districtsInCity("Tallinn")
                    .first()

            assertEquals(
                170.0,
                rows.sumOf { it.meters },
                0.001
            )

            assertTrue(
                rows.any {
                    it.district == null &&
                            it.meters == 70.0
                }
            )

            assertEquals(
                db.streetDao()
                    .coverage("Tallinn")
                    .first()
                    .totalMeters,
                rows.sumOf { it.meters },
                0.001
            )
        }

    @Test
    fun coverageUpdatesAfterWrite() =
        runTest(dispatcher) {

            val id = segment(
                1, "Vanalinn", 100.0
            )

            BrokenStats(db.brokenStatsDao())
                .coveragePercent("Tallinn")
                .test(timeout = 5.seconds) {

                    assertEquals(
                        0.0,
                        awaitItem(),
                        0.001
                    )

                    open(id, 0.0, 40.0)

                    assertEquals(
                        40.0,
                        awaitItem(),
                        0.001
                    )

                    cancelAndIgnoreRemainingEvents()
                }
        }

    @Test
    fun daysAcrossMonthBoundary() =
        runTest(dispatcher) {

            val id = segment(
                1, "Vanalinn", 100.0
            )

            open(
                id, 0.0, 20.0,
                "2026-01-31"
            )

            open(
                id, 20.0, 40.0,
                "2026-02-01"
            )

            val rows =
                db.brokenStatsDao()
                    .openedByDay("Tallinn")
                    .first()

            assertEquals(
                listOf(
                    "01.02.2026",
                    "31.01.2026"
                ),
                rows.map { it.day }
            )
        }
}