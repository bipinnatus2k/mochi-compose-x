// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHapticProfile

/** 分段选择器配色 */
@Immutable
public data class MochiSegmentedColors(
    /** 胶囊轨道 */
    val track: Color,
    /** 选中块（抬起来的那一块） */
    val thumb: Color,
    /** 选中项文字 */
    val selectedContent: Color,
    /** 其他项文字 */
    val content: Color,
    /** 选中块的投影色 */
    val shadow: Color,
)

/**
 * 分段选择器的手感。
 * @param height 胶囊高度
 * @param segmentPadding 每段文字左右至少留多少
 * @param gel 选中块移动时的果冻拉伸强度，0 = 关
 * @param trail 拖尾：移动时选中块的后沿落后多少（0..1，相对于慢半拍的残影位置），整块被拉长成一条胶囊；0 = 不拖尾，改用果冻拉伸
 * @param pressScale 按住选中块时放大到多少（iOS 26：按住的选中块会胀出轨道）
 */
@Immutable
public data class MochiSegmentedBehavior(
    val height: Dp = 36.dp,
    val segmentPadding: Dp = 14.dp,
    val gel: Float = 0.6f,
    val trail: Float = 0.55f,
    val pressScale: Float = 1.14f,
    val hapticProfile: MochiHapticProfile = MochiHapticProfile.IosLike,
)

public object MochiSegmentedDefaults {
    /**
     * 轨道默认不透明：系统的填充色（半透明灰）先叠到分组底色上（深色时叠到卡片色上）再用，
     * 放在卡片、面板、截图或网页上面时不透出下面的东西，在哪里看起来都是同一块灰
     */
    @Composable
    public fun trackColor(): Color {
        val base = MochiTheme.colorScheme.run { if (isDark) MochiDefaults.groupedContainer() else surfaceContainer }
        return MochiDefaults.fill().compositeOver(base)
    }

    @Composable
    public fun colors(
        track: Color = trackColor(),
        thumb: Color = MochiTheme.colorScheme.run { if (isDark) surfaceBright else surfaceContainerLowest },
        selectedContent: Color = MochiTheme.colorScheme.onSurface,
        // iOS：选中和没选中都是主文字色，只靠字重区分
        content: Color = MochiTheme.colorScheme.onSurface,
        shadow: Color = MochiTheme.colorScheme.shadow,
    ): MochiSegmentedColors = remember(track, thumb, selectedContent, content, shadow) {
        MochiSegmentedColors(track, thumb, selectedContent, content, shadow)
    }

    public fun behavior(
        height: Dp = 36.dp,
        segmentPadding: Dp = 14.dp,
        gel: Float = 0.6f,
        trail: Float = 0.55f,
        pressScale: Float = 1.14f,
        hapticProfile: MochiHapticProfile = MochiHapticProfile.IosLike,
    ): MochiSegmentedBehavior = MochiSegmentedBehavior(height, segmentPadding, gel, trail, pressScale, hapticProfile)
}
