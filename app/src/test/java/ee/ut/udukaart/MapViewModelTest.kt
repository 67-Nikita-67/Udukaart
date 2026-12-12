package ee.ut.udukaart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// Loeng 10 · ViewModel LOEB, teenus kirjutab
//
// Punkte kogub kõnni ajal teenus (`TrackingService.kt`, testid
// `TrackingServiceTest`-is). Ekraanile jääb arv, ja see tuleb andmebaasist.

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /**
     * ★★ EKRAAN EI LOE OMA MUUTUJAT, VAID ANDMEBAASI. Teenus kirjutab ka siis,
     * kui ekraani ei ole; tagasi tulles näitab ekraan kõiki punkte, mitte
     * ainult neid, mis tulid tema nähes.
     */
    @Test
    fun `punktide arv tuleb andmebaasist ja uueneb koos temaga`() = runTest(dispatcher) {
        val stored = MutableStateFlow(7)
        val vm = MapViewModel(
            streets = FakeStreetRepository(),
            points = stored
        )
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(7, (vm.uiState.value as MapScreenState.Ready).pointCount)

        stored.value = 8
        advanceUntilIdle()
        assertEquals(8, (vm.uiState.value as MapScreenState.Ready).pointCount)
    }
}
