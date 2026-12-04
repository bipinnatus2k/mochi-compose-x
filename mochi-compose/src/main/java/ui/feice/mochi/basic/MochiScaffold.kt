// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import ui.feice.mochi.effect.glass.LocalGlassSources
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.rememberMochiBarBackdrop
import ui.feice.mochi.navigation.LocalMochiBottomBarInset
import ui.feice.mochi.theme.MochiDefaults

/**
 * 通用页面骨架，参数形式接近 Material 3 的 `Scaffold`：顶栏、底栏、覆盖层和正文都作为 composable 传入。
 * 它负责页面底色、玻璃栏的背景来源、底栏高度对正文的让位，以及栏里玻璃的取样环境；
 * 标题、标签栏这类有自己滚动逻辑的页面用 [ui.feice.mochi.navigation.MochiTitleScaffold] /
 * [ui.feice.mochi.navigation.MochiTabScaffold]，不用这里拼。
 *
 * - [topBar] 贴屏幕顶部，[bottomBar] 贴底部；两者都会先测量再摆放，正文拿到的 [PaddingValues]
 *   已经包含它们的高度（底栏还会与标签栏取较大者），需要避让时直接用
 *   （`Modifier.padding(innerPadding)` 或放进列表的 contentPadding）。
 * - 正文仍从 (0, 0) 铺满整块区域，底栏浮在正文上；不想避让（背景、渐隐等）就忽略 innerPadding。
 * - [overlay] 在最上层、铺满整块区域，用 `Modifier.align(...)` 放浮动的工具栏、键盘工具栏。
 *   旧的 [MochiToolbarScaffold] 就是这个槽的兼容入口。
 * - 主题的栏玻璃打开时，正文会录成一份背景来源给栏里的按钮取样；栏自己再叠底色，
 *   所以栏和正文是兄弟，不会取样到自己。关掉玻璃时不会多录一层。
 * - [bottomBar] 的高度同时写进 `LocalMochiBottomBarInset`；在标签页里嵌标题骨架时，
 *   标签栏和这里传的底栏取较大的那个，正文不会停在两条栏下面。
 *
 * @param background 页面底色，也是栏玻璃取样时垫在最底下的颜色
 * @param content 正文；拿到的是顶栏、底栏占用的内边距
 */
@Composable
public fun MochiScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    background: Color = MochiDefaults.groupedBackground(),
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberMochiBarBackdrop(background)
    val outerBackdrop = LocalMochiBackdrop.current
    val outerSources = LocalGlassSources.current
    val barBackdrop = backdrop ?: outerBackdrop
    // 栏里的玻璃取样正文；外面传进来的栏来源可能包含这张栏自己，不能再往里叠
    val barSources = if (backdrop != null) outerSources.copy(bar = null) else outerSources
    val outerBottomInset = LocalMochiBottomBarInset.current
    val density = LocalDensity.current
    Box(modifier.fillMaxSize().background(background)) {
        SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val top = subcompose(ScaffoldSlot.TopBar) {
                CompositionLocalProvider(
                    LocalMochiBackdrop provides barBackdrop,
                    LocalGlassSources provides barSources,
                ) { topBar() }
            }.map { it.measure(loose) }
            val topHeight = top.maxOfOrNull { it.height } ?: 0

            val bottom = subcompose(ScaffoldSlot.BottomBar) {
                CompositionLocalProvider(
                    LocalMochiBackdrop provides barBackdrop,
                    LocalGlassSources provides barSources,
                ) { bottomBar() }
            }.map { it.measure(loose) }
            val bottomHeight = bottom.maxOfOrNull { it.height } ?: 0

            val contentTop = with(density) { topHeight.toDp() }
            // 标签栏和这里自己的底栏取较大的那个，正文只让一次
            val contentBottom = maxOf(outerBottomInset, with(density) { bottomHeight.toDp() })
            val body = subcompose(ScaffoldSlot.Content) {
                CompositionLocalProvider(LocalMochiBottomBarInset provides contentBottom) {
                    Box(Modifier.fillMaxSize().mochiBackdropSource(backdrop)) {
                        content(PaddingValues(top = contentTop, bottom = contentBottom))
                    }
                }
            }.map { it.measure(loose) }

            layout(width, height) {
                body.forEach { it.place(0, 0) }
                top.forEach { it.place(0, 0) }
                bottom.forEach { it.place(0, height - bottomHeight) }
            }
        }
        CompositionLocalProvider(
            LocalMochiBackdrop provides barBackdrop,
            LocalGlassSources provides barSources,
        ) { overlay() }
    }
}

private enum class ScaffoldSlot { TopBar, BottomBar, Content }
