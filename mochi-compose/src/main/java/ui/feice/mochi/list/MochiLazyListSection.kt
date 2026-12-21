// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package ui.feice.mochi.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import ui.feice.mochi.shape.MochiContinuity

/**
 * 懒加载列表里相邻两项之间的间距（`LazyColumn(verticalArrangement = Arrangement.spacedBy(x))` 的 x）。
 * [mochiListSection] 的各行要跨过这段间距连成一张卡片，所以得知道它是多少。
 * [ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold] / [ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold]
 * 自己会提供；[MochiLazyColumn] 是唯一对齐点：它把同一个 spacing 同时设为 `verticalArrangement`
 * 并提供到这里，无需再手写两份。裸 `LazyColumn + mochiListSection` 时须保证两处同值：
 * `verticalArrangement = Arrangement.spacedBy(spacing)` 与
 * `CompositionLocalProvider(LocalMochiListItemSpacing provides spacing)` 写同一个 spacing。
 */
public val LocalMochiListItemSpacing: ProvidableCompositionLocal<Dp> = compositionLocalOf { 0.dp }

/** [mochiListSection] 里加行的地方 */
public interface MochiListSectionScope {
    /** 一行（里面通常是一个 [MochiListRow]；放几个也行，它们算同一段，分隔线照常画） */
    public fun row(key: Any? = null, contentType: Any? = null, content: @Composable () -> Unit)

    /** [count] 行，第 index 行的内容由 [content] 给出 */
    public fun rows(
        count: Int,
        key: ((index: Int) -> Any)? = null,
        contentType: (index: Int) -> Any? = { null },
        content: @Composable (index: Int) -> Unit,
    )
}

/** 一组数据各占一行 */
public inline fun <T> MochiListSectionScope.rows(
    items: List<T>,
    noinline key: ((item: T) -> Any)? = null,
    crossinline contentType: (item: T) -> Any? = { null },
    crossinline content: @Composable (item: T) -> Unit,
): Unit = rows(
    count = items.size,
    key = if (key != null) { index: Int -> key(items[index]) } else null,
    contentType = { index: Int -> contentType(items[index]) },
) { index -> content(items[index]) }

/**
 * 懒加载版的 [MochiListSection]：小标题 + 一张分组卡片 + 说明，但卡片里**每一行是懒加载列表的一项**，
 * 只有屏幕附近的行会组合，几百行的分组也不卡。看起来和 [MochiListSection] 一样：首行上圆角、末行下圆角，
 * 行与行之间的分隔线从文字起点开始、按下时上下两条线一起淡出。
 *
 * ```
 * MochiLazyCompactTitleScaffold(title = "来源") {
 *     mochiListSection("sources", header = "全部来源") {
 *         rows(sources, key = { it.id }) { s -> MochiListRow(s.name, value = s.status, chevron = true, onClick = { open(s) }) }
 *     }
 * }
 * ```
 *
 * 不要在 LazyColumn 里一行套一个 MochiListCard（那是一串小卡片，不是分组），也不要把小标题单独写成一项
 * （会多出一段列表间距，小标题离卡片 38dp 而不是 10dp）。
 *
 * 行跨过列表的项间距连在一起，间距从 [LocalMochiListItemSpacing] 读；Mochi 的懒加载标题骨架与
 * [MochiLazyColumn] 已经提供了同一个 spacing 本地值与纵向排布（唯一对齐点）。
 * 裸 `LazyColumn + mochiListSection` 时须保证两处同值（见 [LocalMochiListItemSpacing]）。
 *
 * 行 key 契约：行 key 非 null 时拼成 `"$key:${rowKey}"`（仍走 toString，但要求能转成有区别的字符串）；
 * 为 null 时用含段键与下标的位置键 `"$key#$index"`，不走对象 toString 全貌——此时增删后状态按位保留
 *（第 i 行的 rememberSaveable 仍属于插入后落在第 i 位的那一行）。需要按数据身份保留状态时给行传 key。
 *
 * @param key 分组的标识，同一个列表里唯一（各行的列表 key 由它拼成字符串，见上）
 * @param header 卡片上方的小标题
 * @param footer 卡片下方的说明
 * @param colors 不给就用 [MochiListDefaults.colors]
 * @param showDividers 要不要画行间分隔线（默认画，和非懒版 [MochiListSection] / [MochiListCard] 对齐）
 * @param animateHeight 内容高度要不要平滑变化；已有逐帧高度动画时可关闭。**懒版默认 false** 保持现行行为，
 * （非懒版默认 true），需要时显式传 true
 */
