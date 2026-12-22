// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.basic.parts.ControlShadowAlpha
import ui.feice.mochi.basic.parts.MochiControlLensOverlay
import ui.feice.mochi.basic.parts.MochiControlLensStyle
import ui.feice.mochi.basic.parts.mochiPointerInput
import ui.feice.mochi.basic.parts.rememberMochiControlLensBackdrop
import ui.feice.mochi.effect.elastic.jellyCrossScale
import ui.feice.mochi.effect.elastic.jellyStretch
import ui.feice.mochi.effect.glass.mochiLayerBackdrop
import ui.feice.mochi.effect.glow.MochiGlowDefaults
import ui.feice.mochi.effect.glow.MochiGlowSpec
import ui.feice.mochi.effect.glow.MochiGlowState
import ui.feice.mochi.effect.glow.drawGlow
import ui.feice.mochi.effect.shadow.drawMochiShadow
import ui.feice.mochi.shape.G2PathCache
import ui.feice.mochi.shape.mochiConcentricOutline
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHaptics
import ui.feice.mochi.utils.lerp
import ui.feice.mochi.utils.smoothstep

/**
 * 分段选择器的一项：值、显示文字和可选的图标 / 尾随内容。
 * @param icon 文字前的图标，着色跟着选中态（选中用 selectedContent，未选中用 content）
 * @param enabled 为 false 时这一项点不到，滑动经过也会跳过（停留终点若是它会落到最近的可用项）
 * @param trailing 文字后的内容（如角标）
 */
@Immutable
public class MochiSegmentedItem<T>(
    public val value: T,
    public val label: String,
    public val icon: (@Composable (tint: Color) -> Unit)? = null,
    public val enabled: Boolean = true,
    public val trailing: (@Composable () -> Unit)? = null,
)

/**
 * iOS 26 的分段选择器：灰色胶囊轨道里，选中项是一块抬起来的亮色胶囊，各段等宽。主题开启控件玻璃且图形档位支持着色器时，按住选中块会抬起成折射标签与轨道的玻璃透镜。
 *
 * - 点别的段：松手后选中块滑过去，后沿慢半拍，整块被拉长成一条胶囊、略微变薄，到位后收回（和 [MochiTabBar] 同一套弹簧）
 * - 按住选中块：它放大、胀出轨道、发光；拖着它滑选，经过每一段轻震，拖出两端被橡皮筋拉住，轨道也被手指带着轻微挪动
 * - 选中项文字加粗，经过时文字的粗细、颜色连续过渡
 *
 * 宽度：给了固定宽度（比如 fillMaxWidth）就等分；否则按最长的那段文字定每段宽度。
 *
 * [selected] 不在 [items] 中（没有值相等的项）时不选中任何一项（选中块隐藏），不会夹紧到第一项。
 * 值域本身可空时（`T` 为可空类型且某项的 `value` 为 null），`selected = null` 会选中该项 — 这与「没有匹配项」是两个不同状态，分别由「无 null 项且没有匹配值」与「有 null 项」表达。
 * [MochiSegmentedItem.enabled] 为 false 的项点不到；按住滑动选中块经过它时会跳过，松手停在它上面时落到最近的可用项。
 * 点已选中项（手势或无障碍）不会重复触发 [onValueChange]。整组可以用 [enabled] 一起禁用。
 *
 * @param overflow [MochiSegmentedItem.label] 溢出时的处理（固定宽度下文字放不下时省略）
 */
@Composable
public fun <T> MochiSegmentedControl(
    selected: T?,
    onValueChange: (T) -> Unit,
    items: ImmutableList<MochiSegmentedItem<T>>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiSegmentedColors = MochiSegmentedDefaults.colors(),
    behavior: MochiSegmentedBehavior = MochiSegmentedDefaults.behavior(),
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    @Suppress("UNCHECKED_CAST")
    val selectedIndex = items.indexOfFirst { it.value == selected as T }
    MochiSegmentedControlImpl(
        selectedIndex = selectedIndex,
        onSelect = { index -> items.getOrNull(index)?.let { onValueChange(it.value) } },
        items = items,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        behavior = behavior,
        overflow = overflow,
    )
}

