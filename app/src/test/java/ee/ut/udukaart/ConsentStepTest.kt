package ee.ut.udukaart
import org.junit.Assert.assertEquals
import org.junit.Test

// Loeng 10 · ühekordse nõusoleku järjekord
//
// Järjekord on puhas funktsioon, mitte ekraani loogika: sisse tulevad
// süsteemi vastused ja selgituse märge, välja tuleb järgmine samm. Nii saab
// iga haru tõestada ilma emulaatori ja ilma ühegi dialoogita.

class ConsentStepTest {

    @Test
    fun `esimesel käivitusel tuleb selgitus enne ühtki dialoogi`() {
        assertEquals(
            ConsentStep.DISCLOSURE,
            nextConsentStep(false, LocationPermission.NOT_ASKED, false, false),
        )
    }

    @Test
    fun `pärast selgitust küsitakse täpset asukohta, ka pärast ühte keeldumist`() {
        assertEquals(
            ConsentStep.PRECISE_LOCATION,
            nextConsentStep(true, LocationPermission.NOT_ASKED, false, false),
        )
        assertEquals(
            ConsentStep.PRECISE_LOCATION,
            nextConsentStep(true, LocationPermission.DENIED_ONCE, false, false),
        )
    }

    /**
     * ★ LIGIKAUDNE EI OLE KEELDUMINE, AGA EI PIISA. Ka siis, kui taustaluba on
     * olemas: ligikaudne „kogu aeg“ ei näita tänavat, seega järgmine samm on
     * ikka täpse palumine.
     */
    @Test
    fun `ligikaudse järel palutakse täpset, isegi kui taustaluba on antud`() {
        assertEquals(
            ConsentStep.UPGRADE_TO_PRECISE,
            nextConsentStep(true, LocationPermission.COARSE, true, true),
        )
    }

    @Test
    fun `püsiva keeldumise järel on ainus tee seaded`() {
        assertEquals(
            ConsentStep.OPEN_SETTINGS,
            nextConsentStep(true, LocationPermission.DENIED_PERMANENTLY, false, false),
        )
    }

    /**
     * ★ LIGIKAUDNE JÄÄB, TÄPSE DIALOOG ON OTSAS. „Luba täpne asukoht“ ei viiks
     * kuhugi, seega järgmine samm on seaded nagu täieliku keeldumise järel.
     */
    @Test
    fun `ligikaudse kõrval viib püsiv keeldumine täpsest seadetesse`() {
        assertEquals(
            ConsentStep.OPEN_SETTINGS,
            nextConsentStep(
                true, LocationPermission.COARSE, true, true,
                preciseDeniedPermanently = true,
            ),
        )
    }

    @Test
    fun `täpse järel tuleb kehaline tegevus, siis kogu aeg`() {
        assertEquals(
            ConsentStep.ACTIVITY_RECOGNITION,
            nextConsentStep(true, LocationPermission.FINE, false, false),
        )
        assertEquals(
            ConsentStep.BACKGROUND_LOCATION,
            nextConsentStep(true, LocationPermission.FINE, true, false),
        )
    }

    /** ★★ TAUSTALUBA ON VIIMANE: ilma kehalise tegevuseta teda ei küsita. */
    @Test
    fun `taustaluba ei tule enne kehalist tegevust`() {
        assertEquals(
            ConsentStep.ACTIVITY_RECOGNITION,
            nextConsentStep(true, LocationPermission.FINE, false, true),
        )
    }

    @Test
    fun `kõik kolm luba on olemas - avastamine käib`() {
        assertEquals(
            ConsentStep.DONE,
            nextConsentStep(true, LocationPermission.FINE, true, true),
        )
    }
}
