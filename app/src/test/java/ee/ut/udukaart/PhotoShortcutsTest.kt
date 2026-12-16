package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class PhotoShortcutsTest {

    private val shortcuts =
        shortcutDefinitions(
            albumLabel = "Album",
            mapLabel = "Kaart",
            districtLabel = "Linnaosa: Kesklinn",
            city = "Tallinn",
            district = "Kesklinn"
        )

    @Test
    fun threeShortcuts() {

        assertEquals(
            3,
            shortcuts.size
        )
    }

    @Test
    fun albumShortcut() {

        val shortcut =
            shortcuts.first {
                it.id == "album"
            }

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Album
            ),
            parseDeepLink(shortcut.link)
        )
    }

    @Test
    fun mapShortcut() {

        val shortcut =
            shortcuts.first {
                it.id == "map"
            }

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Map
            ),
            parseDeepLink(shortcut.link)
        )
    }

    @Test
    fun districtShortcut() {

        val shortcut =
            shortcuts.first {
                it.id == "district"
            }

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.District(
                    "Tallinn",
                    "Kesklinn"
                )
            ),
            parseDeepLink(shortcut.link)
        )
    }

    @Test
    fun districtLabelContainsName() {

        val shortcut =
            shortcuts.first {
                it.id == "district"
            }

        assertTrue(
            shortcut.label.contains(
                "Kesklinn"
            )
        )
    }
}