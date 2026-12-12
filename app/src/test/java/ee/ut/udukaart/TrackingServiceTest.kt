package ee.ut.udukaart
import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.common.internal.safeparcel.SafeParcelableSerializer
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionEvent
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

// Loeng 10 · esiplaani teenus: millal ta käivitub, mis tüüpi ta on, mida ta kirjutab
//
// Teenuse päris elu (taskus, ekraan kustunud) näeb ainult seadmes. Siin on see,
// mida saab tõestada ilma seadmeta: manifesti tüüp, vastuvõtja, kes kõnni alguses
// teenuse käivitab ja lõpus peatab, ja punktivoog, mis läheb kettale.

@RunWith(RobolectricTestRunner::class)
class TrackingServiceTest {

    /** ★★ Tüüp ja tema luba on manifestis: ilma nendeta keeldub süsteem käivitamast. */
    @Test
    fun `teenus on manifestis tüübiga location ja mõlema loaga`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val pm = context.packageManager
        val service = pm.getServiceInfo(ComponentName(context, TrackingService::class.java), 0)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION, service.foregroundServiceType)
        assertFalse("võõras rakendus teda käivitada ei tohi", service.exported)

        val requested = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()
        assertTrue(Manifest.permission.FOREGROUND_SERVICE in requested)
        assertTrue(Manifest.permission.FOREGROUND_SERVICE_LOCATION in requested)
    }

    /**
     * ★★★ KÕNNI ALGUS KÄIVITAB TEENUSE KA SULETUD RAKENDUSES. Vastuvõtja saab
     * ülemineku sellisena, nagu Play Services ta saadab; täpse ja taustaloaga
     * käivitab ta teenuse, kõnni lõpus peatab.
     */
    @Test
    fun `kõnni algus käivitab teenuse ja kõnni lõpp peatab`() {
        val app: Application = ApplicationProvider.getApplicationContext()
        shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        )
        val receiver = ActivityTransitionReceiver()

        receiver.onReceive(app, transitionIntent(ActivityTransition.ACTIVITY_TRANSITION_ENTER))
        assertEquals(
            TrackingService::class.java.name,
            shadowOf(app).nextStartedService?.component?.className,
        )

        receiver.onReceive(app, transitionIntent(ActivityTransition.ACTIVITY_TRANSITION_EXIT))
        assertEquals(
            TrackingService::class.java.name,
            shadowOf(app).nextStoppedService?.component?.className,
        )
    }

    /**
     * ★★ ILMA „LUBA KOGU AEG“-ITA TEENUST EI KÄIVITATA. Erand lubab
     * käivitamise, aga taustast käivitatud teenus ei saaks asukohta.
     */
    @Test
    fun `ilma taustaloata kõnni algus teenust ei käivita`() {
        val app: Application = ApplicationProvider.getApplicationContext()
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_BACKGROUND_LOCATION)

        ActivityTransitionReceiver()
            .onReceive(app, transitionIntent(ActivityTransition.ACTIVITY_TRANSITION_ENTER))
        assertNull(shadowOf(app).nextStartedService)
    }

    /**
     * ★ ESIMENE PUNKT EI LÄHE. Tal ei ole eelmist punkti ega kiirust, seega
     * on tõendeid ainult üks — üleminek. Ülejäänud lähevad kettale.
     */
    @Test
    fun `kõnni ajal läheb iga vastu võetud punkt kettale`() = runTest {
        val saved = mutableListOf<TrackPoint>()
        FakeLocationSource(sampleTrack).points()
            .take(sampleTrack.size)
            .recordWalk { saved += it }
            .toList()

        assertEquals(sampleTrack.drop(1).map { it.lat }, saved.map { it.latitude })
    }

    /** ★★ KOHE, MITTE PLOKINA: punkt on kettal enne, kui allikas järgmise annab. */
    @Test
    fun `punkt läheb kettale enne järgmist punkti`() = runTest {
        val all = FakeLocationSource(sampleTrack).points().take(3).toList()
        val saved = mutableListOf<TrackPoint>()
        val seenBeforeThird = mutableListOf<Int>()
        flow {
            emit(all[0])
            emit(all[1])
            seenBeforeThird += saved.size
            emit(all[2])
        }.recordWalk { saved += it }.toList()

        assertEquals(listOf(1), seenBeforeThird)
        assertEquals(2, saved.size)
    }

    /** Kõnni üleminek samal kujul, nagu Play Services ta vastuvõtjale saadab. */
    private fun transitionIntent(type: Int): Intent =
        Intent("ee.ut.udukaart.ACTIVITY_TRANSITION").also { intent ->
            SafeParcelableSerializer.serializeToIntentExtra(
                ActivityTransitionResult(
                    listOf(ActivityTransitionEvent(DetectedActivity.WALKING, type, 0L)),
                ),
                intent,
                "com.google.android.location.internal.EXTRA_ACTIVITY_TRANSITION_RESULT",
            )
        }
}
