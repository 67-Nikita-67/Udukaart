package ee.ut.udukaart
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle

sealed interface MapScreenState {
    data object Loading : MapScreenState

    data class Error(
        @StringRes val message: Int
    ) : MapScreenState

    data class Ready(
        val map: MapUiState,
        val pointCount: Int,
        val message: UserMessage? = null
    ) : MapScreenState
}

class MapViewModel(
    private val streets: StreetRepository,
    private val location: LocationSource,
    private val city: String = CITY,
    private val savedState: SavedStateHandle =
        SavedStateHandle()
) : ViewModel() {

    private val points = MutableStateFlow(0)

    private val counting: Flow<Unit> =
        location.points()
            .onEach { points.update { n -> n + 1 } }
            .map { }
            .onStart { emit(Unit) }

    private val message = MutableStateFlow<UserMessage?>(null)

    private val selectedPhotoId =
        savedState.getStateFlow<Long?>("selectedPhotoId", null)

    val uiState: StateFlow<MapScreenState> =
        combine(
            streets.streets(city),
            points,
            message,
            selectedPhotoId,
            counting
        ) { list, n, msg, selected, _ ->
            MapScreenState.Ready(
                map = sampleState.copy(
                    city = city,
                    streets = list,
                    photos = if (city == "Tartu")
                        sampleState.photos
                    else
                        emptyList(),
                    selectedPhotoId = selected
                ),
                pointCount = n,
                message = msg
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MapScreenState.Loading
        )

    fun onPhotoClick(id: Long) {
        savedState["selectedPhotoId"] = id

        val label = sampleState.photos
            .firstOrNull { it.id == id }?.label ?: return

        message.value = UserMessage(
            R.string.photo_selected,
            listOf(label)
        )
    }

    fun onMessageShown() {
        message.value = null
    }

    companion object {
        const val CITY = "Tartu"

        val Factory = factory(CITY)

        fun factory(city: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app =
                        this[APPLICATION_KEY] as UdukaartApplication

                    MapViewModel(
                        streets = app.container.streetRepository,
                        location = app.container.locationSource,
                        city = city,
                        savedState = createSavedStateHandle()
                    )
                }
            }
    }
}

sealed interface StreetScreenState {
    data object Loading : StreetScreenState

    data object NotFound : StreetScreenState

    data class Ready(
        val street: Street
    ) : StreetScreenState
}

class StreetViewModel(
    private val repository: StreetRepository,
    private val streetId: Long
) : ViewModel() {

    private val _state =
        MutableStateFlow<StreetScreenState>(
            StreetScreenState.Loading
        )

    val state: StateFlow<StreetScreenState> =
        _state.asStateFlow()

    init {
        viewModelScope.launch {
            val street = repository.street(streetId)

            _state.value =
                if (street == null)
                    StreetScreenState.NotFound
                else
                    StreetScreenState.Ready(street)
        }
    }
    companion object {
        fun factory(streetId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app =
                        this[APPLICATION_KEY] as UdukaartApplication

                    StreetViewModel(
                        app.container.streetRepository,
                        streetId
                    )
                }
            }
    }
}