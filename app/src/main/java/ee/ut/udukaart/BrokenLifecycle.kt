package ee.ut.udukaart
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive

private const val TAG = "Ruudustik"

class BrokenGridViewModel(
    repository: StreetRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val streets: StateFlow<List<Street>> =
        repository.streets(MapViewModel.CITY)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    val selectedId: StateFlow<Long?> =
        savedState.getStateFlow<Long?>(
            KEY_SELECTED,
            null
        )

    fun onSelect(id: Long) {
        savedState[KEY_SELECTED] = id
    }

    fun refresh(id: Long?) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "värskendus")
        }
    }

    companion object {
        private const val KEY_SELECTED = "selected"

        fun factory(): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app =
                        this[APPLICATION_KEY] as UdukaartApplication

                    BrokenGridViewModel(
                        repository = app.container.streetRepository,
                        savedState = createSavedStateHandle()
                    )
                }
            }
    }
}

@Composable
fun BrokenLifecycleScreen(
    modifier: Modifier = Modifier
) {
    val viewModel: BrokenGridViewModel =
        viewModel(factory = BrokenGridViewModel.factory())

    val streets by viewModel.streets
        .collectAsStateWithLifecycle()

    val selectedId by viewModel.selectedId
        .collectAsStateWithLifecycle()

    val owner = LocalLifecycleOwner.current

    LaunchedEffect(owner, viewModel) {
        owner.lifecycle.repeatOnLifecycle(
            Lifecycle.State.STARTED
        ) {
            while (isActive) {
                delay(5000)
                viewModel.refresh(
                    viewModel.selectedId.value
                )
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(streets, key = { it.id }) { street ->
            StreetCell(
                street = street,
                selected = street.id == selectedId,
                onClick = {
                    viewModel.onSelect(street.id)
                }
            )
        }
    }
}

@Composable
private fun StreetCell(
    street: Street,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    if (selected)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        Color.Transparent
                )
                .padding(12.dp)
        ) {
            Text(
                street.name,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = stringResource(
                    R.string.walked_of,
                    "%.0f m".format(street.walkedMeters),
                    "%.0f m".format(street.meters)
                ),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}