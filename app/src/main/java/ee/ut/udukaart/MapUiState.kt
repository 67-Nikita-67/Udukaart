package ee.ut.udukaart

import androidx.annotation.StringRes

data class Street(
    val id: Long,
    val name: String,
    val city: String,
    val meters: Double,
    val walkedMeters: Double
) {
    val fullyWalked: Boolean
        get() = walkedMeters >= meters
}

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
    val minAccuracy: Float
) {
    val totalMeters: Double
        get() = streets.sumOf { it.meters }

    val walkedMeters: Double
        get() = streets.sumOf { it.walkedMeters }

    val coveragePercent: Double
        get() = if (totalMeters == 0.0) 0.0
        else 100.0 * walkedMeters / totalMeters
}

val sampleStreets = listOf(
    Street(1, "Rüütli", "Tartu", 210.0, 210.0),
    Street(2, "Küüni", "Tartu", 260.0, 150.0),
    Street(3, "Lai", "Tartu", 420.0, 0.0),
    Street(4, "Vabaduse pst", "Tartu", 800.0, 600.0),
    Street(5, "Viru", "Tallinn", 540.0, 540.0),
    Street(6, "Pärnu mnt", "Tallinn", 1200.0, 300.0)
)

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