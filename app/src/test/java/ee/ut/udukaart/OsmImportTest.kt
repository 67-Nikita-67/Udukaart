package ee.ut.udukaart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Loeng 9 · Overpassi vastusest võrguks — SALVESTATUD VASTUSE TÜKIGA
//
// ★ TESTID EI KÜSI MIDAGI VÕRGUST. `resources/overpass/` hoiab kolme päris
// vastuse tükki (Overpass, 30.09.2026): Sakala tänava ümbrus Tallinna
// kesklinnas, üks tee igast liigist, mille üle import otsustab, ja kolme
// asumi piirid. Päris andmed, sest just nemad on need, mille peale reegel
// kirjutati — tänav, mille kõnniteed on eraldi joontena, ristmik, ülekäik.
//
// Oodatud arvud (lõikude arv, pikkus, 12 punkti 12-st) on arvutatud samast
// tükist teise, sõltumatu teostusega, mitte selle koodi väljundist.

class OsmImportTest {

    private val sakala = fixture("tallinn_sakala_ways.json")
    private val kinds = fixture("tallinn_kinds_ways.json")
    private val asumid = fixture("tallinn_asumid_areas.json")

    private val area =
        cityAreaOf(asumid, BoundingBox(59.42, 59.45, 24.73, 24.77), boundaryRelationId = null)!!

    private fun List<ImportedWay>.way(osmId: Long): ImportedWay = single { it.osmId == osmId }

    // ── Lõigud ───────────────────────────────────────────────────────

    @Test
    fun `iga sõlmepaar annab ühe lõigu ja lõigud on sõlmede kaudu naabrid`() {
        val element = sakala.single { it.id == SAKALA }
        val segments = importNetwork(sakala, area).way(SAKALA).segments

        assertEquals(listOf(0, 1, 2), segments.map { it.seq })
        assertEquals(element.nodes.dropLast(1), segments.map { it.startNode })
        assertEquals(element.nodes.drop(1), segments.map { it.endNode })
        assertEquals(segments[0].endNode, segments[1].startNode)
        assertEquals(119.34, segments.sumOf { it.lengthMeters }, 0.01)
    }

    @Test
    fun `lõik on võrgus ainult siis, kui tema keskpunkt on linnas`() {
        // Linna piir on väike ruut ümber Sakala KOLMANDA lõigu keskpunkti
        val g = sakala.single { it.id == SAKALA }.geometry
        val midLat = (g[2].latitude + g[3].latitude) / 2
        val midLon = (g[2].longitude + g[3].longitude) / 2
        val boundary = relation(1, emptyMap(), square(midLat, midLon, 0.0001))
        val city = cityAreaOf(listOf(boundary), area.bounds, boundaryRelationId = 1)!!

        val segments = importNetwork(sakala, city).way(SAKALA).segments

        // Järjekorranumber jääb teel samaks, ka kui eelmised lõigud jäid välja
        assertEquals(listOf(2), segments.map { it.seq })
    }

    @Test
    fun `linnaosa tuleb iga lõigu keskpunktist`() {
        val ways = importNetwork(sakala, area)

        assertEquals(
            listOf("Südalinn", "Südalinn", "Südalinn"),
            ways.way(SAKALA).segments.map { it.district },
        )
        // Sakala teine tükk ületab asumi piiri: üks tee, kaks linnaosa
        assertEquals(
            listOf("Südalinn", "Tatari"),
            ways.way(SAKALA_UPPER).segments.map { it.district },
        )
    }

    // ── Linna piir, mitte kast ───────────────────────────────────────

    @Test
    fun `linna kast on piiri ümbris, mitte antud kast`() {
        val elsewhere = BoundingBox(58.0, 58.01, 25.0, 25.01)
        val city = cityAreaOf(listOf(TRIANGLE), elsewhere, boundaryRelationId = 9)!!

        assertEquals(BoundingBox(59.0, 59.1, 24.0, 24.1), city.bounds)
    }

    /**
     * ★★ PIIR, MITTE KAST. Kolmnurga kastis on ka teine, tühi pool. Lõik,
     * mille keskpunkt on piiri ääres sees, tuleb võrku; lõik kasti nurgas
     * piirist väljas ei tule.
     */
    @Test
    fun `piiri ääres sees olev lõik on võrgus, kasti nurgas olev ei ole`() {
        val city = cityAreaOf(listOf(TRIANGLE), fallback = null, boundaryRelationId = 9)!!
        val inside = footway(1, GeoPoint(59.049, 24.048), GeoPoint(59.049, 24.050))
        val outside = footway(2, GeoPoint(59.051, 24.050), GeoPoint(59.051, 24.052))

        assertTrue("kasti sees", 59.051 in city.bounds.minLat..city.bounds.maxLat)
        assertEquals(listOf(1L), importNetwork(listOf(inside, outside), city).map { it.osmId })
    }

