package ee.ut.udukaart
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Loeng 9 · Overpassi vastusest kõnnitavaks võrguks
//
// PUHAS FAIL: ei võrku, ei andmebaasi, ei Androidi. Sisse tuleb serveri vastus,
// välja tulevad read, mille `CityRepository` salvestab. Seepärast on iga otsus
// siin testitav salvestatud vastuse tükiga, ilma ühegi päringuta.
//
// Siin otsustatakse:
//   1. mis on võrgus: kuus kõnnitavat klassi, jalakäijale lubatud jalgrattatee
//      ja suurem tänav, millel on kõrvalolev kõnnitee;
//   2. mis jääb välja: eraala ilma jalakäija loata, `foot=no`, jalakäijate
//      VÄLJAK (`area=yes` — ala, mitte joon);
//   3. tee → lõigud sõlmepaaride kaupa; lõik on võrgus, kui tema KESKPUNKT on
//      linnas; linnaosa samuti keskpunkti järgi;
//   4. eraldi kõnniteedega tänav: kesktelg ei lähe nimetajasse ja kõnnitee saab
//      tänava nime.

/** Kuus kõnnitavat klassi — võrgu tuum. */
val WALKABLE_HIGHWAYS: Set<String> =
    setOf("residential", "living_street", "pedestrian", "footway", "path", "steps")

/** Suuremad tänavad: võrgus ainult siis, kui neil on kõrvalolev kõnnitee. */
val SIDEWALK_STREET_HIGHWAYS: Set<String> =
    setOf("primary", "secondary", "tertiary", "unclassified", "service")

/** `foot` väärtused, mis lubavad jalakäija ka siis, kui muidu on keelatud. */
private val FOOT_ALLOWED = setOf("yes", "designated", "permissive")

/** Kõnnitee ühel tänava poolel, nii nagu sildid seda ütlevad. */
enum class Sidewalk { ATTACHED, SEPARATE, NONE, UNKNOWN }

/** Kõnniteed vasakul ja paremal pool, tee joonistamise suuna järgi. */
data class Sidewalks(val left: Sidewalk, val right: Sidewalk) {
    val hasAttached: Boolean get() = left == Sidewalk.ATTACHED || right == Sidewalk.ATTACHED
    val hasSeparate: Boolean get() = left == Sidewalk.SEPARATE || right == Sidewalk.SEPARATE
}

/**
 * Sildid `sidewalk`, `sidewalk:both`, `sidewalk:left`, `sidewalk:right` kaheks
 * pooleks.
 *
 * ★ TÄPSEM SILT KIRJUTAB ÜLDISE ÜLE. `sidewalk=both` koos
 * `sidewalk:left=no`-ga tähendab kõnniteed ainult paremal.
 */
fun sidewalksOf(tags: Map<String, String>): Sidewalks {
    var left = Sidewalk.UNKNOWN
    var right = Sidewalk.UNKNOWN
    when (tags["sidewalk"]) {
        "both", "yes" -> { left = Sidewalk.ATTACHED; right = Sidewalk.ATTACHED }
        "left" -> { left = Sidewalk.ATTACHED; right = Sidewalk.NONE }
        "right" -> { left = Sidewalk.NONE; right = Sidewalk.ATTACHED }
        "no", "none" -> { left = Sidewalk.NONE; right = Sidewalk.NONE }
        "separate" -> { left = Sidewalk.SEPARATE; right = Sidewalk.SEPARATE }
    }
    sideValue(tags["sidewalk:both"])?.let { left = it; right = it }
    sideValue(tags["sidewalk:left"])?.let { left = it }
    sideValue(tags["sidewalk:right"])?.let { right = it }
    return Sidewalks(left, right)
}

private fun sideValue(value: String?): Sidewalk? = when (value) {
    null -> null
    "yes" -> Sidewalk.ATTACHED
    "no", "none" -> Sidewalk.NONE
    "separate" -> Sidewalk.SEPARATE
    else -> Sidewalk.UNKNOWN
}

/** Kas jalakäija ei pääse sinna: eraala ilma loata, keeld või väljak. */
fun isImpassable(tags: Map<String, String>): Boolean =
    tags["foot"] == "no" ||
            (tags["access"] in setOf("private", "no") && tags["foot"] !in FOOT_ALLOWED) ||
            (tags["highway"] == "pedestrian" && tags["area"] == "yes")

