// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ui.feice.mochi.basic.MochiStepper
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiSwitchColors
import ui.feice.mochi.basic.MochiSwitchDefaults

/**
 * 开关行：标题（可选副标题、行首图标）+ 行尾开关。行与开关共用同一个 [enabled]，不用各写一份；
 * 整行不接管点击，开关是唯一可点区，点击反馈只落在开关上。
 *
 * @param onCheckedChange 为 null 时开关只显示（仍会上报开关语义），与开关本体的口径一致
 */
@Composable
public fun MochiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Tile,
    enabled: Boolean = true,
    colors: MochiListColors = LocalMochiListSectionColors.current ?: MochiListDefaults.colors(),
    switchColors: MochiSwitchColors = MochiSwitchDefaults.colors(),
) {
    MochiListRow(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        leading = leading,
        leadingStyle = leadingStyle,
        enabled = enabled,
        colors = colors,
        trailing = {
            MochiSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = switchColors,
            )
        },
    )
}

/**
 * 步进器行：标题（可选副标题、行首图标）+ 行尾步进器（值在步进器内显示）。行与步进器共用同一个 [enabled]；
 * 点击反馈只落在步进器按钮上。
 *
 * 超界口径与步进器一致：加减一档钳进 [range]，钳后等于当前值则不回调、对应端点按钮变灰停住；
 * [range] 为空区间时两端都禁用；[value] 越界原样显示，点一下才被钳回。
 */
@Composable
public fun MochiStepperRow(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    range: IntRange = 0..Int.MAX_VALUE,
    leading: (@Composable () -> Unit)? = null,
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Tile,
    enabled: Boolean = true,
    colors: MochiListColors = LocalMochiListSectionColors.current ?: MochiListDefaults.colors(),
) {
    MochiListRow(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        leading = leading,
        leadingStyle = leadingStyle,
        enabled = enabled,
        colors = colors,
        trailing = {
            MochiStepper(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                range = range,
            )
        },
    )
}
