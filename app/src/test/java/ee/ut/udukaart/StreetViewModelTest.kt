package ee.ut.udukaart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// Loeng 6 · ViewModeli test JVM-il
//
// Test loob ViewModeli ISE ja annab talle konstruktoris võltsrepositooriumi
// oma andmetega. Seadet, andmebaasi ega emulaatorit ei ole vaja: test jookseb
// Gradle'i ülesandega `testDebugUnitTest` tavalise JVM-i peal.
//
// `viewModelScope` jookseb `Dispatchers.Main` peal, mida JVM-il ei ole, seega
// paneb test selle asemele oma dispetšeri. Testimise võtted: loeng 15.

@OptIn(ExperimentalCoroutinesApi::class)
class StreetViewModelTest {

    private val lossi = Street(7, "Lossi", "Tartu", 300.0, 120.0)
    private val repository = FakeStreetRepository(listOf(lossi))

    // Unconfined: `init`-ploki korutiin jookseb kohe, nii et olek on paigas
    // juba siis, kui konstruktor lõpeb
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `teadaolev id annab valmis oleku selle tänavaga`() {
        val viewModel = StreetViewModel(repository, streetId = 7)

        assertEquals(StreetScreenState.Ready(lossi), viewModel.state.value)
    }

    @Test
    fun `tundmatu id annab oleku NotFound, mitte Loading`() {
        val viewModel = StreetViewModel(repository, streetId = 8)

        assertEquals(StreetScreenState.NotFound, viewModel.state.value)
    }
}
