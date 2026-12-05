// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt
import ui.feice.mochi.effect.glass.mochiLayerBackdrop
import ui.feice.mochi.shape.MochiCapsule

/** 控件按住时从轨道里抬起的玻璃透镜。尺寸沿用 glasmio 的原生控件透镜。 */
internal enum class MochiControlLensStyle {
    SwitchThumb,
    SliderThumb,
    SegmentedIndicator,
}

/** 透镜在 [progress] 为 1 时的尺寸；普通控件仍使用原来的测量尺寸。 */
internal fun controlLensSize(style: MochiControlLensStyle, width: Float, height: Float, progress: Float, density: Float): Size {
    val p = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    return when (style) {
        MochiControlLensStyle.SwitchThumb -> Size(
            width * (1f + (58f / 37f - 1f) * p),
            height * (1f + (38.333333f / 24f - 1f) * p),
        )

        MochiControlLensStyle.SliderThumb -> Size(
            width * (1f + 0.55f * p),
            height * (1f + 0.55f * p),
        )

        MochiControlLensStyle.SegmentedIndicator -> Size(
            (width + 24f * density * p).coerceAtLeast(1f),
            (height + 16f * density * p).coerceAtLeast(1f),
        )
    }
}

/** 只有主题开了控件玻璃且图形档位支持着色器时才录一份本地轨道，避免玻璃取样到自己。 */
@Composable
internal fun rememberMochiControlLensBackdrop(enabled: Boolean): LayerBackdrop? = if (enabled) rememberLayerBackdrop() else null

/** 只在取样录制时绘制，不让用于透镜的实色底改变控件本来的透明轨道。 */
internal fun Modifier.mochiControlLensSource(backdrop: LayerBackdrop): Modifier = this
    .alpha(0f)
    .mochiLayerBackdrop(backdrop)
    .drawWithContent {
        if (drawContext.graphicsLayer === backdrop.graphicsLayer) drawContent()
    }

/** 把玻璃透镜放在父控件里；位置和尺寸每帧读，不因为拖动而重组。 */
@Composable
internal fun BoxScope.MochiControlLensOverlay(
    backdrop: Backdrop,
    style: MochiControlLensStyle,
    progress: () -> Float,
    width: () -> Float,
    height: () -> Float,
    center: (parentWidth: Float, parentHeight: Float) -> Offset,
    restingColor: Color,
    scaleX: () -> Float = { 1f },
    scaleY: () -> Float = { 1f },
) {
    val density = LocalDensity.current.density
    Box(
        Modifier
            .matchParentSize()
            .mochiControlLensGeometry(style, progress, width, height, center, density)
            .mochiControlLens(backdrop, progress, restingColor, scaleX, scaleY),
    )
}

private fun Modifier.mochiControlLensGeometry(
    style: MochiControlLensStyle,
    progress: () -> Float,
    width: () -> Float,
    height: () -> Float,
    center: (parentWidth: Float, parentHeight: Float) -> Offset,
    density: Float,
): Modifier = layout { measurable, constraints ->
    val lensSize = controlLensSize(style, width(), height(), progress(), density)
    val lensCenter = center(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
    val w = lensSize.width.roundToInt().coerceAtLeast(1)
    val h = lensSize.height.roundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            (lensCenter.x - lensSize.width / 2f).roundToInt(),
            (lensCenter.y - lensSize.height / 2f).roundToInt(),
        )
    }
}

private fun Modifier.mochiControlLens(
    backdrop: Backdrop,
    progress: () -> Float,
    restingColor: Color,
    scaleX: () -> Float,
    scaleY: () -> Float,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { MochiCapsule },
    effects = {
        val p = progress().coerceIn(0f, 1f)
        if (p > 0.002f) {
            lens(10.dp.toPx() * p, 14.dp.toPx() * p, chromaticAberration = true)
        }
    },
    highlight = { Highlight.Default.copy(alpha = progress().coerceIn(0f, 1f)) },
    shadow = { Shadow(alpha = progress().coerceIn(0f, 1f)) },
    innerShadow = { InnerShadow(radius = 4.dp * progress().coerceIn(0f, 1f), alpha = progress().coerceIn(0f, 1f)) },
    layerBlock = {
        this.scaleX = scaleX()
        this.scaleY = scaleY()
    },
    onDrawSurface = {
        val p = progress().coerceIn(0f, 1f)
        drawRect(restingColor.copy(alpha = restingColor.alpha * 0.08f * p))
        drawRect(Color.Black.copy(alpha = 0.03f * p))
    },
)