/** Kas tee meetrid kuuluvad võrku. */
fun isInNetwork(tags: Map<String, String>): Boolean {
    val highway = tags["highway"] ?: return false
    if (isImpassable(tags)) return false
    return when (highway) {
        in WALKABLE_HIGHWAYS -> true
        "cycleway" -> tags["foot"] in FOOT_ALLOWED
        in SIDEWALK_STREET_HIGHWAYS -> sidewalksOf(tags).hasAttached
        else -> false
    }
}

/** Kas joon võib olla tänava kõrval kulgev kõnnitee. Ülekäigurada ei ole. */
fun isWalkableLine(tags: Map<String, String>): Boolean = when (tags["highway"]) {
    "footway" -> tags["footway"] != "crossing"
    "cycleway" -> tags["cycleway"] != "crossing"
    "path", "steps", "pedestrian" -> true
    else -> false
}

/** Kõnnitav tänav, mille kõnniteed on kaardistatud eraldi joontena. */
fun hasSeparateSidewalks(tags: Map<String, String>): Boolean {
    val sides = sidewalksOf(tags)
    return tags["highway"] in WALKABLE_HIGHWAYS && sides.hasSeparate && !sides.hasAttached
}

// ── Piirkond: linn või linnaosa ──────────────────────────────────────

/**
 * Piirkond OSM-i relatsioonist.
 *
 * ★ RÕNGAID EI PANDA KOKKU. Piir tuleb tükkidena — iga liige on oma joon — ja
 * välimised ning sisemised rõngad on segamini. Paarsusreegel („mitu korda
 * lõikab punktist ida poole minev kiir piiri“) ei vaja rõngaid: ta loeb
 * ristumisi KÕIGI servadega, ja auk annab paarisarvu ise.
 *
 * ★ SERVAD ON LAIUSKRAADI RIBADES. Tallinna piiril on üle 10 000 punkti; kiir
 * lõikab ainult neid servi, mille laiuskraadide vahemik sisaldab punkti oma,
 * seega vaadatakse ainult ühe riba servi.
 */
class Region(val name: String, lines: List<List<GeoPoint>>) {

    private val bands = HashMap<Int, MutableList<DoubleArray>>()
    private var minLat = Double.POSITIVE_INFINITY
    private var maxLat = Double.NEGATIVE_INFINITY
    private var minLon = Double.POSITIVE_INFINITY
    private var maxLon = Double.NEGATIVE_INFINITY

    init {
        for (line in lines) {
            for ((a, b) in line.zipWithNext()) {
                minLat = min(minLat, min(a.latitude, b.latitude))
                maxLat = max(maxLat, max(a.latitude, b.latitude))
                minLon = min(minLon, min(a.longitude, b.longitude))
                maxLon = max(maxLon, max(a.longitude, b.longitude))
                // Ka rõhtne serv läheb ribasse: paarsusreegel ei loe teda kunagi
                // ristumiseks, aga `touches` vajab teda
                val edge = doubleArrayOf(a.latitude, a.longitude, b.latitude, b.longitude)
                for (band in band(min(a.latitude, b.latitude))..band(max(a.latitude, b.latitude))) {
                    bands.getOrPut(band) { mutableListOf() }.add(edge)
                }
            }
        }
    }

    /** Piiri ümbris: väikseim kast, kuhu kogu piir mahub; `null`, kui piiril ei ole joont. */
    val bounds: BoundingBox?
        get() = if (minLat > maxLat) null else BoundingBox(minLat, maxLat, minLon, maxLon)

    fun contains(latitude: Double, longitude: Double): Boolean {
        if (latitude < minLat || latitude > maxLat || longitude < minLon || longitude > maxLon) {
            return false
        }
        var inside = false
        for (edge in bands[band(latitude)] ?: return false) {
            val (aLat, aLon, bLat, bLon) = edge
            if ((aLat > latitude) != (bLat > latitude)) {
                val crossLon = aLon + (latitude - aLat) * (bLon - aLon) / (bLat - aLat)
                if (crossLon > longitude) inside = !inside
            }
        }
        return inside
    }

