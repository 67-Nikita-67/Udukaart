package ee.ut.udukaart

import java.io.OutputStream
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

data class ExportedSpan(
    val wayId: Long,
    val seq: Int,
    val fromM: Double,
    val toM: Double,
    val openedAtMillis: Long,
    val startLat: Double,
    val startLon: Double,
    val endLat: Double,
    val endLon: Double
)

data class ExportSummary(
    val count: Int,
    val earliest: Long?,
    val latest: Long?
)

fun writeGeoJson(
    output: OutputStream,
    spans: List<ExportedSpan>
): ExportSummary {

    val features = JSONArray()

    for (span in spans) {

        val coordinates = JSONArray()
            .put(
                JSONArray()
                    .put(span.startLon)
                    .put(span.startLat)
            )
            .put(
                JSONArray()
                    .put(span.endLon)
                    .put(span.endLat)
            )

        val geometry = JSONObject()
            .put("type", "LineString")
            .put("coordinates", coordinates)

        val properties = JSONObject()
            .put("wayId", span.wayId)
            .put("seq", span.seq)
            .put("fromM", span.fromM)
            .put("toM", span.toM)
            .put(
                "openedAt",
                Instant.ofEpochMilli(
                    span.openedAtMillis
                ).toString()
            )

        val feature = JSONObject()
            .put("type", "Feature")
            .put("geometry", geometry)
            .put("properties", properties)

        features.put(feature)
    }

    val document = JSONObject()
        .put("type", "FeatureCollection")
        .put("features", features)

    output.write(
        document.toString(2)
            .toByteArray(Charsets.UTF_8)
    )

    output.flush()

    return ExportSummary(
        count = spans.size,
        earliest = spans.minOfOrNull {
            it.openedAtMillis
        },
        latest = spans.maxOfOrNull {
            it.openedAtMillis
        }
    )
}