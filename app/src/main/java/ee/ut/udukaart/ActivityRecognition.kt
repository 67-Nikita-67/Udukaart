package ee.ut.udukaart

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionEvent
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Loeng 10 · Rakendus tuvastab kõnni ISE
//
// ★★★ SEE ON KOGU MÄNGU EELDUS. Kui avastamiseks peaks iga kord nuppu
// vajutama, jääks enamik kõnde salvestamata — ja mäng, mille reeglid
// sõltuvad sellest, kas kasutaja mäletas nuppu vajutada, ei ole aus.
// Projektikirjeldus ütleb seda otsesõnu: „Rakendus ei küsi kasutajalt,
// millal ta kõnnib — ta tuvastab selle ise.“
//
// ★★ ÜLEMINEKU-API, MITTE KÜSITLEMINE. `ActivityTransition` äratab meid
// kaks korda kõnni kohta: kui ta algab ja kui ta lõpeb. Pidev küsitlemine
// („mis sa praegu teed?“) maksaks akut kogu päeva; ülemineku-API maksab
// midagi ainult siis, kui midagi PÄRISELT muutub.
//
// ★★ KAHEASTMELINE REŽIIM ON AKU JAOKS KOHUSTUSLIK. ODAV režiim kuulab
// ainult liikumistuvastust — GPS on väljas ja aku ei kulu. KALLIS režiim
// lülitub sisse alles siis, kui kõnd on tuvastatud, ja lülitub välja kohe,
// kui ta lõpeb. Pidev GPS on selle rakenduse suurim akutarbija ja mõõdetult
// suurusjärgu võrra kallim kui liikumistuvastus.
//
// ★ MIDA SIIN KATSETADA EI SAA. Ülemineku-API annab päris sündmusi ainult
// PÄRIS liikumisest — emulaatoris saab neid ainult käsitsi süstida
// (`adb shell am broadcast`). Otsus ise (`isWalking`, `trackingMode`) on
// puhas ja testitud; ANDURI JA API ühendus on see osa, mille õigsust
// tõestab ainult jalutuskäik. See on kirjas ka README-s.

// ── Puhas osa ────────────────────────────────────────────────────────

/** Kaks režiimi, kaks hinda. */
enum class TrackingMode {
    /** Ainult liikumistuvastus. GPS on väljas. */
    CHEAP,

    /** GPS töötab. Kestab ainult kõnni ajal. */
    EXPENSIVE,
}

/**
 * Kumb režiim praegu käib.
 *
 * ★ AINULT KÕND LÜLITAB GPS-i SISSE. Jooks, jalgratas ja sõiduk liiguvad
 * kiiremini ja katavad rohkem, aga nende rada EI OLE avastus — ja GPS nende
 * ajal oleks puhas akukulu. Jooksu ei erista kiiruse järgi rattast ega
 * tõukerattast.
 */
fun trackingMode(movement: Movement, confidence: Int): TrackingMode =
    if (movement == Movement.WALKING && confidence >= MIN_CONFIDENCE) {
        TrackingMode.EXPENSIVE
    } else {
        TrackingMode.CHEAP
    }

/**
 * Play Servicesi liikumisliik meie omaks. Tundmatu jääb tundmatuks.
 *
 * ★ `ON_FOOT` EI OLE KÕND: ta tähendab „kõnnib või jookseb“ ja jääb
 * seega teadmata liigiks.
 */
fun movementOf(detectedActivityType: Int): Movement = when (detectedActivityType) {
    DetectedActivity.WALKING -> Movement.WALKING
    DetectedActivity.RUNNING -> Movement.RUNNING
    DetectedActivity.ON_BICYCLE -> Movement.ON_BICYCLE
    DetectedActivity.IN_VEHICLE -> Movement.IN_VEHICLE
    DetectedActivity.STILL -> Movement.STILL
    else -> Movement.UNKNOWN
}

/**
 * Üleminek: kas ta ALGAS või LÕPPES.
 *
 * ★ SISENEMINE JA VÄLJUMINE ON KAKS ERI SÜNDMUST ja mõlemat on vaja.
 * Ainult sisenemine tähendaks, et GPS jääb tööle igaveseks; ainult
 * väljumine tähendaks, et ta ei käivitu kunagi.
 */
