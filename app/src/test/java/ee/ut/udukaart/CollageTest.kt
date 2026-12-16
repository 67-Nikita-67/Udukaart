package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class CollageTest {

    @Test
    fun onePhoto() {

        val layout =
            calculateCollageLayout(1)

        assertEquals(
            1,
            layout.columns
        )

        assertEquals(
            1,
            layout.cells.size
        )
    }

    @Test
    fun fourPhotos() {

        val layout =
            calculateCollageLayout(4)

        assertEquals(
            2,
            layout.columns
        )

        assertEquals(
            4,
            layout.cells.size
        )
    }

    @Test
    fun ninePhotos() {

        val layout =
            calculateCollageLayout(9)

        assertEquals(
            3,
            layout.columns
        )

        assertEquals(
            9,
            layout.cells.size
        )
    }

    @Test
    fun fixedOutputSize() {

        val layout =
            calculateCollageLayout(9)

        assertEquals(1080, layout.width)
        assertEquals(1350, layout.height)
    }

    @Test
    fun cellsFitExactly() {

        val layout =
            calculateCollageLayout(4)

        assertEquals(
            24,
            layout.cells[0].left
        )

        assertEquals(
            1056,
            layout.cells[1].right
        )

        assertEquals(
            12,
            layout.cells[1].left -
                    layout.cells[0].right
        )
    }

    @Test
    fun incompleteLastRow() {

        val layout =
            calculateCollageLayout(5)

        assertEquals(
            5,
            layout.cells.size
        )
    }

    @Test
    fun landscapeCenterCrop() {

        val crop =
            centerCropRect(
                4000,
                3000,
                300,
                300
            )

        assertEquals(
            500,
            crop.left
        )

        assertEquals(
            3500,
            crop.right
        )

        assertEquals(
            3000,
            crop.width
        )
    }

    @Test
    fun portraitCenterCrop() {

        val crop =
            centerCropRect(
                3000,
                4000,
                300,
                300
            )

        assertEquals(
            500,
            crop.top
        )

        assertEquals(
            3500,
            crop.bottom
        )
    }

    @Test
    fun sameAspectRatio() {

        assertEquals(
            CollageRect(
                0, 0, 400, 300
            ),

            centerCropRect(
                400,
                300,
                800,
                600
            )
        )
    }
}