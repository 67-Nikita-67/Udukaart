import java.util.Locale

data class Achievement(
    val code: String,
    val name: String,
    val target: Double
)
sealed interface AchievementState {
    data object Locked : AchievementState
    data class InProgress(val percent: Double) : AchievementState
    data class Earned(val collected: Double) : AchievementState
}

fun stateOf(a: Achievement, collected: Double?): AchievementState =
    when {
        collected == null -> AchievementState.Locked
        collected >= a.target -> AchievementState.Earned(collected)
        else -> AchievementState.InProgress(collected / a.target * 100)
    }

fun describe(state: AchievementState): String = when (state) {
    AchievementState.Locked -> "lukus"
    is AchievementState.InProgress -> "pooleli ${state.percent.toInt()}%"
    is AchievementState.Earned -> "TEENITUD (${state.collected.toInt()})"
}

fun targetFromText(text: String): Double? =
    runCatching { text.toDouble() }.getOrNull()

fun List<Achievement>.earnedCodes(
    collected: Map<String, Double>
): List<String> =
    filter {
        stateOf(it, collected[it.code]) is AchievementState.Earned
    }.map { it.code }

fun progress(a: Achievement, collected: Double?): Double =
    when (val state = stateOf(a, collected)) {
        AchievementState.Locked -> 0.0
        is AchievementState.InProgress -> state.percent
        is AchievementState.Earned -> 100.0
    }

fun main() {
    val achievements = listOf(
        Achievement("KM1", "Esimene kilomeeter", 1000.0),
        Achievement("KM5", "Viis kilomeetrit", 5000.0),
        Achievement("S10K", "Kümme tuhat sammu", 10000.0),
        Achievement("MIN30", "Pool tundi", 30.0),
        Achievement("RING", "Terve linnaosa", 100.0)
    )

    val collected = mapOf(
        "KM1" to 1450.0,
        "KM5" to 3400.0,
        "S10K" to 12800.0,
        "MIN30" to 21.0
    )

    println("Saavutused:")

    for (a in achievements) {
        val state = stateOf(a, collected[a.code])

        println(
            "  ${a.code.padEnd(6)} " +
                    "${a.name.padEnd(21)} " +
                    "latt ${a.target.toInt().toString().padStart(8)} " +
                    describe(state)
        )
    }

    val earned = achievements.count {
        stateOf(it, collected[it.code]) is AchievementState.Earned
    }

    val percent = earned.toDouble() / achievements.size * 100

    println(
        String.format(
            Locale.ROOT,
            "Teenitud %d / %d ehk %.1f%%",
            earned, achievements.size, percent
        )
    )

    println("Edenemise järgi kolm esimest:")

    val topThree = achievements
        .sortedByDescending { progress(it, collected[it.code]) }
        .take(3)

    for (a in topThree) {
        println(
            String.format(
                Locale.ROOT,
                "  %-6s %6.1f%%",
                a.code, progress(a, collected[a.code])
            )
        )
    }

    println("Latt tekstist '1500': ${targetFromText("1500")}")
    println("Latt tekstist 'viisteist': ${targetFromText("viisteist")}")

    val codes = achievements.earnedCodes(collected)
        .joinToString(", ")
        .ifEmpty { "ei ühtki" }

    println("Teenitud koodid: $codes")

    val emptyResult = emptyList<Achievement>()
        .earnedCodes(collected)
        .joinToString(", ")
        .ifEmpty { "ei ühtki" }

    println("Tühja sisendi tulemus: $emptyResult")

    val inProgress = achievements.count {
        stateOf(it, collected[it.code]) is AchievementState.InProgress
    }

    val locked = achievements.count {
        stateOf(it, collected[it.code]) is AchievementState.Locked
    }

    println(
        "Kokkuvõte: ${achievements.size} saavutust, " +
                "$earned teenitud, $inProgress pooleli, $locked lukus"
    )
}