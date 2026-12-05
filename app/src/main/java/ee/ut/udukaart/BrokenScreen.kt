package ee.ut.udukaart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun CityCard(
    city: String,
    percent: Double,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Text(
            text = city,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "%.1f%%".format(percent),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreetScreen(
    streets: List<Street>,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = { Text("Udukaart") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding
        ) {
            items(streets) { street ->
                ListItem(
                    headlineContent = { Text(street.name) }
                )
            }
        }
    }
}
@Composable
fun PhotoList(
    photos: List<PhotoItem>,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(photos, key = { it.id }) { photo ->
            ListItem(
                headlineContent = { Text(photo.label) }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CityCardPreview() {
    UdukaartTheme(
        darkTheme = false,
        dynamicColor = false
    ) {
        CityCard("Tartu", 56.8)
    }
}
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CityCardDarkPreview() {
    UdukaartTheme(
        darkTheme = true,
        dynamicColor = false
    ) {
        CityCard("Tartu", 56.8)
    }
}
@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 400
)
@Composable
private fun StreetScreenPreview() {
    UdukaartTheme {
        StreetScreen(sampleStreets)
    }
}

@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 250
)
@Composable
private fun PhotoListPreview() {
    UdukaartTheme {
        PhotoList(sampleState.photos)
    }
}