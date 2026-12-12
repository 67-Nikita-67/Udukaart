package ee.ut.udukaart
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface StepEvidence {

    data object NoSensor : StepEvidence

    data object NoPermission : StepEvidence

    data object Waiting : StepEvidence

    data class Counting(
        val total: Int
    ) : StepEvidence
}

class StepAccumulator {

    private var previous: Int? = null

    var total: Int = 0
        private set

    private var acceptedTotal = 0

    fun update(value: Int): Int {

        val old = previous

        if (old != null) {

            total += if (value >= old) {
                value - old
            } else {
                value
            }
        }

        previous = value

        return total
    }

    fun sinceAccepted(): Int =
        total - acceptedTotal

    fun markAccepted() {
        acceptedTotal = total
    }
}

fun Context.stepEvidenceFlow(): Flow<StepEvidence> =
    callbackFlow {

        val manager =
            getSystemService(
                Context.SENSOR_SERVICE
            ) as SensorManager

        val sensor =
            manager.getDefaultSensor(
                Sensor.TYPE_STEP_COUNTER
            )

        if (sensor == null) {

            trySend(StepEvidence.NoSensor)

            close()

            return@callbackFlow
        }

        val granted =
            ContextCompat.checkSelfPermission(
                this@stepEvidenceFlow,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {

            trySend(StepEvidence.NoPermission)

            close()

            return@callbackFlow
        }

        trySend(StepEvidence.Waiting)

        val accumulator = StepAccumulator()

        val listener =
            object : SensorEventListener {

                override fun onSensorChanged(
                    event: SensorEvent
                ) {

                    val total =
                        accumulator.update(
                            event.values[0].toInt()
                        )

                    trySend(
                        StepEvidence.Counting(total)
                    )
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int
                ) = Unit
            }

        try {

            val registered =
                manager.registerListener(
                    listener,
                    sensor,
                    SensorManager.SENSOR_DELAY_NORMAL
                )

            if (!registered) {
                trySend(StepEvidence.NoSensor)
                close()
                return@callbackFlow
            }

        } catch (e: SecurityException) {

            trySend(StepEvidence.NoPermission)

            close()

            return@callbackFlow
        }

        awaitClose {
            manager.unregisterListener(listener)
        }
    }