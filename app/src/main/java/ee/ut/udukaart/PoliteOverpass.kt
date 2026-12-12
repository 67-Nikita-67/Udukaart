package ee.ut.udukaart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.RequestBody
import retrofit2.HttpException
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

const val MAX_ATTEMPTS = 3

const val RETRY_TIMEOUT_MS = 60_000L

fun retryDelayMillis(
    code: Int?,
    attempt: Int,
    retryAfterMillis: Long? = null,
    jitterMillis: Long = 0L,
    remainingMillis: Long = RETRY_TIMEOUT_MS
): Long? {

    if (attempt !in 1 until MAX_ATTEMPTS) {
        return null
    }

    val retryable =
        code == null ||
                code == 429 ||
                code in 500..599

    if (!retryable) {
        return null
    }

    val calculated =
        2000L * (1L shl (attempt - 1)) +
                jitterMillis.coerceIn(0L, 1000L)

    val waiting =
        if (code == 429 && retryAfterMillis != null) {
            retryAfterMillis.coerceAtLeast(0L)
        } else {
            calculated
        }

    return if (waiting < remainingMillis) {
        waiting
    } else {
        null
    }
}

fun parseRetryAfter(
    value: String?,
    nowMillis: Long = System.currentTimeMillis()
): Long? {

    if (value == null) return null

    val seconds = value.trim().toLongOrNull()

    if (seconds != null) {
        return seconds
            .coerceIn(0L, Long.MAX_VALUE / 1000L) *
                1000L
    }

    return try {

        val time = ZonedDateTime.parse(
            value,
            DateTimeFormatter.RFC_1123_DATE_TIME
        ).toInstant().toEpochMilli()

        (time - nowMillis).coerceAtLeast(0L)

    } catch (e: java.time.DateTimeException) {
        null
    }
}

class PoliteOverpass(
    private val delegate: OverpassApi,

    private val sleeper: suspend (Long) -> Unit = {
        delay(it)
    },

    private val jitter: () -> Long = {
        Random.nextLong(0L, 1001L)
    },

    private val logger: (String) -> Unit = {}
) : OverpassApi {

    override suspend fun interpreter(
        query: RequestBody
    ): OverpassResponse {

        val started = System.nanoTime()

        var attempt = 1

        while (true) {

            currentCoroutineContext().ensureActive()

            logger(
                "Request attempt $attempt"
            )

            try {

                return delegate.interpreter(query)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                currentCoroutineContext().ensureActive()

                val code = when (e) {

                    is HttpException -> e.code()

                    is IOException -> null

                    else -> throw e
                }

                val retryAfter =
                    if (code == 429 && e is HttpException) {

                        parseRetryAfter(
                            e.response()
                                ?.headers()
                                ?.get("Retry-After")
                        )

                    } else {
                        null
                    }

                val elapsed =
                    (System.nanoTime() - started) /
                            1_000_000L

                val remaining =
                    RETRY_TIMEOUT_MS - elapsed

                val waiting = retryDelayMillis(
                    code = code,
                    attempt = attempt,
                    retryAfterMillis = retryAfter,
                    jitterMillis = jitter(),
                    remainingMillis = remaining
                ) ?: throw e

                logger(
                    "Retry after $waiting ms, " +
                            "HTTP=${code ?: "connection"}"
                )

                sleeper(waiting)

                currentCoroutineContext().ensureActive()

                attempt++
            }
        }
    }
}