    /**
     * ★ OSA, MIDA PIIR EI PUUDUTA, JÄETAKSE KÜSIMATA. Kaks väikest saart
     * kasti vastasnurkades: kast on 2 × 2 osa, piir puudutab neist kahte.
     */
    @Test
    fun `allalaadimise osad on need, mida piir puudutab`() {
        val islands = OverpassElement(
            id = 5,
            type = "relation",
            members = listOf(
                OverpassMember("way", "outer", square(59.01, 24.01, 0.005)),
                OverpassMember("way", "outer", square(59.09, 24.17, 0.005)),
            ),
        )
        val city = cityAreaOf(listOf(islands), fallback = null, boundaryRelationId = 5)!!
        val all = tilesOf(city.bounds)

        assertEquals(4, all.size)
        assertEquals(listOf(all[0], all[3]), city.tiles())
    }

    @Test
    fun `ilma piiri ja kastita ei ole linna`() {
        assertNull(cityAreaOf(emptyList(), fallback = null, boundaryRelationId = 9))
        // Piiri vastuses ei ole, kast on: linn on kast
        val box = BoundingBox(59.0, 59.1, 24.0, 24.1)
        assertEquals(box, cityAreaOf(emptyList(), box, boundaryRelationId = 9)!!.bounds)
    }

    // ── Mis on võrgus ────────────────────────────────────────────────

    @Test
    fun `trepp, rada ja jalakäijale lubatud jalgrattatee on võrgus`() {
        val ids = importNetwork(kinds, CityArea(WIDE, boundary = null)).map { it.osmId }

        assertTrue(STEPS in ids)
        assertTrue(PATH in ids)
        assertTrue(CYCLEWAY_FOOT in ids)
        assertFalse("jalakäijat ei mainita", CYCLEWAY in ids)
    }

    @Test
    fun `suurem tänav tuleb võrku ainult kõrvaloleva kõnniteega`() {
        assertTrue(SAKALA_UPPER in importNetwork(sakala, area).map { it.osmId })
        val wide = importNetwork(kinds, CityArea(WIDE, boundary = null))
        assertTrue(SERVICE_BOTH in wide.map { it.osmId })

        assertFalse(isInNetwork(mapOf("highway" to "tertiary")))
        assertFalse(isInNetwork(mapOf("highway" to "tertiary", "sidewalk" to "separate")))
        assertTrue(
            isInNetwork(
                mapOf("highway" to "tertiary", "sidewalk" to "both", "sidewalk:left" to "no")
            )
        )
    }

    @Test
    fun `läbipääsmatu tee ja jalakäijate väljak jäävad välja`() {
        val ids = importNetwork(kinds, CityArea(WIDE, boundary = null)).map { it.osmId }

        assertFalse("access=private", PRIVATE in ids)
        assertFalse("foot=no", FOOT_NO in ids)
        assertFalse("pedestrian + area=yes", SQUARE in ids)
        assertTrue("access=private, aga foot=yes", PRIVATE_FOOT_YES in ids)
    }

    // ── Kesktelg ja kõnniteed ────────────────────────────────────────

    @Test
    fun `eraldi kõnniteedega tänava kesktelg ei lähe nimetajasse`() {
        val ways = importNetwork(sakala, area)

        // Mõlemal poolel on kõnnitee 12 punktis 12-st
        assertFalse(ways.way(SAKALA).counted)
        // Ühepoolne: kõnnitee leitakse 5 punktis 5-st
        assertFalse(ways.way(ONE_SIDE_FOUND).counted)
        // Ühepoolne, aga kõnnitee on ainult 2 punktis 8-st — telg jääb arvesse
        assertTrue(ways.way(ONE_SIDE_MISSING).counted)
        // Tavaline tänav jääb arvesse
        assertTrue(ways.way(KROONI).counted)
    }

    @Test
    fun `kui kõnniteed ei ole kaardistatud, jääb kesktelg arvesse`() {
        val withoutLines = sakala.filterNot { isWalkableLine(it.tags) }

        assertTrue(importNetwork(withoutLines, area).way(SAKALA).counted)
    }

    @Test
    fun `kõnnitee saab selle tänava nime, mille kõrval ta kulgeb`() {
        val ways = importNetwork(sakala, area)

        assertEquals("Sakala", ways.way(SIDEWALK_WEST).streetName)
        assertEquals("Sakala", ways.way(SIDEWALK_EAST).streetName)
        // Üks punkt ei ole kõnnitee: see joon oli tänava kõrval ainult korra
        assertNull(ways.way(TOUCHES_ONCE).streetName)
        // Ülekäigurada on võrgus, aga tänava kõnnitee ta ei ole
        assertNull(ways.way(CROSSING).streetName)
    }

    // ── Linnaosad ────────────────────────────────────────────────────

