fun duration(start: Long, end: Long?): Long? =
    end?.let { it - start }
fun durationLabel(start: Long, end: Long?): String =
    duration(start, end)?.toString() ?: "käib veel"
fun finishedHour(end: Long?): Int? =
    end?.let { ((it / 3600) % 24).toInt() }

fun main() {
    val visits = listOf(
        Triple("Lõppenud", 1700000000L, 1700001845L),
        Triple("Käimasolev", 1700000000L, null),
        Triple("Null-pikkusega", 1700000000L, 1700000000L)
    )

    for ((name, start, end) in visits) {
        println("$name: algus $start, kestus ${duration(start, end)} s, silt '${durationLabel(start, end)}', tund ${finishedHour(end)}")
    }

    val finishedEnd: Long? = 1700001845L
    val unfinishedEnd: Long? = null

    finishedEnd?.let {
        println("Lõppenud külastus: lõpuaeg on olemas, $it")
    }

    unfinishedEnd?.let {
        println("Käimasolev külastus: $it")
    }

    println("Käimasolev külastus: let jäi vahele, rida jäi trükkimata")

    val unknown: Any = 1_700_000_600L

    if (unknown is Long) {
        println("Tundmatu väärtus oli Long, tunniks teisendatuna ${finishedHour(unknown)}")
    }

    println("Turvakutse puuduval: ${unfinishedEnd?.toString()}")
    println("Sama koos elvisega: ${unfinishedEnd?.toString() ?: "väärtust ei ole"}")
}