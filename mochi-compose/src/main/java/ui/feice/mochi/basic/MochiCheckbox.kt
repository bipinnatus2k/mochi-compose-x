// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.basic.parts.mochiPointerInput
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.rememberMochiHaptics

/** 勾选圈的配色 */
@Immutable
public data class MochiCheckboxColors(
    /** 勾上后的实心圆 */
    val checked: Color,
    /** 圆里的对勾 */
    val checkmark: Color,
    /** 没勾时的空心圈 */
    val ring: Color,
)

public object MochiCheckboxDefaults {
    /** 勾选圈直径（和列表编辑模式的勾选圈一样） */
    public val Size: Dp = 24.dp

    @Composable
    public fun colors(
        checked: Color = MochiTheme.colorScheme.primary,
        checkmark: Color = MochiTheme.colorScheme.onPrimary,
        ring: Color = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
    ): MochiCheckboxColors = remember(checked, checkmark, ring) { MochiCheckboxColors(checked, checkmark, ring) }
}

/**
 * iOS 式圆形勾选圈：没勾是一圈细线；勾上时实心圆从小长大，对勾一笔画出来，轻震一下。
 *
 * [onCheckedChange] 为 null 时只负责显示（不接点击和指针），但语义仍照常上报
 * （[Role.Checkbox] + [toggleableState]）；[enabled] 为 false 时额外标记 disabled。
 * 这与 [MochiSwitch] 的口径一致：null 只表示「不可交互」，不表示「没有状态」。
 *
 * 整行可点的场景（例如“不再提示”这类）把点击交给行本身：父行用 selectable/toggleable
 * 承担点击和无障碍状态，本控件传 [onCheckedChange] = null，只负责显示，让文字和勾选圈
 * 一起成为点击区域。此时状态只应由父行上报一遍，不要让父行和本控件同时上报
 * toggleableState，以免在读屏里出现两个勾选状态。
 */
@Composable
public fun MochiCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiCheckboxColors = MochiCheckboxDefaults.colors(),
) {
    MochiCheckbox(
        checked = ToggleableState(checked),
        onCheckedChange = onCheckedChange?.let { callback ->
            { value: ToggleableState -> callback(value == ToggleableState.On) }
        },
        modifier = modifier,
        enabled = enabled,
        colors = colors,
    )
}

/**
 * 三态版本：[ToggleableState.Indeterminate] 显示为半填充（动画目标 0.5）。
 *
 * 点击循环为 On -> Off、Off -> On、Indeterminate -> On，与 Material 三态惯例一致；
 * 三态只是增量能力，[MochiCheckbox] 的 Boolean 版仍保留并转发到这里。
 *
 * 半选画法直接复用现行 progress 插值：动画在 0<p<1 时画半透明实心圆，并按 clamped
 * 比例截取对勾路径，所以稳定在 0.5 时最终是半透明圆加半截对勾，不新增绘制分支。
 * 因此从 On/Off 收敛到半选或离开半选的过程中，会短暂看到半截对勾的插值，
 * 这是和二态勾选动画同一套插值结果。
 *
 * [onCheckedChange] 为 null 的语义与 Boolean 版一致：只显示、不接点击，
 * 但仍上报 [toggleableState]；行点击场景下由父行承担无障碍状态时，
 * 本控件只做显示即可。细节见 Boolean 版的 KDoc。
 */
@Composable
public fun MochiCheckbox(
    checked: ToggleableState,
    onCheckedChange: ((ToggleableState) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiCheckboxColors = MochiCheckboxDefaults.colors(),
) {
    val haptics = rememberMochiHaptics()
    val progressTarget = when (checked) {
        ToggleableState.On -> 1f
        ToggleableState.Off -> 0f
        ToggleableState.Indeterminate -> 0.5f
    }
    val progressState = animateFloatAsState(progressTarget, MochiMotionTokens.Settle, label = "check")
    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val interactive = onCheckedChange != null
    val nextChecked = when (currentChecked) {
        ToggleableState.On -> ToggleableState.Off
        ToggleableState.Off, ToggleableState.Indeterminate -> ToggleableState.On
    }
    MochiCheckCircle(
        progress = { progressState.value },
        colors = colors,
        modifier = modifier
            .semantics {
                role = Role.Checkbox
                toggleableState = checked
                if (!enabled) {
                    disabled()
                } else if (interactive) {
                    onClick {
                        haptics.confirm()
                        currentOnChange?.invoke(nextChecked)
                        true
                    }
                }
            }
            .then(
                if (interactive && enabled) {
                    Modifier.mochiPointerInput(Unit) {
                        detectTapGestures {
                            haptics.confirm()
                            currentOnChange?.invoke(nextChecked)
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(if (enabled) Modifier else Modifier.alpha(MochiDefaults.DisabledAlpha)),
    )
}

/** 勾选圈的画法：[progress] 0 = 空心圈，1 = 实心圆加对勾。列表编辑模式和 [MochiCheckbox] 共用 */
@Composable
internal fun MochiCheckCircle(progress: Float, colors: MochiCheckboxColors, modifier: Modifier = Modifier) {
    MochiCheckCircle(progress = { progress }, colors = colors, modifier = modifier)
}

@Composable
internal fun MochiCheckCircle(progress: () -> Float, colors: MochiCheckboxColors, modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .size(MochiCheckboxDefaults.Size)
            .drawWithCache {
                val r = size.minDimension / 2f
                val ringRadius = r - 0.75.dp.toPx()
                val ringStroke = Stroke(1.5.dp.toPx())
                val checkStroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val fullCheck = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.67f)
                    lineTo(size.width * 0.73f, size.height * 0.36f)
                }
                var measure: PathMeasure? = null
                var seg: Path? = null
                onDrawBehind {
                    val p = progress()
                    if (p < 1f) drawCircle(colors.ring, ringRadius, style = ringStroke)
                    if (p > 0f) {
                        val clamped = p.coerceIn(0f, 1f)
                        drawCircle(colors.checked, r * (0.6f + 0.4f * p), alpha = clamped)
                        if (p >= 1f) {
                            drawPath(fullCheck, colors.checkmark, style = checkStroke)
                        } else {
                            val pm = measure ?: PathMeasure().also {
                                it.setPath(fullCheck, false)
                                measure = it
                            }
                            val s = seg ?: Path().also { seg = it }
                            s.reset()
                            pm.getSegment(0f, pm.length * clamped, s, true)
                            drawPath(s, colors.checkmark, style = checkStroke)
                        }
                    }
                }
            },
    )
}
