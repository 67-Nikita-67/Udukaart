package ee.ut.udukaart
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.serialization.Serializable

@Serializable
data class SharedMapRoute(
    val city: String,
    val photoId: Long? = null
)
fun sharedMapState(
    city: String,
    photoId: Long?
): MapUiState {

    val photos = if (city == "Tartu")
        sampleState.photos
    else
        emptyList()

    return sampleState.copy(
        city = city,
        streets = sampleStreets.filter {
            it.city == city
        },
        photos = photos,
        selectedPhotoId = photos.find {
            it.id == photoId
        }?.id
    )
}

@Composable
fun SharedMapScreen(
    city: String,
    photoId: Long?,
    onBack: () -> Unit
) {
    val model: SharedMapViewModel = viewModel(
        key = "$city-$photoId",
        factory = SharedMapViewModel.factory(
            city,
            photoId
        )
    )

    val state by model.state.collectAsStateWithLifecycle()

    val host = remember {
        SnackbarHostState()
    }

    val context = LocalContext.current

    var albumOpen by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(model) {
        model.events.collect { event ->
            when (event) {
                is SharedMapEvent.PhotoMissing -> {
                    host.showSnackbar(
                        context.getString(
                            R.string.photo_missing,
                            event.photoId
                        )
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(host)
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.back))
            }

            MapScreen(
                state = state,
                onOpenAlbum = {
                    albumOpen = true
                },
                onPhotoClick = model::onPhotoClick,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (albumOpen) {
        AlertDialog(
            onDismissRequest = {
                albumOpen = false
            },
            title = { Text("Album") },
            text = {
                Text("Fotosid: ${state.photos.size}")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        albumOpen = false
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }
}