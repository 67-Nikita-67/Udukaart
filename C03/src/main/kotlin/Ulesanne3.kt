class BadgeSettings {
    var meterTarget = 0
    var stepTarget = 0
    var name: String? = null

    val description: String by lazy {
        println("  (kirjeldus arvutatakse nüüd, esimest ja ainsat korda)")
        "$name: $meterTarget m või $stepTarget sammu"
    }
}
fun List<Double>.mean(): Double =
    if (isEmpty()) 0.0 else average()

val List<Double>.largest: Double?
    get() = maxOrNull()

fun main() {
    val settings = BadgeSettings().apply {
        meterTarget = 1000
        stepTarget = 1000
        name = "Esimene kilomeeter"
    }.also {
        println("Seadistus valmis: ${it.name}")
    }

    settings.name?.let {
        println("Nimi on olemas: $it")
    }

    val sum = with(settings) {
        meterTarget + stepTarget
    }

    println("Lattide summa: $sum")

    val distances = listOf(320.0, 1450.0, 5200.0, 180.0)

    println("Keskmine: ${distances.mean()} m")
    println("Suurim: ${distances.largest}")

    val empty = emptyList<Double>()

    println("Tühja loendi keskmine: ${empty.mean()}, suurim: ${empty.largest}")

    println("Laisk omadus, kaks lugemist:")
    println("  1. ${settings.description}")
    println("  2. ${settings.description}")

    println("Viis ulatusfunktsiooni:")
    println("  let    it     lambda tulemus   null-kontroll, teisendus")
    println("  run    this   lambda tulemus   arvutus objekti kontekstis")
    println("  with   this   lambda tulemus   mitu lugemist ühelt objektilt")
    println("  apply  this   objekt ise       objekti seadistamine")
    println("  also   it     objekt ise       logimine ja kontroll ahela sees")

    val missingSettings: BadgeSettings? = null

    val target = missingSettings?.run{
        meterTarget
    } ?: -1

    println("Puuduva seadistuse latt: $target")
}