package ee.ut.udukaart

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    application = Application::class,
    qualifiers = "et-rEE"
)
class AccessibleScreensTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun backButtonHasDescription() {

        var clicked = false

        rule.setContent {

            UdukaartTheme {

                AccessibleBackButton(
                    onClick = {
                        clicked = true
                    }
                )
            }
        }

        rule.onNodeWithContentDescription(
            "Tagasi"
        )
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        rule.runOnIdle {

            assertTrue(clicked)
        }
    }

    @Test
    fun albumButtonHasText() {

        var clicked = false

        rule.setContent {

            UdukaartTheme {

                AccessibleAlbumButton(
                    onClick = {
                        clicked = true
                    }
                )
            }
        }

        rule.onNodeWithText("Ava album")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        rule.runOnIdle {

            assertTrue(clicked)
        }
    }

    @Test
    fun decorativeIconHasNoDescription() {

        rule.setContent {

            UdukaartTheme {

                AccessibleAlbumButton(
                    onClick = {}
                )
            }
        }

        rule.onAllNodes(
            SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics
                    .SemanticsProperties.ContentDescription
            ),
            useUnmergedTree = true
        ).assertCountEquals(0)
    }

    @Test
    fun coverageUsesEstonianLocale() {

        rule.setContent {

            UdukaartTheme {

                AccessibleCoverage(
                    city = "Tallinn",
                    percent = 33.1
                )
            }
        }

        rule.onNodeWithText("Tallinn")
            .assertIsDisplayed()

        rule.onNodeWithText(
            "Avastatud: 33,1%"
        ).assertIsDisplayed()
    }

    @Test
    fun estonianPhotoCount() {

        rule.setContent {

            UdukaartTheme {

                Column {

                    AccessiblePhotoCount(1)

                    AccessiblePhotoCount(5)
                }
            }
        }

        rule.onNodeWithText("1 foto")
            .assertIsDisplayed()

        rule.onNodeWithText("5 fotot")
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ru-rRU")
    fun russianPhotoCount() {

        rule.setContent {

            UdukaartTheme {

                Column {

                    AccessiblePhotoCount(1)

                    AccessiblePhotoCount(3)

                    AccessiblePhotoCount(5)

                    AccessiblePhotoCount(21)
                }
            }
        }

        rule.onNodeWithText("1 фотография")
            .assertIsDisplayed()

        rule.onNodeWithText("3 фотографии")
            .assertIsDisplayed()

        rule.onNodeWithText("5 фотографий")
            .assertIsDisplayed()

        rule.onNodeWithText("21 фотография")
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ru-rRU")
    fun russianGpsCount() {

        rule.setContent {

            UdukaartTheme {

                Column {

                    AccessibleGpsCount(1)

                    AccessibleGpsCount(3)

                    AccessibleGpsCount(5)

                    AccessibleGpsCount(21)
                }
            }
        }

        rule.onNodeWithText("1 GPS-точка")
            .assertIsDisplayed()

        rule.onNodeWithText("3 GPS-точки")
            .assertIsDisplayed()

        rule.onNodeWithText("5 GPS-точек")
            .assertIsDisplayed()

        rule.onNodeWithText("21 GPS-точка")
            .assertIsDisplayed()
    }

    @Test
    fun estonianPluralResources() {

        val context =
            ApplicationProvider
                .getApplicationContext<Context>()

        assertEquals(
            "1 foto",
            context.resources.getQuantityString(
                R.plurals.c15_photo_count,
                1,
                1
            )
        )

        assertEquals(
            "21 fotot",
            context.resources.getQuantityString(
                R.plurals.c15_photo_count,
                21,
                21
            )
        )
    }
}