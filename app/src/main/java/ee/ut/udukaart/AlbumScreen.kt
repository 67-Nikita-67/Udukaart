package ee.ut.udukaart

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AlbumScreen(
    state: AlbumScreenState,
    onPhotoClick: (PhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        when (state) {
            AlbumScreenState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is AlbumScreenState.Empty -> {
                Text(
                    text = stringResource(state.reason),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is AlbumScreenState.Error -> {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is AlbumScreenState.Ready -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(
                        state.photos,
                        key = { it.id }
                    ) { photo ->
                        ListItem(
                            headlineContent = {
                                Text(photo.label)
                            },
                            modifier = Modifier.clickable {
                                onPhotoClick(photo)
                            }
                        )

                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumRoute(
    onOpenPhoto: (Long) -> Unit,
    model: AlbumViewModel = viewModel(
        factory = AlbumViewModel.Factory
    )
) {
    val state by model.uiState.collectAsStateWithLifecycle()

    val host = remember {
        SnackbarHostState()
    }

    val notice =
        (state as? AlbumScreenState.Ready)?.message

    val noticeText = notice?.let {
        stringResource(
            it.text,
            *it.args.toTypedArray()
        )
    }

    LaunchedEffect(noticeText) {
        if (noticeText != null) {
            host.showSnackbar(noticeText)
            model.onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(host) }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            AlbumScreen(
                state = state,
                onPhotoClick = model::onPhotoClick,
                modifier = Modifier.weight(1f)
            )

            val ready = state as? AlbumScreenState.Ready

            ready?.photos?.firstOrNull()?.let { photo ->
                TextButton(
                    onClick = { onOpenPhoto(photo.id) }
                ) {
                    Text(photo.label + " →")
                }
            }
        }
    }
}

@Preview(
    name = "Laadib",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun AlbumLoadingPreview() {
    UdukaartTheme {
        AlbumScreen(
            AlbumScreenState.Loading,
            {}
        )
    }
}

@Preview(
    name = "Tühi",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun AlbumEmptyPreview() {
    UdukaartTheme {
        AlbumScreen(
            AlbumScreenState.Empty(R.string.no_photos),
            {}
        )
    }
}
@Preview(
    name = "Viga",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun AlbumErrorPreview() {
    UdukaartTheme {
        AlbumScreen(
            AlbumScreenState.Error("Andmete laadimine ebaõnnestus"),
            {}
        )
    }
}

@Preview(
    name = "Valmis",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun AlbumReadyPreview() {
    UdukaartTheme {
        AlbumScreen(
            AlbumScreenState.Ready(sampleState.photos),
            {}
        )
    }
}