/**
 * 多选分段选择器：点一项把它在 [selectedValues] 里翻转（加入或取消）后回调 [onSelectionChange]，选中态完全由集合驱动。
 *
 * - 视觉取舍：轨道里仍然只有一块滑动的选中块（复用单选的 [TabBarState] 位置弹簧），它只跟随**最近一次加入选中集的那一项**；
 *   其余已选段没有块，靠文字加粗 + [MochiSegmentedColors.selectedContent] 色与未选段区分（与单选的选中文字样式一致），
 *   静态截图下已选多项可辨。取消选中时若取消的正是块所在项，块滑到集合里最靠后的一项；集合为空时块隐藏。
 *   初始 / 外部改集时块停在集合的最后一项。让每个已选段各有一块静止的胶囊需要给每段各起一个位置弹簧，不在本次范围。
 * - 交互：已选再点 = 取消选中（不是单选的防重复触发）。按住已选段拖到别的可用段松手 = 加入目标段，原段保持选中；
 *   按住已选段不拖松手 = 取消自己。按住未选段时与单选一致（松手后块滑过去，表示加入）。
 *   [MochiSegmentedItem.enabled] 为 false 的项点不到、滑动经过会跳过，同单选口径；整组可用 [enabled] 禁用。
 * - 语义：逐项带 `toggleableState`（checked = 已选），代替单选版的 `selected` 属性。值不在 [items] 中的成员不画任何段，
 *   但翻转回调会原样保留它们。
 *
 * @param selectedValues 当前选中的业务值集合
 * @param onSelectionChange 翻转后的新集合
 * @param overflow [MochiSegmentedItem.label] 溢出时的处理（固定宽度下文字放不下时省略）
 */
@Composable
public fun <T> MochiMultiSegmentedControl(
    selectedValues: ImmutableSet<T>,
    onSelectionChange: (ImmutableSet<T>) -> Unit,
    items: ImmutableList<MochiSegmentedItem<T>>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiSegmentedColors = MochiSegmentedDefaults.colors(),
    behavior: MochiSegmentedBehavior = MochiSegmentedDefaults.behavior(),
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    // 块锚点（内部状态，不进公开签名）：最近一次加入的项下标；初值取集合里最靠后的一项
    var anchorIndex by remember(items) {
        mutableIntStateOf(items.indexOfLast { it.value in selectedValues })
    }
    // 外部把锚点项取消（如整集替换）时退到新集最后一项；锚点项仍在选中集里时保持不动（含手势中的暂态）
    val anchorValue = items.getOrNull(anchorIndex)?.value
    if (anchorValue == null || anchorValue !in selectedValues) {
        val fallback = items.indexOfLast { it.value in selectedValues }
        if (fallback != anchorIndex) {
            SideEffect { anchorIndex = fallback }
        }
    }
    val currentSelectedValues by rememberUpdatedState(selectedValues)
    val currentOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val onToggle: (Int) -> Unit = { index ->
        val item = items.getOrNull(index)
        if (item != null) {
            val value = item.value
            val persistent = currentSelectedValues.toPersistentSet()
            if (value in currentSelectedValues) {
                currentOnSelectionChange(persistent.removing(value))
            } else {
                // 先记锚点再回调：块立刻朝新加入项滑，不必等父级改集后的重组
                anchorIndex = index
                currentOnSelectionChange(persistent.adding(value))
            }
        }
    }
    MochiSegmentedControlImpl(
        selectedIndex = anchorIndex,
        onSelect = onToggle,
        items = items,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        behavior = behavior,
        overflow = overflow,
        selectedIndices = remember(items, selectedValues) {
            items.indices.filterTo(mutableSetOf()) { items[it].value in selectedValues }
        },
        multiSelect = true,
    )
}

/**
 * 下标版分段选择器。新代码请用带 [MochiSegmentedItem] 的泛型版：值不限于下标，还能逐项禁用、加图标和尾随内容。
 *
 * @param overflow 每项文字溢出时的处理
 */
