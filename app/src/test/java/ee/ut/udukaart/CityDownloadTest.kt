package ee.ut.udukaart
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CityDownloadTest {

    private val dispatcher =
        StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun close() {
        Dispatchers.resetMain()
    }

    @Test
    fun everyErrorHasOwnMessage() {

        val results = listOf(
            NetworkResult.NoConnection,
            NetworkResult.Timeout,
            NetworkResult.ServerError(429),
            NetworkResult.ServerError(503),
            NetworkResult.ServerError(400),
            NetworkResult.BadResponse("JSON")
        )

        val expected = listOf(
            R.string.download_no_connection,
            R.string.download_timeout,
            R.string.download_rate_limit,
            R.string.download_server_error,
            R.string.download_request_error,
            R.string.download_bad_response
        )

        assertEquals(
            expected,
            results.map {
                networkErrorMessage(it)
            }
        )
    }

    @Test
    fun progressAndCompletion() =
        runTest(dispatcher) {

            val streets =
                MutableStateFlow(
                    emptyList<Street>()
                )

            val model =
                CityDownloadViewModel(

                    downloadAction = { _, progress ->

                        progress(1, 3)

                        delay(1000)

                        progress(2, 3)

                        delay(1000)

                        progress(3, 3)

                        NetworkResult.Success(12)
                    },

                    observeStreets = {
                        streets
                    }
                )

            model.download()

            runCurrent()

            assertEquals(
                DownloadState.Loading(1, 3),
                model.state.value
            )

            advanceTimeBy(1000)
            runCurrent()

            assertEquals(
                DownloadState.Loading(2, 3),
                model.state.value
            )

            advanceUntilIdle()

            assertEquals(
                DownloadState.Done(12),
                model.state.value
            )
        }

    @Test
    fun cancellationReturnsToIdle() =
        runTest(dispatcher) {

            val model =
                CityDownloadViewModel(

                    downloadAction = { _, progress ->

                        progress(1, 3)

                        awaitCancellation()
                    },

                    observeStreets = {
                        MutableStateFlow(
                            emptyList()
                        )
                    }
                )

            model.download()

            runCurrent()

            assertEquals(
                DownloadState.Loading(1, 3),
                model.state.value
            )

            model.cancel()

            runCurrent()

            assertEquals(
                DownloadState.Idle,
                model.state.value
            )
        }

    @Test
    fun secondClickDoesNotStartNewDownload() =
        runTest(dispatcher) {

            var calls = 0

            val model =
                CityDownloadViewModel(

                    downloadAction = { _, _ ->

                        calls++

                        delay(1000)

                        NetworkResult.Success(5)
                    },

                    observeStreets = {
                        MutableStateFlow(
                            emptyList()
                        )
                    }
                )

            model.download()
            model.download()

            advanceUntilIdle()

            assertEquals(1, calls)

            assertEquals(
                DownloadState.Done(5),
                model.state.value
            )
        }

    @Test
    fun failureBecomesFailedState() =
        runTest(dispatcher) {

            val model =
                CityDownloadViewModel(

                    downloadAction = { _, _ ->
                        NetworkResult.NoConnection
                    },

                    observeStreets = {
                        MutableStateFlow(
                            emptyList()
                        )
                    }
                )

            model.download()

            advanceUntilIdle()

            assertEquals(
                DownloadState.Failed(
                    R.string.download_no_connection
                ),
                model.state.value
            )
        }
}