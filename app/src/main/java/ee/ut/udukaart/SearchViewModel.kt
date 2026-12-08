package ee.ut.udukaart
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*

sealed interface SearchScreenState {
    val query: String
    data class Empty(
        override val query: String
    ) : SearchScreenState

    data class Ready(
        override val query: String,
        val streets: List<Street>
    ) : SearchScreenState
}
class SearchViewModel(
    repository: StreetRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val query =
        savedState.getStateFlow("query", "")

    val uiState: StateFlow<SearchScreenState> =
        combine(
            query,
            repository.streets(MapViewModel.CITY)
        ) { text, streets ->

            val result = streets.filter {
                it.name.contains(
                    text.trim(),
                    ignoreCase = true
                )
            }
            val state: SearchScreenState =
                if (text.isBlank() || result.isEmpty()) {
                    SearchScreenState.Empty(text)
                } else {
                    SearchScreenState.Ready(text, result)
                }

            state
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            SearchScreenState.Empty(query.value)
        )

    fun onQueryChange(text: String) {
        savedState["query"] = text
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app =
                    this[APPLICATION_KEY] as UdukaartApplication

                SearchViewModel(
                    repository = app.container.streetRepository,
                    savedState = createSavedStateHandle()
                )
            }
        }
    }
}