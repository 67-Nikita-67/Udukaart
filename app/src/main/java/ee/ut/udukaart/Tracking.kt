package ee.ut.udukaart

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

// Loeng 10 · raja filtreerimine ja kõnni tuvastamine
//
// ★ KOGU SELLE FAILI SISU ON PUHTAD FUNKTSIOONID. Ükski neist ei vaja GPS-i,
// andurit ega Androidi konteksti — seetõttu on nad kõik ühikutestitavad ja
// nende käitumine on determineeritud. Just seepärast on nad eraldi failis.

/** Üks asukohapunkt koos kõige juurde kuuluvaga. */
data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    /** Raadius meetrites, umbes 68% tõenäosusega. Väiksem on parem. */
    val accuracyMeters: Float,
    val timeMillis: Long,
    /** Seadme antud kiirus, kui ta oskab. Muidu arvutame kahe punkti vahelt. */
    val speedMs: Float? = null,
)

/** Liikumisliik, mille Activity Recognition või meie enda reegel andis. */
enum class Movement { STILL, WALKING, RUNNING, ON_BICYCLE, IN_VEHICLE, UNKNOWN }

// ── Lävendid: iga arv on põhjendatud, mitte arvatud ──────────────────

/** Üle selle ei erista enam kõrvuti asuvaid tänavaid. */
const val MAX_ACCURACY_M = 30f

/** Tüüpiline GPS-i triivi ulatus paigal seistes. */
const val MIN_MOVE_M = 10.0

/** Kiire kõnd on ~2 m/s; 3 m/s annab kiirele kõnnile varu. Jooksu välistab liikumistuvastus. */
const val MAX_WALK_SPEED_MS = 3.0

/** Alla selle on tegemist müraga, mitte liikumisega. */
const val MIN_WALK_SPEED_MS = 0.3

/** Activity Recognition annab nivoo 0-100; alla 70 on arvamus. */
const val MIN_CONFIDENCE = 70

/** Vähem kui kümme sammu ei erista liikumist seadme nihutamisest. */
const val MIN_STEPS = 10

// ── Geomeetria ───────────────────────────────────────────────────────

/** Kahe punkti kaugus meetrites. Piisavalt täpne linna mõõtkavas. */
fun distanceMeters(a: TrackPoint, b: TrackPoint): Double {
    val metersPerLat = 111_320.0
    val metersPerLon = 111_320.0 * cos(Math.toRadians((a.latitude + b.latitude) / 2.0))
    val dLat = abs(a.latitude - b.latitude) * metersPerLat
    val dLon = abs(a.longitude - b.longitude) * metersPerLon
    return hypot(dLat, dLon)
}

/** Kiirus kahe punkti vahel. Null, kui aeg ei ole edasi liikunud. */
fun speedBetween(previous: TrackPoint, next: TrackPoint): Double? {
    val seconds = (next.timeMillis - previous.timeMillis) / 1000.0
    if (seconds <= 0) return null
    return distanceMeters(previous, next) / seconds
}

// ── Kolm filtrit ─────────────────────────────────────────────────────

/** Miks punkt kõrvale jäeti. Otsus on väärtus, mitte tõeväärtus. */
sealed interface PointVerdict {
    data object Accepted : PointVerdict
    data object TooInaccurate : PointVerdict
    data object TooClose : PointVerdict
    data object TooFast : PointVerdict
}

/**
 * Kolm kontrolli kindlas järjekorras.
 *
 * Järjekord ei ole suvaline: halb täpsus muudab ka kauguse ja kiiruse
 * mõttetuks, seega teda kontrollitakse esimesena.
 */
