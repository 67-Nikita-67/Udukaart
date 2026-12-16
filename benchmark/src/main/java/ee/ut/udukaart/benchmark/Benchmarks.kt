package ee.ut.udukaart.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PACKAGE_NAME =
    "ee.ut.udukaart"

@RunWith(AndroidJUnit4::class)
class Benchmarks {

    @get:Rule
    val rule =
        MacrobenchmarkRule()

    @Test
    fun coldStartupBefore() {

        startup(
            startupMode = StartupMode.COLD,

            compilationMode =
                CompilationMode.None()
        )
    }

    @Test
    fun warmStartupBefore() {

        startup(
            startupMode = StartupMode.WARM,

            compilationMode =
                CompilationMode.None()
        )
    }

    @Test
    fun coldStartupWithProfile() {

        startup(
            startupMode = StartupMode.COLD,

            compilationMode =
                CompilationMode.Partial(
                    baselineProfileMode =
                        BaselineProfileMode.Require
                )
        )
    }

    @Test
    fun warmStartupWithProfile() {

        startup(
            startupMode = StartupMode.WARM,

            compilationMode =
                CompilationMode.Partial(
                    baselineProfileMode =
                        BaselineProfileMode.Require
                )
        )
    }

    private fun startup(
        startupMode: StartupMode,
        compilationMode: CompilationMode
    ) {

        rule.measureRepeated(

            packageName = PACKAGE_NAME,

            metrics = listOf(
                StartupTimingMetric()
            ),

            compilationMode =
                compilationMode,

            startupMode = startupMode,

            iterations = 10,

            setupBlock = {

                pressHome()
            }

        ) {

            startActivityAndWait()
        }
    }

    @Test
    fun scrollingBefore() {

        scrolling(
            CompilationMode.None()
        )
    }

    @Test
    fun scrollingWithProfile() {

        scrolling(

            CompilationMode.Partial(

                baselineProfileMode =
                    BaselineProfileMode.Require
            )
        )
    }

    private fun scrolling(
        compilationMode: CompilationMode
    ) {

        rule.measureRepeated(

            packageName = PACKAGE_NAME,

            metrics = listOf(
                FrameTimingMetric()
            ),

            compilationMode =
                compilationMode,

            iterations = 10,

            setupBlock = {

                pressHome()

                startActivityAndWait()

                val streets =

                    device.findObject(
                        By.text("Streets")
                    )

                        ?: device.findObject(
                            By.text("Tänavad")
                        )

                        ?: device.findObject(
                            By.text("Улицы")
                        )

                checkNotNull(streets) {

                    "Street tab was not found"
                }

                streets.click()

                val ready = device.wait(
                    Until.hasObject(
                        By.scrollable(true)
                    ),
                    10_000
                )

                check(ready) {

                    "Scrollable street list was not found"
                }
            }

        ) {

            val list =
                device.findObject(
                    By.scrollable(true)
                )

            checkNotNull(list) {

                "Street list was not found"
            }

            repeat(3) {

                list.fling(
                    Direction.DOWN
                )

                device.waitForIdle()
            }

            repeat(3) {

                list.fling(
                    Direction.UP
                )

                device.waitForIdle()
            }
        }
    }
}