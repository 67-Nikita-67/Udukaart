package ee.ut.udukaart

import android.app.Application
import java.io.ByteArrayOutputStream
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ExportTest {

    private val first = ExportedSpan(
        wayId = 100L,
        seq = 0,
        fromM = 0.0,
        toM = 20.0,
        openedAtMillis = 1760000000000L,
        startLat = 59.4,
        startLon = 24.7,
        endLat = 59.41,
        endLon = 24.71
    )

    private val second = first.copy(
        wayId = 200L,
        openedAtMillis = 1760000005000L
    )

    @Test
    fun correctFeatureCount() {

        val output = ByteArrayOutputStream()

        val summary = writeGeoJson(
            output,
            listOf(first, second)
        )

        val json = JSONObject(
            output.toString("UTF-8")
        )

        assertEquals(
            "FeatureCollection",
            json.getString("type")
        )

        assertEquals(
            2,
            json.getJSONArray("features").length()
        )

        assertEquals(2, summary.count)
    }

    @Test
    fun correctTimes() {

        val result = writeGeoJson(
            ByteArrayOutputStream(),
            listOf(second, first)
        )

        assertEquals(
            1760000000000L,
            result.earliest
        )

        assertEquals(
            1760000005000L,
            result.latest
        )
    }

    @Test
    fun emptyExport() {

        val result = writeGeoJson(
            ByteArrayOutputStream(),
            emptyList()
        )

        assertEquals(0, result.count)
        assertNull(result.earliest)
        assertNull(result.latest)
    }

    @Test
    fun coordinateOrder() {

        val output = ByteArrayOutputStream()

        writeGeoJson(
            output,
            listOf(first)
        )

        val coordinate =
            JSONObject(output.toString("UTF-8"))
                .getJSONArray("features")
                .getJSONObject(0)
                .getJSONObject("geometry")
                .getJSONArray("coordinates")
                .getJSONArray(0)

        assertEquals(
            24.7,
            coordinate.getDouble(0),
            0.000001
        )

        assertEquals(
            59.4,
            coordinate.getDouble(1),
            0.000001
        )
    }
}