public fun LazyListScope.mochiListSection(
    key: Any,
    header: String? = null,
    footer: String? = null,
    colors: MochiListColors? = null,
    showDividers: Boolean = true,
    animateHeight: Boolean = false,
    content: MochiListSectionScope.() -> Unit,
) {
    val rows = SectionRows().apply(content)
    val total = rows.total
    if (total == 0) {
        if (header != null || footer != null) {
            item(key = "mochi-section:$key") {
                val c = colors ?: MochiListDefaults.colors()
                Column(Modifier.fillMaxWidth()) {
                    if (header != null) MochiListSectionHeader(header, color = c.secondary)
                    if (footer != null) MochiListSectionFooter(footer, color = c.secondary)
                }
            }
        }
        return
    }
    rows.intervals.forEach { iv ->
        items(
            count = iv.count,
            // 行 key 非 null：拼成 "$key:${rowKey}"（仍走 toString，但要求能转成有区别的字符串）；
            // 为 null：用含段键与下标的位置键 "$key#${iv.start + i}"，不走对象 toString 全貌。
            // 位置键下增删后状态按位保留（第 i 行的 rememberSaveable 仍属于插入后落在第 i 位的那一行）；
            // 需要按数据身份保留状态时给行传 key，且保证 key.toString() 互不重复。
            key = { i ->
                val rowKey = iv.key?.invoke(i)
                if (rowKey != null) "mochi-section:$key:$rowKey" else "mochi-section:$key#${iv.start + i}"
            },
            // 行 contentType 为空传 null（不再全行共用单例）；非空才包装成 SectionRowType 供动画判断
            contentType = { i -> iv.contentType(i)?.let(::SectionRowType) },
        ) { i ->
            val index = iv.start + i
            SectionSegment(
                section = key,
                index = index,
                first = index == 0,
                last = index == total - 1,
                header = header.takeIf { index == 0 },
                footer = footer.takeIf { index == total - 1 },
                colors = colors,
                showDividers = showDividers,
                animateHeight = animateHeight,
            ) { iv.content(i) }
        }
    }
}

/**
 * 分组里一行非空的 contentType 包装。条目动画（[withMochiItemAnimation]）认它：
 * 仅当 contentType 是 [SectionRowType] 时跳过条目插入淡入；非 [SectionRowType] 的行照常淡入。
 * 分组行不做淡入是因为每段卡片往下多画一截盖住项间距（[coverItemSpacing]），
 * 淡入的半透明图层只按条目自己的范围离屏画，多画的那截被切掉，淡入那几帧行间露缝、最后一行字被裁
 * （转场途中数据才到时最明显）。行 contentType 为空时直接传 null，不再套此包装。
 */
@Immutable
internal data class SectionRowType(val type: Any)

private val SectionCornerBoth: Shape = ContinuousRoundedRectangle(
    MochiListDefaults.SectionCorner,
    MochiListDefaults.SectionCorner,
    MochiListDefaults.SectionCorner,
    MochiListDefaults.SectionCorner,
    MochiContinuity,
)
private val SectionCornerTop: Shape = ContinuousRoundedRectangle(
    MochiListDefaults.SectionCorner,
    MochiListDefaults.SectionCorner,
    0.dp,
    0.dp,
    MochiContinuity,
)
private val SectionCornerBottom: Shape = ContinuousRoundedRectangle(
    0.dp,
    0.dp,
    MochiListDefaults.SectionCorner,
    MochiListDefaults.SectionCorner,
    MochiContinuity,
)

