data class DayEntry(
    val day: Int,
    val meters: Double,
    val steps: Int
)

fun main() {
    val history = listOf(
        DayEntry(0, 320.0, 430),
        DayEntry(1, 1450.0, 1960),
        DayEntry(2, 0.0, 0),
        DayEntry(3, 2100.0, 2800),
        DayEntry(4, 5200.0, 7020),
        DayEntry(5, 600.0, 800),
        DayEntry(6, 180.0, 240),
        DayEntry(7, 3400.0, 4500),
        DayEntry(8, 0.0, 0),
        DayEntry(9, 1600.0, 2100)
    )

    // Igal sammul on oma ülesanne: filtreerimine, teisendamine, sorteerimine ja valimine.
    val topThree = history
        .filter { it.meters > 0 }
        .map { it.meters }
        .sortedDescending()
        .take(3)

    println("Kolm pikimat päeva: $topThree")

    val weeks = history.groupBy { it.day / 7 }

    for ((week, entries) in weeks) {
        val total = entries.sumOf { it.meters }.toInt()
        println("Nädal $week: ${entries.size} päeva, kokku $total m")
    }

    val byDay = history.associateBy { it.day }

    println("Päev 4: ${byDay[4]}")
    println("Päev 99: ${byDay[99]}")

    val totalMeters = history.fold(0.0) { sum, entry ->
        sum + entry.meters
    }

    println("Kogumeetrid: ${totalMeters.toInt()}")

    val empty = emptyList<Double>()

    val error = runCatching {
        empty.reduce { sum, value -> sum + value }
    }.exceptionOrNull()

    println("reduce tühjal loendil: ${error?.javaClass?.simpleName}")
    println("fold tühjal loendil: ${empty.fold(0.0) { sum, value -> sum + value }}")

    var sequenceCount = 0

    val sequenceResult = (1..100_000)
        .asSequence()
        .map {
            sequenceCount++
            it * 3
        }
        .filter { it % 7 == 0 }
        .take(5)
        .toList()

    var listCount = 0

    val listResult = (1..100_000)
        .toList()
        .map {
            listCount++
            it * 3
        }
        .filter { it % 7 == 0 }
        .take(5)

    println("Jada tulemus: $sequenceResult, läbitud elemente: $sequenceCount")
    println("Loendi tulemus: $listResult, läbitud elemente: $listCount")
    println("Sama vastus, aga jada tegi ${listCount / sequenceCount} korda vähem tööd")
}