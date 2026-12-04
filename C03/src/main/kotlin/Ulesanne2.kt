data class DayStats(
    val meters: Double,
    val steps: Int,
    val minutes: Int
)
typealias BadgeRule = (DayStats) -> Boolean

fun halfHour(stats: DayStats): Boolean =
    stats.minutes >= 30
fun earnedBy(
    stats: DayStats,
    rules: Map<String, BadgeRule>
): List<String> =
    rules.filter { it.value(stats) }.keys.toList()

fun ifEarned(
    stats: DayStats,
    rule: BadgeRule,
    message: () -> String
) {
    if (rule(stats)) {
        println(message())
    }
}
fun main() {
    // it on vaikimisi parameeter, stats on nimega parameeter.
    val kilometer: BadgeRule = { it.meters >= 1000 }
    val thousandSteps: BadgeRule = { stats -> stats.steps >= 1000 }
    val longDay: BadgeRule = { it.meters >= 5000 && it.minutes >= 45 }

    val rules: Map<String, BadgeRule> = mapOf(
        "Kilomeeter päevas" to kilometer,
        "Tuhat sammu" to thousandSteps,
        "Pool tundi liikumist" to ::halfHour,
        "Pikk päev" to longDay
    )

    val days = listOf(
        DayStats(320.0, 430, 8),
        DayStats(1450.0, 1960, 31),
        DayStats(5200.0, 7020, 62)
    )

    for (day in days) {
        val earned = earnedBy(day, rules)
            .joinToString(", ")
            .ifEmpty { "ei ühtki" }

        println("${day.meters.toInt()} m, ${day.steps} sammu, ${day.minutes} min -> $earned")
    }

    ifEarned(days[2], kilometer) {
        "Kolmas päev ületas kilomeetri"
    }

    val savedRule = kilometer

    println("Hoitud reegel esimese päeva peal: ${savedRule(days[0])}")
}