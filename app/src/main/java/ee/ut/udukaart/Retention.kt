package ee.ut.udukaart

import android.content.Context
import androidx.room.withTransaction
import androidx.work.*
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

const val RAW_POINT_RETENTION_MS =
    30L * 24L * 60L * 60L * 1000L

const val RETENTION_WORK_NAME =
    "udukaart-retention"

const val RETENTION_CATCHUP_NAME =
    "udukaart-retention-catchup"

data class RetentionCandidate(

    val id: Long,

    val latitude: Double,

    val longitude: Double,

    val timeMillis: Long
)

fun retentionCutoff(
    nowMillis: Long
): Long =
    nowMillis - RAW_POINT_RETENTION_MS

fun coveredByCity(
    point: RetentionCandidate,
    box: BoundingBox
): Boolean =

    point.latitude in
            box.minLat..box.maxLat &&

            point.longitude in
            box.minLon..box.maxLon

fun expiredPointIds(
    points: List<RetentionCandidate>,
    downloadedCities: List<BoundingBox>,
    nowMillis: Long
): List<Long> {

    val cutoff = retentionCutoff(
        nowMillis
    )

    return points.filter { point ->

        point.timeMillis < cutoff &&

                downloadedCities.any { box ->

                    coveredByCity(
                        point,
                        box
                    )
                }

    }.map {

        it.id
    }.distinct()
}

object RetentionState {

    private const val FILE =
        "c14_retention"

    private const val LAST_SUCCESS =
        "last_success"

    private const val LAST_COUNT =
        "last_count"

    fun lastSuccess(
        context: Context
    ): Long =

        context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).getLong(
            LAST_SUCCESS,
            0L
        )

    fun lastCount(
        context: Context
    ): Int =

        context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).getInt(
            LAST_COUNT,
            0
        )

    fun saveSuccess(
        context: Context,
        timeMillis: Long,
        count: Int
    ) {

        check(

            context.getSharedPreferences(
                FILE,
                Context.MODE_PRIVATE
            ).edit()

                .putLong(
                    LAST_SUCCESS,
                    timeMillis
                )

                .putInt(
                    LAST_COUNT,
                    count
                )

                .commit()
        )
    }
}

object C14DownloadedCities {

    private const val FILE =
        "c14_downloaded_cities"

    fun names(
        context: Context
    ): Set<String> =

        context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).getStringSet(
            "cities",
            emptySet()
        ).orEmpty().toSet()

    fun markComplete(
        context: Context,
        city: String
    ) {

        val updated =
            names(context) + city

        context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).edit()

            .putStringSet(
                "cities",
                updated
            )

            .apply()
    }
}

suspend fun cleanExpiredPoints(
    database: UdukaartDatabase,
    downloadedCityNames: Set<String>,
    nowMillis: Long
): Int =

    database.withTransaction {

        val cities =
            database.cityDao()
                .allCities()

                .filter {

                    it.name in
                            downloadedCityNames
                }

                .map {

                    it.bounds
                }

        val points =
            database.pointDao()
                .all()

                .map {

                    RetentionCandidate(
                        id = it.id,

                        latitude =
                            it.latitude,

                        longitude =
                            it.longitude,

                        timeMillis =
                            it.timeMillis
                    )
                }

        val expired =
            expiredPointIds(
                points,
                cities,
                nowMillis
            )

        var deleted = 0

        for (
        ids in expired.chunked(500)
        ) {

            deleted += database
                .encryptedPointDao()
                .deleteByIds(ids)
        }

        deleted
    }

class RetentionWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(
    context,
    parameters
) {

    override suspend fun doWork(): Result {

        val app =
            applicationContext as
                    UdukaartApplication

        return try {

            val count =
                cleanExpiredPoints(

                    database =
                        app.container.database,

                    downloadedCityNames =
                        C14DownloadedCities.names(
                            applicationContext
                        ),

                    nowMillis =
                        System.currentTimeMillis()
                )

            RetentionState.saveSuccess(

                applicationContext,

                System.currentTimeMillis(),

                count
            )

            Result.success(

                workDataOf(
                    "deleted" to count
                )
            )

        } catch (
            e: CancellationException
        ) {

            throw e

        } catch (e: Exception) {

            Result.retry()
        }
    }
}

fun scheduleRetention(
    context: Context
) {

    val request =
        PeriodicWorkRequestBuilder<
                RetentionWorker
                >(
            24,
            TimeUnit.HOURS
        ).build()

    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(

            RETENTION_WORK_NAME,

            ExistingPeriodicWorkPolicy.KEEP,

            request
        )
}

fun scheduleRetentionCatchup(
    context: Context,
    nowMillis: Long =
        System.currentTimeMillis()
) {

    val last =
        RetentionState.lastSuccess(
            context
        )

    val day =
        24L * 60L * 60L * 1000L

    if (
        last == 0L ||
        nowMillis - last >= day
    ) {

        runRetentionNow(context)
    }
}

fun runRetentionNow(
    context: Context
) {

    val request =
        OneTimeWorkRequestBuilder<
                RetentionWorker
                >().build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork(

            RETENTION_CATCHUP_NAME,

            ExistingWorkPolicy.KEEP,

            request
        )
}