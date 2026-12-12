package ee.ut.udukaart
import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf

class LocationSourceReal(
    private val context: Context,
    private val settings: Flow<UserSettings> =
        flowOf(UserSettings())
) : LocationSource {

    override fun points(): Flow<TrackPoint> =
        context.locationFlow(walkingRequest())
}

@SuppressLint("MissingPermission")
fun Context.locationFlow(
    request: LocationRequest
): Flow<TrackPoint> = callbackFlow {

    val client =
        LocationServices.getFusedLocationProviderClient(
            this@locationFlow
        )

    val callback = object : LocationCallback() {

        override fun onLocationResult(
            result: LocationResult
        ) {

            for (location in result.locations) {

                trySend(
                    TrackPoint(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters =
                            if (location.hasAccuracy())
                                location.accuracy
                            else 999f,

                        timeMillis = location.time,

                        speedMs =
                            if (location.hasSpeed())
                                location.speed
                            else null
                    )
                )
            }
        }
    }

    client.requestLocationUpdates(
        request,
        callback,
        Looper.getMainLooper()
    ).addOnFailureListener {
        close(it)
    }

    awaitClose {
        client.removeLocationUpdates(callback)
    }
}

fun walkingRequest(): LocationRequest =
    LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        5000L
    )
        .setMinUpdateIntervalMillis(2000L)
        .setMinUpdateDistanceMeters(0f)
        .setMaxUpdateAgeMillis(0L)
        .build()

fun cityRequest(): LocationRequest =
    LocationRequest.Builder(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        60_000L
    )
        .setMinUpdateDistanceMeters(500f)
        .build()