package org.piepmeyer.gauguin.benchmark.macro

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class ColdStartBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Before
    fun dismissNewUserDialog() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

        device.executeShellCommand(
            "am start -W -n org.piepmeyer.gauguin.benchmark/org.piepmeyer.gauguin.ui.main.MainActivity",
        )
        device.wait(Until.findObject(By.res("android", "button1")), 5_000)?.click()
        device.waitForIdle()
        device.pressHome()
    }

    @Test
    fun coldStart() =
        benchmarkRule.measureRepeated(
            packageName = "org.piepmeyer.gauguin.benchmark",
            metrics =
                listOf(
                    StartupTimingMetric(),
                    TraceSectionMetric("Gauguin: Load grid"),
                    TraceSectionMetric("Gauguin: Koin"),
                    TraceSectionMetric("Gauguin: Loading difficulties"),
                ),
            compilationMode = CompilationMode.Full(),
            startupMode = StartupMode.COLD,
            iterations = 10,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
        }
}
