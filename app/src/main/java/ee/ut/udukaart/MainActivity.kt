package ee.ut.udukaart

import android.os.Bundle
import androidx.compose.ui.tooling.preview.Preview
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val TAG = "Udukaart"

class MainActivity : ComponentActivity() {

    private val walkDetection: WalkDetection = DemoWalkDetection()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: rakendus käivitub")

        setContent {
            UdukaartTheme {
                var enabled by rememberSaveable {
                    mutableStateOf(true)
                }

                var minAccuracy by rememberSaveable {
                    mutableFloatStateOf(15f)
                }

                var showMessage by remember {
                    mutableStateOf(false)
                }

                LaunchedEffect(enabled) {
                    walkDetection.setEnabled(enabled)
                    showMessage = true
                    delay(3000)
                    showMessage = false
                }

                DisposableEffect(walkDetection) {
                    val listener: (Boolean) -> Unit = {
                        Log.d(TAG, "WalkDetection: $it")
                    }

                    walkDetection.addListener(listener)

                    onDispose {
                        walkDetection.removeListener(listener)
                    }
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {
                        MapRoute(
                            modifier = Modifier.weight(1f)
                        )

                        DiscoverySettings(
                            enabled = enabled,
                            onEnabledChange = { enabled = it },
                            minAccuracy = minAccuracy,
                            onMinAccuracyChange = {
                                minAccuracy = it
                            }
                        )

                        if (showMessage) {
                            Text(
                                text = stringResource(
                                    if (enabled)
                                        R.string.discovery_on
                                    else
                                        R.string.discovery_off
                                ),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart: ekraan muutub nähtavaks")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop: ekraan läks tausta")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy: tegevus hävitatakse")
    }
}

@Composable
fun MapRoute(modifier: Modifier = Modifier) {
    val controls = rememberMapControlsState()

    MapScreen(
        state = sampleState.copy(
            selectedPhotoId = controls.selectedPhotoId
        ),
        onOpenAlbum = controls::openAlbum,
        onPhotoClick = controls::onPhotoClick,
        modifier = modifier
    )

    if (controls.albumOpen) {
        AlertDialog(
            onDismissRequest = controls::closeAlbum,
            title = { Text("Album") },
            text = { Text("Fotosid: ${sampleState.photos.size}") },
            confirmButton = {
                TextButton(onClick = controls::closeAlbum) {
                    Text("Sulge")
                }
            }
        )
    }
}
@Preview(
    name = "Terve rakendus",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun UdukaartAppPreview() {
    UdukaartTheme {
        MapRoute()
    }
}

@Preview(
    name = "Tume režiim",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun UdukaartAppDarkPreview() {
    UdukaartTheme(
        darkTheme = true,
        dynamicColor = false
    ) {
        MapRoute()
    }
}