fun judge(
    previous: TrackPoint?,
    next: TrackPoint,
    /**
     * Kasutaja valitud lävend. Vaikimisi maja oma.
     *
     * ★★ POLIITIKAARV ON ARGUMENT, MITTE GLOBAAL. Kuni siin seisis
     * `MAX_ACCURACY_M`, oli seadete liugur kaunistus: ta salvestas arvu,
     * mida mitte ükski filter ei lugenud. Vaikeväärtus hoiab funktsiooni
     * senised kutsujad ja testid puutumata -- aga nüüd SAAB teda muuta.
     */
    maxAccuracyM: Float = MAX_ACCURACY_M,
): PointVerdict {
    // 1. TÄPSUS: halb punkt on halvem kui punkti puudumine
    if (next.accuracyMeters > maxAccuracyM) return PointVerdict.TooInaccurate
    if (previous == null) return PointVerdict.Accepted

    // 2. NIHE: triiv liigutab punkti ka paigal seistes
    if (distanceMeters(previous, next) < MIN_MOVE_M) return PointVerdict.TooClose

    // 3. KIIRUS: hüpe on mõõtmisviga, mitte liikumine
    val speed = speedBetween(previous, next) ?: return PointVerdict.TooFast
    if (speed > MAX_WALK_SPEED_MS * 4) return PointVerdict.TooFast

    return PointVerdict.Accepted
}

// ── Kahe signaali reegel ─────────────────────────────────────────────

/**
 * Kas kasutaja kõnnib?
 *
 * ★ Ummikus buss liigub kõndija kiirusel — seepärast ei piisa KIIRUSEST.
 * Rappuv buss annab ka mõne sammu — seepärast ei piisa SAMMUDEST.
 * Activity Recognitioni nivoo langeb just huvitavas kohas — seepärast ei
 * piisa temastki.
 *
 * Otsus tehakse KAHE sõltumatu tõendi peale kolmest. Sõiduk VÄLISTAB kõnni
 * ka siis, kui kaks ülejäänut ütlevad „jah“ — vale märkimine on kallim kui
 * märkimata jätmine.
 *
 * ★ JOOKS EI OLE KÕND. Jooksjat ei erista kiiruse järgi rattast ega
 * tõukerattast, seega jooks välistab samamoodi nagu sõiduk.
 */
fun isWalking(movement: Movement, confidence: Int, stepDelta: Int, speedMs: Double?): Boolean {
    if (movement == Movement.IN_VEHICLE && confidence >= MIN_CONFIDENCE) return false
    if (movement == Movement.ON_BICYCLE && confidence >= MIN_CONFIDENCE) return false
    if (movement == Movement.RUNNING && confidence >= MIN_CONFIDENCE) return false

    val activitySaysWalk = movement == Movement.WALKING && confidence >= MIN_CONFIDENCE
    val stepsSayWalk = stepDelta >= MIN_STEPS
    val speedSaysWalk = speedMs != null && speedMs in MIN_WALK_SPEED_MS..MAX_WALK_SPEED_MS

    return listOf(activitySaysWalk, stepsSayWalk, speedSaysWalk).count { it } >= 2
}

/**
 * Kas punkt läheb kettale: inimene kõnnib JA punkt läbib filtrid.
 *
 * `walkingNow` tuleb liikumistuvastuse üleminekust (`WalkingState`), teine
 * tõend on kiirus — seadme antud või kahe punkti vahelt arvutatud. Sammud
 * ei osale: sammulugeja on olemas, aga otsus teda ei kasuta.
 *
 * `previous` on viimane VASTU VÕETUD punkt. Nii koguneb aeglane kõnd
 * nihkeks, mis ületab `MIN_MOVE_M`, selle asemel et iga samm oleks
 * eelmisest liiga lähedal.
 */
fun acceptPoint(
    previous: TrackPoint?,
    next: TrackPoint,
    walkingNow: Boolean,
    maxAccuracyM: Float = MAX_ACCURACY_M,
    stepDelta: Int = 0
): Boolean {
    if (!walkingNow) return false

    if (
        judge(
            previous,
            next,
            maxAccuracyM
        ) != PointVerdict.Accepted
    ) {
        return false
    }

    val speed =
        next.speedMs?.toDouble()
            ?: previous?.let {
                speedBetween(it, next)
            }

    return isWalking(
        Movement.WALKING,
        confidence = MIN_CONFIDENCE,
        stepDelta = stepDelta,
        speedMs = speed
    )
}

/**
 * Sammulugeja annab sammud SEADME käivitusest, mitte sinu rakenduse omast.
 *
 * Taaskäivitus nullib loenduri — siis on uus väärtus VÄIKSEM kui algväärtus
 * ja vahe oleks negatiivne. Sellisel juhul alustatakse lugemist otsast.
 */
fun stepDelta(startValue: Int?, current: Int): Int = when {
    startValue == null -> 0
    current < startValue -> 0
    else -> current - startValue
}
