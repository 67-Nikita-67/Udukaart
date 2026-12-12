package ee.ut.udukaart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Loeng 9 · Linnakataloog
//
// ★ KATALOOG ON ANDMED, MITTE KOOD — ja just seepärast vajab ta teste.
// Kahe linna sama piir või auk osade vahel ei anna kompileerimisviga; ta
// annab vale või tühja tänavavõrgu, ja see paistab kasutajale võrguveana.

class CityCatalogTest {

    @Test
    fun `kataloogis on linnu ja igal on nimi`() {
        assertTrue(CITY_CATALOG.isNotEmpty())
        assertTrue(CITY_CATALOG.all { it.name.isNotBlank() })
    }

    @Test
    fun `nimed on unikaalsed`() {
        assertEquals(CITY_CATALOG.size, CITY_CATALOG.map { it.name }.toSet().size)
    }

    @Test
    fun `kataloog algab Tallinna, Narva ja Tartuga ning igal linnal on oma piir`() {
        assertEquals(listOf("Tallinn", "Narva", "Tartu"), CITY_CATALOG.take(3).map { it.name })
        val ids = CITY_CATALOG.map { it.boundaryRelationId }
        assertEquals("kaks linna ühe piiriga", ids.size, ids.toSet().size)
    }

    @Test
    fun `pindala kasvab kasti kasvades`() {
        val small = BoundingBox(58.30, 58.32, 26.70, 26.72)
        val large = BoundingBox(58.30, 58.40, 26.70, 26.90)
        assertTrue(boundsAreaKm2(small) < boundsAreaKm2(large))
    }

    /**
     * ★ OSADE ARV ON MÕÕDETUD, MITTE VALITUD. n = ⌈√(pindala / 25 km²)⌉.
     * Kastid on linnade piiride kastid: Tallinn ulatub Aegnani, 568 km² →
     * 5 × 5; Tartu koos Tähtvere küladega 282 km² → 4 × 4; Narva 186 km² →
     * 3 × 3; Elva 18 km² → 1.
     */
    @Test
    fun `suurlinn jaguneb osadeks, väike linn on üks osa`() {
        assertEquals(5, tileGrid(TALLINN))
        assertEquals(4, tileGrid(TARTU))
        assertEquals(3, tileGrid(NARVA))
        assertEquals(1, tilesOf(ELVA).size)
    }

    @Test
    fun `ükski osa ei ole suurem, kui üks päring kannab`() {
        for (box in listOf(TALLINN, TARTU, NARVA, ELVA)) {
            for (tile in tilesOf(box)) {
                val area = boundsAreaKm2(tile)
                assertTrue("$box: $area km²", area <= TILE_AREA_KM2)
            }
        }
    }

    /**
     * ★★ AUK OSADE VAHEL ON VAIKNE VIGA: sealt ei tule ühtki teed, ja see
     * näeb välja nagu tühi linnaosa. Osade pindalade summa peab olema kasti
     * pindala ja iga naaberpaar peab jagama sama serva.
     */
    @Test
    fun `osad katavad kasti ilma aukude ja kattumisteta`() {
        val tiles = tilesOf(TALLINN)

        assertEquals(25, tiles.size)
        assertEquals(boundsAreaKm2(TALLINN), tiles.sumOf { boundsAreaKm2(it) }, 0.01)
        assertEquals(TALLINN.minLat, tiles.minOf { it.minLat }, 0.0)
        assertEquals(TALLINN.maxLat, tiles.maxOf { it.maxLat }, 0.0)
        assertEquals(TALLINN.minLon, tiles.minOf { it.minLon }, 0.0)
        assertEquals(TALLINN.maxLon, tiles.maxOf { it.maxLon }, 0.0)
        // Rea järgmine osa algab täpselt sealt, kus eelmine lõppes
        assertEquals(tiles[0].maxLon, tiles[1].minLon, 0.0)
        assertEquals(tiles[0].maxLat, tiles[5].minLat, 0.0)
    }

    // ── Otsing ───────────────────────────────────────────────────────

    @Test
    fun `linna leiab nime järgi`() {
        assertNotNull(catalogCity("Tartu"))
        assertEquals("Tartu", catalogCity("Tartu")?.name)
    }

    @Test
    fun `otsing ei sõltu tähesuurusest`() {
        assertNotNull(catalogCity("tartu"))
        assertNotNull(catalogCity("TARTU"))
    }

    @Test
    fun `tundmatu linn annab null-i, mitte erindi`() {
        assertNull(catalogCity("Reykjavík"))
        assertNull(catalogCity(""))
    }

    private companion object {
        // Linnade piiride kastid neljanda kohani (OpenStreetMap, 14.10.2026)
        val TALLINN = BoundingBox(59.3518, 59.5916, 24.5502, 24.9263)
        val TARTU = BoundingBox(58.3320, 58.4592, 26.4570, 26.7980)
        val NARVA = BoundingBox(59.2952, 59.4439, 28.0113, 28.2090)
        val ELVA = BoundingBox(58.2081, 58.2441, 26.3849, 26.4596)
    }
}
