// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.navigation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.MochiDefaults

/**
 * 统一的页面标题骨架：大标题页和紧凑标题页只由 [largeTitle] 区分。
 *
 * - `largeTitle = true`：正文最上方是随内容滚动的大标题，滚进顶栏下面时小标题淡入、在顶部下拉时放大，
 *   停在标题区中间会吸附到展开或收起。等价于 [MochiLargeTitleScaffold]。
 * - `largeTitle = false`：始终只显示紧凑顶栏，不生成正文大标题、标题占位或吸附。等价于 [MochiCompactTitleScaffold]。
 *
 * 正文是竖向滚动容器，搜索栏、下拉刷新、越界回弹、拖动收键盘、滚动边缘效果和系统安全区都已接好；
 * 不要再套一层 `verticalScroll`。长页面请用 [MochiLazyTitleScaffold]。
 *
 * [navigationIcon]、[actions] 里的库顶栏按钮参与共享；侧推操作配置稳定 `navId`，图标配置 `contentKey`。
 * [bottomBar] 浮在正文底部，正文通过 `LocalMochiBottomBarInset` 自动留出它的高度
 * （含导航栏的整块高度），不用在列表末尾手写补白；放在标签页里时会和标签栏取较大的那个。
 *
 * @param bottomBar 底部工具栏等浮层；用 `MochiBottomToolbar` / `MochiFloatingToolbar`，内部可再用 `Modifier.align(...)`
 */
@Composable
public fun MochiTitleScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    largeTitle: Boolean = true,
    scrollState: ScrollState = rememberScrollState(),
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    searchBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable BoxScope.() -> Unit)? = null,
    background: Color = MochiDefaults.groupedBackground(),
    barHeight: Dp = MochiTitleBarDefaults.Height,
    contentSpacing: Dp = MochiListDefaults.SectionSpacing,
    onRefresh: (suspend () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    MochiTitleScaffoldLayout(
        title = title,
        largeTitle = largeTitle,
        subtitle = subtitle,
        scroll = rememberTitleScroll(scrollState),
        navigationIcon = navigationIcon,
        actions = actions,
        searchBar = searchBar,
        bottomBar = bottomBar,
        background = background,
        barHeight = barHeight,
        contentSpacing = contentSpacing,
        onRefresh = onRefresh,
        modifier = modifier,
        body = columnBody(scrollState, content),
    )
}

/**
 * [MochiTitleScaffold] 的懒加载版本：正文是 `LazyColumn`，只有屏幕附近的项在界面树里。
 * 长页面（分组多、一屏放不下）用它；[content] 里每个分组放一项，项里可改的状态用 `rememberSaveable`。
 * 大标题、搜索栏、顶栏交接、吸附、越界放大、下拉刷新和拖动收键盘都与 [MochiTitleScaffold] 相同。
 *
 * 兼容入口 [MochiLazyLargeTitleScaffold] / [MochiLazyCompactTitleScaffold] 保留，参数不变。
 */
@Composable
public fun MochiLazyTitleScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    largeTitle: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    searchBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable BoxScope.() -> Unit)? = null,
    background: Color = MochiDefaults.groupedBackground(),
    barHeight: Dp = MochiTitleBarDefaults.Height,
    contentSpacing: Dp = MochiListDefaults.SectionSpacing,
    onRefresh: (suspend () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    MochiTitleScaffoldLayout(
        title = title,
        largeTitle = largeTitle,
        subtitle = subtitle,
        scroll = rememberTitleScroll(listState),
        navigationIcon = navigationIcon,
        actions = actions,
        searchBar = searchBar,
        bottomBar = bottomBar,
        background = background,
        barHeight = barHeight,
        contentSpacing = contentSpacing,
        onRefresh = onRefresh,
        modifier = modifier,
        body = lazyBody(listState, content),
    )
}
