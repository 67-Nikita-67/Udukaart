package ee.ut.udukaart
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class StreetRepositoryTest {

    @Test
    fun emptyRepositoryReturnsNullForUnknownId() {
        runBlocking {
            val repository: StreetRepository =
                EmptyStreetRepository()

            assertNull(repository.street(1))
        }
    }

    @Test
    fun emptyRepositoryReturnsEmptyList() {
        runBlocking {
            val repository: StreetRepository =
                EmptyStreetRepository()

            assertTrue(
                repository.streets("Tartu")
                    .first()
                    .isEmpty()
            )
        }
    }

    @Test
    fun failingRepositoryThrowsException() {
        runBlocking {
            val repository: StreetRepository =
                FailingStreetRepository()

            try {
                repository.street(1)

                fail("Expected IllegalStateException")

            } catch (e: IllegalStateException) {
                assertEquals(
                    "Repository unavailable",
                    e.message
                )
            }
        }
    }

    @Test
    fun fakeRepositoryReturnsCorrectStreet() {
        runBlocking {
            val repository: StreetRepository =
                FakeStreetRepository()

            val street = repository.street(2)

            assertEquals(
                "Küüni",
                street?.name
            )
        }
    }

    @Test
    fun fakeRepositoryReturnsNullForUnknownId() {
        runBlocking {
            val repository: StreetRepository =
                FakeStreetRepository()

            assertNull(
                repository.street(999)
            )
        }
    }
}