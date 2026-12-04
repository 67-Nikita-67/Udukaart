package ee.ut.udukaart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun PhotoStrip(
    photos: List<PhotoItem>,
    onPhotoClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: Long? = null
) {
    if (photos.isEmpty()) {
        Text(
            text = "Fotosid pole",
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier.padding(16.dp)
        )
        return
    }

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(photos, key = { it.id }) { photo ->
            PhotoCard(
                photo = photo,
                selected = photo.id == selectedId,
                onClick = { onPhotoClick(photo.id) }
            )
        }
    }
}

@Composable
private fun PhotoCard(
    photo: PhotoItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = photo.label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PhotoStripPreview() {
    UdukaartTheme {
        PhotoStrip(
            photos = sampleState.photos,
            onPhotoClick = {},
            selectedId = 2
        )
    }
}
@Preview(name = "Tühi album", showBackground = true, widthDp = 360)
@Composable
private fun PhotoStripEmptyPreview() {
    UdukaartTheme {
        PhotoStrip(
            photos = emptyList(),
            onPhotoClick = {}
        )
    }
}