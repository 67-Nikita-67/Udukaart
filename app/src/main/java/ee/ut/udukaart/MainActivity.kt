package ee.ut.udukaart

import android.os.Bundle
import android.util.Log
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

private const val TAG = "Udukaart"

class MainActivity : ComponentActivity() {

    private var receivedText by mutableStateOf<String?>(null)
    private var permissionRefresh by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {

        receivedText = readSharedText(intent)

        installSplashScreen()
        super.onCreate(savedInstanceState)

        Log.d(
            "MainActivity",
            if (savedInstanceState == null)
                "puhas käivitus"
            else
                "taastatud olekust"
        )

        Log.d(TAG, "onCreate: rakendus käivitub")

        setContent {

            UdukaartTheme {

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {

                    val context = LocalContext.current

                    key(permissionRefresh) {

                        ConsentGate { discovering ->

                            LaunchedEffect(discovering) {

                                if (discovering) {

                                    startActivityUpdates(context)

                                } else {

                                    stopActivityUpdates(context)
                                    stopTracking(context)
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f)
                            ) {
                                UdukaartApp(
                                    receivedText = receivedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionRefresh++
    }

    override fun onNewIntent(intent: Intent) {

        super.onNewIntent(intent)

        setIntent(intent)

        receivedText = readSharedText(intent)

        Log.d("MainActivity", "onNewIntent")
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
fun MapRoute(
    modifier: Modifier = Modifier,
    city: String = MapViewModel.CITY
) {

    val model: MapViewModel = viewModel(
        key = "map_$city",
        factory = MapViewModel.factory(city)
    )

    val state by model.uiState.collectAsStateWithLifecycle()

    val snackbarHostState =
        remember { SnackbarHostState() }

    var albumOpen by rememberSaveable {
        mutableStateOf(false)
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {

        when (val current = state) {

            MapScreenState.Loading -> {

                CircularProgressIndicator(
                    modifier =
                        Modifier.align(Alignment.Center)
                )
            }

            is MapScreenState.Error -> {

                Text(
                    text = stringResource(current.message),
                    modifier =
                        Modifier.align(Alignment.Center)
                )
            }

            is MapScreenState.Ready -> {

                val noticeText = current.message?.let {
                    stringResource(
                        it.text,
                        *it.args.toTypedArray()
                    )
                }

                LaunchedEffect(noticeText) {

                    if (noticeText != null) {

                        snackbarHostState.showSnackbar(
                            noticeText
                        )

                        model.onMessageShown()
                    }
                }

                Column(
                    Modifier.fillMaxSize()
                ) {

                    Text(
                        text = "GPS points: ${current.pointCount}",
                        modifier = Modifier.padding(8.dp),
                        style =
                            MaterialTheme.typography.bodyMedium
                    )

                    MapScreen(
                        state = current.map,
                        onOpenAlbum = {
                            albumOpen = true
                        },
                        onPhotoClick = model::onPhotoClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (albumOpen) {

                    AlertDialog(
                        onDismissRequest = {
                            albumOpen = false
                        },

                        title = {
                            Text("Album")
                        },

                        text = {
                            Text(
                                "Fotosid: ${current.map.photos.size}"
                            )
                        },

                        confirmButton = {

                            TextButton(
                                onClick = {
                                    albumOpen = false
                                }
                            ) {
                                Text("Sulge")
                            }
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
        )
    }
}