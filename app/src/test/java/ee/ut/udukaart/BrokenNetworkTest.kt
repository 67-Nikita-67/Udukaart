package ee.ut.udukaart

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BrokenNetworkTest {

    private lateinit var server: MockWebServer
    private lateinit var preview: BrokenPreview

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()

        preview = BrokenPreview(
            buildPreviewApi(
                server.url("/").toString()
            )
        )
    }

    @After
    fun close() {
        server.shutdown()
    }

    private val box = BoundingBox(
        59.4,
        59.5,
        24.7,
        24.8
    )

    private val response = """
        {
          "elements": [
            {
              "id": 1,
              "tags": {
                "highway": "footway"
              },
              "geometry": [
                {"lat": 59.4, "lon": 24.700},
                {"lat": 59.4, "lon": 24.701}
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun eastWestRoadHasLength() = runBlocking {
        server.enqueue(
            MockResponse().setBody(response)
        )

        val result =
            preview.networkKm(listOf(box))

        assertTrue(
            result is NetworkResult.Success
        )

        val km =
            (result as NetworkResult.Success).data

        assertEquals(
            0.0567,
            km,
            0.001
        )
    }

    @Test
    fun boundingBoxUsesCorrectOrder() = runBlocking {
        server.enqueue(
            MockResponse().setBody(response)
        )

        preview.networkKm(listOf(box))

        val request = server.takeRequest()
        val body = request.body.readUtf8()

        println("C09 REQUEST: $body")

        assertEquals("POST", request.method)

        assertTrue(
            body.contains(
                "(59.4,24.7,59.5,24.8)"
            )
        )
    }
}