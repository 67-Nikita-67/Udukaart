package ee.ut.udukaart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Loeng 10 · filtri ja kõnni tuvastamise testid
//
// Ükski test ei vaja GPS-i, andurit ega Androidi konteksti — kogu loogika on
// puhtad funktsioonid. Just seepärast saab teda testida ilma emulaatorita.

class TrackingTest {

    // ── Filter ───────────────────────────────────────────────────────

    @Test
    fun `halb täpsus visatakse ära`() {
        val p = point(59.4380, 24.7440, accuracy = 80f, t = 0)

        assertEquals(PointVerdict.TooInaccurate, judge(previous = null, next = p))
    }

    @Test
    fun `esimene korralik punkt võetakse vastu`() {
        val p = point(59.4380, 24.7440, accuracy = 8f, t = 0)

        assertEquals(PointVerdict.Accepted, judge(previous = null, next = p))
    }

    @Test
    fun `triiv paigal seistes ei anna uut punkti`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        // ~3 m nihe: alla MIN_MOVE_M lävendi
        val b = point(59.43803, 24.7440, accuracy = 8f, t = 5_000)

        assertEquals(PointVerdict.TooClose, judge(a, b))
    }

    @Test
    fun `kõndi kiirusel liikumine võetakse vastu`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        // ~22 m viie sekundiga = 4,4 m/s. Üleval MAX_WALK_SPEED_MS, aga
        // alla nelja korra suurema hüppe-lävendi -> punkt on kõlblik
        val b = point(59.4382, 24.7440, accuracy = 8f, t = 5_000)

        assertEquals(PointVerdict.Accepted, judge(a, b))
    }

    @Test
    fun `ebareaalne hüpe visatakse ära`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        // ~1,1 km ühe sekundiga = 1100 m/s
        val b = point(59.4480, 24.7440, accuracy = 8f, t = 1_000)

        assertEquals(PointVerdict.TooFast, judge(a, b))
    }

    // ── Kahe signaali reegel ─────────────────────────────────────────

    @Test
    fun `kaks signaali kolmest tähendab kõndi`() {
        // Activity ütleb WALKING kõrge nivooga JA sammud kasvavad
        assertTrue(isWalking(Movement.WALKING, confidence = 90, stepDelta = 40, speedMs = null))
    }

    @Test
    fun `üks signaal ei piisa`() {
        // AINULT kiirus sobib; sammud puuduvad ja liikumisliiki ei tea
        assertTrue(!isWalking(Movement.UNKNOWN, confidence = 0, stepDelta = 0, speedMs = 1.4))
    }

    @Test
    fun `ummikus buss ei ole kõnd`() {
        // Kiirus on kõndija oma JA rappumine annab samme — kaks signaali
        // kolmest ütleks „kõnd“. Aga IN_VEHICLE VÄLISTAB, ja see on õige.
        assertTrue(
            !isWalking(Movement.IN_VEHICLE, confidence = 85, stepDelta = 30, speedMs = 1.4)
        )
    }

    @Test
    fun `madal usaldusnivoo ei ole tõend`() {
        // Activity ütleb WALKING, aga nivoo on 40: see on arvamus, mitte teadmine.
        // Sammud puuduvad ja kiirust ei ole -> otsust ei tehta.
        assertTrue(!isWalking(Movement.WALKING, confidence = 40, stepDelta = 0, speedMs = null))
    }

    @Test
    fun `jalgratas välistatakse samuti`() {
        assertTrue(
            !isWalking(Movement.ON_BICYCLE, confidence = 80, stepDelta = 20, speedMs = 2.5)
        )
    }

    /**
     * ★ JOOKS EI OLE KÕND. Sammud ja kiirus ütleksid siin „jah“ — kaks
     * signaali kolmest —, aga kindel jooks välistab nagu sõiduk.
     */
    @Test
    fun `jooks ei ole kõnd`() {
        assertFalse(isWalking(Movement.RUNNING, confidence = 90, stepDelta = 40, speedMs = 2.5))
    }

    // ── Punkt kettale ────────────────────────────────────────────────

    @Test
    fun `kui inimene ei kõnni, ei lähe ükski punkt kettale`() {
        val p = point(59.4380, 24.7440, accuracy = 8f, t = 0, speed = 1.4f)

        assertFalse(acceptPoint(previous = null, next = p, walkingNow = false))
    }

    @Test
    fun `kõndides läheb täpne punkt kõndija kiirusega kettale`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        // ~14 m kümne sekundiga = 1,4 m/s
        val b = point(59.43813, 24.7440, accuracy = 8f, t = 10_000)

        assertTrue(acceptPoint(previous = a, next = b, walkingNow = true))
    }

    @Test
    fun `jooksu kiirusega punkt ei ole kõnd, ka kui üleminek ütles kõnd`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        // ~45 m kümne sekundiga = 4,5 m/s
        val b = point(59.4384, 24.7440, accuracy = 8f, t = 10_000)

        assertFalse(acceptPoint(previous = a, next = b, walkingNow = true))
    }

    @Test
    fun `esimene punkt vajab seadme kiirust - ainult üleminek on üks tõend`() {
        val withoutSpeed = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        val withSpeed = withoutSpeed.copy(speedMs = 1.4f)

        assertFalse(acceptPoint(previous = null, next = withoutSpeed, walkingNow = true))
        assertTrue(acceptPoint(previous = null, next = withSpeed, walkingNow = true))
    }

    // ── Sammulugeja ──────────────────────────────────────────────────

    @Test
    fun `sammude vahe arvutatakse algväärtusest`() {
        assertEquals(120, stepDelta(startValue = 5_000, current = 5_120))
    }

    @Test
    fun `seadme taaskäivitus ei anna negatiivset vahet`() {
        // Loendur nullis: uus väärtus on VÄIKSEM kui algväärtus
        assertEquals(0, stepDelta(startValue = 5_000, current = 12))
    }

    @Test
    fun `ilma algväärtuseta on vahe null`() {
        assertEquals(0, stepDelta(startValue = null, current = 5_120))
    }

    // ── Geomeetria ───────────────────────────────────────────────────

    @Test
    fun `kaugus arvutatakse meetrites`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 0)
        val b = point(59.4390, 24.7440, accuracy = 8f, t = 1_000)

        // 0,001 kraadi laiuskraadi on umbes 111 m
        assertEquals(111.0, distanceMeters(a, b), 2.0)
    }

    @Test
    fun `kiirus on null, kui aeg ei liikunud`() {
        val a = point(59.4380, 24.7440, accuracy = 8f, t = 1_000)
        val b = point(59.4390, 24.7440, accuracy = 8f, t = 1_000)

        assertEquals(null, speedBetween(a, b))
    }

    // ── Kasutaja lävend (F9.2) ───────────────────────────────────────

    @Test
    fun `rangem lävend viskab ära punkti, mille maja vastu võtaks`() {
        // 20 m mahub majaväärtuse 30 m sisse, seega VAIKIMISI ta kõlbab
        val p = point(59.4380, 24.7440, accuracy = 20f, t = 0)

        assertEquals(PointVerdict.Accepted, judge(previous = null, next = p))

        // ★ SIIN ON KOGU TESTI MÕTE. Kui `judge` loeb jälle konstanti,
        //   jääb vastus `Accepted` ja test kukub — täpselt nii, nagu peab.
        assertEquals(
            PointVerdict.TooInaccurate,
            judge(previous = null, next = p, maxAccuracyM = 10f),
        )
    }

    @Test
    fun `leebem lävend võtab vastu punkti, mille maja ära viskaks`() {
        val p = point(59.4380, 24.7440, accuracy = 50f, t = 0)

        assertEquals(PointVerdict.TooInaccurate, judge(previous = null, next = p))

        assertEquals(
            PointVerdict.Accepted,
            judge(previous = null, next = p, maxAccuracyM = 60f),
        )
    }

    private fun point(lat: Double, lon: Double, accuracy: Float, t: Long, speed: Float? = null) =
        TrackPoint(lat, lon, accuracy, t, speed)
}
