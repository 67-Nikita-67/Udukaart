package ee.ut.udukaart
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map

@Composable
fun DatabaseStreetsRoute() {
    val app =
        LocalContext.current.applicationContext
                as UdukaartApplication

    val flow = remember(app) {
        app.container.streetRepository
            .streets(MapViewModel.CITY)
            .map { streets ->
                if (streets.isEmpty()) {
                    StreetListState.Empty(
                        R.string.street_list_empty
                    )
                } else {
                    StreetListState.Ready(
                        streets.map {
                            if (it.name.isEmpty())
                                it.copy(name = "—")
                            else
                                it
                        }
                    )
                }
            }
    }

    val state by flow.collectAsStateWithLifecycle(
        initialValue = StreetListState.Loading
    )

    StreetList(state = state)
}