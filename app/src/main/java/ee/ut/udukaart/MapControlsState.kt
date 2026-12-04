package ee.ut.udukaart

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable

class MapControlsState(
    selectedPhotoId: Long? = null,
    albumOpen: Boolean = false
) {
    var selectedPhotoId by mutableStateOf(selectedPhotoId)
        private set

    var albumOpen by mutableStateOf(albumOpen)
        private set

    fun onPhotoClick(id: Long) {
        selectedPhotoId = if (selectedPhotoId == id) null else id
    }

    fun openAlbum() {
        albumOpen = true
    }

    fun closeAlbum() {
        albumOpen = false
    }

    companion object {
        val Saver: Saver<MapControlsState, Any> = listSaver(
            save = {
                listOf(it.selectedPhotoId, it.albumOpen)
            },
            restore = {
                MapControlsState(
                    selectedPhotoId = it[0] as Long?,
                    albumOpen = it[1] as Boolean
                )
            }
        )
    }
}

@Composable
fun rememberMapControlsState(): MapControlsState {
    return rememberSaveable(saver = MapControlsState.Saver) {
        MapControlsState()
    }
}