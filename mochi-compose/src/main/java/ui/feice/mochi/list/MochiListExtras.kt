// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // 包内部传递，不对外公开

package ui.feice.mochi.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiTransition
import ui.feice.mochi.basic.MochiAlign
import ui.feice.mochi.basic.MochiCheckCircle
import ui.feice.mochi.basic.MochiCheckboxColors
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiDropdownDefaults
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.opaqueButtonColor
import ui.feice.mochi.basic.parts.MochiGlyphs
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHapticProfile
import ui.feice.mochi.utils.rememberMochiHaptics

/**
 * 可展开的分组行（iOS 的 DisclosureGroup / 设置里的展开行）：放在 [MochiListCard] / [MochiListSection] 里，
 * 点标题行时行尾的 › 转到朝下，[content] 里的行接在它下面展开（卡片高度平滑变化，分隔线照常画）；再点收起。
 *
 * @param enabled 为 false 时标题行不可点（不能展开/收起），但已展开的子行仍照常渲染
 * @param content 展开后的行，直接写 [MochiListRow]，它们和标题行是同一张卡片里的兄弟行
 */
@Composable
public fun MochiListDisclosure(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: MochiListColors = MochiListDefaults.colors(),
    content: @Composable () -> Unit,
) {
    val angleState = animateFloatAsState(if (expanded) 90f else 0f, MochiTransition.current.spatial, label = "disclosure")
    MochiListRow(
        title,
        modifier,
        onClick = { onExpandedChange(!expanded) },
        subtitle = subtitle,
        value = value,
        leading = leading,
        enabled = enabled,
        trailing = { MochiGlyphs.Chevron(colors.chevron, size = 14.dp, rotation = { angleState.value }) },
        colors = colors,
    )
    // 子行展开时淡入；收起时先淡出（FadeOut，120ms）再移除，卡片高度随后用同一档收起，不露出一块空白卡片面
    val fade = animateFloatAsState(
        if (expanded) 1f else 0f,
        if (expanded) MochiMotionTokens.Fade else MochiMotionTokens.FadeOut,
        label = "disclosureFade",
    )
    val showChildren by remember(fade) { derivedStateOf { fade.value > 0f } }
    if (expanded || showChildren) {
        // 只在绘制阶段读透明度，淡入淡出不让子行重组
        val read: () -> Float = remember(fade) { { fade.value } }
        CompositionLocalProvider(LocalListDisclosureFade provides read) { content() }
    }
}

/**
 * 可展开的分组行（便捷重载）：展开状态自己保管（`rememberSaveable`，配置变化 / 进程重建后仍在），
 * 不需要把状态提到外面。需要多处联动控制展开时用受控重载
 * `MochiListDisclosure(title, expanded, onExpandedChange, …)`。
 *
 * @param initiallyExpanded 首次组合时的初始展开状态；之后改这个参数不会再改展开状态
 * @param enabled 为 false 时标题行不可点（不能展开/收起），但已展开的子行仍照常渲染
 * @param content 展开后的行，直接写 [MochiListRow]，它们和标题行是同一张卡片里的兄弟行
 */
@Composable
public fun MochiListDisclosure(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: MochiListColors = MochiListDefaults.colors(),
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    MochiListDisclosure(
        title = title,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
        subtitle = subtitle,
        value = value,
        leading = leading,
        enabled = enabled,
        colors = colors,
        content = content,
    )
}

/** 展开行子行的透明度（绘制阶段读）；null = 不在展开行里 */
internal val LocalListDisclosureFade = staticCompositionLocalOf<(() -> Float)?> { null }

/** 列表编辑状态：是否在编辑、选中了哪些行（按 key） */
@Stable
public class MochiListEditState internal constructor(editing: Boolean, selected: List<Any>) {
    /** 在编辑：行首出现勾选圈，点行 = 勾选 */
    public var editing: Boolean by mutableStateOf(editing)

    private val keys: SnapshotStateList<Any> = selected.distinct().toMutableStateList()
    private val keySet: SnapshotStateMap<Any, Unit> = mutableStateMapOf()

    init {
        for (k in keys) keySet[k] = Unit
    }

    /** 选中的 key（按勾选顺序） */
    public val selected: List<Any> get() = keys

    public fun isSelected(key: Any): Boolean = keySet.containsKey(key)

