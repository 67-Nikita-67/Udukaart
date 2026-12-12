package ee.ut.udukaart

import java.io.File
import java.io.FileOutputStream
data class ReplayEntry(
    val point: TrackPoint,
    val walking: Boolean,
    val steps: Int,
    val accepted: Boolean,
    val reason: String
)

data class ReplayThresholds(
    val maxAccuracy: Float = 30f,
    val minMove: Double = 10.0,
    val minSpeed: Double = 0.3,
    val maxSpeed: Double = 3.0,
    val minSteps: Int = 10
)

fun evaluatePoint(
    previous: TrackPoint?,
    point: TrackPoint,
    walking: Boolean,
    steps: Int,
    settings: ReplayThresholds
): ReplayEntry {

    val speed =
        point.speedMs?.toDouble()
            ?: previous?.let {
                speedBetween(it, point)
            }

    val reason = when {

        point.accuracyMeters >
                settings.maxAccuracy ->
            "TooInaccurate"

        previous != null &&
                distanceMeters(previous, point) <
                settings.minMove ->
            "TooClose"

        previous != null &&
                (
                        speedBetween(previous, point)
                            ?: Double.POSITIVE_INFINITY
                        ) > settings.maxSpeed * 4 ->
            "TooFast"

        !walking ->
            "NotWalking"

        steps >= settings.minSteps ||
                (
                        speed != null &&
                                speed in settings.minSpeed..
                                settings.maxSpeed
                        ) ->
            "Accepted"

        else ->
            "InsufficientEvidence"
    }

    return ReplayEntry(
        point = point,
        walking = walking,
        steps = steps,
        accepted = reason == "Accepted",
        reason = reason
    )
}

fun replay(
    entries: List<ReplayEntry>,
    settings: ReplayThresholds
): List<ReplayEntry> {

    var previous: TrackPoint? = null

    return entries.map { entry ->

        val result = evaluatePoint(
            previous,
            entry.point,
            entry.walking,
            entry.steps,
            settings
        )

        if (result.accepted) {
            previous = result.point
        }

        result
    }
}

class ReplayRecorder(
    private val file: File
) {

    @Synchronized
    fun append(entry: ReplayEntry) {

        val point = entry.point

        val line = listOf(
            point.latitude,
            point.longitude,
            point.accuracyMeters,
            point.timeMillis,
            point.speedMs ?: "",
            entry.walking,
            entry.steps,
            entry.accepted,
            entry.reason
        ).joinToString(",") + "\n"

        FileOutputStream(file, true).use {

            it.write(
                line.toByteArray(Charsets.UTF_8)
            )

            it.flush()

            it.fd.sync()
        }
    }

    fun read(): List<ReplayEntry> {

        if (!file.exists()) {
            return emptyList()
        }

        return file.readLines()
            .filter { it.isNotBlank() }
            .map { line ->

                val p = line.split(",")

                ReplayEntry(

                    point = TrackPoint(
                        latitude = p[0].toDouble(),
                        longitude = p[1].toDouble(),
                        accuracyMeters = p[2].toFloat(),
                        timeMillis = p[3].toLong(),
                        speedMs = p[4].toFloatOrNull()
                    ),

                    walking = p[5].toBoolean(),
                    steps = p[6].toInt(),
                    accepted = p[7].toBoolean(),
                    reason = p[8]
                )
            }
    }
}