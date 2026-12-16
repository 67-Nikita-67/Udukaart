package ee.ut.udukaart

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun DiscoveryTileSettings() {

    val context = LocalContext.current

    var message by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Button(
            onClick = {

                if (Build.VERSION.SDK_INT >= 33) {

                    try {

                        val manager =
                            context.getSystemService(
                                StatusBarManager::class.java
                            )

                        manager.requestAddTileService(
                            ComponentName(
                                context,
                                DiscoveryTile::class.java
                            ),
                            "Udukaart",
                            Icon.createWithResource(
                                context,
                                android.R.drawable.ic_menu_mylocation
                            ),
                            context.mainExecutor
                        ) { result ->

                            message = when (result) {

                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                    "Plaat lisatud"

                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                    "Plaat on juba lisatud"

                                else ->
                                    "Plaati ei lisatud"
                            }
                        }

                    } catch (e: Exception) {

                        message = "Lisa plaat käsitsi"
                    }

                } else {

                    message =
                        "Lisa plaat kiirseadete paneelist"
                }
            }
        ) {
            Text("Lisa kiirseadete plaat")
        }

        OutlinedButton(
            onClick = {

                val manager =
                    context.getSystemService(
                        PowerManager::class.java
                    )

                if (
                    manager.isIgnoringBatteryOptimizations(
                        context.packageName
                    )
                ) {

                    message = "Aku erand on juba lubatud"

                } else {

                    try {

                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                        ).apply {

                            data = Uri.parse(
                                "package:${context.packageName}"
                            )
                        }

                        context.startActivity(intent)

                    } catch (e: Exception) {

                        message = "Aku seadeid ei saa avada"
                    }
                }
            }
        ) {
            Text("Küsi aku optimeerimise erandit")
        }

        if (message.isNotBlank()) {

            Text(message)
        }
    }
}