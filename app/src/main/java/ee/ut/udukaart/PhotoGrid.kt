package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

sealed interface PhotoGridState {
    data object Loading : PhotoGridState
    data object Empty : PhotoGridState
    data class Ready(val photos: List<PhotoItem>) : PhotoGridState
}
@Composable
fun PhotoGrid(
    state: PhotoGridState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp)
) {
    when (state) {
        PhotoGridState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        PhotoGridState.Empty -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_photos),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }

        is PhotoGridState.Ready -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(130.dp),
                modifier = modifier.fillMaxSize(),
                contentPadding = contentPadding,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.photos, key = { it.id }) { photo ->
                    Card(
                        modifier = Modifier.aspectRatio(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = photo.label,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

private val gridPhotos = sampleState.photos + listOf(
    PhotoItem(4, "Lai"),
    PhotoItem(5, "Viru"),
    PhotoItem(6, "Pärnu mnt")
)

@Preview(
    name = "Laadib",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun PhotoGridLoadingPreview() {
    UdukaartTheme {
        PhotoGrid(PhotoGridState.Loading)
    }
}
@Preview(
    name = "Tühi",
    showBackground = true,
    widthDp = 360,
    heightDp = 300
)
@Composable
private fun PhotoGridEmptyPreview() {
    UdukaartTheme {
        PhotoGrid(PhotoGridState.Empty)
    }
}

@Preview(
    name = "Täidetud – kitsas",
    showBackground = true,
    widthDp = 320,
    heightDp = 500
)
@Preview(
    name = "Täidetud – lai",
    showBackground = true,
    widthDp = 600,
    heightDp = 400
)
@Composable
private fun PhotoGridReadyPreview() {
    UdukaartTheme {
        PhotoGrid(PhotoGridState.Ready(gridPhotos))
    }
}