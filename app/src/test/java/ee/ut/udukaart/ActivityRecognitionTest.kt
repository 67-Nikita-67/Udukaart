package ee.ut.udukaart
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionEvent
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Loeng 10 · Kahe režiimi otsus
//
// ★★ MIDA SEE TEST TÕESTAB JA MIDA MITTE. Ta tõestab, et OTSUS on õige:
// milline liikumisliik lülitab GPS-i sisse, milline mitte, ja mis juhtub
// väljumisel. Ta EI tõesta, et Play Services meid päriselt äratab — seda
// saab tõestada ainult jalutuskäik. Vahe on kirjas ka `ActivityRecognition.kt`
// päises ja README-s.

class ActivityRecognitionTest {

    // ── Režiimi valik ────────────────────────────────────────────────

    /** ★ JOOKS EI OLE AVASTUS: teda ei erista kiiruse järgi rattast ega tõukerattast. */
    @Test
    fun `ainult kõnd lülitab GPS-i sisse, jooks mitte`() {
        assertEquals(TrackingMode.EXPENSIVE, trackingMode(Movement.WALKING, MIN_CONFIDENCE))
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.RUNNING, MIN_CONFIDENCE))
    }

    /**
     * ★ SÕIDUK JA JALGRATAS EI OLE AVASTUS. Nad katavad rohkem maad kui
     * kõnd, seega GPS nende ajal maksaks kõige rohkem ja annaks kõige
     * vähem — autoga sõidetud meeter ei ole kõnnitud meeter.
     */
    @Test
    fun `sõiduk ja jalgratas hoiavad GPS-i väljas`() {
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.IN_VEHICLE, MIN_CONFIDENCE))
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.ON_BICYCLE, MIN_CONFIDENCE))
    }

    @Test
    fun `paigalseis ja teadmata hoiavad GPS-i väljas`() {
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.STILL, MIN_CONFIDENCE))
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.UNKNOWN, MIN_CONFIDENCE))
    }

    /**
     * ★★ NÕRK USALDUSNIVOO EI KÄIVITA GPS-i. „Võib-olla kõnnib, 40%“
     * käivitaks kalli režiimi iga taskus liigutuse peale — ja aku kaoks
     * päevaga.
     */
    @Test
    fun `nõrk usaldusnivoo EI käivita kallist režiimi`() {
        assertEquals(TrackingMode.CHEAP, trackingMode(Movement.WALKING, MIN_CONFIDENCE - 1))
    }

    @Test
    fun `täpselt läve peal olev usaldus juba kõlbab`() {
        assertEquals(TrackingMode.EXPENSIVE, trackingMode(Movement.WALKING, MIN_CONFIDENCE))
    }

    // ── Play Servicesi liigid meie omadeks ───────────────────────────

    /** `ON_FOOT` on „kõnnib või jookseb“ — ja jooks ei loe. */
    @Test
    fun `ON_FOOT ei ole kõnd`() {
        assertEquals(Movement.UNKNOWN, movementOf(DetectedActivity.ON_FOOT))
        assertEquals(Movement.WALKING, movementOf(DetectedActivity.WALKING))
    }

    @Test
    fun `tundmatu liik jääb TEADMATA-ks, mitte ei muutu kõnniks`() {
        assertEquals(Movement.UNKNOWN, movementOf(DetectedActivity.TILTING))
        assertEquals(Movement.UNKNOWN, movementOf(9999))
    }

    // ── Üleminekud ───────────────────────────────────────────────────

    @Test
    fun `kõnni algus lülitab kalli režiimi sisse`() {
        assertEquals(
            TrackingMode.EXPENSIVE,
            modeAfterTransition(
                DetectedActivity.WALKING,
                ActivityTransition.ACTIVITY_TRANSITION_ENTER,
            ),
        )
    }

    /**
     * ★★★ VÄLJUMINE LÜLITAB GPS-i VÄLJA, OLENEMATA LIIGIST. Ilma selle
     * reeglita jääks GPS tööle pärast kõnni lõppu — ja see on täpselt see
     * viga, mis sööb aku ära öö jooksul, ilma et keegi märkaks.
     */
    @Test
    fun `iga väljumine lülitab GPS-i välja`() {
        for (liik in WATCHED_ACTIVITIES) {
            assertEquals(
                "liik $liik ei tohi väljumisel GPS-i tööle jätta",
                TrackingMode.CHEAP,
                modeAfterTransition(liik, ActivityTransition.ACTIVITY_TRANSITION_EXIT),
            )
        }
    }

    // ── Päring ───────────────────────────────────────────────────────

    /**
     * ★ LOEND, MITTE PÄRING. `ActivityTransitionRequest` ei anna oma sisu
     * välja, seega kontrollime seda, mille me ise koostame — ja just see on
     * ka koht, kus viga tekiks.
     */
    @Test
    fun `iga jälgitav liik on päringus MÕLEMAS suunas`() {
        assertEquals(WATCHED_ACTIVITIES.size * 2, activityTransitions().size)
    }

    @Test
    fun `iga liik on täpselt korra sisenemises ja korra väljumises`() {
        val rows = activityTransitions()
        for (liik in WATCHED_ACTIVITIES) {
            val ours = rows.filter { it.activityType == liik }
            assertEquals(2, ours.size)
            assertEquals(
                setOf(
                    ActivityTransition.ACTIVITY_TRANSITION_ENTER,
                    ActivityTransition.ACTIVITY_TRANSITION_EXIT,
                ),
                ours.map { it.transitionType }.toSet(),
            )
        }
    }

    /**
     * ★ ÜKS LIIK, KAKS SUUNDA. Kõnni algus ja lõpp on kõik, mida otsus vajab;
     * iga lisaliik maksaks akut ja ei muudaks ühtki otsust.
     */
    @Test
    fun `päring jälgib ainult kõndi`() {
        assertEquals(listOf(DetectedActivity.WALKING), WATCHED_ACTIVITIES)
    }

    // ── Kõnni olek ───────────────────────────────────────────────────

    @Test
    fun `kõnni algus ja lõpp muudavad kõnni olekut`() {
        WalkingState.onTransition(transition(ActivityTransition.ACTIVITY_TRANSITION_ENTER))
        assertTrue(WalkingState.walking.value)

        WalkingState.onTransition(transition(ActivityTransition.ACTIVITY_TRANSITION_EXIT))
        assertFalse(WalkingState.walking.value)
    }

    // ── Taustast käivitamine ─────────────────────────────────────────

    /**
     * ★★★ ILMA „LUBA KOGU AEG“-ITA TEENUST EI KÄIVITATA. Kõnni algus on
     * taustast käivitamise erand, aga asukoht taustal vajab eraldi luba:
     * Android 14+ viskaks `SecurityException`-i.
     */
    @Test
    fun `kõnni algus käivitab teenuse ainult täpse ja taustaloaga`() {
        assertTrue(canRecordInBackground(preciseLocation = true, backgroundLocation = true))
        assertFalse(canRecordInBackground(preciseLocation = true, backgroundLocation = false))
        assertFalse(canRecordInBackground(preciseLocation = false, backgroundLocation = true))
    }

    private fun transition(type: Int) = ActivityTransitionResult(
        listOf(ActivityTransitionEvent(DetectedActivity.WALKING, type, 0L)),
    )
}
