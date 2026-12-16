package ee.ut.udukaart

import java.io.InputStream
import java.io.FilterInputStream
import java.io.IOException
import java.time.Instant
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import javax.crypto.Cipher

const val MOVE_MAX_BYTES =
    25L * 1024 * 1024

const val MOVE_MAX_RECORDS =
    100_000

data class MoveSegmentKey(
    val wayId: Long,
    val seq: Int
)

data class MoveNetworkSegment(
    val id: Long,
    val lengthMeters: Double
)

sealed interface MoveRejection {

    data object TooLarge :
        MoveRejection

    data object EmptyFile :
        MoveRejection

    data object TooManyRecords :
        MoveRejection

    data object WrongCity :
        MoveRejection

    data object WrongVersion :
        MoveRejection

    data class InvalidField(
        val record: Int,
        val field: String
    ) : MoveRejection

    data class InvalidStructure(
        val record: Int
    ) : MoveRejection
}

data class ValidatedMove(
    val city: String,
    val spans: List<MovedSpan>,
    val points: List<TrackPoint>
)

sealed interface MoveReadResult {

    data class Accepted(
        val data: ValidatedMove
    ) : MoveReadResult

    data class Rejected(
        val reason: MoveRejection
    ) : MoveReadResult
}

private class MoveException(
    val reason: MoveRejection
) : RuntimeException()

private class SizeLimitException :
    IOException()

private class LimitedMoveInput(
    source: InputStream
) : FilterInputStream(source) {

    private var total = 0L

    private fun count(n: Int) {

        if (n > 0) {

            total += n

            if (total > MOVE_MAX_BYTES) {
                throw SizeLimitException()
            }
        }
    }

    override fun read(): Int {

        val value = super.read()

        if (value >= 0) count(1)

        return value
    }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int
    ): Int {

        val value = super.read(b, off, len)

        count(value)

        return value
    }
}

