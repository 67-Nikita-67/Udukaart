package ee.ut.udukaart

import android.content.Context
import androidx.work.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

const val C14_CHAIN_NAME = "c14_work_chain"

enum class ChainStep(
    val title: String
) {

    CHECK("Andmete kontrollimine"),

    DOWNLOAD("Linna uuendamine"),

    REPORT("Aruande koostamine")
}

fun chainPlan(): List<ChainStep> =
    listOf(
        ChainStep.CHECK,
        ChainStep.DOWNLOAD,
        ChainStep.REPORT
    )

fun chainProgress(
    step: ChainStep,
    part: Double
): Int {

    val plan = chainPlan()

    val index = plan.indexOf(step)

    val progress =
        (
                index +
                        part.coerceIn(0.0, 1.0)
                ) / plan.size

    return (progress * 100)
        .roundToInt()
}

fun canStartNextStep(
    previousSucceeded: Boolean,
    cancelled: Boolean
): Boolean =
    previousSucceeded && !cancelled

class C14ChainWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(
    context,
    parameters
) {

    override suspend fun doWork(): Result {

        val stepName =
            inputData.getString("step")
                ?: return Result.failure()

        val step = try {

            ChainStep.valueOf(stepName)

        } catch (e: Exception) {

            return Result.failure()
        }

        val app =
            applicationContext as UdukaartApplication

        val container = app.container

        val database = container.database

        return try {

            publish(step, 0.0)

            when (step) {

                ChainStep.CHECK -> {

                    database.pointDao().count()

                    publish(step, 0.5)

                    database.cityDao().allCities()

                    currentCoroutineContext()
                        .ensureActive()

                    publish(step, 1.0)
                }

                ChainStep.DOWNLOAD -> {

                    val city =
                        container.settingsRepository
                            .settings.first().city

                    val cityEntity =
                        database.cityDao().byName(city)

                    val result =
                        container.cityRepository.download(
                            city = city,
                            box = cityEntity?.bounds
                        )

                    currentCoroutineContext()
                        .ensureActive()

                    if (result !is NetworkResult.Success) {

                        return Result.failure(
                            workDataOf(
                                "error" to
                                        "Linna uuendamine ebaõnnestus"
                            )
                        )
                    }

                    publish(step, 1.0)
                }

                ChainStep.REPORT -> {

                    val city =
                        container.settingsRepository
                            .settings.first().city

                    val coverage =
                        database.streetDao()
                            .coverage(city)
                            .first()

                    publish(step, 0.5)

                    val count =
                        database.pointDao().count()

                    val visits =
                        database.visitDao().count()

                    currentCoroutineContext()
                        .ensureActive()

                    publish(step, 1.0)

                    return Result.success(
                        workDataOf(
                            "report" to
                                    "$city: ${coverage.percent}%, " +
                                    "$count GPS-punkti, " +
                                    "$visits külastust"
                        )
                    )
                }
            }

            Result.success()

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            Result.failure(
                workDataOf(
                    "error" to
                            (e.message ?: "Töö ebaõnnestus")
                )
            )
        }
    }

    private suspend fun publish(
        step: ChainStep,
        part: Double
    ) {

        currentCoroutineContext()
            .ensureActive()

        setProgress(
            workDataOf(
                "stepName" to step.title,
                "percent" to
                        chainProgress(step, part)
            )
        )
    }
}

fun startWorkChain(
    context: Context
) {

    val requests = chainPlan().map { step ->

        val builder =
            OneTimeWorkRequestBuilder<C14ChainWorker>()
                .setInputData(
                    workDataOf(
                        "step" to step.name
                    )
                )
                .addTag(step.name)

        if (step == ChainStep.DOWNLOAD) {

            builder.setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(
                        NetworkType.CONNECTED
                    )
                    .build()
            )
        }

        builder.build()
    }

    WorkManager.getInstance(context)
        .beginUniqueWork(
            C14_CHAIN_NAME,
            ExistingWorkPolicy.KEEP,
            requests[0]
        )
        .then(requests[1])
        .then(requests[2])
        .enqueue()
}

fun cancelWorkChain(
    context: Context
) {

    WorkManager.getInstance(context)
        .cancelUniqueWork(C14_CHAIN_NAME)
}