    /**
     * Kas piir võib kasti puudutada: kasti keskpunkt on piiri sees või ulatub
     * mõni serv kasti. „Ei“ on alati õige — siis on kast tervenisti piirist
     * väljas; „jah“ võib olla üleliigne, sest serva kast on servast suurem.
     */
    fun touches(box: BoundingBox): Boolean {
        val apart = box.maxLat < minLat || box.minLat > maxLat ||
                box.maxLon < minLon || box.minLon > maxLon
        if (apart) return false
        if (contains((box.minLat + box.maxLat) / 2.0, (box.minLon + box.maxLon) / 2.0)) return true
        for (band in band(box.minLat)..band(box.maxLat)) {
            for ((aLat, aLon, bLat, bLon) in bands[band] ?: continue) {
                if (max(aLat, bLat) >= box.minLat && min(aLat, bLat) <= box.maxLat &&
                    max(aLon, bLon) >= box.minLon && min(aLon, bLon) <= box.maxLon
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun band(latitude: Double): Int = floor(latitude / BAND_DEGREES).toInt()

    private companion object {
        /** Umbes 55 meetrit. */
        const val BAND_DEGREES = 0.0005
    }
}

/** Relatsioon piirkonnaks: välimised ja sisemised jooned, sildist nimi. */
fun OverpassElement.toRegion(): Region = Region(
    name = tags["name"] ?: id.toString(),
    lines = members
        .filter { it.type == "way" && it.role in setOf("outer", "inner", "") }
        .map { it.geometry },
)

/**
 * Linn ja tema osad — üks kord linna kohta, kõigi allalaadimise osade jaoks.
 *
 * `bounds` on allalaadimise kast: piiri ümbris, kui piir on teada.
 *
 * Linnaosa on ESIMENE, mis punkti sisaldab: kvartal, siis `admin_level=10`,
 * siis `admin_level=9`. Tartus ja Narvas on kvartalid, Tallinnas asumid
 * (tase 10); tase 9 on küla või linnaosa seal, kus peenemat ei ole.
 */
class CityArea(
    val bounds: BoundingBox,
    private val boundary: Region?,
    private val quarters: List<Region> = emptyList(),
    private val level10: List<Region> = emptyList(),
    private val level9: List<Region> = emptyList(),
) {
    /** Kas punkt on linnas: piiri sees. Kast otsustab ainult siis, kui piiri ei ole. */
    fun contains(latitude: Double, longitude: Double): Boolean =
        boundary?.contains(latitude, longitude)
            ?: (latitude in bounds.minLat..bounds.maxLat &&
                    longitude in bounds.minLon..bounds.maxLon)

    /**
     * Allalaadimise osad: kast n × n osaks (`tilesOf`) ja neist need, mida
     * piir puudutab. Osast, mis jääb tervenisti piirist välja, ei tule ühtki
     * linna lõiku — teda ei küsita.
     */
    fun tiles(): List<BoundingBox> = tilesOf(bounds).filter { boundary?.touches(it) != false }

    /** Linnaosa nimi; `null`, kui ükski piirkond punkti ei sisalda. */
    fun districtAt(latitude: Double, longitude: Double): String? =
        (quarters.firstOrNull { it.contains(latitude, longitude) }
            ?: level10.firstOrNull { it.contains(latitude, longitude) }
            ?: level9.firstOrNull { it.contains(latitude, longitude) })?.name
}

/**
 * `cityAreasQuery` vastusest linnaks.
 *
 * Kast tuleb piirist. `fallback` on kast linnale, mille piiri ei küsitud või
 * mille piir vastusest puudub; kui ka teda ei ole, ei ole linna — `null`.
 */
fun cityAreaOf(
    elements: List<OverpassElement>,
    fallback: BoundingBox?,
    boundaryRelationId: Long?,
): CityArea? {
    val relations = elements.filter { it.type == "relation" }
    val boundary = relations.firstOrNull { it.id == boundaryRelationId }?.toRegion()
        ?.takeIf { it.bounds != null }
    val bounds = boundary?.bounds ?: fallback ?: return null
    val parts = relations.filter { it.id != boundaryRelationId }
    fun admin(level: String) = parts
        .filter { it.tags["boundary"] == "administrative" && it.tags["admin_level"] == level }
        .map { it.toRegion() }
    return CityArea(
        bounds = bounds,
        boundary = boundary,
        quarters = parts
            .filter { it.tags["boundary"] == "place" }
            .filter { it.tags["place"] in setOf("quarter", "suburb") }
            .map { it.toRegion() },
        level10 = admin("10"),
        level9 = admin("9"),
    )
}

// ── Import ───────────────────────────────────────────────────────────

/**
 * Üks võrku minev tee koos lõikudega. Linna ja tänava id-d paneb külge
 * `CityRepository` tehingu sees — need on andmebaasi omad.
 */
data class ImportedWay(
    val osmId: Long,
    /** Oma nimi või selle tänava nimi, mille kõnnitee ta on; `null` — nimeta tee. */
    val streetName: String?,
    val highway: String,
    val footway: String?,
    val counted: Boolean,
    val segments: List<SegmentEntity>,
)

/**
 * Ühe osa vastusest võrgu read.
 *
 * Tee, millel ei jää linna ühtki lõiku, ei tule. Tee ilma sõlmedeta (või
 * sõlmi ja punkte eri arv) ei tule samuti: lõigu otsad on sõlmed.
 */
fun importNetwork(elements: List<OverpassElement>, area: CityArea): List<ImportedWay> {
    val lines = elements.filter {
        it.type == "way" && it.geometry.size >= 2 && it.nodes.size == it.geometry.size
    }
    val sidewalks = SidewalkIndex(lines.filter { isWalkableLine(it.tags) }, area.bounds)
    val network = lines.filter { isInNetwork(it.tags) }
    val counted = network.associate { way ->
        way.id to !(hasSeparateSidewalks(way.tags) && sidewalks.coversCentreLine(way))
    }
    return network.mapNotNull { way ->
        val segments = segmentsOf(way, area)
        if (segments.isEmpty()) return@mapNotNull null
        ImportedWay(
            osmId = way.id,
            streetName = way.tags["name"] ?: sidewalks.streetOf(way.id),
            highway = way.tags.getValue("highway"),
            footway = way.tags["footway"],
            counted = counted.getValue(way.id),
            segments = segments,
        )
    }
}

/**
 * Tee lõigud: iga kaks järjestikust sõlme annavad ühe sirge lõigu.
 *
 * ★ `seq` ON SÕLMEPAARI JÄRJEKORRANUMBER TEEL, ka siis, kui mõni lõik jääb
 * linnast välja. Nii on `(wayId, seq)` igal allalaadimisel sama ja `IGNORE`
 * tunneb olemasoleva lõigu ära.
 */
fun segmentsOf(way: OverpassElement, area: CityArea): List<SegmentEntity> =
    way.geometry.zipWithNext().mapIndexedNotNull { seq, (a, b) ->
        val midLat = (a.latitude + b.latitude) / 2.0
        val midLon = (a.longitude + b.longitude) / 2.0
        val length = distanceMeters(a, b)
        if (length <= 0.0 || !area.contains(midLat, midLon)) return@mapIndexedNotNull null
        SegmentEntity(
            wayId = way.id,
            seq = seq,
            startLat = a.latitude,
            startLon = a.longitude,
            endLat = b.latitude,
            endLon = b.longitude,
            startNode = way.nodes[seq],
            endNode = way.nodes[seq + 1],
            lengthMeters = length,
            district = area.districtAt(midLat, midLon),
        )
    }

// ── Kõnnitee ja tänav ────────────────────────────────────────────────

/**
 * Kõnniteede otsing tänava kõrvalt.
 *
 * OSM-is ei ole silti, mis ütleks, millise tänava kõnnitee joon on (Tartus
 * mõõdetud: 1011 kõnniteest ei ühelgi). Seos on GEOMEETRILINE: tänava telje
 * iga 10 meetri järel otsitakse ≤ 15 m kauguselt joont, mis on teljega
 * peaaegu paralleelne (≤ 25°), ja tema pool tuleb vektorkorrutise märgist.
 *
 *   - Kesktelg jääb nimetajast välja, kui IGA eraldi kõnniteega pool leiab
 *     joone vähemalt 80 % punktides. Muidu jääb ta arvesse: kus kõnnitee ei
 *     ole kaardistatud, kõnnib inimene teljel.
 *   - Nimeta joon saab tänava nime, mille kõrval ta leiti kõige rohkemates
 *     punktides (vähemalt kahes).
 *
 * Arvutus käib meetrites kohalikus tasapinnas; ruudustik 60 m ruutudega
 * hoiab otsingu ühe ruudu joontes.
 */
private class SidewalkIndex(lines: List<OverpassElement>, bounds: BoundingBox) {

    private class Piece(
        val wayId: Long, val ax: Double, val ay: Double, val bx: Double, val by: Double,
    )

    private val metersPerLon =
        METERS_PER_LAT * cos(Math.toRadians((bounds.minLat + bounds.maxLat) / 2.0))
    private val cells = HashMap<Long, MutableList<Piece>>()

    /** joon → tänava nimi → mitmes punktis ta selle tänava kõrval leiti */
    private val links = HashMap<Long, MutableMap<String, Int>>()

    init {
        for (line in lines) {
            for ((a, b) in line.geometry.zipWithNext()) {
                val piece = Piece(line.id, x(a), y(a), x(b), y(b))
                if (piece.ax == piece.bx && piece.ay == piece.by) continue
                // Tükk läheb iga ruutu, mida ta puudutab, ja nende naabritesse:
                // siis leiab punkt kõik ≤ 60 m kaugused tükid oma ruudust.
                val xs = cell(min(piece.ax, piece.bx)) - 1..cell(max(piece.ax, piece.bx)) + 1
                val ys = cell(min(piece.ay, piece.by)) - 1..cell(max(piece.ay, piece.by)) + 1
                for (cx in xs) {
                    for (cy in ys) {
                        cells.getOrPut(key(cx, cy)) { mutableListOf() }.add(piece)
                    }
                }
            }
        }
    }

    /** Kas tänava igal eraldi kõnniteega poolel on joon; jätab meelde, kes leiti. */
    fun coversCentreLine(street: OverpassElement): Boolean {
        val sides = sidewalksOf(street.tags)
        val wantLeft = sides.left == Sidewalk.SEPARATE
        val wantRight = sides.right == Sidewalk.SEPARATE
        val name = street.tags["name"]
        var samples = 0
        var foundLeft = 0
        var foundRight = 0
        for ((a, b) in street.geometry.zipWithNext()) {
            val ax = x(a); val ay = y(a); val bx = x(b); val by = y(b)
            val length = hypot(bx - ax, by - ay)
            if (length == 0.0) continue
            val ux = (bx - ax) / length
            val uy = (by - ay) / length
            val n = max(1, floor(length / SAMPLE_STEP_M).toInt())
            for (i in 0 until n) {
                val f = (i + 0.5) / n
                val px = ax + f * (bx - ax)
                val py = ay + f * (by - ay)
                samples++
                var left = false
                var right = false
                val seen = HashSet<Long>()
                for (piece in cells[key(cell(px), cell(py))].orEmpty()) {
                    if (piece.wayId == street.id) continue
                    if (distanceToPiece(px, py, piece) > MAX_DISTANCE_M) continue
                    val vx = piece.bx - piece.ax
                    val vy = piece.by - piece.ay
                    if (abs(ux * vx + uy * vy) / hypot(vx, vy) < MIN_COS) continue
                    val mx = (piece.ax + piece.bx) / 2.0 - px
                    val my = (piece.ay + piece.by) / 2.0 - py
                    val isLeft = ux * my - uy * mx > 0
                    if (isLeft && wantLeft) left = true
                    else if (!isLeft && wantRight) right = true
                    else continue
                    seen += piece.wayId
                }
                if (left) foundLeft++
                if (right) foundRight++
                if (name != null) {
                    for (id in seen) {
                        val byStreet = links.getOrPut(id) { mutableMapOf() }
                        byStreet[name] = (byStreet[name] ?: 0) + 1
                    }
                }
            }
        }
        if (samples == 0) return false
        val needed = SIDE_SHARE * samples
        return (!wantLeft || foundLeft >= needed) && (!wantRight || foundRight >= needed)
    }

    /** Tänav, mille kõnnitee see joon on; `null`, kui teda ei leitud. */
    fun streetOf(wayId: Long): String? =
        links[wayId]?.filterValues { it >= MIN_LINK_SAMPLES }?.maxByOrNull { it.value }?.key

    private fun distanceToPiece(px: Double, py: Double, p: Piece): Double {
        val dx = p.bx - p.ax
        val dy = p.by - p.ay
        val t = (((px - p.ax) * dx + (py - p.ay) * dy) / (dx * dx + dy * dy)).coerceIn(0.0, 1.0)
        return hypot(px - (p.ax + t * dx), py - (p.ay + t * dy))
    }

    private fun x(p: GeoPoint) = p.longitude * metersPerLon
    private fun y(p: GeoPoint) = p.latitude * METERS_PER_LAT
    private fun cell(meters: Double): Int = floor(meters / CELL_M).toInt()
    private fun key(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xffffffffL)

    private companion object {
        const val METERS_PER_LAT = 111_320.0
        const val CELL_M = 60.0
        const val SAMPLE_STEP_M = 10.0
        const val MAX_DISTANCE_M = 15.0
        const val MAX_ANGLE_DEG = 25.0
        val MIN_COS = cos(Math.toRadians(MAX_ANGLE_DEG))
        const val SIDE_SHARE = 0.8
        const val MIN_LINK_SAMPLES = 2
    }
}
