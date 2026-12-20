// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet

/**
 * 分段选择器的单选状态：[selected] 是当前选中的业务值，没选中任何一项时为 null。
 *
 * 配合状态版 [MochiSegmentedControl] 使用（传进 [MochiSegmentedState] 即可，不用再传 selected 和 onValueChange）：
 * ```
 * val state = rememberMochiSegmentedState(initial = "day")
 * MochiSegmentedControl(state = state, items = listOf(MochiSegmentedItem("day", "日"), ...).toImmutableList())
 * ```
 *
 * [selected] 不在 items 里（null 或没有值相等的项）时不选中任何一项，和数据驱动版语义一致，不会夹紧到第一项。
 *
 * 跨重建保存：[rememberMochiSegmentedState] 默认用 [autoSaver]，要求值类型是 Android Bundle 能保存的类型
 * （String、Int、Long、Boolean、Float 等基本类型及其可保存集合，或 Parcelable 类型）；恢复按值相等匹配，
 * 不是按下标，重排 items 后仍选中原来的那一项。自定义类型（如枚举）用 [saver] 工厂提供存取转换后，
 * 把得到的 Saver 传给 `rememberSaveable(saver = ...)`。
 */
@Stable
public class MochiSegmentedState<T>(public val initial: T? = null) {
    /** 当前选中的业务值，null 表示没选中任何一项 */
    public var selected: T? by mutableStateOf(initial)

    public companion object {
        /**
         * 自定义值类型 [T] 的保存方式：[save] 把当前选中值转成 Bundle 能保存的对象（比如枚举转成 name），
         * [restore] 再转回来。得到的 Saver 传给 `rememberSaveable(saver = ...)` 创建状态。
         */
        public fun <T> saver(save: (value: T?) -> Any?, restore: (saved: Any?) -> T?): Saver<MochiSegmentedState<T>, Any> =
            listSaver<MochiSegmentedState<T>, Any?>(
                save = { listOf(save(it.selected)) },
                restore = { saved -> MochiSegmentedState(restore(saved.firstOrNull())) },
            )

        /**
         * 直接存选中值本身的 Saver（存进单元素 List，null 也能区分「没选」和「没存」）。
         * 要求 [T] 是 Android Bundle 能保存的类型；恢复按值相等匹配，不是按下标。
         */
        @Suppress("UNCHECKED_CAST")
        public fun <T> autoSaver(): Saver<MochiSegmentedState<T>, Any> = listSaver<MochiSegmentedState<T>, Any?>(
            save = { listOf(it.selected) },
            restore = { saved -> MochiSegmentedState(saved.firstOrNull() as T?) },
        )
    }
}

/**
 * 创建 [MochiSegmentedState] 并跨重建保存（旋转屏幕、恢复状态）。默认用 [MochiSegmentedState.autoSaver]，
 * 值类型必须是 Android Bundle 能保存的类型；自定义类型用 [MochiSegmentedState.saver] 工厂自配 Saver。
 */
@Composable
public fun <T> rememberMochiSegmentedState(initial: T? = null): MochiSegmentedState<T> =
    rememberSaveable(saver = MochiSegmentedState.autoSaver()) { MochiSegmentedState(initial) }

/**
 * 多选芯片组的选择状态：[selectedValues] 是当前选中的业务值集合。
 *
 * 配合状态版 [MochiChipGroup] 使用；[toggle] 翻转单个值，[selectAll] 全选给定值，[clear] 清空。
 *
 * 跨重建保存：[rememberMochiChipGroupState] 默认用 [autoSaver]，把集合存为 List、恢复为持久集合，
 * 元素类型必须是 Android Bundle 能保存的类型；恢复按值相等匹配，不是按下标。
 * 自定义类型用 [saver] 工厂提供存取转换后，把得到的 Saver 传给 `rememberSaveable(saver = ...)`。
 */
@Stable
public class MochiChipGroupState<T>(public val initial: ImmutableSet<T> = persistentSetOf()) {
    /** 当前选中的业务值集合 */
    public var selectedValues: ImmutableSet<T> by mutableStateOf(initial)

    /** 翻转 [value]：选了就去掉，没选就加上 */
    public fun toggle(value: T) {
        val current = selectedValues.toPersistentSet()
        selectedValues = if (value in selectedValues) current.removing(value) else current.adding(value)
    }

    /** 全选 [values]（替换当前选中集合） */
    public fun selectAll(values: Collection<T>) {
        selectedValues = values.toPersistentSet()
    }

    /** 清空全部选中 */
    public fun clear() {
        selectedValues = persistentSetOf()
    }

    public companion object {
        /**
         * 自定义元素类型 [T] 的保存方式：[save] 把当前集合转成 Bundle 能保存的对象（比如转成 name 的 List），
         * [restore] 再转回集合。得到的 Saver 传给 `rememberSaveable(saver = ...)` 创建状态。
         */
        public fun <T> saver(
            save: (selectedValues: ImmutableSet<T>) -> Any?,
            restore: (saved: Any?) -> ImmutableSet<T>,
        ): Saver<MochiChipGroupState<T>, Any> = listSaver<MochiChipGroupState<T>, Any?>(
            save = { listOf(save(it.selectedValues)) },
            restore = { saved -> MochiChipGroupState(restore(saved.firstOrNull())) },
        )

        /**
         * 直接存元素本身的 Saver（存为 List，恢复为持久集合）。要求 [T] 是 Android Bundle 能保存的类型；
         * 恢复按值相等匹配，不是按下标。
         */
        @Suppress("UNCHECKED_CAST")
        public fun <T> autoSaver(): Saver<MochiChipGroupState<T>, Any> = listSaver<MochiChipGroupState<T>, Any?>(
            save = { it.selectedValues.toList() },
            restore = { saved ->
                MochiChipGroupState(saved.filterNotNull().map { value -> value as T }.toPersistentSet())
            },
        )
    }
}

/**
 * 创建 [MochiChipGroupState] 并跨重建保存（旋转屏幕、恢复状态）。默认用 [MochiChipGroupState.autoSaver]，
 * 元素类型必须是 Android Bundle 能保存的类型；自定义类型用 [MochiChipGroupState.saver] 工厂自配 Saver。
 */
@Composable
public fun <T> rememberMochiChipGroupState(initial: ImmutableSet<T> = persistentSetOf()): MochiChipGroupState<T> =
    rememberSaveable(saver = MochiChipGroupState.autoSaver()) { MochiChipGroupState(initial) }

// 状态版便捷重载放在选择状态文件里：MochiSegmentedControl.kt 已超过 600 行，同包、同签名不变。

/**
 * 分段选择器（状态版）：选中值和回调都走 [state]，其余参数和数据驱动版 [MochiSegmentedControl] 一致。
 *
 * @param state 选中状态，用 [rememberMochiSegmentedState] 创建
 * @param items 可选项，逐项渲染
 * @param overflow [MochiSegmentedItem.label] 溢出时的处理（固定宽度下文字放不下时省略）
 */
@Composable
public fun <T> MochiSegmentedControl(
    state: MochiSegmentedState<T>,
    items: ImmutableList<MochiSegmentedItem<T>>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiSegmentedColors = MochiSegmentedDefaults.colors(),
    behavior: MochiSegmentedBehavior = MochiSegmentedDefaults.behavior(),
    overflow: TextOverflow = TextOverflow.Ellipsis,
): Unit = MochiSegmentedControl(
    selected = state.selected,
    onValueChange = { state.selected = it },
    items = items,
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    behavior = behavior,
    overflow = overflow,
)
