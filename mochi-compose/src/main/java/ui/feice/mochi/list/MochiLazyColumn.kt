// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.list

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 懒加载列表的间距包装：唯一对齐点。
 *
 * [spacing] 同时是 [LazyColumn] 的 `verticalArrangement = Arrangement.spacedBy(spacing)`
 * 和 [LocalMochiListItemSpacing] 提供给 [mochiListSection] 的值，两处同源、不会对不齐。
 * [mochiListSection] 的各行靠读 [LocalMochiListItemSpacing] 跨过项间距连成一张卡片；
 * 若不经本包装、裸用 `LazyColumn + mochiListSection`，必须保证两处同值：
 * `LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing))` 与
 * `CompositionLocalProvider(LocalMochiListItemSpacing provides spacing)` 写同一个 spacing。
 * 用本包装则无需关心。Mochi 的懒加载标题骨架（`MochiLazyLargeTitleScaffold` 等）内部同样
 * 同时设置两处，自己写的页面可用本包装替代裸 LazyColumn。
 *
 * @param modifier 列表的 Modifier
 * @param state 滚动状态；不传则 [rememberLazyListState]
 * @param contentPadding 内容内边距
 * @param reverseLayout 是否反向布局
 * @param horizontalAlignment 横向对齐
 * @param flingBehavior 惯性滚动行为；不传（null）则回退到 LazyColumn 默认的系统惯性，
 * 需要 Mochi 惯性时传 `MochiScrollDefaults.flingBehavior()`
 * @param userScrollEnabled 是否允许用户滚动
 * @param spacing 相邻项间距（默认 [MochiListDefaults.SectionSpacing]），同时注入 [LocalMochiListItemSpacing]
 * @param content 列表内容，通常放若干 [mochiListSection] 与普通 `item` / `items`
 */
@Composable
public fun MochiLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    flingBehavior: FlingBehavior? = null,
    userScrollEnabled: Boolean = true,
    spacing: Dp = MochiListDefaults.SectionSpacing,
    content: LazyListScope.() -> Unit,
) {
    // LazyColumn 的 flingBehavior 非空（默认系统惯性），null 时回退到框架默认（其内部已 remember）
    val defaultFling = ScrollableDefaults.flingBehavior()
    val resolvedFling = flingBehavior ?: defaultFling
    CompositionLocalProvider(LocalMochiListItemSpacing provides spacing) {
        LazyColumn(
            modifier = modifier,
            state = state,
            contentPadding = contentPadding,
            reverseLayout = reverseLayout,
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(spacing),
            flingBehavior = resolvedFling,
            userScrollEnabled = userScrollEnabled,
            content = content,
        )
    }
}
