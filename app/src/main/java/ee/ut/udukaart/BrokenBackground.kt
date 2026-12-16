package ee.ut.udukaart

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

const val VISIT_CHECK_WORK =
    "udukaart-visit-check"

const val EXTRA_VISIT_ID =
    "ee.ut.udukaart.VISIT_ID"

const val VISIT_REPORT_GROUP =
    "udukaart-visit-reports"

const val VISIT_SUMMARY_ID = 2100

const val VISIT_ALERT_START_ID = 2101

const val VISIT_ALERT_REPORT_BASE = 2200

fun visitReportId(
    visitId: Long
): Int =
    VISIT_ALERT_REPORT_BASE +
            visitId.toInt()

suspend fun closeVisitIfOver(
    database: UdukaartDatabase,
    nowMillis: Long
): Pair<Long, Double>? =
    database.withTransaction {

        val dao = database.visitDao()

        val open =
            dao.open()
                ?: return@withTransaction null

        if (
            !isVisitOver(open, nowMillis)
        ) {
            return@withTransaction null
        }

        dao.end(
            open.id,
            visitEnd(open)
        )

        val meters =
            dao.openedMetersBetween(
                open.startedAtMillis,
                open.lastNewAtMillis
            )

        open.id to meters
    }

fun scheduleVisitCheck(
    context: Context
): UUID {

    val request =
        OneTimeWorkRequestBuilder<VisitCheckWorker>()

            .setInitialDelay(
                VISIT_END_MS,
                TimeUnit.MILLISECONDS
            )

            .build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            VISIT_CHECK_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )

    return request.id
}

class VisitCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        val container =
            (applicationContext
                    as UdukaartApplication)
                .container

        val result =
            closeVisitIfOver(
                container.database,
                System.currentTimeMillis()
            ) ?: return Result.success()

        val hour =
            Calendar.getInstance()
                .get(Calendar.HOUR_OF_DAY)

        val allowed =
            NotificationManagerCompat
                .from(applicationContext)
                .areNotificationsEnabled()

        if (
            shouldNotifyVisit(
                appInForeground =
                    C14Foreground.visible,
                hourOfDay = hour,
                notificationsEnabled = allowed
            )
        ) {

            visitNotices(
                VisitStep.END,
                result.second
            ).filterIsInstance<
                    VisitNotice.Report
                    >().forEach {

                VisitAlerts(applicationContext)
                    .showReport(
                        result.first,
                        it.meters
                    )
            }
        }

        return Result.success()
    }
}

object C14Foreground {

    @Volatile
    var visible: Boolean = false
}

class VisitAlerts(
    private val context: Context
) {

    private val manager =
        NotificationManagerCompat.from(context)

    init {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel =
                NotificationChannel(
                    "discovery",
                    "Avastused",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {

                    lockscreenVisibility =
                        Notification.VISIBILITY_PRIVATE
                }

            context.getSystemService(
                NotificationManager::class.java
            ).createNotificationChannel(channel)
        }
    }

    private fun notifyAllowed(
        id: Int,
        notification: Notification
    ) {

        if (
            Build.VERSION.SDK_INT >= 33 &&
            !context.isGranted(
                Manifest.permission.POST_NOTIFICATIONS
            )
        ) {
            return
        }

        if (manager.areNotificationsEnabled()) {

            try {

                manager.notify(
                    id,
                    notification
                )

            } catch (_: SecurityException) {
                // Luba võeti vahepeal ära.
            }
        }
    }

    fun showStart() {

        val notification =
            builder(
                title = "Uus avastus",
                text = "Külastus algas",
                visitId = 0L
            )
                .setVisibility(
                    NotificationCompat.VISIBILITY_PRIVATE
                )
                .build()

        notifyAllowed(
            VISIT_ALERT_START_ID,
            notification
        )
    }

    fun showReport(
        visitId: Long,
        meters: Int
    ) {

        val report =
            builder(
                title = "Külastus lõppes",
                text = "$meters m uusi kohti",
                visitId = visitId
            )
                .setVisibility(
                    NotificationCompat.VISIBILITY_PRIVATE
                )
                .setGroup(VISIT_REPORT_GROUP)
                .build()

        manager.cancel(
            VISIT_ALERT_START_ID
        )

        notifyAllowed(
            visitReportId(visitId),
            report
        )

        val summary =
            builder(
                title = "Udukaart",
                text = "Külastuste aruanded",
                visitId = 0L
            )
                .setVisibility(
                    NotificationCompat.VISIBILITY_PRIVATE
                )
                .setGroup(VISIT_REPORT_GROUP)
                .setGroupSummary(true)
                .build()

        notifyAllowed(
            VISIT_SUMMARY_ID,
            summary
        )
    }

    private fun builder(
        title: String,
        text: String,
        visitId: Long
    ): NotificationCompat.Builder =

        NotificationCompat.Builder(
            context,
            "discovery"
        )
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(
                android.R.drawable.ic_menu_compass
            )
            .setAutoCancel(true)
            .setContentIntent(
                openVisit(visitId)
            )

    private fun openVisit(
        visitId: Long
    ): PendingIntent {

        val intent =
            Intent(
                context,
                MainActivity::class.java
            )
                .setData(
                    Uri.parse(
                        "udukaart://visit/$visitId"
                    )
                )
                .addFlags(
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                .putExtra(
                    EXTRA_VISIT_ID,
                    visitId
                )

        return PendingIntent.getActivity(
            context,
            visitId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or
                    PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}

interface DiscoveryActions {

    suspend fun save(
        enabled: Boolean
    )

    fun permissionsGranted(): Boolean

    fun subscribe()

    fun unsubscribe()

    fun stopRecording()
}

suspend fun onDiscoverySwitch(
    on: Boolean,
    actions: DiscoveryActions
) {

    actions.save(on)

    if (
        on &&
        actions.permissionsGranted()
    ) {

        actions.subscribe()

    } else {

        actions.unsubscribe()
        actions.stopRecording()
    }
}

fun shouldWatchWalking(
    enabled: Boolean,
    activityRecognition: Boolean,
    preciseLocation: Boolean,
    backgroundLocation: Boolean
): Boolean =
    enabled &&
            activityRecognition &&
            preciseLocation &&
            backgroundLocation