    @Test
    fun `linnaosa on esimene leitud - kvartal, siis tase 10, siis tase 9`() {
        val city = cityAreaOf(
            listOf(
                relation(
                    1,
                    mapOf("boundary" to "place", "place" to "quarter", "name" to "Kvartal"),
                    square(59.0, 24.0, 0.01),
                ),
                relation(
                    2,
                    mapOf("boundary" to "administrative", "admin_level" to "10", "name" to "Asum"),
                    square(59.0, 24.0, 0.02),
                ),
                relation(
                    3,
                    mapOf("boundary" to "administrative", "admin_level" to "9", "name" to "Küla"),
                    square(59.0, 24.0, 0.03),
                ),
                // Haldusüksus kvartali sildiga EI ole kvartal
                relation(
                    4,
                    mapOf("boundary" to "administrative", "place" to "quarter", "name" to "Vale"),
                    square(59.0, 24.0, 0.005),
                ),
            ),
            BoundingBox(58.9, 59.1, 23.9, 24.1),
            boundaryRelationId = null,
        )!!

        assertEquals("Kvartal", city.districtAt(59.0, 24.0))
        assertEquals("Asum", city.districtAt(59.015, 24.0))
        assertEquals("Küla", city.districtAt(59.025, 24.0))
        assertNull(city.districtAt(59.05, 24.0))
    }

    /**
     * ★ AUK ON AUK ILMA RÕNGAID KOKKU PANEMATA. Välimine ja sisemine joon on
     * lihtsalt kaks liiget; paarsusreegel loeb ristumisi mõlemaga.
     */
    @Test
    fun `piiri sisemine rõngas jääb piirkonnast välja`() {
        val region = Region("Rõngas", listOf(square(59.0, 24.0, 0.02), square(59.0, 24.0, 0.01)))

        assertFalse(region.contains(59.0, 24.0))
        assertTrue(region.contains(59.015, 24.0))
        assertFalse(region.contains(59.03, 24.0))
    }

    @Test
    fun `päris asumi piir leiab oma tänava`() {
        val sakalaPoint = sakala.single { it.id == SAKALA }.geometry.first()
        val suedalinn = asumid.single { it.tags["name"] == "Südalinn" }.toRegion()
        val tatari = asumid.single { it.tags["name"] == "Tatari" }.toRegion()

        assertTrue(suedalinn.contains(sakalaPoint.latitude, sakalaPoint.longitude))
        assertFalse(tatari.contains(sakalaPoint.latitude, sakalaPoint.longitude))
    }

    private companion object {
        const val SAKALA = 132932529L            // residential, kõnniteed mõlemal pool eraldi
        const val SAKALA_UPPER = 132932528L      // unclassified, kõnnitee kõrval
        const val KROONI = 49923009L
        const val ONE_SIDE_FOUND = 1413124428L
        const val ONE_SIDE_MISSING = 1413124429L
        const val SIDEWALK_WEST = 653799429L
        const val SIDEWALK_EAST = 760395275L
        const val TOUCHES_ONCE = 653799431L
        const val CROSSING = 653799430L

        const val STEPS = 8101214L
        const val PATH = 1426054450L
        const val CYCLEWAY_FOOT = 1155390144L
        const val CYCLEWAY = 1210826942L
        const val SERVICE_BOTH = 48716098L
        const val PRIVATE = 1271712384L
        const val PRIVATE_FOOT_YES = 229704480L
        const val FOOT_NO = 49923007L
        const val SQUARE = 1274440933L

        /** Kogu Tallinna kast: liikide tükk on laiali üle linna. */
        val WIDE = BoundingBox(59.35, 59.50, 24.55, 24.93)

        fun fixture(name: String): List<OverpassElement> {
            val url = OsmImportTest::class.java.classLoader!!.getResource("overpass/$name")!!
            val text = url.readText()
            return udukaartJson.decodeFromString(OverpassResponse.serializer(), text).elements
        }

        /** Ruut keskpunkti ümber: suletud joon viie punktiga. */
        fun square(lat: Double, lon: Double, half: Double): List<GeoPoint> = listOf(
            GeoPoint(lat - half, lon - half),
            GeoPoint(lat - half, lon + half),
            GeoPoint(lat + half, lon + half),
            GeoPoint(lat + half, lon - half),
            GeoPoint(lat - half, lon - half),
        )

        /** Täisnurkne kolmnurk: tema kastis on teine, tühi pool. */
        val TRIANGLE = relation(
            9,
            emptyMap(),
            listOf(
                GeoPoint(59.0, 24.0), GeoPoint(59.0, 24.1),
                GeoPoint(59.1, 24.0), GeoPoint(59.0, 24.0),
            ),
        )

        /** Kahe sõlmega kõnnitee: üks lõik. */
        fun footway(id: Long, a: GeoPoint, b: GeoPoint) = OverpassElement(
            id = id,
            type = "way",
            tags = mapOf("highway" to "footway"),
            nodes = listOf(id * 10, id * 10 + 1),
            geometry = listOf(a, b),
        )

        fun relation(id: Long, tags: Map<String, String>, outer: List<GeoPoint>) = OverpassElement(
            id = id,
            type = "relation",
            tags = tags,
            members = listOf(OverpassMember(type = "way", role = "outer", geometry = outer)),
        )
    }
}
