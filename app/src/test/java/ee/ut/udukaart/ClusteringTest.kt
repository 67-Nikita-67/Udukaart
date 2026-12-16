package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class ClusteringTest {

    private val a =
        ClusterPhoto(1, 0.001, 0.001)

    private val b =
        ClusterPhoto(2, 0.001, 0.002)

    private val c =
        ClusterPhoto(3, 10.0, 10.0)

    @Test
    fun emptyInput() {

        val result =
            clusterPhotos(
                emptyList(),
                14
            )

        assertTrue(
            result.singles.isEmpty()
        )

        assertTrue(
            result.clusters.isEmpty()
        )
    }

    @Test
    fun onePhotoIsNotCluster() {

        val result =
            clusterPhotos(
                listOf(a),
                14
            )

        assertEquals(
            listOf(a),
            result.singles
        )

        assertTrue(
            result.clusters.isEmpty()
        )
    }

    @Test
    fun nearbyPhotosFormCluster() {

        val result =
            clusterPhotos(
                listOf(a, b),
                10
            )

        assertEquals(
            1,
            result.clusters.size
        )

        assertEquals(
            2,
            result.clusters.single().count
        )
    }

    @Test
    fun distantPhotosStaySeparate() {

        val result =
            clusterPhotos(
                listOf(a, c),
                14
            )

        assertEquals(
            2,
            result.singles.size
        )

        assertTrue(
            result.clusters.isEmpty()
        )
    }

    @Test
    fun zoomSeparatesCluster() {

        val before =
            clusterPhotos(
                listOf(a, b),
                10
            )

        val after =
            clusterPhotos(
                listOf(a, b),
                21
            )

        assertEquals(
            1,
            before.clusters.size
        )

        assertEquals(
            2,
            after.singles.size
        )
    }

    @Test
    fun centerIsAverage() {

        val cluster =
            clusterPhotos(
                listOf(a, b),
                10
            ).clusters.single()

        assertEquals(
            0.0015,
            cluster.longitude,
            0.000001
        )
    }

    @Test
    fun noPhotosLostOrDuplicated() {

        val photos =
            (1L..100L).map {

                ClusterPhoto(
                    it,
                    59.437 + it * 0.00001,
                    24.745 + it * 0.00001
                )
            }

        val result =
            clusterPhotos(
                photos,
                14
            )

        val restored =
            result.singles +
                    result.clusters.flatMap {
                        it.members
                    }

        assertEquals(
            photos.size,
            restored.size
        )

        assertEquals(
            photos.map { it.id }.toSet(),
            restored.map { it.id }.toSet()
        )
    }

    @Test
    fun deterministicResult() {

        val photos = listOf(a, b, c)

        assertEquals(
            clusterPhotos(photos, 14),
            clusterPhotos(photos, 14)
        )
    }
}