package ee.ut.udukaart
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Loeng 9 · allalaadimine osade kaupa: võrk ja andmebaas koos
//
// MockWebServer vastab salvestatud Overpassi tükkidega, andmebaas on
// mälusisene. `runBlocking`, mitte `runTest`: päris I/O käib päris kellal
// (vt `OverpassApiTest`).
//
// Testlinna kataloogis ei ole, seega tema kast tuleb testist: umbes 38 km²
// → 2 × 2 osa. Päringute järjekord: linna piirid, siis osad 1–4. Kataloogi
// linna kast tuleb tema piirist (viimane test).

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(
    application = android.app.Application::class
)
class CityRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var roomExecutor: ExecutorService
    private lateinit var db: UdukaartDatabase
    private lateinit var repository: CityRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val context: Context = ApplicationProvider.getApplicationContext()
        roomExecutor = Executors.newSingleThreadExecutor()
        db = Room.inMemoryDatabaseBuilder(
            context,
            UdukaartDatabase::class.java
        )
            .addTypeConverter(testSecretConverters())
            .setQueryExecutor(roomExecutor)
            .setTransactionExecutor(roomExecutor)
            .build()
        val api = buildOverpassApi(OkHttpClient(), server.url("/").toString())
        repository = CityRepository(api, db)
    }

    @After
    fun tearDown() {
        server.shutdown()
        roomExecutor.shutdown()
        roomExecutor.awaitTermination(5, TimeUnit.SECONDS)
        db.close()
    }

    @Test
    fun `iga osa salvestatakse ja serval korduv tee ei tee duplikaati`() = runBlocking {
        server.enqueue(ok(AREAS))
        server.enqueue(ok(SAKALA))
        server.enqueue(ok(SAKALA)) // naaberosa annab samad teed uuesti
        server.enqueue(ok(EMPTY))
        server.enqueue(ok(EMPTY))
        val progress = mutableListOf<Pair<Int, Int>>()

        val r = repository.download(CITY, BOX) { saved, total -> progress += saved to total }

        assertEquals(NetworkResult.Success(SAKALA_NETWORK_WAYS), r)
        assertEquals(SAKALA_NETWORK_WAYS, db.wayDao().count())
        assertEquals(listOf(0 to 4, 1 to 4, 2 to 4, 3 to 4, 4 to 4), progress)
        assertEquals(5, server.requestCount)
    }

    @Test
    fun `katkestuse järel jätkatakse järgmisest osast`() = runBlocking {
        server.enqueue(ok(AREAS))
        server.enqueue(ok(SAKALA))
        server.enqueue(MockResponse().setResponseCode(504))

        val first = repository.download(CITY, BOX)

        assertEquals(NetworkResult.ServerError(504), first)
        // Osa 1 on kettal, kuigi allalaadimine ei lõppenud
        assertEquals(SAKALA_NETWORK_WAYS, db.wayDao().count())

        server.enqueue(ok(EMPTY))
        server.enqueue(ok(EMPTY))
        server.enqueue(ok(EMPTY))
        val second = repository.download(CITY, BOX)

        assertEquals(NetworkResult.Success(0), second)
        // Piire ega osa 1 teist korda ei küsita: 3 + 3 päringut
        assertEquals(6, server.requestCount)
    }

    /**
     * ★ SEE ON `IGNORE`-I PÕHJUS. Uus allalaadimine ei tohi avatud meetreid
     * ära viia: lõigu id jääb samaks ja avatud osa viitab talle edasi.
     */
    @Test
    fun `teine allalaadimine jätab lõigud ja avatud meetrid alles`() = runBlocking {
        repeat(2) {
            server.enqueue(ok(AREAS))
            server.enqueue(ok(SAKALA))
            repeat(3) { server.enqueue(ok(EMPTY)) }
        }
        repository.download(CITY, BOX)
        val segment = db.segmentDao().forWay(SAKALA_WAY).first()
        val span = OpenedSpanEntity(
            segmentId = segment.id, fromM = 0.0, toM = 5.0, openedAtMillis = 1L,
        )
        db.openedSpanDao().insertAll(listOf(span))
        val segments = db.segmentDao().count()

        val again = repository.download(CITY, BOX)

        assertEquals(NetworkResult.Success(0), again)
        assertEquals(segments, db.segmentDao().count())
        assertEquals(segment.id, db.segmentDao().forWay(SAKALA_WAY).first().id)
        assertEquals(1, db.openedSpanDao().count())
        val cityId = db.cityDao().byName(CITY)!!.id
        assertTrue(db.streetDao().inCity(cityId).any { it.name == "Sakala" })
    }

    /**
     * ★ KATALOOGI LINNA KAST TULEB TEMA PIIRIST. Vastus toob Elva piiri (siin
     * väike ruut); ainus osa on selle ruudu kast.
     */
    @Test
    fun `kataloogi linna osa tuleb tema piiri kastist`() = runBlocking {
        val id = catalogCity("Elva")!!.boundaryRelationId
        server.enqueue(ok(boundary(id, 58.22, 58.23, 26.41, 26.42)))
        server.enqueue(ok(EMPTY))

        val r = repository.download("Elva")

        assertEquals(NetworkResult.Success(0), r)
        assertEquals(2, server.requestCount)
        server.takeRequest() // piirid
        val tile = server.takeRequest().body.readUtf8()
        assertTrue(tile, "(58.22,26.41,58.23,26.42)" in tile)
    }

    private fun ok(body: String) = MockResponse().setBody(body)

    /** Overpassi vastus ühe relatsiooniga, mille piir on ristkülik. */
    private fun boundary(
        id: Long, south: Double, north: Double, west: Double, east: Double,
    ): String {
        val ring = listOf(south to west, south to east, north to east, north to west, south to west)
            .joinToString(",") { (lat, lon) -> """{"lat":$lat,"lon":$lon}""" }
        return """{"elements":[{"type":"relation","id":$id,"members":""" +
                """[{"type":"way","role":"outer","geometry":[$ring]}]}]}"""
    }

    private companion object {
        const val CITY = "Testlinn"
        val BOX = BoundingBox(59.40, 59.46, 24.70, 24.80)
        const val SAKALA_WAY = 132932529L
        /** Sakala tükis on 22 teed ja kõik on võrgus (ükski ei ole väljas ega linnast väljas). */
        const val SAKALA_NETWORK_WAYS = 22
        const val EMPTY = """{"elements":[]}"""
        val SAKALA = resource("tallinn_sakala_ways.json")
        val AREAS = resource("tallinn_asumid_areas.json")

        fun resource(name: String): String =
            CityRepositoryTest::class.java.classLoader!!.getResource("overpass/$name")!!.readText()
    }
}
