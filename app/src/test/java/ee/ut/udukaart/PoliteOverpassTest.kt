package ee.ut.udukaart
import kotlinx.coroutines.*
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import retrofit2.HttpException
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class PoliteOverpassTest {

    private lateinit var server: MockWebServer

    private lateinit var api: OverpassApi

    private val waits = mutableListOf<Long>()

    private val query =
        "[out:json];way(59.4,24.7,59.5,24.8);out geom;"
            .toRequestBody(
                "text/plain".toMediaType()
            )

    @Before
    fun setup() {

        server = MockWebServer()

        server.start()

        api = buildOverpassApi(
            buildOkHttpClient(debug = false),
            server.url("/").toString()
        )

        waits.clear()
    }

    @After
    fun close() {
        server.shutdown()
    }

    private fun client() =
        PoliteOverpass(
            delegate = api,

            sleeper = { millis ->
                waits.add(millis)
            },

            jitter = { 0L }
        )

    @Test
    fun thirdAttemptSucceeds() = runBlocking {

        server.enqueue(
            MockResponse().setResponseCode(503)
        )

        server.enqueue(
            MockResponse().setResponseCode(503)
        )

        server.enqueue(
            MockResponse().setBody(
                """{"elements":[]}"""
            )
        )

        val result =
            client().interpreter(query)

        assertTrue(
            result.elements.isEmpty()
        )

        assertEquals(
            3,
            server.requestCount
        )

        assertEquals(
            listOf(2000L, 4000L),
            waits
        )
    }

    @Test
    fun badRequestIsNotRetried() = runBlocking {

        server.enqueue(
            MockResponse().setResponseCode(400)
        )

        try {

            client().interpreter(query)

            fail("Expected HTTP 400")

        } catch (e: HttpException) {

            assertEquals(
                400,
                e.code()
            )
        }

        assertEquals(
            1,
            server.requestCount
        )

        assertTrue(waits.isEmpty())
    }

    @Test
    fun invalidJsonIsNotRetried() = runBlocking {

        server.enqueue(
            MockResponse().setBody("{")
        )

        try {

            client().interpreter(query)

            fail("Expected invalid JSON")

        } catch (e: SerializationException) {

            assertNotNull(e)
        }

        assertEquals(
            1,
            server.requestCount
        )

        assertTrue(waits.isEmpty())
    }

    @Test
    fun retryAfterHeaderHasPriority() = runBlocking {

        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .addHeader("Retry-After", "7")
        )

        server.enqueue(
            MockResponse().setBody(
                """{"elements":[]}"""
            )
        )

        client().interpreter(query)

        assertEquals(
            listOf(7000L),
            waits
        )

        assertEquals(
            2,
            server.requestCount
        )
    }

    @Test
    fun excessiveRetryAfterStopsImmediately() =
        runBlocking {

            server.enqueue(
                MockResponse()
                    .setResponseCode(429)
                    .addHeader("Retry-After", "120")
            )

            try {

                client().interpreter(query)

                fail("Expected HTTP 429")

            } catch (e: HttpException) {

                assertEquals(
                    429,
                    e.code()
                )
            }

            assertEquals(
                1,
                server.requestCount
            )

            assertTrue(waits.isEmpty())
        }

    @Test
    fun cancellationDuringWaitingStopsRequests() =
        runBlocking {

            server.enqueue(
                MockResponse().setResponseCode(503)
            )

            val waitingStarted =
                CompletableDeferred<Unit>()

            val polite = PoliteOverpass(
                delegate = api,

                sleeper = {

                    waitingStarted.complete(Unit)

                    awaitCancellation()
                },

                jitter = { 0L }
            )

            val job = launch {
                polite.interpreter(query)
            }

            withTimeout(5000L) {
                waitingStarted.await()
            }

            job.cancelAndJoin()

            assertEquals(
                1,
                server.requestCount
            )
        }

    @Test
    fun maximumAttemptsAreLimited() = runBlocking {

        repeat(3) {

            server.enqueue(
                MockResponse()
                    .setResponseCode(503)
            )
        }

        try {

            client().interpreter(query)

            fail("Expected HTTP 503")

        } catch (e: HttpException) {

            assertEquals(
                503,
                e.code()
            )
        }

        assertEquals(
            3,
            server.requestCount
        )

        assertEquals(
            listOf(2000L, 4000L),
            waits
        )
    }

    @Test
    fun retryDelayRules() {

        assertEquals(
            2000L,
            retryDelayMillis(503, 1)
        )

        assertEquals(
            4000L,
            retryDelayMillis(503, 2)
        )

        assertEquals(
            2500L,
            retryDelayMillis(
                code = 503,
                attempt = 1,
                jitterMillis = 500L
            )
        )

        assertEquals(
            2000L,
            retryDelayMillis(null, 1)
        )

        assertNull(
            retryDelayMillis(400, 1)
        )

        assertNull(
            retryDelayMillis(503, 3)
        )
    }
}