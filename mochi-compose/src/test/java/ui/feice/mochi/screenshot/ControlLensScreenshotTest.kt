// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.lightColorScheme
import ui.feice.mochi.theme.mochiGlassMaterials

@RunWith(org.robolectric.RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ControlLensScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun setContent(content: @Composable () -> Unit) {
        rule.setContent {
            MochiTheme(
                colors = lightColorScheme(),
                materials = mochiGlassMaterials(),
                systemBarAppearance = false,
            ) {
                Box(Modifier.background(MochiTheme.colorScheme.surface).padding(24.dp)) { content() }
            }
        }
        rule.waitForIdle()
    }

    private fun capture(name: String) {
        rule.onRoot().captureRoboImage(
            "src/test/screenshots/$name.png",
            RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f)),
        )
    }

    @Test
    fun switchLensLight() {
        setContent { MochiSwitch(true, {}, Modifier.testTag("switch")) }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("switch").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(500)
        capture("control-lens-switch-light")
        rule.onNodeWithTag("switch").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
    }

    @Test
    fun sliderLensLight() {
        setContent { MochiSlider(0.4f, {}, Modifier.width(300.dp).testTag("slider")) }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("slider").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(500)
        capture("control-lens-slider-light")
        rule.onNodeWithTag("slider").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
    }

    @Test
    fun segmentedLensLight() {
        setContent {
            MochiSegmentedControl(
                0,
                {},
                persistentListOf("Day", "Week", "Month"),
                Modifier.width(300.dp).testTag("segmented"),
            )
        }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("segmented").performTouchInput {
            down(Offset(width / 6f, height / 2f))
        }
        rule.mainClock.advanceTimeBy(500)
        capture("control-lens-segmented-light")
        rule.onNodeWithTag("segmented").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
    }
}