    public fun toggle(key: Any) {
        if (keySet.remove(key) != null) {
            keys.remove(key)
        } else {
            keySet[key] = Unit
            keys.add(key)
        }
    }

    public fun selectAll(all: Collection<Any>) {
        keys.clear()
        keySet.clear()
        for (k in all) {
            if (keySet.put(k, Unit) == null) keys.add(k)
        }
    }

    public fun clear() {
        keys.clear()
        keySet.clear()
    }

    /**
     * 只保留 [availableKeys] 里还存在的选中项，移掉过期 key（两侧：选中列表与查表都清，后续 [isSelected]、
     * [selected] 看不到它们）。列表内容变了（删行、筛选）时在重组里调用，key 没有对应行了就不会残留在选中里。
     */
    public fun retain(availableKeys: Collection<Any>) {
        val available = availableKeys.toHashSet()
        val stale = keys.filterTo(mutableListOf()) { it !in available }
        for (key in stale) {
            keys.remove(key)
            keySet.remove(key)
        }
        // keySet 只可能比 keys 多（不该发生也兜住）：不在保留集里的键一并清掉
        for (key in keySet.keys.filterTo(mutableListOf()) { it !in available }) {
            keySet.remove(key)
        }
    }

    public companion object {
        /**
         * 存 [editing] 和选中 key 列表（按勾选顺序）。key 必须是可保存的类型（String、Int 等，见
         * Compose 的 `rememberSaveable` 对保存值的限制）；不可保存的 key 会在保存时抛错，恢复后选中为空。
         */
        public val Saver: Saver<MochiListEditState, Any> = listSaver(
            save = { listOf(it.editing, it.selected) },
            restore = { saved ->
                MochiListEditState(saved[0] as Boolean, saved.getOrNull(1) as? List<Any> ?: emptyList())
            },
        )
    }
}

@Composable
public fun rememberMochiListEditState(editing: Boolean = false): MochiListEditState =
    rememberSaveable(saver = MochiListEditState.Saver) { MochiListEditState(editing, emptyList()) }

/**
 * 可多选的行（iOS 列表的编辑模式）：[state] 进入编辑时，行首从左边滑出圆形勾选圈、整行内容跟着往右让开；
 * 编辑时点行就是勾选（勾的笔画一笔画出来、轻震一下），不在编辑时点行执行 [onClick]。
 * 勾选圈是这一行自己的一部分（[ListRowImpl] 的 prefix）：按下高亮盖住整行（包括勾选圈）、首末行的同心留白和分隔线起点都照常。
 */
@Composable
public fun MochiSelectableRow(
    state: MochiListEditState,
    key: Any,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    colors: MochiListColors = MochiListDefaults.colors(),
) {
    val haptics = rememberMochiHaptics(MochiHapticProfile.IosLike)
    val editState = animateFloatAsState(if (state.editing) 1f else 0f, MochiMotionTokens.Control, label = "edit")
    val showPrefix by remember(state, editState) { derivedStateOf { state.editing || editState.value > 0.001f } }
    val checked = if (showPrefix) state.isSelected(key) else false
    val checkState = animateFloatAsState(if (checked) 1f else 0f, MochiMotionTokens.Settle, label = "check")
    val checkColors = remember(colors.accent, colors.secondary) {
        MochiCheckboxColors(colors.accent, Color.White, colors.secondary.copy(alpha = 0.45f))
    }
    ListRowImpl(
        title,
        modifier,
        onClick = {
            if (state.editing) {
                haptics.tick()
                state.toggle(key)
            } else {
                onClick?.invoke()
            }
        },
        subtitle = subtitle,
        value = value,
        leading = leading,
        colors = colors,
        prefixWidth = if (state.editing) CheckSlot else 0.dp,
        prefix = if (showPrefix) {
            {
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val w = (CheckSlot.toPx() * editState.value).roundToInt().coerceAtLeast(0)
                            val p = measurable.measure(constraints.copy(minWidth = 0))
                            val h = p.height.coerceAtLeast(constraints.minHeight)
                            layout(w, h) { p.place(0, (h - p.height) / 2) }
                        }
                        .clipToBounds(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    MochiCheckCircle(
                        { checkState.value },
                        checkColors,
                        Modifier.graphicsLayer { alpha = editState.value },
                    )
                }
            }
        } else {
            null
        },
    )
}

