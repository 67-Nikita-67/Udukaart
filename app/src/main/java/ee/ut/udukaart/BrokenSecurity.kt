package ee.ut.udukaart

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

const val BACKUP_SPANS = "spans"

data class BackupSpan(
    val wayId: Long,
    val seq: Int,
    val fromM: Double,
    val toM: Double,
    val openedAtMillis: Long
) {
    val documentId: String
        get() = "$wayId-$seq-$openedAtMillis"

    fun fields(): Map<String, Any> =
        mapOf(
            "wayId" to wayId,
            "seq" to seq.toLong(),
            "fromM" to fromM,
            "toM" to toM,
            "openedAtMillis" to openedAtMillis
        )
}

interface BackupCloud {

    suspend fun put(
        uid: String,
        collection: String,
        id: String,
        fields: Map<String, Any>
    )

    suspend fun deleteAll(uid: String)
}

interface BackupConsent {

    suspend fun answer(): Boolean?

    suspend fun setAnswer(
        allowed: Boolean
    )
}

interface LocalHistory {

    suspend fun openedSpans(): List<BackupSpan>

    suspend fun points(): List<TrackPoint>
}

data class BackupSummary(
    val spanCount: Int,
    val newest: BackupSpan?
)

class CloudBackup(
    private val cloud: BackupCloud,
    private val consent: BackupConsent,
    private val local: LocalHistory,
    private val uid: () -> String?
) {

    private val mutex = Mutex()

    suspend fun backUpAll(): BackupSummary =
        mutex.withLock {

            val account = uid()
                ?: return@withLock BackupSummary(0, null)

            if (consent.answer() != true) {
                return@withLock BackupSummary(0, null)
            }

            val saved =
                mutableListOf<BackupSpan>()

            try {

                for (span in local.openedSpans()) {

                    if (consent.answer() != true) {
                        break
                    }

                    cloud.put(
                        account,
                        BACKUP_SPANS,
                        span.documentId,
                        span.fields()
                    )

                    saved.add(span)

                    if (consent.answer() != true) {
                        break
                    }
                }

                if (consent.answer() != true) {

                    BackupSummary(0, null)

                } else {

                    BackupSummary(
                        saved.size,
                        saved.maxByOrNull {
                            it.openedAtMillis
                        }
                    )
                }

            } finally {

                withContext(NonCancellable) {

                    if (consent.answer() != true) {
                        cloud.deleteAll(account)
                    }
                }
            }
        }

    suspend fun turnOff() {

        val account = uid()

        consent.setAnswer(false)

        mutex.withLock {

            if (account != null) {
                cloud.deleteAll(account)
            }
        }
    }
}