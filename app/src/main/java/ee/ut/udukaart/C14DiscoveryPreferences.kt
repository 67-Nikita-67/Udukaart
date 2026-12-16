package ee.ut.udukaart

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object C14DiscoveryPreferences {

    private const val FILE = "c14_discovery"

    private const val ENABLED = "enabled"

    fun enabled(context: Context): Boolean {

        return context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).getBoolean(
            ENABLED,
            true
        )
    }

    fun save(
        context: Context,
        enabled: Boolean
    ) {

        context.getSharedPreferences(
            FILE,
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean(ENABLED, enabled)
            .apply()
    }
}

fun c14DiscoveryActions(
    context: Context
): DiscoveryActions =

    object : DiscoveryActions {

        override suspend fun save(
            enabled: Boolean
        ) {

            C14DiscoveryPreferences.save(
                context,
                enabled
            )
        }

        override fun permissionsGranted(): Boolean {

            fun granted(permission: String): Boolean {

                return ContextCompat.checkSelfPermission(
                    context,
                    permission
                ) == PackageManager.PERMISSION_GRANTED
            }

            val precise = granted(
                Manifest.permission.ACCESS_FINE_LOCATION
            )

            val background =
                Build.VERSION.SDK_INT < 29 ||
                        granted(
                            Manifest.permission.ACCESS_BACKGROUND_LOCATION
                        )

            val activity =
                Build.VERSION.SDK_INT < 29 ||
                        granted(
                            Manifest.permission.ACTIVITY_RECOGNITION
                        )

            return precise && background && activity
        }

        override fun subscribe() {

            startActivityUpdates(context)
        }

        override fun unsubscribe() {

            stopActivityUpdates(context)
        }

        override fun stopRecording() {

            stopTracking(context)

            C14WalkingState.stopped()
        }
    }