/** 菜单式选择行的一项选项：[value] 是业务值，[label] 是行尾胶囊和下拉里显示的文字 */
@Immutable
public class MochiListPickerOption<T>(public val value: T, public val label: String)

/**
 * 菜单式选择行（iOS 的 Picker .menu）：行尾是一个灰色胶囊（当前值 + 上下双箭头），它就是一个 [MochiDropdown]——
 * 按下放大发光、胶囊颜色融进面板、按住直接滑选，和选择列表完全一样；选中项带对勾，选完后胶囊里的值模糊替换。
 * 触发者只有这个胶囊：行本身不再另画一层按下高亮，免得两套反馈叠在一起、高亮位置和真正的按钮对不上。
 *
 * @param selected 当前选中的业务值（[MochiListPickerOption.value]）；null 或不在 [options] 里时胶囊文字为空
 * @param options 可选项；选中项按 [selected] 找，找不到就按没选中算
 */
@Composable
public fun <T> MochiListPickerRow(
    title: String,
    selected: T?,
    onValueChange: (T) -> Unit,
    options: ImmutableList<MochiListPickerOption<T>>,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: MochiListColors = MochiListDefaults.colors(),
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Tile,
    titleTrailing: (@Composable () -> Unit)? = null,
) {
    val selectedIndex = options.indexOfFirst { it.value == selected }
    @Suppress("DEPRECATION")
    MochiListPickerRow(
        title = title,
        options = options.map { it.label }.toImmutableList(),
        selectedIndex = selectedIndex,
        onSelect = { onValueChange(options[it].value) },
        modifier = modifier,
        leading = leading,
        enabled = enabled,
        colors = colors,
        leadingStyle = leadingStyle,
        titleTrailing = titleTrailing,
    )
}

/**
 * 菜单式选择行（iOS 的 Picker .menu）：行尾是一个灰色胶囊（当前值 + 上下双箭头），它就是一个 [MochiDropdown]——
 * 按下放大发光、胶囊颜色融进面板、按住直接滑选，和选择列表完全一样；选中项带对勾，选完后胶囊里的值模糊替换。
 * 触发者只有这个胶囊：行本身不再另画一层按下高亮，免得两套反馈叠在一起、高亮位置和真正的按钮对不上。
 */
@Deprecated(
    "下标式的选项和选中态改用泛型重载：MochiListPickerRow(title, selected, onValueChange, options)",
    ReplaceWith(
        "MochiListPickerRow(title, selected, onValueChange, options)",
        "ui.feice.mochi.list.MochiListPickerRow",
        "ui.feice.mochi.list.MochiListPickerOption",
    ),
)
@Composable
public fun MochiListPickerRow(
    title: String,
    options: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: MochiListColors = MochiListDefaults.colors(),
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Tile,
    titleTrailing: (@Composable () -> Unit)? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val items = remember(options) { options.map { MochiItem(it) }.toImmutableList() }
    MochiListRow(
        title,
        modifier,
        leading = leading,
        titleTrailing = titleTrailing,
        leadingStyle = leadingStyle,
        enabled = enabled,
        colors = colors,
        trailing = {
            MochiDropdown(
                expanded = open,
                onExpandedChange = { open = it },
                items = items,
                onItemClick = onSelect,
                enabled = enabled,
                selectedIndex = selectedIndex,
                colors = MochiDropdownDefaults.dropdownColors(
                    // 半透明的灰合成到卡片底色上：融色引擎的按钮色要不透明
                    buttonColor = opaqueButtonColor(MochiDefaults.fill(), MochiDefaults.groupedContainer()),
                    buttonContentColor = colors.content,
                ),
                // 玻璃时也不包裹：列表在胶囊下面长出来，胶囊留在原处（和纯色一致）
                behavior = MochiDropdownDefaults.behavior(align = MochiAlign.End, liquidCover = false),
                buttonMinHeight = PickerChipHeight,
                buttonPadding = PaddingValues(start = 12.dp, end = 10.dp),
            ) {
                MochiBlurText(options.getOrElse(selectedIndex) { "" }, style = MochiTheme.textStyles.body, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                MochiGlyphs.UpDown(colors.secondary, size = 13.dp)
            }
        },
    )
}

/** 菜单式选择行的胶囊高度（和紧凑日期胶囊一致） */
private val PickerChipHeight = 34.dp

private val CheckSlot = 40.dp