fun modeAfterTransition(activityType: Int, transitionType: Int): TrackingMode = when {
    transitionType == ActivityTransition.ACTIVITY_TRANSITION_EXIT -> TrackingMode.CHEAP
    else -> trackingMode(movementOf(activityType), confidence = MIN_CONFIDENCE)
}

/**
 * Millised üleminekud meid huvitavad. Iga lisatud liik maksab akut.
 *
 * ★ AINULT KÕND. Kõnni algus ja lõpp on ainus, mida otsus vajab: kui
 * inimene istub autosse, lõpeb kõnd — eraldi sõiduki üleminekut ei ole
 * vaja.
 */
val WATCHED_ACTIVITIES: List<Int> = listOf(DetectedActivity.WALKING)

// ── Androidi pool ────────────────────────────────────────────────────

private const val ACTION_TRANSITION = "ee.ut.udukaart.ACTIVITY_TRANSITION"
private const val REQUEST_CODE = 4210

/**
 * Üleminekute päring: iga liik, mõlemas suunas.
 *
 * ★ PENDING INTENT, MITTE TAGASIKUTSE. Süsteem äratab meid ka siis, kui
 * meie protsessi ei ole olemas — tagasikutse mälus oleks selleks hetkeks
 * ammu kadunud.
 */
fun activityTransitions(): List<ActivityTransition> =
    WATCHED_ACTIVITIES.flatMap { activity ->
        listOf(
            ActivityTransition.Builder()
                .setActivityType(activity)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build(),
            ActivityTransition.Builder()
                .setActivityType(activity)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT)
                .build(),
        )
    }

fun activityTransitionRequest(): ActivityTransitionRequest =
    ActivityTransitionRequest(activityTransitions())

private fun transitionIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context,
    REQUEST_CODE,
    Intent(ACTION_TRANSITION).setPackage(context.packageName),
    // ★ Alates Android 12-st on ÜKS kahest lipust KOHUSTUSLIK
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
)

/**
 * Kuulamise sisselülitamine.
 *
 * ★ NÕUAB `ACTIVITY_RECOGNITION` LUBA. Ilma selleta lubadus lihtsalt
 * ebaõnnestub ja ükski üleminek ei tule — vaikselt. Seepärast kutsutakse
 * teda alles siis, kui nõusoleku voog (`nextConsentStep`) on lõpuni käidud.
 */
@Suppress("MissingPermission")
fun startActivityUpdates(context: Context) {
    ActivityRecognition.getClient(context)
        .requestActivityTransitionUpdates(
            activityTransitionRequest(),
            transitionIntent(context),
        )
}

@Suppress("MissingPermission")
fun stopActivityUpdates(context: Context) {
    ActivityRecognition.getClient(context)
        .removeActivityTransitionUpdates(transitionIntent(context))
}

/**
 * Üleminekust tulenev režiim, ilma Androidi klassideta.
 *
 * Ta muudab `WalkingState`-i; vastuvõtja käivitab selle järgi teenuse kõnni
 * alguses ja peatab kõnni lõpus (`ActivityTransitionReceiver`).
 */
fun modeFromResult(result: ActivityTransitionResult): TrackingMode? {
    val last: ActivityTransitionEvent = result.transitionEvents.lastOrNull() ?: return null
    return modeAfterTransition(last.activityType, last.transitionType)
}

/**
 * Kas inimene praegu kõnnib — viimase ülemineku järgi.
 *
 * ★ PROTSESSI MÄLUS, MITTE KETTAL. Punkte kogub teenus, ja teenus hoiab
 * protsessi kõnni ajal elus. Kui protsess sureb, sureb ka teenus; uus protsess
 * algab „ei kõnni“ olekust ja järgmine üleminek parandab selle.
 */
object WalkingState {
    private val _walking = MutableStateFlow(false)
    val walking: StateFlow<Boolean> = _walking.asStateFlow()

    fun onTransition(result: ActivityTransitionResult) {
        val mode = modeFromResult(result) ?: return
        _walking.value = mode == TrackingMode.EXPENSIVE
    }
}

// ── Taustast käivitamine ─────────────────────────────────────────────

