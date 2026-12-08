package ee.ut.udukaart
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*

sealed interface AlbumScreenState {

    data object Loading : AlbumScreenState

    data class Empty(
        val reason: Int
    ) : AlbumScreenState

    data class Error(
        val message: String
    ) : AlbumScreenState

    data class Ready(
        val photos: List<PhotoItem>,
        val message: UserMessage? = null
    ) : AlbumScreenState
}

class AlbumViewModel(
    repository: PhotoRepository
) : ViewModel() {

    private val message =
        MutableStateFlow<UserMessage?>(null)

    val uiState: StateFlow<AlbumScreenState> =
        combine(
            repository.photos(),
            message
        ) { photos, notice ->

            val result: AlbumScreenState =
                if (photos.isEmpty()) {
                    AlbumScreenState.Empty(
                        R.string.no_photos
                    )
                } else {
                    AlbumScreenState.Ready(
                        photos,
                        notice
                    )
                }

            result

        }.catch { e ->
            emit(
                AlbumScreenState.Error(
                    e.message.orEmpty()
                )
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AlbumScreenState.Loading
        )

    fun onPhotoClick(photo: PhotoItem) {
        message.value = UserMessage(
            R.string.photo_selected,
            listOf(photo.label)
        )
    }
    fun onMessageShown() {
        message.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app =
                    this[APPLICATION_KEY] as UdukaartApplication

                AlbumViewModel(
                    app.container.photoRepository
                )
            }
        }
    }
}