package ee.ut.udukaart
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

sealed interface SharedMapEvent {
    data class PhotoMissing(
        val photoId: Long
    ) : SharedMapEvent
}

class SharedMapViewModel(
    city: String,
    photoId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(
        sharedMapState(city, photoId)
    )

    val state: StateFlow<MapUiState> =
        _state.asStateFlow()

    private val _events =
        Channel<SharedMapEvent>(Channel.BUFFERED)

    val events: Flow<SharedMapEvent> =
        _events.receiveAsFlow()

    init {
        if (
            photoId != null &&
            _state.value.photos.none { it.id == photoId }
        ) {
            _events.trySend(
                SharedMapEvent.PhotoMissing(photoId)
            )
        }
    }
    fun onPhotoClick(id: Long) {
        _state.update {
            it.copy(selectedPhotoId = id)
        }
    }

    companion object {
        fun factory(
            city: String,
            photoId: Long?
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SharedMapViewModel(city, photoId)
                }
            }
    }
}