private class SectionInterval(
    val start: Int,
    val count: Int,
    val key: ((Int) -> Any)?,
    val contentType: (Int) -> Any?,
    val content: @Composable (Int) -> Unit,
)

private class SectionRows : MochiListSectionScope {
    val intervals = ArrayList<SectionInterval>()
    var total = 0

    override fun row(key: Any?, contentType: Any?, content: @Composable () -> Unit) {
        rows(1, if (key != null) { _ -> key } else null, { contentType }) { content() }
    }

    override fun rows(count: Int, key: ((Int) -> Any)?, contentType: (Int) -> Any?, content: @Composable (Int) -> Unit) {
        if (count <= 0) return
        intervals += SectionInterval(total, count, key, contentType, content)
        total += count
    }
}

@Composable
private fun SectionSegment(
    section: Any,
    index: Int,
    first: Boolean,
    last: Boolean,
    header: String?,
    footer: String?,
    colors: MochiListColors?,
    showDividers: Boolean,
    animateHeight: Boolean,
    content: @Composable () -> Unit,
) {
    val c = colors ?: MochiListDefaults.colors()
    // 中间行用 RectangleShape，避免每行构造零圆角的 G2 Outline.Generic(Path)
    val shape = when {
        first && last -> SectionCornerBoth
        first -> SectionCornerTop
        last -> SectionCornerBottom
        else -> RectangleShape
    }
    val spacing = if (last) 0.dp else LocalMochiListItemSpacing.current
    val link = if (last) {
        null
    } else {
        remember(section, index) { SectionSegmentLink(section, index) }.also {
            DisposableEffect(it) { onDispose { it.release() } }
        }
    }
    val cardModifier = if (last) Modifier else Modifier.coverItemSpacing(spacing)
    if (header == null && footer == null) {
        ListCardImpl(
            // 不是末行：报告的高度少一段项间距，画出来的部分正好盖住和下一行之间那段间距，两行连成一张卡片
            modifier = cardModifier,
            colors = c,
            showDividers = showDividers,
            animateHeight = animateHeight,
            shape = shape,
            topEdge = first,
            bottomEdge = last,
            staticDividers = true,
            link = link,
            content = content,
        )
    } else {
        Column(Modifier.fillMaxWidth()) {
            if (header != null) MochiListSectionHeader(header, color = c.secondary)
            ListCardImpl(
                modifier = cardModifier,
                colors = c,
                showDividers = showDividers,
                animateHeight = animateHeight,
                shape = shape,
                topEdge = first,
                bottomEdge = last,
                staticDividers = true,
                link = link,
                content = content,
            )
            if (footer != null) MochiListSectionFooter(footer, color = c.secondary)
        }
    }
}

private fun Modifier.coverItemSpacing(spacing: Dp): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val spacingPx = spacing.roundToPx().coerceAtLeast(0)
    val cut = spacingPx.coerceAtMost(p.height)
    // 当子项（如左滑删除收起）高度小于列表项间距时，向下贴齐下一段的顶边，避免卡片在收起后半段从中间撕裂露底
    val shiftDown = (spacingPx - p.height).coerceAtLeast(0)
    layout(p.width, p.height - cut) { p.place(0, shiftDown) }
}

/** 懒加载分组里相邻两段互相找到对方：段间分隔线要跟着下一段第一行的按下一起淡出 */
@Stable
internal class SectionSegmentLink(section: Any, index: Int) {
    private val self = SegmentKey(section, index)
    private val nextKey = SegmentKey(section, index + 1)
    private var published: ListItemInfo? = null

    fun publish(info: ListItemInfo?) {
        if (info === published) return
        published = info
        if (info == null) Links.remove(self) else Links[self] = info
    }

    fun next(): ListItemInfo? = Links[nextKey]

    fun release() {
        if (published != null && Links[self] === published) Links.remove(self)
        published = null
    }

    private data class SegmentKey(val section: Any, val index: Int)

    private companion object {
        // 只在主线程的测量 / 绘制里读写
        val Links = HashMap<SegmentKey, ListItemInfo>()
    }
}
