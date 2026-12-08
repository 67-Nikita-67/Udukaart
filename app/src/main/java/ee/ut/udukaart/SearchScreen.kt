package ee.ut.udukaart
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SearchScreen(
    state: SearchScreenState,
    onQueryChange: (String) -> Unit,
    onStreetClick: (Long) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            label = {
                Text(stringResource(R.string.search_street))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        when (state) {
            is SearchScreenState.Empty -> {
                Text(
                    stringResource(
                        if (state.query.isBlank())
                            R.string.search_hint
                        else
                            R.string.search_empty
                    )
                )
            }

            is SearchScreenState.Ready -> {
                LazyColumn {
                    items(
                        state.streets,
                        key = { it.id }
                    ) { street ->
                        ListItem(
                            headlineContent = {
                                Text(street.name)
                            },
                            modifier = Modifier.clickable {
                                onStreetClick(street.id)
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
fun SearchRouteContent(
    onStreetClick: (Long) -> Unit
) {
    val model: SearchViewModel =
        viewModel(factory = SearchViewModel.Factory)

    val state by model.uiState.collectAsStateWithLifecycle()

    SearchScreen(
        state = state,
        onQueryChange = model::onQueryChange,
        onStreetClick = onStreetClick
    )
}

@Preview(name = "Tühi otsing", showBackground = true)
@Composable
private fun SearchEmptyPreview() {
    UdukaartTheme {
        SearchScreen(
            SearchScreenState.Empty(""),
            {},
            {}
        )
    }
}

@Preview(name = "Tulemusteta", showBackground = true)
@Composable
private fun SearchNoResultsPreview() {
    UdukaartTheme {
        SearchScreen(
            SearchScreenState.Empty("XYZ"),
            {},
            {}
        )
    }
}

@Preview(name = "Leitud", showBackground = true)
@Composable
private fun SearchReadyPreview() {
    UdukaartTheme {
        SearchScreen(
            SearchScreenState.Ready(
                "Küü",
                sampleStreets.filter {
                    it.name.contains("Küü")
                }
            ),
            {},
            {}
        )
    }
}