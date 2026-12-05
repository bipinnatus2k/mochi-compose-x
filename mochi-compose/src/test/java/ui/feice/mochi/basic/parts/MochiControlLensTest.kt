// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic.parts

import org.junit.Assert.assertEquals
import org.junit.Test

class MochiControlLensTest {
    @Test
    fun switchThumbUsesNativeLiftRatios() {
        val resting = controlLensSize(MochiControlLensStyle.SwitchThumb, 38f, 24f, 0f, 1f)
        val lifted = controlLensSize(MochiControlLensStyle.SwitchThumb, 38f, 24f, 1f, 1f)

        assertEquals(38f, resting.width, 0f)
        assertEquals(24f, resting.height, 0f)
        assertEquals(38f * (58f / 37f), lifted.width, 0.0001f)
        assertEquals(24f * (38.333333f / 24f), lifted.height, 0.0001f)
    }

    @Test
    fun sliderThumbGrowsByFiftyFivePercent() {
        val lifted = controlLensSize(MochiControlLensStyle.SliderThumb, 38f, 24f, 1f, 1f)

        assertEquals(38f * 1.55f, lifted.width, 0.0001f)
        assertEquals(24f * 1.55f, lifted.height, 0.0001f)
    }

    @Test
    fun segmentedIndicatorAddsDensityAwareMarginsAndClampsProgress() {
        val lifted = controlLensSize(MochiControlLensStyle.SegmentedIndicator, 80f, 32f, 1f, 2f)
        val clamped = controlLensSize(MochiControlLensStyle.SegmentedIndicator, 80f, 32f, 2f, 2f)

        assertEquals(128f, lifted.width, 0.0001f)
        assertEquals(64f, lifted.height, 0.0001f)
        assertEquals(lifted, clamped)
    }
}
