import java.util.Locale

data class Visit(
    val id: Long,
    val start: Long,
    val end: Long?,
    val meters: Double,
    val points: Int
) {
    init {
        require(meters >= 0) {
            "meetrid ei tohi olla negatiivsed: $meters"
        }

        require(points >= 0) {
            "punktid ei tohi olla negatiivsed: $points"
        }
    }

    val finished: Boolean
        get() = end != null

    val metersPerPoint: Double
        get() = if (points == 0) 0.0 else meters / points

    var note: String = ""
        set(value) {
            field = value.trim()
        }

    companion object {
        fun started(id: Long, moment: Long): Visit {
            return Visit(id, moment, null, 0.0, 0)
        }
    }
}

object VisitLimits {
    var minMeters = 0.0

    fun reset() {
        minMeters = 0.0
    }
}

interface Timed {
    val durationSec: Long
}

abstract class Activity(val label: String) : Timed {
    abstract val clearsFog: Boolean

    fun describe(): String {
        val fog = if (clearsFog) "udu avaneb" else "udu ei avane"
        return "$label: $durationSec s, $fog"
    }
}

class Walking(override val durationSec: Long) : Activity("Jalutus") {
    override val clearsFog = true
}
class Driving(override val durationSec: Long) : Activity("Sõit") {
    override val clearsFog = false
}

// Visit ei ole open, sest andmeklassist ei saa pärida.

fun main() {
    val started = Visit.started(1, 1700000000L)

    val valmis = started.copy(
        end = 1700001845L,
        meters = 1450.0,
        points = 305
    )

    println("Alanud: $started")
    println("Lõppenud: $valmis")

    val average = String.format(
        Locale.ROOT, "%.1f", valmis.metersPerPoint
    )
    println("Kas lõppenud: ${valmis.finished}, punktide keskmine vahe $average m")

    val sama = valmis.copy()
    val teine = valmis.copy(id = 2)

    println("valmis == sama: ${valmis == sama}")
    println("valmis == teine: ${valmis == teine}")

    val (id, _, _, meters) = valmis

    println("Destruktureeritud: id $id, meetrid $meters")

    valmis.note = "   vanalinna tagahoovid   "

    println("Märkus lõigatuna: '${valmis.note}'")

    val visits = listOf(started, valmis, teine)

    VisitLimits.minMeters = 500.0

    var count = 0

    for (visit in visits) {
        if (visit.meters >= VisitLimits.minMeters) {
            count++
        }
    }

    println("Lävega ${VisitLimits.minMeters} sobib $count külastust kolmest")

    VisitLimits.reset()

    println("Lävi taastatud: ${VisitLimits.minMeters}")

    try {
        Visit(3, 1700000000L, null, -5.0, 0)
    } catch (e: IllegalArgumentException) {
        println("Vigane külastus jäi tekkimata: ${e.message}")
    }

    val walking = Walking(1845)
    val driving = Driving(600)

    println(walking.describe())
    println(driving.describe())
}