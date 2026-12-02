import java.util.Locale

fun main() {
    val stepsPerMinute = listOf(96, 104, 0, 112, 108, 87, 0, 95)
    val strideCm: Int = 77

    var totalSteps = 0
    var movingMinutes = 0

    for (steps in stepsPerMinute) {
        totalSteps += steps

        if (steps > 0) {
            movingMinutes++
        }
    }

    val intAverage = totalSteps / movingMinutes
    val doubleAverage = totalSteps.toDouble() / movingMinutes

    val meters = totalSteps * strideCm / 100.0

    val pace = if (meters == 0.0) 0.0
    else stepsPerMinute.size / (meters / 1000.0)

    val movingSteps = stepsPerMinute.filter { it > 0 }

    println("Minuteid kokku: ${stepsPerMinute.size}, neist liikuvaid: $movingMinutes")
    println("Samme kokku: $totalSteps")
    println("Int-jagamine: $intAverage sammu minutis")
    println(String.format(Locale.ROOT, "Double-jagamine: %.1f sammu minutis", doubleAverage))
    println(String.format(Locale.ROOT, "Läbitud: %.1f m", meters))
    println(String.format(Locale.ROOT, "Tempo: %.1f min/km", pace))
    println("Meetrid LÕIGATUNA: ${meters.toInt()}")
    println("Meetrid ümardatuna: ${Math.round(meters)}")
    println("Laisim liikuv minut: ${movingSteps.minOrNull()} sammu")
    println("Kiireim minut: ${movingSteps.maxOrNull()} sammu")
}