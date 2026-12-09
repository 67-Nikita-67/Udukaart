package ee.ut.udukaart

import androidx.annotation.StringRes

data class PhotoItem(
    val id: Long,
    val label: String
)

sealed interface StreetListState {
    data object Loading : StreetListState
    data class Empty(@StringRes val reason: Int) : StreetListState
    data class Ready(val streets: List<Street>) : StreetListState
}

data class MapUiState(
    val city: String,
    val streets: List<Street>,
    val photos: List<PhotoItem>,
    val selectedPhotoId: Long?,
    val minAccuracy: Float,
    val databaseCoveragePercent: Double? = null
) {
    val totalMeters: Double
        get() = streets.sumOf { it.meters }

    val walkedMeters: Double
        get() = streets.sumOf { it.walkedMeters }

    val coveragePercent: Double
        get() = databaseCoveragePercent
            ?: if (totalMeters <= 0.0) {
                0.0
            } else {
                floorToTenth(
                    100.0 * walkedMeters / totalMeters
                )
            }
}

val sampleState = MapUiState(
    city = "Tartu",
    streets = sampleStreets.filter { it.city == "Tartu" },
    photos = listOf(
        PhotoItem(1, "Rüütli"),
        PhotoItem(2, "Küüni"),
        PhotoItem(3, "Vabaduse pst")
    ),
    selectedPhotoId = null,
    minAccuracy = 30f
)

val emptyState = MapUiState(
    city = "Narva",
    streets = emptyList(),
    photos = emptyList(),
    selectedPhotoId = null,
    minAccuracy = 30f
)