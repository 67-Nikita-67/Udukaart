package ee.ut.udukaart

import kotlin.math.floor

data class ClusterPhoto(
    val id: Long,
    val latitude: Double,
    val longitude: Double
)

data class PhotoCluster(
    val latitude: Double,
    val longitude: Double,
    val members: List<ClusterPhoto>
) {
    val count: Int
        get() = members.size
}

data class ClusterResult(
    val singles: List<ClusterPhoto>,
    val clusters: List<PhotoCluster>
)

private fun gridCell(
    x: Double,
    y: Double,
    side: Double
): Pair<Int, Int> =
    floor(x / side).toInt() to
            floor(y / side).toInt()

private fun <T, K> bucketsOf(
    items: Iterable<T>,
    cellsOf: (T) -> Iterable<K>
): Map<K, List<T>> {

    val result =
        LinkedHashMap<K, MutableList<T>>()

    for (item in items) {

        for (cell in cellsOf(item)) {

            result.getOrPut(cell) {
                mutableListOf()
            }.add(item)
        }
    }

    return result
}

fun clusterPhotos(
    photos: List<ClusterPhoto>,
    zoom: Int,
    cellSize: Double = 80.0
): ClusterResult {

    require(zoom in 0..22)
    require(cellSize > 0)

    val buckets = bucketsOf(photos) { photo ->

        listOf(
            gridCell(
                lonToPixelX(
                    photo.longitude,
                    zoom
                ),
                latToPixelY(
                    photo.latitude,
                    zoom
                ),
                cellSize
            )
        )
    }

    val singles =
        mutableListOf<ClusterPhoto>()

    val clusters =
        mutableListOf<PhotoCluster>()

    for (members in buckets.values) {

        if (members.size == 1) {

            singles.add(
                members.single()
            )

        } else {

            clusters.add(
                PhotoCluster(
                    latitude =
                        members.map {
                            it.latitude
                        }.average(),

                    longitude =
                        members.map {
                            it.longitude
                        }.average(),

                    members = members
                )
            )
        }
    }

    return ClusterResult(
        singles,
        clusters
    )
}