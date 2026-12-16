package ee.ut.udukaart

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SharedImportSummary(
    val imported: Int,
    val failed: Int
)

suspend fun importSharedPhotos(
    context: Context,
    addresses: List<String>
): SharedImportSummary =
    withContext(Dispatchers.IO) {

        val application =
            context.applicationContext
                    as UdukaartApplication

        val database =
            application.container.database

        val library = PhotoLibrary(
            context.applicationContext,
            RoomPhotoRows(
                database.photoDao()
            )
        )

        var imported = 0
        var failed = 0

        for (address in addresses) {

            try {

                val uri = Uri.parse(address)

                library.addPicked(
                    uri,
                    System.currentTimeMillis()
                )

                imported++

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                failed++
            }
        }

        SharedImportSummary(
            imported,
            failed
        )
    }