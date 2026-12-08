package ee.ut.udukaart

import android.util.Log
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class BrokenProgressUiState(
    val completed: Int = 0,
    val total: Int = 0,
    val unfinished: List<Street> = emptyList()
)

class BrokenProgressViewModel(
    repository: StreetRepository
) : ViewModel() {

    init {
        Log.d("ProgressViewModel", "ViewModel created")
    }

    val uiState: StateFlow<BrokenProgressUiState> =
        repository.streets("Tartu")
            .map { list ->
                BrokenProgressUiState(
                    completed = list.count { it.fullyWalked },
                    total = list.size,
                    unfinished = list.filterNot { it.fullyWalked }
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = BrokenProgressUiState()
            )

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as UdukaartApplication

                BrokenProgressViewModel(
                    app.container.streetRepository
                )
            }
        }
    }
}

@Composable
fun BrokenProgressRoute(
    onOpenStreet: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val model: BrokenProgressViewModel =
        viewModel(factory = BrokenProgressViewModel.Factory)

    val state by model.uiState.collectAsStateWithLifecycle()

    BrokenProgressScreen(
        state = state,
        onOpenStreet = onOpenStreet,
        modifier = modifier
    )
}

@Composable
fun BrokenProgressScreen(
    state: BrokenProgressUiState,
    onOpenStreet: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp)
    ) {
        Text(
            text = stringResource(
                R.string.street_progress_summary,
                state.completed,
                state.total
            ),
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn {
            items(state.unfinished, key = { it.id }) { street ->
                ListItem(
                    headlineContent = {
                        Text(street.name)
                    },
                    modifier = Modifier.clickable {
                        onOpenStreet(street.id)
                    }
                )
            }
        }
    }
}

@Preview(
    name = "Tavaline",
    showBackground = true,
    widthDp = 360,
    heightDp = 350
)
@Composable
private fun BrokenProgressPreview() {
    UdukaartTheme {
        BrokenProgressScreen(
            state = BrokenProgressUiState(
                completed = 1,
                total = 4,
                unfinished = sampleStreets.filter {
                    it.city == "Tartu" && !it.fullyWalked
                }
            ),
            onOpenStreet = {}
        )
    }
}
@Preview(
    name = "Tühi",
    showBackground = true,
    widthDp = 360,
    heightDp = 200
)
@Composable
private fun BrokenProgressEmptyPreview() {
    UdukaartTheme {
        BrokenProgressScreen(
            state = BrokenProgressUiState(),
            onOpenStreet = {}
        )
    }
}