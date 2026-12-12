package ee.ut.udukaart
import org.junit.Test
import org.junit.Assert.*

class CacheTest {

    private val now = 1760000000000L

    @Test
    fun neverUpdatedNeedsRefresh() {
        assertTrue(
            needsRefresh(0L, now)
        )
    }

    @Test
    fun freshCacheDoesNotNeedRefresh() {
        val updated = now - 60_000L

        assertFalse(
            needsRefresh(updated, now)
        )
    }

    @Test
    fun oldCacheNeedsRefresh() {
        val updated =
            now - CACHE_MAX_AGE_MS - 1000L

        assertTrue(
            needsRefresh(updated, now)
        )
    }

    @Test
    fun exactAgeLimitNeedsRefresh() {
        val updated =
            now - CACHE_MAX_AGE_MS

        assertTrue(
            needsRefresh(updated, now)
        )
    }

    @Test
    fun cacheJustBelowLimitIsFresh() {
        val updated =
            now - CACHE_MAX_AGE_MS + 1L

        assertFalse(
            needsRefresh(updated, now)
        )
    }
}