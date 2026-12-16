package ee.ut.udukaart

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Calendar

// Loeng 10 · Esiplaani teenus: salvestus jätkub ka siis, kui ekraan on taustal
//
// ★★★ EKRAAN EI SALVESTA TASKUS. Ekraani küljes olev voog (`stateIn` +
// `WhileSubscribed`) peatub viis sekundit pärast seda, kui kasutaja ekraanilt
// lahkub, ja telefon taskus tähendaks: punkte ei tule. Teenus ei sõltu ühestki
// ekraanist, ja püsiteavitus ütleb kasutajale, et salvestus käib.
//
// ★★ ÜKS KIRJUTAJA. Asukohta kogub AINULT see teenus; ekraan loeb andmebaasist,
// mida teenus kirjutas. Kaks kogujat salvestaksid iga punkti kaks korda.
//
// ★★ TEENUS ELAB AINULT KÕNNI AJAL. Teda käivitab ja peatab üks koht, ülemineku
// vastuvõtja (`ActivityTransitionReceiver`): kõnni algus, kui täpne asukoht ja
// „Luba kogu aeg“ on antud — ka suletud rakenduses —, ja kõnni lõpp.
// Puhkeolekus ei tööta ükski teenus ega GPS: ülemineku-API äratab rakenduse ise.
//
// ★ NUPPU EI OLE — ka teavitusel mitte. Kõnni lõpp peatab teenuse ise.

private const val NOTIFICATION_ID = 1001

/** Teenuse püsiteavituse kanal. Loengus 14 luuakse kõik kanalid rakenduse käivitusel. */
private const val CHANNEL_TRACKING = "tracking"

class TrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var container: AppContainer
    private val recorder by lazy {

        ReplayRecorder(
            java.io.File(
                filesDir,
                "tracking_replay.csv"
            )
        )
    }
    private var collecting: Job? = null
    private var stepJob: Job? = null
    private val steps =
        MutableStateFlow<StepEvidence>(
            StepEvidence.Waiting
        )

    override fun onCreate() {
        super.onCreate()
        C14WalkingState.started()
        container = (application as UdukaartApplication).container
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // PEAB juhtuma kümne sekundi jooksul, muidu viskab süsteem erindi.
        // Tüüp antakse ka siin: Android 14 nõuab, et see vastaks manifestile.
        startForeground(
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        // Teine käivitus sama kõnni ajal ei ava teist voogu
        if (collecting == null) {

            stepJob = scope.launch {

                stepEvidenceFlow().collect {

                    steps.value = it

                    android.util.Log.d(
                        "StepEvidence",
                        it.toString()
                    )
                }
            }

            collecting = startCollecting()
        }

        // NOT_STICKY: tapetud teenust süsteem tagasi ei too (miks — loeng 14)
        return START_NOT_STICKY
    }

    private fun startCollecting(): Job =
        scope.launch {

            container.spanRecorder.walkStarted()
            var last: TrackPoint? = null
            var acceptedSteps = 0

            container.locationSource.points()
                .collect { point ->

                    val total =
                        (steps.value as? StepEvidence.Counting)
                            ?.total

                    val delta =
                        if (total == null) {
                            0
                        } else {
                            (total - acceptedSteps)
                                .coerceAtLeast(0)
                        }

                    val preferences =
                        getSharedPreferences(
                            "replay_thresholds",
                            Context.MODE_PRIVATE
                        )

                    val settings = ReplayThresholds(
                        maxAccuracy =
                            preferences.getFloat("accuracy", 30f),

                        minMove =
                            preferences.getFloat("minMove", 10f)
                                .toDouble(),

                        minSpeed =
                            preferences.getFloat("minSpeed", 0.3f)
                                .toDouble(),

                        maxSpeed =
                            preferences.getFloat("maxSpeed", 3f)
                                .toDouble(),

                        minSteps =
                            preferences.getInt("minSteps", 10)
                    )

                    val entry = evaluatePoint(
                        previous = last,
                        point = point,
                        walking = true,
                        steps = delta,
                        settings = settings
                    )

                    recorder.append(entry)

                    if (entry.accepted) {

                        container.spanRecorder.record(point)

                        val outcome =
                            container.spanRecorder.lastVisitOutcome

                        val hour =
                            Calendar.getInstance()
                                .get(Calendar.HOUR_OF_DAY)

                        val notificationsAllowed =
                            androidx.core.app.NotificationManagerCompat
                                .from(this@TrackingService)
                                .areNotificationsEnabled()

                        if (
                            shouldNotifyVisit(
                                appInForeground =
                                    C14Foreground.visible,
                                hourOfDay = hour,
                                notificationsEnabled =
                                    notificationsAllowed
                            )
                        ) {

                            val alerts =
                                VisitAlerts(this@TrackingService)

                            for (
                            notice in visitNotices(
                                outcome.step,
                                outcome.endedMeters
                            )
                            ) {

                                when (notice) {

                                    VisitNotice.Start -> {

                                        alerts.showStart()
                                    }

                                    is VisitNotice.Report -> {

                                        outcome.endedVisitId?.let { id ->

                                            alerts.showReport(
                                                id,
                                                notice.meters
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        last = point

                        acceptedSteps =
                            total ?: acceptedSteps
                    }

                    android.util.Log.d(
                        "StepEvidence",
                        "Steps between points: $delta"
                    )
                }
        }

    /**
     * Teavitus, mis ei valeta: salvestus käib, ja muud ta ei väida.
     *
     * Kanal on teavituse kohustuslik osa (Android 8+); ta luuakse siin, enne
     * esimest teavitust, ja teine loomine sama id-ga ei muuda midagi.
     * `POST_NOTIFICATIONS` (loeng 14) ei ole teenuse jaoks vajalik: ilma temata
     * on teavitus näha süsteemi tegumihalduris, mitte teavituste paanil.
     */
    private fun buildNotification(): Notification {
        val channel = NotificationChannelCompat
            .Builder(CHANNEL_TRACKING, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(getString(R.string.channel_tracking))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(channel)
        return NotificationCompat.Builder(this, CHANNEL_TRACKING)
            .setContentTitle(getString(R.string.tracking_title))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        C14WalkingState.stopped()
        // Tühistamine sulgeb asukohavoo: `awaitClose` eemaldab kuulaja
        scope.cancel()
        scheduleVisitCheck(
            applicationContext
        )
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/**
 * Punktivoog kettale: iga punkt, mis läbib filtrid, läheb kohe `save`-i.
 *
 * ★ IGA PUNKT KOHE, MITTE PLOKINA. Kõnnil ei ole lõppu, mida oodata, ja
 *   plokk kaotaks iga kord, kui süsteem teenuse tapab, just kõnni lõpu.
 * ★ `walkingNow = true`: teenus töötab ainult kõnni ajal. Täpsuse lävend on
 *   kasutaja oma ja allikas (`LocationSourceReal`) on selle juba rakendanud.
 *
 * Teenus kutsub teda päris allikaga, test võltsallikaga.
 */
fun Flow<TrackPoint>.recordWalk(save: suspend (TrackPoint) -> Unit): Flow<TrackPoint> = flow {
    var last: TrackPoint? = null
    collect { point ->
        if (acceptPoint(last, point, walkingNow = true, maxAccuracyM = Float.MAX_VALUE)) {
            last = point
            save(point)
            emit(point)
        }
    }
}

/** Rajapunkt andmebaasi reaks. */
fun TrackPoint.toPointEntity(): PointEntity = PointEntity(
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = accuracyMeters,
    timeMillis = timeMillis,
    speedMs = speedMs,
)

// ── Käivitamine ja peatamine ─────────────────────────────────────────

/**
 * Käivitamine: kõnni alguse üleminekust (`ActivityTransitionReceiver`).
 *
 * Taustast käivitamine on Android 12-st piiratud — ülemineku sündmus on
 * lubatud erand. Asukoha jaoks taustal on vaja „Luba kogu aeg“-i: seda
 * kontrollib vastuvõtja ENNE seda kutset (`canRecordInBackground`).
 * `startForegroundService` lubab teenusel esiplaanile minna kümne sekundi
 * jooksul; `onStartCommand` teeb seda esimese reana.
 */
fun startTracking(context: Context) {
    ContextCompat.startForegroundService(context, Intent(context, TrackingService::class.java))
}

/**
 * Peatamine: kõnni lõpp (`ActivityTransitionReceiver`).
 *
 * ★ `stopService`, MITTE uus käivitus. Peatamiseks ei käivitata esiplaani
 *   teenust: lõpetamiseks ei ole midagi kirjutada, iga punkt on juba kettal.
 */
fun stopTracking(context: Context) {
    context.stopService(Intent(context, TrackingService::class.java))
}
