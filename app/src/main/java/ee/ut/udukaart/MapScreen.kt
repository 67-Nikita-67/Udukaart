package ee.ut.udukaart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun MapScreen(
    state: MapUiState,
    onOpenAlbum: () -> Unit,
    onPhotoClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        CoverageHeader(
            city = state.city,
            percent = state.coveragePercent
        )
        MapPlaceholder(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        PhotoStrip(
            photos = state.photos,
            onPhotoClick = onPhotoClick,
            modifier = Modifier.padding(vertical = 8.dp),
            selectedId = state.selectedPhotoId
        )

        FilledTonalButton(
            onClick = onOpenAlbum,
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Ava album")
        }
    }
}

@Composable
fun MapPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            MaterialTheme.colorScheme.surfaceVariant
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Kaardi koht",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
@Preview(name = "Tavaline", showBackground = true, heightDp = 640)
@Composable
private fun MapScreenPreview() {
    UdukaartTheme {
        MapScreen(sampleState, {}, {})
    }
}
@Preview(name = "Valitud foto", showBackground = true, heightDp = 640)
@Composable
private fun MapScreenSelectedPreview() {
    UdukaartTheme {
        MapScreen(sampleState.copy(selectedPhotoId = 2), {}, {})
    }
}
@Preview(name = "Tühi linn", showBackground = true, heightDp = 640)
@Composable
private fun MapScreenEmptyPreview() {
    UdukaartTheme {
        MapScreen(emptyState, {}, {})
    }
}