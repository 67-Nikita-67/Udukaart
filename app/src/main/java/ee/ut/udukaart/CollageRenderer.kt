package ee.ut.udukaart

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.provider.MediaStore
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun drawCityCoverage(
    canvas: Canvas,
    city: String,
    coveragePercent: Double,
    left: Float,
    baseline: Float,
    textSize: Float,
    lineStep: Float
) {

    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {

            color = Color.WHITE

            this.textSize = textSize

            isFakeBoldText = true
        }

    canvas.drawText(
        city,
        left,
        baseline,
        paint
    )

    canvas.drawText(
        "%.1f%%".format(coveragePercent),
        left,
        baseline + lineStep,
        paint
    )
}

suspend fun renderCollage(
    context: Context,
    images: List<Uri>,
    city: String,
    coveragePercent: Double,
    onProgress: (Int) -> Unit = {}
): Bitmap =
    withContext(Dispatchers.IO) {

        val layout =
            calculateCollageLayout(
                images.size
            )

        val output =
            Bitmap.createBitmap(
                layout.width,
                layout.height,
                Bitmap.Config.ARGB_8888
            )

        val canvas =
            Canvas(output)

        canvas.drawColor(
            Color.rgb(28, 32, 38)
        )

        val loader =
            ImageLoader.Builder(context)
                .build()

        val paint =
            Paint(
                Paint.ANTI_ALIAS_FLAG or
                        Paint.FILTER_BITMAP_FLAG
            )

        try {

            for (
            (index, uri) in images.withIndex()
            ) {

                val cell =
                    layout.cells[index]

                val request =
                    ImageRequest.Builder(context)
                        .data(uri)
                        .size(
                            cell.width,
                            cell.height
                        )
                        .scale(Scale.FILL)
                        .allowHardware(false)
                        .build()

                val result =
                    loader.execute(request)

                val drawable =
                    (result as? SuccessResult)
                        ?.drawable
                            as? BitmapDrawable
                        ?: error(
                            "Pilti ei saa avada"
                        )

                val bitmap =
                    drawable.bitmap

                val crop =
                    centerCropRect(
                        bitmap.width,
                        bitmap.height,
                        cell.width,
                        cell.height
                    )

                canvas.drawBitmap(
                    bitmap,

                    Rect(
                        crop.left,
                        crop.top,
                        crop.right,
                        crop.bottom
                    ),

                    Rect(
                        cell.left,
                        cell.top,
                        cell.right,
                        cell.bottom
                    ),

                    paint
                )

                withContext(
                    Dispatchers.Main
                ) {

                    onProgress(
                        (index + 1) *
                                100 / images.size
                    )
                }
            }

            drawCityCoverage(
                canvas = canvas,
                city = city,
                coveragePercent =
                    coveragePercent,
                left = 32f,
                baseline =
                    layout.footerTop + 72f,
                textSize = 56f,
                lineStep = 72f
            )

            output

        } catch (e: Exception) {

            output.recycle()

            throw e

        } finally {

            loader.shutdown()
        }
    }

suspend fun saveCollageToGallery(
    context: Context,
    bitmap: Bitmap
): Uri =
    withContext(Dispatchers.IO) {

        val resolver =
            context.contentResolver

        val values =
            ContentValues().apply {

                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "udukaart-${System.currentTimeMillis()}.png"
                )

                put(
                    MediaStore.Images.Media.MIME_TYPE,
                    "image/png"
                )

                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/Udukaart"
                )

                put(
                    MediaStore.Images.Media.IS_PENDING,
                    1
                )
            }

        val uri =
            resolver.insert(
                MediaStore.Images.Media
                    .EXTERNAL_CONTENT_URI,
                values
            ) ?: error(
                "Galerii kirje loomine ebaõnnestus"
            )

        try {

            val output =
                resolver.openOutputStream(uri)
                    ?: error(
                        "Faili avamine ebaõnnestus"
                    )

            output.use {

                check(
                    bitmap.compress(
                        Bitmap.CompressFormat.PNG,
                        100,
                        it
                    )
                )
            }

            val ready =
                ContentValues().apply {

                    put(
                        MediaStore.Images.Media.IS_PENDING,
                        0
                    )
                }

            resolver.update(
                uri,
                ready,
                null,
                null
            )

            uri

        } catch (e: Exception) {

            resolver.delete(
                uri,
                null,
                null
            )

            throw e
        }
    }