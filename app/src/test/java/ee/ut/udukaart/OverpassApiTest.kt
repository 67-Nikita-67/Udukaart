package ee.ut.udukaart
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Loeng 9 · võrgukihi testid ILMA päris võrguta
//
// ★ SIIN ON `runBlocking`, MITTE `runTest` — ja sellel on päris põhjus.
// `runTest` kerib VIRTUAALSET kella: ta hüppab ajas edasi niipea, kui
// korutiin peatub. MockWebServer teeb aga PÄRIS I/O päris kellal, seega
// virtuaalne kell jõuab `withTimeout(60_000)` piirist mööda enne, kui
// vastus kohale jõuab — ja iga test annab `Timeout`.
//
// Reegel: virtuaalne kell sobib LOOGIKA testimiseks (loeng 6 ViewModel),
// päris kell sobib PÄRIS I/O testimiseks. Testid on kiired niikuinii,
// sest server elab samas protsessis.
//
// MockWebServer on päris HTTP server, mis jookseb testi sees ja vastab
// ette antud vastustega. Nii saab testida ka neid harusid, mida päris
// serveriga tekitada ei saa: 500, katkine JSON, katkenud ühendus.

class OverpassApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: OverpassApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = buildOverpassApi(OkHttpClient(), server.url("/").toString())
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `korras vastus muutub domeenimudeliks`() = runBlocking {
        server.enqueue(MockResponse().setBody(OK_JSON))

        val r = safeCall { api.interpreter(walkableWaysQuery(BOX)) }

        assertTrue("saadi $r", r is NetworkResult.Success)
        val elements = (r as NetworkResult.Success).data.elements
        assertEquals(1, elements.size)
        assertEquals("Lai", elements.first().tags["name"])
        // Sõlmed tulevad geomeetria kõrval samas järjekorras
        assertEquals(listOf(1011L, 1012L), elements.first().nodes)
    }

    @Test
    fun `tundmatu väli ei kukuta rakendust`() = runBlocking {
        // ignoreUnknownKeys = true: server lisas välja, mida meie ei tunne
        server.enqueue(MockResponse().setBody(NEW_FIELD_JSON))

        val r = safeCall { api.interpreter(walkableWaysQuery(BOX)) }

        assertTrue(r is NetworkResult.Success)
        assertEquals(1, (r as NetworkResult.Success).data.elements.size)
    }

    @Test
    fun `katkine JSON annab BadResponse, mitte krahhi`() = runBlocking {
        server.enqueue(MockResponse().setBody("{ see ei ole JSON"))

        val r = safeCall { api.interpreter(walkableWaysQuery(BOX)) }

        assertTrue("oodatud BadResponse, saadi $r", r is NetworkResult.BadResponse)
    }

    @Test
    fun `serveri viga annab ServerError koos koodiga`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))

        val r = safeCall { api.interpreter(walkableWaysQuery(BOX)) }

        assertTrue(r is NetworkResult.ServerError)
        assertEquals(503, (r as NetworkResult.ServerError).code)
    }

    @Test
    fun `katkenud ühendus annab NoConnection`() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val r = safeCall { api.interpreter(walkableWaysQuery(BOX)) }

        assertTrue("oodatud NoConnection, saadi $r", r is NetworkResult.NoConnection)
    }

    @Test
    fun `päring läheb POST-iga ja kannab User-Agent päist`() = runBlocking {
        server.enqueue(MockResponse().setBody(OK_JSON))
        val client = buildOkHttpClient(debug = false)
        val withAgent = buildOverpassApi(client, server.url("/").toString())

        safeCall { withAgent.interpreter(walkableWaysQuery(BOX)) }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/interpreter", request.path)
        assertTrue(request.getHeader("User-Agent")!!.startsWith("Udukaart/"))
    }

    @Test
    fun `nimeta tee jääb võrku ilma tänavata`() {
        val named = OverpassElement(
            id = 1, type = "way", tags = mapOf("name" to "Lai", "highway" to "footway"),
            nodes = listOf(1011, 1012),
            geometry = listOf(GeoPoint(59.4380, 24.7440), GeoPoint(59.4390, 24.7440)),
        )
        val unnamed = named.copy(id = 2, tags = mapOf("highway" to "footway"))
        val tooShort = named.copy(id = 3, nodes = listOf(1011), geometry = named.geometry.take(1))

        val ways = importNetwork(listOf(named, unnamed, tooShort), CityArea(BOX, boundary = null))

        assertEquals(listOf(1L, 2L), ways.map { it.osmId })
        assertEquals("Lai", ways[0].streetName)
        assertEquals(null, ways[1].streetName)
    }

    @Test
    fun `pikkus on lõikude pikkuste summa meetrites`() {
        // 0,001 kraadi laiuskraadi on umbes 111 m; kolm sõlme, kaks lõiku
        val way = OverpassElement(
            id = 1, type = "way", tags = mapOf("highway" to "footway"),
            nodes = listOf(1, 2, 3),
            geometry = listOf(
                GeoPoint(59.4380, 24.7440), GeoPoint(59.4385, 24.7440), GeoPoint(59.4390, 24.7440),
            ),
        )

        val segments = importNetwork(listOf(way), CityArea(BOX, boundary = null)).single().segments

        assertEquals(2, segments.size)
        assertEquals(111.0, segments.sumOf { it.lengthMeters }, 2.0)
        val straight = distanceMeters(way.geometry[0], way.geometry[2])
        assertEquals(straight, segments.sumOf { it.lengthMeters }, 1e-6)
    }

    private companion object {
        val BOX = BoundingBox(59.43, 59.45, 24.73, 24.76)

        const val OK_JSON = """
            {"elements":[{"id":1,"type":"way",
              "tags":{"name":"Lai","highway":"residential"},
              "nodes":[1011,1012],
              "geometry":[{"lat":59.4380,"lon":24.7440},
                          {"lat":59.4390,"lon":24.7440}]}]}
        """

        const val NEW_FIELD_JSON = """
            {"generator":"Overpass API 0.7.62","elements":[{"id":1,"type":"way",
              "surface":"asphalt",
              "tags":{"name":"Lai"},
              "geometry":[{"lat":59.4380,"lon":24.7440},
                          {"lat":59.4390,"lon":24.7440}]}]}
        """
    }
}
