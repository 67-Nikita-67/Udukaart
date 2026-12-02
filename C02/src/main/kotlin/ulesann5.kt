import java.util.Locale
enum class Surface(val label: String, val slowdown: Double) {
    ASPHALT("Asfalt", 1.0),
    GRAVEL("Kruus", 1.1),
    SAND("Liiv", 1.35),
    SNOW("Lumi", 1.5)
}

sealed interface State {
    data object Waiting : State
    data class Discovering(val id: Long, val meters: Int) : State
    data class Quiet(val id: Long, val meters: Int, val since: Long) : State
    data class Reported(val id: Long, val meters: Int) : State
}
fun describe(state: State): String = when (state) {
    State.Waiting ->
        "Külastust ei ole, ootan uut kohta"

    is State.Discovering ->
        "Külastus ${state.id} avastab, ${state.meters} m uut"

    is State.Quiet ->
        "Külastus ${state.id} on vaikne hetkest ${state.since}"

    is State.Reported ->
        "Külastus ${state.id} lõppes: ${state.meters} m uusi kohti"
}

fun next(state: State, action: String): State = when (state) {
    State.Waiting ->
        if (action == "uued meetrid")
            State.Discovering(1, 310)
        else state

    is State.Discovering -> when (action) {
        "uued meetrid" -> state.copy(meters = state.meters + 310)
        "tuttav koht" -> State.Quiet(state.id, state.meters, 1700000900L)
        else -> state
    }

    is State.Quiet -> when (action) {
        "uued meetrid" -> State.Discovering(state.id, state.meters + 310)
        "15 minutit" -> State.Reported(state.id, state.meters)
        else -> state
    }

    is State.Reported -> state
}

fun main() {
    println(describe(State.Waiting))
    println(describe(State.Discovering(1, 620)))
    println(describe(State.Quiet(1, 620, 1700000900L)))
    println(describe(State.Reported(1, 1450)))

    println("Külastuse elukaar:")

    var state: State = State.Waiting
    val actions = listOf(
        "uued meetrid",
        "uued meetrid",
        "tuttav koht",
        "uued meetrid",
        "tuttav koht",
        "15 minutit",
        "15 minutit"
    )

    for (action in actions) {
        state = next(state, action)
        println("  pärast '$action': ${describe(state)}")
    }

    println("Katted:")

    for (surface in Surface.entries) {
        println("  ${surface.label}: aeglustus ${surface.slowdown}")
    }

    var slowSurfaces = ""
    for (surface in Surface.entries) {
        if (surface.slowdown > 1.0) {
            if (slowSurfaces.isNotEmpty()) {
                slowSurfaces += ", "
            }
            slowSurfaces += surface.label
        }
    }

    println("Aeglustavad katted: $slowSurfaces")
    val meters = 1450.0
    for (surface in Surface.entries) {
        val actualDistance = meters * surface.slowdown

        println(String.format(
            Locale.ROOT,
            "  %s: tegelik teepikkus %.1f m",
            surface.label,
            actualDistance
        ))
    }
}