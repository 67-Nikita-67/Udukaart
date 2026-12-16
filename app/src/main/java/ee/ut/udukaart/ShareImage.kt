package ee.ut.udukaart

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

suspend fun writeShareFile(
    context: Context,
    bitmap: Bitmap,
    name: String
): File =
    withContext(Dispatchers.IO) {

        require(
            File(name).name == name
        )

        val file =
            File(
                PhotoStore(context)
                    .shareDir(),
                name
            )

        file.outputStream().use {

            check(
                bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    it
                )
            )
        }

        file
    }

fun shareImage(
    context: Context,
    file: File,
    mimeType: String = "image/png"
) {

    val uri =
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

    val intent =
        Intent(Intent.ACTION_SEND).apply {

            type = mimeType

            putExtra(
                Intent.EXTRA_STREAM,
                uri
            )

            clipData =
                ClipData.newRawUri(
                    "Udukaart",
                    uri
                )

            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

    context.startActivity(
        Intent.createChooser(
            intent,
            null
        )
    )
}