package ee.ut.udukaart

import kotlin.math.ceil
import kotlin.math.roundToInt

data class CollageRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top
}

data class CollageLayout(
    val width: Int,
    val height: Int,
    val columns: Int,
    val cells: List<CollageRect>,
    val footerTop: Int
)

fun collageColumns(count: Int): Int =
    when {
        count <= 1 -> 1
        count <= 4 -> 2
        else -> 3
    }

fun calculateCollageLayout(
    count: Int,
    width: Int = 1080,
    height: Int = 1350,
    columns: Int = collageColumns(count),
    padding: Int = 24,
    gap: Int = 12,
    footerHeight: Int = 220
): CollageLayout {

    require(count in 1..9)
    require(columns in 1..count)
    require(padding >= 0)
    require(gap >= 0)

    val rows =
        ceil(
            count.toDouble() / columns
        ).toInt()

    val availableWidth =
        width - 2 * padding -
                (columns - 1) * gap

    val availableHeight =
        height - footerHeight -
                2 * padding -
                (rows - 1) * gap

    require(availableWidth >= columns)
    require(availableHeight >= rows)

    val cells =
        (0 until count).map { index ->

            val row =
                index / columns

            val column =
                index % columns

            val left =
                padding +
                        column * gap +
                        column * availableWidth /
                        columns

            val right =
                padding +
                        column * gap +
                        (column + 1) *
                        availableWidth / columns

            val top =
                padding +
                        row * gap +
                        row * availableHeight / rows

            val bottom =
                padding +
                        row * gap +
                        (row + 1) *
                        availableHeight / rows

            CollageRect(
                left,
                top,
                right,
                bottom
            )
        }

    return CollageLayout(
        width = width,
        height = height,
        columns = columns,
        cells = cells,
        footerTop = height - footerHeight
    )
}

fun centerCropRect(
    sourceWidth: Int,
    sourceHeight: Int,
    targetWidth: Int,
    targetHeight: Int
): CollageRect {

    require(sourceWidth > 0)
    require(sourceHeight > 0)
    require(targetWidth > 0)
    require(targetHeight > 0)

    val sourceRatio =
        sourceWidth.toDouble() /
                sourceHeight

    val targetRatio =
        targetWidth.toDouble() /
                targetHeight

    return if (
        sourceRatio > targetRatio
    ) {

        val croppedWidth =
            (sourceHeight * targetRatio)
                .roundToInt()
                .coerceIn(1, sourceWidth)

        val left =
            (sourceWidth - croppedWidth) / 2

        CollageRect(
            left,
            0,
            left + croppedWidth,
            sourceHeight
        )

    } else {

        val croppedHeight =
            (sourceWidth / targetRatio)
                .roundToInt()
                .coerceIn(1, sourceHeight)

        val top =
            (sourceHeight - croppedHeight) / 2

        CollageRect(
            0,
            top,
            sourceWidth,
            top + croppedHeight
        )
    }
}