@Deprecated(
    "用带 MochiSegmentedItem 的 MochiSegmentedControl 泛型版",
    ReplaceWith(
        "MochiSegmentedControl(selected, onValueChange, items, modifier, enabled, colors, behavior, overflow)",
        "ui.feice.mochi.basic.MochiSegmentedControl",
        "ui.feice.mochi.basic.MochiSegmentedItem",
    ),
)
@Composable
public fun MochiSegmentedControl(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    items: ImmutableList<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiSegmentedColors = MochiSegmentedDefaults.colors(),
    behavior: MochiSegmentedBehavior = MochiSegmentedDefaults.behavior(),
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val genericItems =
        remember(items) { items.mapIndexed { index, label -> MochiSegmentedItem(index, label) }.toImmutableList() }
    MochiSegmentedControl(
        selected = genericItems.getOrNull(selectedIndex)?.value,
        onValueChange = { onSelect(it) },
        items = genericItems,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        behavior = behavior,
        overflow = overflow,
    )
}

// 泛型版与下标版共用的实现：selectedIndex 为 -1 表示没有选中项（选中块隐藏、不夹紧到 0）。
// 多选时 selectedIndex 是「块锚点」（最近加入项），selectedIndices 给出全部已选段（画粗体字用）；
// multiSelect 打开后 onSelect 语义变为「翻转该项」且语义属性换成 toggleableState。默认值保持单选行为不变。
@Composable
private fun MochiSegmentedControlImpl(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    items: List<MochiSegmentedItem<*>>,
    enabled: Boolean,
    colors: MochiSegmentedColors,
    behavior: MochiSegmentedBehavior,
    overflow: TextOverflow,
    modifier: Modifier = Modifier,
    selectedIndices: Set<Int> = emptySet(),
    multiSelect: Boolean = false,
) {
    val n = items.size
    if (n == 0) return
    val view = LocalView.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduce = mochiReduceMotion()
    val haptics = remember(view, behavior.hapticProfile) { MochiHaptics(view, behavior.hapticProfile) }
    // selectedIndex = -1 是「没选任何一项」，选中块的内部位置停在第一项上但不画（见下面的 drawBehind）。
    val clampedInitial = selectedIndex.coerceIn(0, n - 1)
    val state = remember { TabBarState(clampedInitial.toFloat()) }
    val current by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentItems by rememberUpdatedState(items)
    // 多选模式下的选中集（下标）、手势里「按在已选中锚点上拖走」落点与锚点是否已选
    val currentSelectedIndices by rememberUpdatedState(selectedIndices)
    val currentMultiSelect by rememberUpdatedState(multiSelect)
    fun isChosen(i: Int): Boolean = if (multiSelect) i in selectedIndices else i == selectedIndex
    state.reduceMotion = reduce
    val glowSpec = MochiGlowDefaults.spec()
    val currentGlowSpec by rememberUpdatedState(glowSpec)
    val shadow = MochiTheme.shadows.contact
    val dark = MochiTheme.colorScheme.isDark
    val resolvedShadow = remember(shadow, density, dark) { shadow.resolve(density, dark) }
    val lift = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val dims = remember { SegmentDims() }
    val padPx = with(density) { Pad.toPx() }
    val hPx = with(density) { behavior.height.toPx() }
    val currentHPx by rememberUpdatedState(hPx)
    val currentPadPx by rememberUpdatedState(padPx)
    val currentPressScale by rememberUpdatedState(behavior.pressScale)
    val maxShift = with(density) { Offset(4.dp.toPx(), 2.dp.toPx()) }
    val alpha = if (enabled) 1f else MochiDefaults.DisabledAlpha
    val lensBackdrop = rememberMochiControlLensBackdrop(
        MochiTheme.materials.controlGlass != null && MochiGraphics.shaders,
    )
    val lensActive by remember(lensBackdrop) {
        derivedStateOf { lensBackdrop != null && lift.value > 1.001f }
    }
    val pressRange = (behavior.pressScale - 1f).coerceAtLeast(0.001f)

    fun lensProgress(): Float = if (lensBackdrop == null) 0f else ((lift.value - 1f) / pressRange).coerceIn(0f, 1f)
    val hasOffset by remember(state) { derivedStateOf { state.offset != Offset.Zero } }
    val transitioning by remember(state) {
        derivedStateOf { state.held || abs(state.pos - current) > 0.001f || abs(state.vel) > 0.01f }
    }
    val style = MochiTheme.textStyles.footnote
    val selectedStyle = remember(style) { style.copy(fontWeight = FontWeight.SemiBold) }

    // 松手停在被禁用的项上时落到最近的可用项（同距优先靠左）
    fun nearestEnabled(raw: Int): Int {
        val target = raw.coerceIn(0, n - 1)
        if (items[target].enabled) return target
        for (distance in 1..n) {
            val left = target - distance
            if (left >= 0 && items[left].enabled) return left
            val right = target + distance
            if (right < n && items[right].enabled) return right
        }
        return target
    }

    SideEffect {
        dims.glow?.spec = glowSpec
        dims.trackGlow?.spec = glowSpec
    }

    LaunchedEffect(state, n, hPx) {
        state.run(n, { current }, haptics, { Size(dims.width.coerceAtLeast(1f), hPx) }, maxShift)
    }

    fun slot(x: Float, isRtl: Boolean): Rect {
        val left = if (isRtl) dims.width - padPx - (x + 1f) * dims.seg else padPx + x * dims.seg
        return Rect(left, padPx, left + dims.seg, hPx - padPx)
    }

    val segLayout: @Composable () -> Unit = {
        Layout(
            modifier = Modifier
                .then(if (lensBackdrop != null) Modifier.mochiLayerBackdrop(lensBackdrop) else Modifier)
                .then(if (alpha < 1f) Modifier.graphicsLayer { this.alpha = alpha } else Modifier)
                .drawBehind {
                    if (dims.width <= 0f) return@drawBehind
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val lv = lift.value
                    val sy = 1f + (lv - 1f) * 0.6f
                    val ind = if (behavior.trail > 0f) {
                        // 拖尾：前沿跟着选中块走，后沿落在慢半拍的残影上，整块连成一条胶囊被拉长；拉得越长越薄一点（体积守恒的感觉）。
                        // 只有一个形状，所以过程中任何地方都不会鼓起来
                        val back = lerp(state.pos, state.tail, behavior.trail)
                        val head = slot(state.pos, isRtl)
                        val tail = slot(back, isRtl)
                        val span = abs(state.pos - back)
                        val thin = 1f - 0.16f * smoothstep(0f, 1.2f, span) * behavior.gel / 0.6f
                        Rect(min(head.left, tail.left), head.top, max(head.right, tail.right), head.bottom)
                            .scaleAround(lv, thin.coerceIn(0.7f, 1f) * sy)
                            .translate(state.offset)
                    } else {
                        val s = jellyStretch(state.vel) * behavior.gel
                        slot(state.pos, isRtl).scaleAround((1f + s) * lv, jellyCrossScale(s) * sy).translate(state.offset)
                    }
                    // 横向始终包住选中块（拖出两端时轨道跟着被拉长）；竖直不变，按住时选中块胀出轨道（iOS 26）
                    val base = Rect(0f, 0f, dims.width, hPx).translate(state.offset)
                    val track = Rect(min(base.left, ind.left - padPx), base.top, max(base.right, ind.right + padPx), base.bottom)
                    val tp = dims.obtainTrackPath().get(track, track.height / 2f, 1f)
                    drawPath(tp, colors.track)
                    val tg = dims.trackGlow
                    if (tg != null && tg.intensity > 0.01f) {
                        drawGlow(tg, Outline.Generic(tp), tg.center, intensityScale = 0.5f)
                    }
                    // 没选任何一项时只画轨道（拖 thumb 时 current 也可能是 -1，照常画块跟手）；
                    // 多选时锚点为 -1 即选集为空，同样只画轨道（正在拖锚点时照常画块跟手）
                    if (selectedIndex < 0 && !state.held) return@drawBehind
                    // 选中块的投影：和开关拇指同一档（contact）的软影，不是错开一层的实心影（那样边上是一道硬线）；
                    // 阴影色按拇指默认阴影色的浓度（22%）
                    val shadowColor = colors.shadow.copy(alpha = colors.shadow.alpha * ControlShadowAlpha)
                    val lensP = lensProgress()
                    drawMochiShadow(
                        ind,
                        ind.height / 2f,
                        resolvedShadow,
                        shadowColor.copy(alpha = shadowColor.alpha * (1f - lensP)),
                        opaqueInterior = colors.thumb.alpha >= 1f,
                    )
                    val p = dims.obtainThumbPath().get(ind, ind.height / 2f, 1f)
                    drawPath(p, colors.thumb.copy(alpha = colors.thumb.alpha * (1f - lensP)))
                    val g = dims.glow
                    if (g != null && g.intensity > 0.01f) {
                        drawGlow(g, Outline.Generic(p), g.center, intensityScale = 1f - lensP)
                    }
                }
                .mochiPointerInput(enabled, n, rtl) {
                    if (!enabled) return@mochiPointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (dims.seg <= 0f) return@awaitEachGesture
                        fun indexAt(x: Float): Float {
                            val localX = if (rtl) dims.width - x else x
                            return (localX - currentPadPx - dims.seg / 2f) / dims.seg
                        }
                        val at = indexAt(down.position.x)
                        // 按在选中块上：拿起来拖；按在别的段上：松手再滑过去（iOS 的做法）
                        val onThumb = abs(at - state.pos) < 0.5f
                        // 按住时抓起的那一段（多选松手落点判断用；单选不读）
                        val grabbed = at.roundToInt().coerceIn(0, n - 1)
                        if (onThumb) down.consume()
                        val trackGlow = dims.obtainTrackGlow(currentGlowSpec, scope)
                        val trackR = MochiGlowDefaults.radius(Size(dims.width, currentHPx), this)
                        scope.launch { trackGlow.press(down.position, trackR) }
                        val thumbGlow = if (onThumb) dims.obtainGlow(currentGlowSpec, scope) else null
                        if (onThumb) {
                            state.finger = at
                            state.drag = Offset.Zero
                            state.held = true
                            scope.launch {
                                thumbGlow?.press(
                                    down.position,
                                    MochiGlowDefaults.radius(Size(dims.seg, currentHPx), this@mochiPointerInput),
                                )
                            }
                            scope.launch { lift.animateTo(currentPressScale, MochiMotionTokens.PressDown) }
                        } else {
                            dims.pressed = at.roundToInt().coerceIn(0, n - 1)
                        }
                        var released = false
                        var cancelledByScroll = false
                        var last = down.position
                        try {
                            while (true) {
                                val e = awaitPointerEvent()
                                val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    released = true
                                    ch.consume()
                                    break
                                }
                                last = ch.position
                                if (onThumb) {
                                    state.finger = indexAt(ch.position.x)
                                    state.drag = Offset(
                                        ch.position.x - down.position.x,
                                        ch.position.y - down.position.y,
                                    )
                                    thumbGlow?.moveTo(ch.position)
                                    trackGlow.moveTo(ch.position)
                                    ch.consume()
                                } else {
                                    val dx = ch.position.x - down.position.x
                                    val dy = ch.position.y - down.position.y
                                    if (ch.isConsumed || (abs(dy) > viewConfiguration.touchSlop && abs(dy) > abs(dx))) {
                                        // 按在别的段上开始纵向滚页面时放手，不卡住外层滚动
                                        cancelledByScroll = true
                                        break
                                    }
                                    trackGlow.moveTo(ch.position)
                                }
                            }
                        } finally {
                            trackGlow.markReleased()
                            scope.launch { trackGlow.release() }
                            dims.pressed = -1
                            if (onThumb) {
                                val target = nearestEnabled(state.finger.roundToInt())
                                state.release(if (released) target else null)
                                thumbGlow?.markReleased()
                                scope.launch { thumbGlow?.release() }
                                scope.launch { lift.animateTo(1f, MochiMotionTokens.PressRelease) }
                                if (released) {
                                    if (currentMultiSelect) {
                                        // 多选按住拖拽：拖到别的可用段 = 加入目标段（原段保持选中，块随之移动）；
                                        // 原地松手（落点仍是自己）= 取消自己
                                        if (target != grabbed) {
                                            currentOnSelect(target)
                                        } else if (grabbed in currentSelectedIndices) {
                                            currentOnSelect(grabbed)
                                            // 取消自己时先把块定位回原段，随后由父级新锚点接管
                                            state.release(current)
                                        }
                                    } else if (target != current) {
                                        currentOnSelect(target)
                                    }
                                }
                            }
                        }
                        if (!onThumb && released && !cancelledByScroll) {
                            // 手指还在轨道上才算点中（滑出去取消）
                            val inside = last.y in -currentHPx * 0.5f..currentHPx * 1.5f && last.x in 0f..dims.width
                            val target = indexAt(last.x).roundToInt().coerceIn(0, n - 1)
                            // 点在禁用项上无效（不顺延到邻项）；单选点已选中的项不重复触发，
                            // 多选点已选中的项 = 取消选中（翻转，同一回调入口）
                            val alreadyChosen =
                                if (currentMultiSelect) target in currentSelectedIndices else target == current
                            if (
                                inside &&
                                (currentMultiSelect || !alreadyChosen) &&
                                currentItems.getOrNull(target)?.enabled == true
                            ) {
                                haptics.tick()
                                currentOnSelect(target)
                            }
                        }
                    }
                },
            content = {
                items.forEachIndexed { i, item ->
                    val label = item.label
                    val pressedSegment = dims.pressed == i && i != current
                    Box(
                        Modifier
                            .then(
                                if (hasOffset || pressedSegment || !item.enabled) {
                                    Modifier.graphicsLayer {
                                        val isDisabled = !item.enabled
                                        // 跟着轨道一起挪；按住别的段时那段变淡一点；禁用项整体变淡
                                        translationX = state.offset.x
                                        translationY = state.offset.y
                                        val pressedAlpha = if (dims.pressed == i && i != current) 0.55f else 1f
                                        val disabledAlpha = if (isDisabled) MochiDefaults.DisabledAlpha else 1f
                                        this.alpha = pressedAlpha * disabledAlpha
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                if (multiSelect) {
                                    // 多选逐项报勾选态（checked = 已选），代替单选的 selected
                                    toggleableState = ToggleableState(isChosen(i))
                                } else {
                                    selected = i == selectedIndex
                                }
                                if (!enabled || !item.enabled) {
                                    disabled()
                                } else {
                                    onClick {
                                        // 与手势路径统一：单选已选中不重复触发；多选翻转（含取消自己）
                                        if (!multiSelect && i == current) {
                                            true
                                        } else {
                                            currentOnSelect(i)
                                            true
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        // 多选时文字直接按选中集渲染（不跟块的位置交叉淡入淡出，块仍在轨道里滑动）
                        if (multiSelect || !transitioning) {
                            val isSelected = isChosen(i)
                            val contentColor = if (isSelected) colors.selectedContent else colors.content
                            if (item.icon == null && item.trailing == null) {
                                Text(
                                    label,
                                    style = if (isSelected) selectedStyle else style,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = overflow,
                                    softWrap = false,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    item.icon?.invoke(contentColor)
                                    Text(
                                        label,
                                        style = if (isSelected) selectedStyle else style,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = overflow,
                                        softWrap = false,
                                    )
                                    item.trailing?.invoke()
                                }
                            }
                        } else if (item.icon == null && item.trailing == null) {
                            // 无图标 / 尾随内容时与旧实现同路径：两层纯文字交叉淡入淡出，测量口径不变
                            Text(
                                label,
                                style = style,
                                color = colors.content,
                                maxLines = 1,
                                overflow = overflow,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer { this.alpha = 1f - (1f - abs(state.pos - i)).coerceIn(0f, 1f) },
                            )
                            Text(
                                label,
                                style = selectedStyle,
                                color = colors.selectedContent,
                                maxLines = 1,
                                overflow = overflow,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer { this.alpha = (1f - abs(state.pos - i)).coerceIn(0f, 1f) },
                            )
                        } else {
                            // 两层文字交叉淡入淡出：普通 / 选中（加粗），粗细跟着选中块的位置连续变化（iOS：13pt，选中 Semibold）；
                            // icon 与文字同层交叉，tint 跟随该层；trailing 只画一层（跟着选中层淡入）
                            val unselectedAlpha = 1f - (1f - abs(state.pos - i)).coerceIn(0f, 1f)
                            val selectedAlpha = (1f - abs(state.pos - i)).coerceIn(0f, 1f)
                            Box(contentAlignment = Alignment.Center) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.graphicsLayer { this.alpha = unselectedAlpha },
                                ) {
                                    item.icon?.invoke(colors.content)
                                    Text(
                                        label,
                                        style = style,
                                        color = colors.content,
                                        maxLines = 1,
                                        overflow = overflow,
                                        softWrap = false,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.graphicsLayer { this.alpha = selectedAlpha },
                                ) {
                                    item.icon?.invoke(colors.selectedContent)
                                    Text(
                                        label,
                                        style = selectedStyle,
                                        color = colors.selectedContent,
                                        maxLines = 1,
                                        overflow = overflow,
                                        softWrap = false,
                                    )
                                    item.trailing?.invoke()
                                }
                            }
                        }
                    }
                }
            },
        ) { measurables, c ->
            val h = hPx.roundToInt().coerceAtLeast(0)
            val loose = Constraints(maxHeight = h)
            val pad = padPx.roundToInt()
            val w = if (c.hasFixedWidth) {
                c.maxWidth
            } else {
                val segPad = behavior.segmentPadding.roundToPx()
                val natural = measurables.maxOf { it.maxIntrinsicWidth(h) } + segPad * 2
                val want = natural * n + pad * 2
                if (c.hasBoundedWidth) want.coerceIn(c.minWidth, c.maxWidth) else want
            }
            val seg = ((w - pad * 2).toFloat() / n).coerceAtLeast(0f)
            dims.width = w.toFloat()
            dims.seg = seg
            val ps = measurables.map { it.measure(loose.copy(maxWidth = seg.roundToInt().coerceAtLeast(0))) }
            val isRtl = layoutDirection == LayoutDirection.Rtl
            layout(w, h) {
                ps.forEachIndexed { i, p ->
                    val cx = if (isRtl) w - pad - seg * (i + 0.5f) else pad + seg * (i + 0.5f)
                    p.place((cx - p.width / 2f).roundToInt(), (h - p.height) / 2)
                }
            }
        }
    }

    if (lensBackdrop == null) {
        Box(
            modifier = modifier
                .mochiConcentricOutline()
                .then(if (alpha < 1f) Modifier.graphicsLayer { this.alpha = alpha } else Modifier),
        ) {
            segLayout()
        }
    } else {
        Box(
            modifier = modifier
                .mochiConcentricOutline()
                .graphicsLayer { this.alpha = alpha },
        ) {
            segLayout()
            if (lensActive) {
                MochiControlLensOverlay(
                    backdrop = lensBackdrop,
                    style = MochiControlLensStyle.SegmentedIndicator,
                    progress = { lensProgress() },
                    width = { dims.seg },
                    height = { hPx - padPx * 2f },
                    center = { _, parentHeight ->
                        val indicator = slot(state.pos, rtl)
                        Offset(indicator.center.x + state.offset.x, parentHeight / 2f + state.offset.y)
                    },
                    restingColor = colors.thumb,
                    scaleX = { 1f + abs(jellyStretch(state.vel) * behavior.gel) * 0.35f },
                    scaleY = { jellyCrossScale(abs(jellyStretch(state.vel) * behavior.gel)) },
                )
            }
        }
    }
}

/** 轨道里的内边距（选中块离轨道边的距离；圆角同心） */
private val Pad = 2.dp

@Stable
private class SegmentDims {
    var width: Float = 0f
    var seg: Float = 0f

    /** 按住、还没松手的那一段（不是选中块），-1 = 没有 */
    var pressed by mutableIntStateOf(-1)

    var glow: MochiGlowState? by mutableStateOf(null)
        private set
    var trackGlow: MochiGlowState? by mutableStateOf(null)
        private set
    private var thumbPathCache: G2PathCache? = null
    private var trackPathCache: G2PathCache? = null

    fun obtainGlow(spec: MochiGlowSpec, scope: CoroutineScope): MochiGlowState {
        val existing = glow
        if (existing != null) {
            existing.spec = spec
            return existing
        }
        return MochiGlowState(spec, pointer = null, followScope = scope).also { glow = it }
    }

    fun obtainTrackGlow(spec: MochiGlowSpec, scope: CoroutineScope): MochiGlowState {
        val existing = trackGlow
        if (existing != null) {
            existing.spec = spec
            return existing
        }
        return MochiGlowState(spec, pointer = null, followScope = scope).also { trackGlow = it }
    }

    fun obtainThumbPath(): G2PathCache = thumbPathCache ?: G2PathCache().also { thumbPathCache = it }

    fun obtainTrackPath(): G2PathCache = trackPathCache ?: G2PathCache().also { trackPathCache = it }
}
