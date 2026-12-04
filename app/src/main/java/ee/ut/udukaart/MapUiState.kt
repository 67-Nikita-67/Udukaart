package ee.ut.udukaart

data class MapUiState(
    val city: String,
    val walkedMeters: Double,
    val totalMeters: Double,
    val photos: List<PhotoItem>,
    val selectedPhotoId: Long?
) {
    val coveragePercent: Double
        get() = if (totalMeters == 0.0) 0.0
        else 100.0 * walkedMeters / totalMeters
}
data class PhotoItem(
    val id: Long,
    val label: String
)

val sampleState = MapUiState(
    city = "Tartu",
    walkedMeters = 960.0,
    totalMeters = 1690.0,
    photos = listOf(
        PhotoItem(1, "Rüütli"),
        PhotoItem(2, "Küüni"),
        PhotoItem(3, "Vabaduse pst")
    ),
    selectedPhotoId = null
)

val emptyState = MapUiState(
    city = "Narva",
    walkedMeters = 0.0,
    totalMeters = 0.0,
    photos = emptyList(),
    selectedPhotoId = null
)