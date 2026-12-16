package ee.ut.udukaart

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Loeng 8 · võrk, avatud meetrid ja osakaal andmebaasis
//
// Sama mälusisene andmebaas mis `StreetDaoTest`-is. Siin on need omadused,
// mille pärast skeem on selline, nagu ta on: kaskaad, IGNORE vs REPLACE,
// nimeta teed ja kesktelg, mis nimetajasse ei lähe.

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(
    application = android.app.Application::class
)
@OptIn(ExperimentalCoroutinesApi::class)
class CoverageDaoTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var roomExecutor: ExecutorService
    private lateinit var db: UdukaartDatabase

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        roomExecutor = Executors.newSingleThreadExecutor()
        db = Room.inMemoryDatabaseBuilder(
            context,
            UdukaartDatabase::class.java
        )
            .addTypeConverter(testSecretConverters())
            .setQueryExecutor(roomExecutor)
            .setTransactionExecutor(roomExecutor)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        // Järjekord nagu `StreetDaoTest`-is: töö lõppu, siis sulge
        roomExecutor.shutdown()
        roomExecutor.awaitTermination(5, TimeUnit.SECONDS)
        db.close()
    }

    @Test
    fun `tühi linn annab nulli, mitte NULL-i`() = runTest(dispatcher) {
        db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))

        val row = db.streetDao().coverage("Tallinn").first()

        assertEquals(0.0, row.openedMeters, 0.0)
        assertEquals(0.0, row.totalMeters, 0.0)
        assertEquals(0.0, row.percent, 0.0)
    }

    @Test
    fun `teise linna meetrid ei lähe arvesse`() = runTest(dispatcher) {
        val tallinn = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val narva = db.cityDao().insert(CityEntity(name = "Narva", bounds = BOX))
        way(tallinn, osmId = 1, streetId = null, meters = 100.0)
        val kerese = way(narva, osmId = 2, streetId = null, meters = 300.0)
        open(kerese, 0.0, 300.0)

        val row = db.streetDao().coverage("Tallinn").first()

        assertEquals(0.0, row.openedMeters, 0.001)
        assertEquals(100.0, row.totalMeters, 0.001)
    }

    @Test
    fun `linna kustutamine viib kaasa teed, lõigud ja avatud meetrid`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val streetId = db.streetDao().insertAll(listOf(StreetEntity(cityId = id, name = "Lai")))
            .single()
        open(way(id, osmId = 1, streetId = streetId, meters = 100.0), 0.0, 40.0)

        // Üks rida linnade tabelis — kaskaad teeb ülejäänu
        db.openHelper.writableDatabase.execSQL("DELETE FROM cities WHERE id = $id")

        assertEquals(0, db.wayDao().count())
        assertEquals(0, db.segmentDao().count())
        assertEquals(0, db.openedSpanDao().count())
    }

    @Test
    fun `korduv laadimine IGNORE-iga hoiab lõigu id ja avatud meetrid`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val segmentId = way(id, osmId = 1, streetId = null, meters = 100.0)
        open(segmentId, 0.0, 60.0)

        // Sama tee teist korda, nagu uus allalaadimine
        val again = db.segmentDao().insertAll(listOf(segment(osmId = 1, seq = 0, meters = 100.0)))

        assertEquals(listOf(-1L), again)
        assertEquals(segmentId, db.segmentDao().forWay(1).single().id)
        assertEquals(1, db.openedSpanDao().forSegment(segmentId).size)
    }

    @Test
    fun `REPLACE kustutab lõigu koos tema avatud meetritega`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val segmentId = way(id, osmId = 1, streetId = null, meters = 100.0)
        open(segmentId, 0.0, 60.0)

        // REPLACE ei ole „uuenda“: vana rida kustutatakse, kaskaad viib osad
        db.segmentDao().replaceAll(listOf(segment(osmId = 1, seq = 0, meters = 100.0)))

        val replaced = db.segmentDao().forWay(1).single()
        assertEquals(true, replaced.id != segmentId)
        assertEquals(0, db.openedSpanDao().count())
    }

    @Test
    fun `tänava rida koondab tema teed, nimeta teed on eraldi real`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val lai = db.streetDao().insertAll(listOf(StreetEntity(cityId = id, name = "Lai"))).single()
        // Kaks OSM-i teed, üks tänav
        open(way(id, osmId = 1, streetId = lai, meters = 100.0), 0.0, 30.0)
        way(id, osmId = 2, streetId = lai, meters = 50.0)
        way(id, osmId = 3, streetId = null, meters = 70.0)

        val rows = db.streetDao().streetsInCity("Tallinn").first()

        assertEquals(2, rows.size)
        assertEquals("Lai", rows[0].name)
        assertEquals(150.0, rows[0].meters, 0.001)
        assertEquals(30.0, rows[0].walkedMeters, 0.001)
        assertNull(rows[1].id)
        assertEquals(70.0, rows[1].meters, 0.001)
    }

    @Test
    fun `kesktelg eraldi kõnniteedega ei lähe nimetajasse`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        val street = db.streetDao().insertAll(listOf(StreetEntity(cityId = id, name = "Riia")))
            .single()
        way(id, osmId = 1, streetId = street, meters = 200.0, counted = false)
        way(id, osmId = 2, streetId = street, meters = 200.0, highway = "footway")
        way(id, osmId = 3, streetId = street, meters = 200.0, highway = "footway")

        val row = db.streetDao().coverage("Tallinn").first()
        val listed = db.streetDao().streetsInCity("Tallinn").first().single()

        // Kaks kõnniteed, mitte kolm joont
        assertEquals(400.0, row.totalMeters, 0.001)
        assertEquals(400.0, listed.meters, 0.001)
    }

    @Test
    fun `punktid ja nende aegumine ei puuduta avatud meetreid`() = runTest(dispatcher) {
        val id = db.cityDao().insert(CityEntity(name = "Tallinn", bounds = BOX))
        open(way(id, osmId = 1, streetId = null, meters = 100.0), 0.0, 100.0)
        val points = db.pointDao()
        points.insert(
            PointEntity(
                latitude = 59.437, longitude = 24.745, accuracyMeters = 5f, timeMillis = 1_000L,
            )
        )
        points.insert(
            PointEntity(
                latitude = 59.437, longitude = 24.755, accuracyMeters = 5f, timeMillis = 9_000L,
            )
        )

        val deleted = points.deleteOlderThan(5_000L)

        assertEquals(1, deleted)
        assertEquals(1, points.count())
        assertEquals(1, db.openedSpanDao().count())
        assertEquals(100.0, db.streetDao().coverage("Tallinn").first().percent, 0.001)
    }

    @Test
    fun `osakaal ümardatakse alla, mitte lähimale`() {
        assertEquals(99.9, floorToTenth(99.95), 0.0)
        assertEquals(56.8, CoverageRow(openedMeters = 960.0, totalMeters = 1690.0).percent, 0.0)
        assertEquals(70.0, CoverageRow(openedMeters = 7.0, totalMeters = 10.0).percent, 0.0)
        assertEquals(0.0, CoverageRow(openedMeters = 0.0, totalMeters = 0.0).percent, 0.0)
    }

    /** Tee ühe lõiguga; tagastab lõigu id. */
    private suspend fun way(
        cityId: Long,
        osmId: Long,
        streetId: Long?,
        meters: Double,
        highway: String = "residential",
        counted: Boolean = true,
    ): Long {
        val way = WayEntity(
            osmId = osmId, cityId = cityId, streetId = streetId,
            highway = highway, counted = counted,
        )
        db.wayDao().insertAll(listOf(way))
        return db.segmentDao().insertAll(listOf(segment(osmId, seq = 0, meters = meters))).single()
    }

    private suspend fun open(segmentId: Long, fromM: Double, toM: Double) {
        val span = OpenedSpanEntity(
            segmentId = segmentId, fromM = fromM, toM = toM, openedAtMillis = 1L,
        )
        db.openedSpanDao().insertAll(listOf(span))
    }

    private fun segment(osmId: Long, seq: Int, meters: Double) = SegmentEntity(
        wayId = osmId, seq = seq,
        startLat = 59.437, startLon = 24.745, endLat = 59.437, endLon = 24.755,
        startNode = osmId * 10 + seq, endNode = osmId * 10 + seq + 1,
        lengthMeters = meters,
    )

    private companion object {
        val BOX = BoundingBox(59.35, 59.50, 24.55, 24.93)
    }
}
