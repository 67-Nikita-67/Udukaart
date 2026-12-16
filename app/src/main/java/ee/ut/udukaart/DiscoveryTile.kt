package ee.ut.udukaart

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.roundToInt

enum class DiscoveryTileStatus {
    RECORDING,
    WAITING,
    NO_PERMISSION,
    OFF
}

enum class DiscoveryTileState {
    ACTIVE,
    INACTIVE,
    UNAVAILABLE
}

data class DiscoveryTileModel(
    val state: DiscoveryTileState,
    val label: String,
    val subtitle: String
)

fun discoveryTileModel(
    enabled: Boolean,
    permitted: Boolean,
    walking: Boolean,
    meters: Double,
    percent: Double,
    batteryExempt: Boolean
): DiscoveryTileModel {

    val progress =
        percent.coerceIn(0.0, 100.0)
            .roundToInt()

    return when {

        !enabled -> DiscoveryTileModel(
            state = DiscoveryTileState.INACTIVE,
            label = "Udukaart",
            subtitle = "Avastamine väljas"
        )

        !permitted -> DiscoveryTileModel(
            state = DiscoveryTileState.UNAVAILABLE,
            label = "Udukaart",
            subtitle = "Luba puudub"
        )

        walking -> DiscoveryTileModel(
            state = DiscoveryTileState.ACTIVE,
            label = "Salvestab",
            subtitle =
                "${meters.coerceAtLeast(0.0).roundToInt()} m · $progress%"
        )

        else -> DiscoveryTileModel(
            state = DiscoveryTileState.ACTIVE,
            label = "Ootab kõndi",
            subtitle =
                if (batteryExempt) {
                    "Avastatud $progress%"
                } else {
                    "$progress% · Aku piirang"
                }
        )
    }
}

fun shouldUpdateDiscoveryTile(
    previous: DiscoveryTileModel?,
    current: DiscoveryTileModel,
    listening: Boolean
): Boolean =
    listening && previous != current

class DiscoveryTile : TileService() {

    private var listeningJob: Job? = null

    private var previous:
            DiscoveryTileModel? = null

    private val scope =
        CoroutineScope(
            SupervisorJob() + Dispatchers.Main
        )

    private fun hasPermission(
        permission: String
    ): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED

    private fun hasDiscoveryPermissions(): Boolean {

        val location =
            hasPermission(
                Manifest.permission.ACCESS_FINE_LOCATION
            )

        val background =
            Build.VERSION.SDK_INT < 29 ||
                    hasPermission(
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    )

        val activity =
            Build.VERSION.SDK_INT < 29 ||
                    hasPermission(
                        Manifest.permission.ACTIVITY_RECOGNITION
                    )

        return location && background && activity
    }

    private fun batteryExempt(): Boolean {

        val manager =
            getSystemService(
                PowerManager::class.java
            )

        return manager.isIgnoringBatteryOptimizations(
            packageName
        )
    }

    override fun onStartListening() {

        super.onStartListening()

        listeningJob?.cancel()

        previous = null

        val app =
            application as UdukaartApplication

        val container = app.container

        listeningJob = scope.launch {

            while (isActive) {

                try {

                    val settings =
                        container.settingsRepository
                            .settings.first()

                    val visit =
                        container.database
                            .visitDao()
                            .openRow()
                            .first()

                    val now =
                        System.currentTimeMillis()

                    val activeVisit =
                        visit?.takeUnless {
                            isVisitOver(
                                it.visit,
                                now
                            )
                        }

                    val coverage =
                        container.database
                            .streetDao()
                            .coverage(settings.city)
                            .first()
                            .percent

                    val model =
                        discoveryTileModel(
                            enabled =
                                C14DiscoveryPreferences.enabled(this@DiscoveryTile),

                            permitted =
                                hasDiscoveryPermissions(),

                            walking =
                                C14WalkingState.walking.value,

                            meters =
                                activeVisit?.openedMeters
                                    ?: 0.0,

                            percent = coverage,

                            batteryExempt =
                                batteryExempt()
                        )

                    if (
                        shouldUpdateDiscoveryTile(
                            previous,
                            model,
                            true
                        )
                    ) {

                        qsTile?.apply {

                            state = when (model.state) {

                                DiscoveryTileState.ACTIVE ->
                                    Tile.STATE_ACTIVE

                                DiscoveryTileState.INACTIVE ->
                                    Tile.STATE_INACTIVE

                                DiscoveryTileState.UNAVAILABLE ->
                                    Tile.STATE_UNAVAILABLE
                            }

                            label = model.label

                            if (
                                Build.VERSION.SDK_INT >= 29
                            ) {
                                subtitle = model.subtitle
                            }

                            updateTile()

                            previous = model
                        }
                    }

                } catch (
                    e: CancellationException
                ) {

                    throw e

                } catch (e: Exception) {

                    qsTile?.apply {

                        state = Tile.STATE_UNAVAILABLE

                        label = "Udukaart"

                        if (
                            Build.VERSION.SDK_INT >= 29
                        ) {
                            subtitle =
                                "Oleku lugemine ebaõnnestus"
                        }

                        updateTile()
                    }

                    previous = null
                }

                delay(1000)
            }
        }
    }

    override fun onStopListening() {

        listeningJob?.cancel()

        listeningJob = null

        previous = null

        super.onStopListening()
    }

    @Suppress("DEPRECATION")
    override fun onClick() {

        super.onClick()

        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("udukaart://kaart"),
            this,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        if (Build.VERSION.SDK_INT >= 34) {

            val pending =
                PendingIntent.getActivity(
                    this,
                    1403,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )

            startActivityAndCollapse(pending)

        } else {

            startActivityAndCollapse(intent)
        }
    }

    override fun onDestroy() {

        scope.cancel()

        super.onDestroy()
    }
}