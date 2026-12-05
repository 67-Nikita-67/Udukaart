package ee.ut.udukaart

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun StreetList(
    state: StreetListState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    when (state) {
        StreetListState.Loading -> CenterBox(modifier) {
            CircularProgressIndicator()
        }

        is StreetListState.Empty -> CenterBox(modifier) {
            Text(
                text = stringResource(state.reason),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        is StreetListState.Ready -> ReadyList(
            state.streets,
            modifier,
            contentPadding
        )
    }
}

@Composable
private fun ReadyList(
    streets: List<Street>,
    modifier: Modifier,
    contentPadding: PaddingValues
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding
    ) {
        items(streets, key = { it.id }) { street ->
            StreetRow(street)
            HorizontalDivider()
        }
    }
}

@Composable
private fun StreetRow(
    street: Street,
    modifier: Modifier = Modifier
) {
    ListItem(
        headlineContent = { Text(street.name) },
        supportingContent = {
            Text(
                stringResource(
                    R.string.walked_of,
                    "%.0f m".format(Locale.ROOT, street.walkedMeters),
                    "%.0f m".format(Locale.ROOT, street.meters)
                )
            )
        },
        trailingContent = {
            Text(if (street.fullyWalked) "✓" else "")
        },
        modifier = modifier
    )
}
@Composable
private fun CenterBox(
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Preview(name = "Täidetud", showBackground = true, heightDp = 420)
@Composable
private fun StreetListReadyPreview() {
    UdukaartTheme {
        StreetList(StreetListState.Ready(sampleStreets))
    }
}
@Preview(name = "Tühi", showBackground = true, heightDp = 200)
@Composable
private fun StreetListEmptyPreview() {
    UdukaartTheme {
        StreetList(
            StreetListState.Empty(R.string.street_list_empty)
        )
    }
}

@Preview(name = "Laadib", showBackground = true, heightDp = 200)
@Composable
private fun StreetListLoadingPreview() {
    UdukaartTheme {
        StreetList(StreetListState.Loading)
    }
}

@Preview(
    name = "Suur font",
    showBackground = true,
    heightDp = 420,
    fontScale = 1.5f
)
@Composable
private fun StreetListLargeFontPreview() {
    UdukaartTheme {
        StreetList(
            StreetListState.Ready(sampleStreets.take(3))
        )
    }
}