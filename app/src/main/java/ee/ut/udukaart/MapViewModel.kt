package ee.ut.udukaart
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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
        SavedStateHandle(),
    private val coverage: (String) -> Flow<CoverageRow> =
        { flowOf(CoverageRow(0.0, 0.0)) }
) : ViewModel() {

    private val points = MutableStateFlow(0)

    private val counting: Flow<Unit> =
        location.points()
            .onEach {
                points.update { n -> n + 1 }
            }
            .map { }
            .onStart {
                emit(Unit)
            }

    private val message =
        MutableStateFlow<UserMessage?>(null)

    private val selectedPhotoId =
        savedState.getStateFlow<Long?>(
            "selectedPhotoId",
            null
        )

    private val mapPhotos = when (city) {
        "Tallinn" -> listOf(
            PhotoItem(1, "Pikk"),
            PhotoItem(2, "Lai"),
            PhotoItem(3, "Roosikrantsi")
        )

        "Tartu" -> sampleState.photos

        else -> emptyList()
    }

    private val data =
        combine(
            streets.streets(city),
            coverage(city)
        ) { list, row ->
            list to row
        }

    val uiState: StateFlow<MapScreenState> =
        combine(
            data,
            points,
            message,
            selectedPhotoId,
            counting
        ) { (list, row), n, msg, selected, _ ->

            MapScreenState.Ready(
                map = sampleState.copy(
                    city = city,
                    streets = list,
                    photos = mapPhotos,
                    selectedPhotoId = selected,
                    databaseCoveragePercent = row.percent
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

        val label = mapPhotos
            .firstOrNull { it.id == id }
            ?.label ?: return

        message.value = UserMessage(
            R.string.photo_selected,
            listOf(label)
        )
    }

    fun onMessageShown() {
        message.value = null
    }

    companion object {
        const val CITY = "Tallinn"

        val Factory = factory(CITY)

        fun factory(
            city: String
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app =
                        this[APPLICATION_KEY]
                                as UdukaartApplication

                    MapViewModel(
                        streets = app.container.streetRepository,
                        location = app.container.locationSource,
                        city = city,
                        savedState = createSavedStateHandle(),
                        coverage = app.container.streetDao::coverage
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

        fun factory(
            streetId: Long
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app =
                        this[APPLICATION_KEY]
                                as UdukaartApplication

                    StreetViewModel(
                        app.container.streetRepository,
                        streetId
                    )
                }
            }
    }
}