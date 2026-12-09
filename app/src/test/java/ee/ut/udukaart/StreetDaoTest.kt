package ee.ut.udukaart
import android.content.Context
import app.cash.turbine.test
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Loeng 8 · DAO testid JVM-il
//
// Mälusisene andmebaas: fail puudub, kõik elab mälus ja kaob testi lõpus.
// Ükski test ei vaja emulaatorit — nad jooksevad `gradle testDebugUnitTest`.

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(
    application = android.app.Application::class
)
@OptIn(ExperimentalCoroutinesApi::class)
class StreetDaoTest {

    // Testi korutiinid jooksevad TESTIDISPETŠERIL (testimise võtted — loeng 15):
    // `runTest` ootab nad lõpuni enne testi lõpetamist — muidu lekiks pooleliolev
    // töö järgmisesse testi ja tulemus sõltuks järjekorrast.
    private val dispatcher = UnconfinedTestDispatcher()

    // OMA täitja, mille saab sulgemisel LÕPUNI oodata. Roomi vaikimisi
    // täitjat ei saa liita, ja just seetõttu jõudis tema pooleliolev töö
    // andmebaasi sulgemisest mööduda.
    private lateinit var roomExecutor: ExecutorService

    private lateinit var db: UdukaartDatabase
    private lateinit var cities: CityDao
    private lateinit var streets: StreetDao
    private lateinit var spans: OpenedSpanDao

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        roomExecutor = Executors.newSingleThreadExecutor()
        db = Room.inMemoryDatabaseBuilder(context, UdukaartDatabase::class.java)
            .setQueryExecutor(roomExecutor)
            .setTransactionExecutor(roomExecutor)
            .allowMainThreadQueries() // AINULT testis, mitte rakenduses
            .build()
        cities = db.cityDao()
        streets = db.streetDao()
        spans = db.openedSpanDao()
    }

    @After
    fun tearDown() {
        // ★ JÄRJEKORD LOEB. Roomi muutuste jälgija teeb oma töö eraldi
        // täitjal. Kui andmebaas suletakse, kui töö on veel järjekorras,
        // viskab ta „Illegal connection pointer“ — ja see erind ei kuku
        // MITTE selles testis, vaid JÄRGMISES („uncaught exceptions before
        // the test started“). Seepärast: töö esmalt lõppu, siis sulge.
        roomExecutor.shutdown()
        roomExecutor.awaitTermination(5, TimeUnit.SECONDS)
        db.close()
    }

    @Test
    fun `päring annab ainult selle linna tänavad, tähestikus`() = runTest(dispatcher) {
        val tallinn = cities.insert(CityEntity(name = "Tallinn", bounds = BOX))
        val narva = cities.insert(CityEntity(name = "Narva", bounds = BOX))
        street(tallinn, "Lai", meters = 420.0, osmId = 1)
        street(tallinn, "Kinga", meters = 260.0, osmId = 2)
        street(narva, "Kerese", meters = 300.0, osmId = 3)

        val found = streets.streetsInCity("Tallinn").first()

        // Nii SISU kui JÄRJEKORD: ORDER BY on osa lepingust
        assertEquals(listOf("Kinga", "Lai"), found.map { it.name })
        assertEquals(260.0, found.first().meters, 0.001)
    }

    @Test
    fun `osakaal arvutatakse päringuga, mitte veerust`() = runTest(dispatcher) {
        val id = cities.insert(CityEntity(name = "Tallinn", bounds = BOX))
        val lai = street(id, "Lai", meters = 100.0, osmId = 1)
        val kinga = street(id, "Kinga", meters = 100.0, osmId = 2)
        spans.insertAll(
            listOf(
                OpenedSpanEntity(segmentId = lai, fromM = 0.0, toM = 25.0, openedAtMillis = 1L),
                OpenedSpanEntity(segmentId = kinga, fromM = 10.0, toM = 85.0, openedAtMillis = 2L),
            )
        )

        // 100 avatud meetrit 200-st = 50%
        assertEquals(50.0, streets.coverage("Tallinn").first().percent, 0.001)
    }

    @Test
    fun `kirjutus annab voole UUE väärtuse`() = runTest(dispatcher) {
        val id = cities.insert(CityEntity(name = "Tallinn", bounds = BOX))
        val lai = street(id, "Lai", meters = 100.0, osmId = 1)

        // ÜKS kogumisaken: Turbine (loeng 15) tühistab ta korralikult enne db sulgemist.
        // Kaks eraldi first()-kutset jätaksid Roomi jälgija töökorda rippuma.
        streets.coverage("Tallinn").test {
            assertEquals(0.0, awaitItem().percent, 0.001)

            val span = OpenedSpanEntity(
                segmentId = lai, fromM = 0.0, toM = 100.0, openedAtMillis = 1L,
            )
            spans.insertAll(listOf(span))

            // Sama voog, UUS väärtus: Room märgib tabeli muutunuks ise
            assertEquals(100.0, awaitItem().percent, 0.001)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `unikaalne indeks ei lase duplikaati tekkida`() = runTest(dispatcher) {
        val id = cities.insert(CityEntity(name = "Tallinn", bounds = BOX))
        streets.insertAll(listOf(StreetEntity(cityId = id, name = "Lai")))
        // IGNORE: teine sama nimega rida visatakse vaikselt ära, id asemel -1
        val again = streets.insertAll(listOf(StreetEntity(cityId = id, name = "Lai")))

        assertEquals(listOf(-1L), again)
        assertEquals(1, cities.withStreets(id)!!.streets.size)
    }

    @Test
    fun `linn koos tänavatega tuleb ühe päringuga`() = runTest(dispatcher) {
        val id = cities.insert(CityEntity(name = "Tallinn", bounds = BOX))
        streets.insertAll(listOf(StreetEntity(cityId = id, name = "Lai")))

        val cityWithStreets = cities.withStreets(id)

        assertNotNull(cityWithStreets)
        assertEquals("Tallinn", cityWithStreets!!.city.name)
        assertEquals(1, cityWithStreets.streets.size)
    }

    /** Tänav ühe tee ja ühe lõiguga; tagastab lõigu id. */
    private suspend fun street(cityId: Long, name: String, meters: Double, osmId: Long): Long {
        val streetId = streets.insertAll(listOf(StreetEntity(cityId = cityId, name = name)))
            .single()
        val way = WayEntity(
            osmId = osmId, cityId = cityId, streetId = streetId, highway = "residential",
        )
        db.wayDao().insertAll(listOf(way))
        return db.segmentDao().insertAll(
            listOf(
                SegmentEntity(
                    wayId = osmId, seq = 0,
                    startLat = 59.437, startLon = 24.745, endLat = 59.437, endLon = 24.755,
                    startNode = osmId * 10, endNode = osmId * 10 + 1,
                    lengthMeters = meters,
                )
            )
        ).single()
    }

    private companion object {
        val BOX = BoundingBox(59.35, 59.50, 24.55, 24.93)
    }
}