/**
 * Kas kõnni alguses tohib teenuse käivitada ka suletud rakenduses.
 *
 * ★★★ ASUKOHT TAUSTAL VAJAB „LUBA KOGU AEG“-I. Ülemineku sündmus on lubatud
 * erand taustast käivitamise piirangule (Android 12+) — aga see erand puudutab
 * KÄIVITAMIST, mitte asukohta. Ilma taustaloata viskab Android 14+
 * `SecurityException`-i ja Android 11–13 annab teenuse ilma koordinaatideta.
 * Seepärast küsitakse enne käivitamist, mitte pärast.
 */
fun canRecordInBackground(preciseLocation: Boolean, backgroundLocation: Boolean): Boolean =
    preciseLocation && backgroundLocation

/**
 * Üleminekute vastuvõtja: otsus muutub tegevuseks.
 *
 * ★★★ SIIN SULGUB RING. Otsus („kas see liikumine tähendab kõndi“) ja teenus,
 * mis salvestab, saavad kokku: kõnni algus käivitab teenuse ka suletud
 * rakenduses, ja see vastuvõtja on ainus koht, kus salvestus algab. Just seda
 * tähendab „rakendus tuvastab kõnni ise“.
 *
 * ★★ VASTUVÕTJA EI TEE TÖÖD ISE. Tal on kümme sekundit ja pärast seda
 * tapab süsteem ta keset tööd. Ainus asi, mida ta teeb, on esiplaani
 * teenuse käivitamine või peatamine — töö ise elab seal.
 *
 * ★ ILMA TAUSTALOATA TEENUST EI KÄIVITATA, ka siis mitte, kui rakendus on
 * ekraanil. Kõnni algus tuleb ka siis, kui kasutaja on „Luba kogu aeg“-i ära
 * võtnud; riba kaardi kohal ütleb siis, et luba puudub.
 *
 * ★ MIDA SIIN KATSETADA EI SAA. Päris üleminekud tulevad ainult päris
 * liikumisest. Emulaatoris saab neid süstida käsuga
 * `adb shell am broadcast -a ee.ut.udukaart.ACTIVITY_TRANSITION`.
 */
class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ActivityTransitionResult.hasResult(intent)) return
        val result = ActivityTransitionResult.extractResult(intent) ?: return
        WalkingState.onTransition(result)
        when (modeFromResult(result)) {
            TrackingMode.EXPENSIVE -> if (
                canRecordInBackground(
                    context.isGranted(Manifest.permission.ACCESS_FINE_LOCATION),
                    context.isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                )
            ) {
                startTracking(context)
            }
            TrackingMode.CHEAP -> stopTracking(context)
            null -> Unit
        }
    }
}

/**
 * Sammulugeja: kolmas tõend.
 *
 * ★ ANDUR ANNAB SAMME SEADME KÄIVITUSEST, mitte meie omast — vt
 * `stepDelta`. Ja teda ei pruugi seadmes üldse olla: `getDefaultSensor`
 * tagastab siis `null` ja kogu kolmanda tõendi haru jääb lihtsalt ära.
 *
 * ★★ SEDA KLASSI EI KUTSU NÄITES KEEGI. Otsus (`acceptPoint`) kasutab
 * kahte tõendit kolmest: üleminekut ja kiirust. Sammulugeja vajab
 * `ACTIVITY_RECOGNITION` luba — aga ainult alates Android 10-st, ja ainult
 * siis, kui andur on olemas.
 */
class StepCounter(context: Context) : SensorEventListener {

    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    /** Kas seadmel on sammulugeja. */
    val available: Boolean get() = sensor != null

    private var startValue: Int? = null

    /** Sammud alates kuulaja registreerimisest. */
    var stepsSinceStart: Int = 0
        private set

    fun start() {
        val s = sensor ?: return
        startValue = null
        stepsSinceStart = 0
        // SENSOR_DELAY_NORMAL: sammulugeja ei vaja kiiremat, ja iga aste
        // kiiremini tähendab rohkem äratusi ja rohkem akut.
        manager?.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        manager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val current = event.values.firstOrNull()?.toInt() ?: return
        if (startValue == null) startValue = current
        stepsSinceStart = stepDelta(startValue, current)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
