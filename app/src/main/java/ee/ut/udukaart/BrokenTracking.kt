package ee.ut.udukaart
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.DetectedActivity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@Composable
fun BrokenLocationButton(onGranted: () -> Unit) {

    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->

        if (
            results[
                Manifest.permission.ACCESS_FINE_LOCATION
            ] == true
        ) {
            if (
                context.isGranted(
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                )
            ) {
                onGranted()
            }
        }
    }

    Button(
        onClick = {

            val fine = context.isGranted(
                Manifest.permission.ACCESS_FINE_LOCATION
            )

            val background = context.isGranted(
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            )

            when {

                !fine -> {

                    context.getSharedPreferences(
                        "tracking_permissions",
                        Context.MODE_PRIVATE
                    )
                        .edit()
                        .putBoolean("asked", true)
                        .commit()

                    launcher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }

                !background -> {

                    context.startActivity(
                        Intent(
                            android.provider.Settings
                                .ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse(
                                "package:${context.packageName}"
                            )
                        )
                    )
                }

                else -> onGranted()
            }
        }
    ) {
        Text(
            stringResource(R.string.consent_allow)
        )
    }
}

fun Context.brokenPermissionState(
    activity: Activity
): LocationPermission {

    if (
        isGranted(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    ) {
        return LocationPermission.FINE
    }

    if (
        isGranted(
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    ) {
        return LocationPermission.COARSE
    }

    val asked = getSharedPreferences(
        "tracking_permissions",
        Context.MODE_PRIVATE
    ).getBoolean("asked", false)

    if (!asked) {
        return LocationPermission.NOT_ASKED
    }

    val rationale =
        ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

    return if (rationale) {
        LocationPermission.DENIED_ONCE
    } else {
        LocationPermission.DENIED_PERMANENTLY
    }
}

fun brokenTransitions(): List<ActivityTransition> =

    listOf(
        ActivityTransition.ACTIVITY_TRANSITION_ENTER,
        ActivityTransition.ACTIVITY_TRANSITION_EXIT
    ).map { transition ->

        ActivityTransition.Builder()
            .setActivityType(
                DetectedActivity.WALKING
            )
            .setActivityTransition(transition)
            .build()
    }

fun brokenWalkingAfter(
    activityType: Int,
    transitionType: Int
): Boolean =

    activityType == DetectedActivity.WALKING &&
            transitionType ==
            ActivityTransition.ACTIVITY_TRANSITION_ENTER

@SuppressLint("MissingPermission")
fun Context.brokenTrack(): Flow<TrackPoint> =
    callbackFlow {

        val client =
            LocationServices.getFusedLocationProviderClient(
                this@brokenTrack
            )

        val startedAt =
            SystemClock.elapsedRealtimeNanos()

        val request =
            LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5000L
            )
                .setMinUpdateIntervalMillis(2000L)
                .setMinUpdateDistanceMeters(10f)
                .setMaxUpdateAgeMillis(0L)
                .build()

        val callback =
            object : LocationCallback() {

                override fun onLocationResult(
                    result: LocationResult
                ) {

                    for (location in result.locations) {

                        if (
                            location.elapsedRealtimeNanos >=
                            startedAt
                        ) {
                            trySend(
                                location.toBrokenTrackPoint()
                            )
                        }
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

private fun Location.toBrokenTrackPoint() =
    TrackPoint(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else 999f,
        timeMillis = time,
        speedMs = if (hasSpeed()) speed else null
    )