fun readMoveFile(
    size: Long,
    openInput: () -> InputStream,
    expectedCity: String,
    network: Map<
            MoveSegmentKey,
            MoveNetworkSegment
            >,
    nowMillis: Long =
        System.currentTimeMillis(),
    maxRecords: Int =
        MOVE_MAX_RECORDS
): MoveReadResult {

    if (size <= 0) {
        return MoveReadResult.Rejected(
            MoveRejection.EmptyFile
        )
    }

    if (size > MOVE_MAX_BYTES) {
        return MoveReadResult.Rejected(
            MoveRejection.TooLarge
        )
    }

    val spans =
        mutableListOf<MovedSpan>()

    val points =
        mutableListOf<TrackPoint>()

    val seen =
        mutableMapOf<
                MoveSegmentKey,
                MutableList<MovedSpan>
                >()

    var record = 0

    try {

        LimitedMoveInput(
            openInput()
        ).use { input ->

            val parser =
                XmlPullParserFactory
                    .newInstance()
                    .newPullParser()

            parser.setFeature(
                XmlPullParser.FEATURE_PROCESS_DOCDECL,
                false
            )

            parser.setInput(input, null)

            fun invalid(field: String): Nothing {

                throw MoveException(
                    MoveRejection.InvalidField(
                        record,
                        field
                    )
                )
            }

            fun structure(): Nothing {

                throw MoveException(
                    MoveRejection.InvalidStructure(
                        record
                    )
                )
            }

            fun attr(name: String): String =
                parser.getAttributeValue(
                    null,
                    name
                ) ?: invalid(name)

            fun number(name: String): Double {

                val value =
                    attr(name).toDoubleOrNull()
                        ?: invalid(name)

                if (!value.isFinite()) {
                    invalid(name)
                }

                return value
            }

            fun time(name: String): Long {

                val value = try {

                    Instant.parse(
                        attr(name)
                    ).toEpochMilli()

                } catch (e: Exception) {

                    invalid(name)
                }

                if (
                    value < 315964800000L ||
                    value > nowMillis
                ) {
                    invalid(name)
                }

                return value
            }

            var rootFound = false
            var rootClosed = false

            while (
                parser.eventType !=
                XmlPullParser.END_DOCUMENT
            ) {

                when (parser.eventType) {

                    XmlPullParser.DOCDECL,
                    XmlPullParser.ENTITY_REF ->
                        structure()

                    XmlPullParser.START_TAG -> {

                        if (parser.depth == 1) {

                            if (
                                rootFound ||
                                parser.name != MOVE_FORMAT
                            ) {
                                structure()
                            }

                            rootFound = true

                            if (
                                attr("version") !=
                                MOVE_VERSION.toString()
                            ) {

                                throw MoveException(
                                    MoveRejection.WrongVersion
                                )
                            }

                            if (
                                attr("city") != expectedCity
                            ) {

                                throw MoveException(
                                    MoveRejection.WrongCity
                                )
                            }

                            time("createdAt")

                        } else {

                            record++

                            if (record > maxRecords) {

                                throw MoveException(
                                    MoveRejection.TooManyRecords
                                )
                            }

                            if (
                                parser.depth != 2 ||
                                !rootFound ||
                                rootClosed
                            ) {
                                structure()
                            }

                            when (parser.name) {

                                "span" -> {

                                    val wayId =
                                        attr("wayId")
                                            .toLongOrNull()
                                            ?: invalid("wayId")

                                    val seq =
                                        attr("seq")
                                            .toIntOrNull()
                                            ?: invalid("seq")

                                    val key =
                                        MoveSegmentKey(
                                            wayId, seq
                                        )

                                    val segment =
                                        network[key]
                                            ?: invalid("segment")

                                    val length =
                                        number("length")

                                    if (
                                        kotlin.math.abs(
                                            length -
                                                    segment.lengthMeters
                                        ) > 0.02
                                    ) {
                                        invalid("length")
                                    }

                                    val from =
                                        number("fromM")

                                    val to =
                                        number("toM")

                                    if (
                                        from < 0 ||
                                        to <= from ||
                                        to > segment.lengthMeters
                                    ) {
                                        invalid("meters")
                                    }

                                    val existing =
                                        seen.getOrPut(key) {
                                            mutableListOf()
                                        }

                                    if (
                                        existing.any {

                                            it.fromM < to &&
                                                    from < it.toM
                                        }
                                    ) {
                                        invalid("overlap")
                                    }

                                    val span = MovedSpan(
                                        wayId,
                                        seq,
                                        length,
                                        from,
                                        to,
                                        time("openedAt")
                                    )

                                    existing.add(span)

                                    spans.add(span)
                                }

                                "point" -> {

                                    val lat = number("lat")
                                    val lon = number("lon")

                                    if (lat !in -90.0..90.0) {
                                        invalid("lat")
                                    }

                                    if (lon !in -180.0..180.0) {
                                        invalid("lon")
                                    }

                                    points.add(

                                        TrackPoint(
                                            latitude = lat,
                                            longitude = lon,
                                            accuracyMeters = 0f,
                                            timeMillis = time("time")
                                        )
                                    )
                                }

                                else -> structure()
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {

                        if (parser.depth == 1) {
                            rootClosed = true
                        }
                    }

                    XmlPullParser.TEXT,
                    XmlPullParser.CDSECT -> {

                        if (
                            !parser.text.isNullOrBlank()
                        ) {
                            structure()
                        }
                    }
                }

                parser.nextToken()
            }

            if (!rootFound || !rootClosed) {
                structure()
            }
        }

        return MoveReadResult.Accepted(
            ValidatedMove(
                expectedCity,
                spans,
                points
            )
        )

    } catch (e: MoveException) {

        return MoveReadResult.Rejected(
            e.reason
        )

    } catch (e: SizeLimitException) {

        return MoveReadResult.Rejected(
            MoveRejection.TooLarge
        )

    } catch (e: Exception) {

        return MoveReadResult.Rejected(
            MoveRejection.InvalidStructure(
                record
            )
        )
    }
}

enum class MoveLockState {
    READY,
    UNSUPPORTED,
    TEMPORARILY_DOWN,
    NOT_ENROLLED,
    NEEDS_REENROLLMENT
}

sealed interface MoveAuthOutcome {

    data class Unlocked(
        val cipher: Cipher?
    ) : MoveAuthOutcome

    data object Cancelled :
        MoveAuthOutcome

    data object Failed :
        MoveAuthOutcome
}

interface MoveLock {

    fun state(): MoveLockState

    suspend fun authenticate():
            MoveAuthOutcome
}

interface MoveStore {

    suspend fun restoreAtomically(
        data: ValidatedMove,
        sealedArchive: ByteArray
    )
}

enum class MoveRestoreResult {
    RESTORED,
    LOCK_UNAVAILABLE,
    AUTH_CANCELLED,
    AUTH_FAILED,
    INVALID_CIPHER,
    STORAGE_FAILED
}

suspend fun restoreMove(
    data: ValidatedMove,
    lock: MoveLock,
    store: MoveStore
): MoveRestoreResult {

    if (lock.state() != MoveLockState.READY) {

        return MoveRestoreResult.LOCK_UNAVAILABLE
    }

    val outcome = lock.authenticate()

    val cipher = when (outcome) {

        MoveAuthOutcome.Cancelled ->
            return MoveRestoreResult.AUTH_CANCELLED

        MoveAuthOutcome.Failed ->
            return MoveRestoreResult.AUTH_FAILED

        is MoveAuthOutcome.Unlocked ->
            outcome.cipher
                ?: return MoveRestoreResult.INVALID_CIPHER
    }

    val archive = try {

        val plain = data.points
            .joinToString("\n") {

                "${it.latitude},${it.longitude}"
            }.toByteArray(Charsets.UTF_8)

        packBlob(
            cipher.iv,
            cipher.doFinal(plain)
        )

    } catch (e: Exception) {

        return MoveRestoreResult.INVALID_CIPHER
    }

    return try {

        store.restoreAtomically(
            data,
            archive
        )

        MoveRestoreResult.RESTORED

    } catch (e: kotlinx.coroutines.CancellationException) {

        throw e

    } catch (e: Exception) {

        MoveRestoreResult.STORAGE_FAILED
    }
}