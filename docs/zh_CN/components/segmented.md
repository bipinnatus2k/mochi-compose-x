# 分段选择器

位于 `ui.feice.mochi.basic` 包。

`MochiSegmentedControl` 实现 iOS 26 风格的等宽胶囊分段选择器：不透明的中性灰胶囊轨道中承载一枚带柔和接触投影（`MochiTheme.shadows.contact`）的抬升亮色滑块，滑块的高光、跟手弹性与拖尾拉伸动画与[标签栏](tabbar.md)共用同一套引擎。默认是实体；主题开启控件玻璃且图形档位支持着色器时，按住选中块会抬起成带折射、高光和投影的玻璃透镜，标签和轨道会一起被折射。

## 基本用法

```kotlin
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.MochiSegmentedDefaults

var selected by remember { mutableIntStateOf(0) }

MochiSegmentedControl(
    selectedIndex = selected,
    onSelect = { selected = it },
    items = persistentListOf("日", "周", "月", "年"),
    modifier = Modifier.fillMaxWidth(),
)

// 紧凑列表参数行中可收窄为自适应宽度并调低高度
MochiSegmentedControl(
    selectedIndex = unitIndex,
    onSelect = { unitIndex = it },
    items = persistentListOf("摄氏", "华氏"),
    behavior = MochiSegmentedDefaults.behavior(height = 32.dp),
)
```

新代码请用泛型版：状态持有业务值（枚举、数据类或任意类型）而不是下标，每项用 `MochiSegmentedItem` 描述，还能逐项加图标、尾随内容或禁用。下面下标版签名保留但已废弃。

```kotlin
import androidx.compose.runtime.mutableStateOf
import ui.feice.mochi.basic.MochiSegmentedItem

enum class Range { Day, Week, Month, Year }

var range by remember { mutableStateOf(Range.Week) }
val rangeItems = remember {
    persistentListOf(
        MochiSegmentedItem(Range.Day, "日"),
        MochiSegmentedItem(Range.Week, "周"),
        MochiSegmentedItem(Range.Month, "月"),
        MochiSegmentedItem(Range.Year, "年"),
    )
}

MochiSegmentedControl(
    selected = range,
    onValueChange = { range = it },
    items = rangeItems,
    modifier = Modifier.fillMaxWidth(),
)
```

### 多选：`MochiMultiSegmentedControl`

点一项就把它的业务值在选中集里翻转（加入或取消）后回调新集合，选中态完全由集合驱动，不用再逐项接线。已选再点是取消选中，不是单选版那种防重复触发；按住已选段拖到别的可用段松手是加入目标段、原段保持选中，按住已选段不拖松手则是取消自己，按住未选段时与单选一致（松手后块滑过去表示加入）。

```kotlin
import androidx.compose.runtime.mutableStateOf
import kotlinx.collections.immutable.persistentSetOf
import ui.feice.mochi.basic.MochiMultiSegmentedControl

var pickedRanges by remember { mutableStateOf(persistentSetOf<Range>()) }

MochiMultiSegmentedControl(
    selectedValues = pickedRanges,
    onSelectionChange = { pickedRanges = it },
    items = rangeItems,
    modifier = Modifier.fillMaxWidth(),
)
```

- **逐项语义**：每项带 `toggleableState`（checked = 已选），代替单选版的 `selected` 属性。值不在 `items` 中的成员不画任何段，但翻转回调会原样保留它们。`MochiSegmentedItem.enabled` 为 `false` 的项点不到、滑动经过会跳过，同单选口径；整组可用 `enabled` 禁用。
- **视觉取舍**：轨道里仍然只有一块滑动的选中块（复用单选的位置弹簧），它只跟随最近一次加入选中集的那一项；其余已选段没有块，靠文字加粗 + `MochiSegmentedColors.selectedContent` 色与未选段区分，静态截图下已选多项可辨。取消选中时若取消的正是块所在项，块滑到集合里最靠后的一项；集合为空时块隐藏。初始 / 外部改集时块停在集合的最后一项。让每个已选段各有一块静止的胶囊需要给每段各起一个位置弹簧，不在本次范围。

### 选择状态：`MochiSegmentedState`

不想自己维护 `selected` / `onValueChange` 时可以用状态类持有选中值，再把状态传给状态版 `MochiSegmentedControl(state = ..., items = ...)`，其余参数和数据驱动版一致。状态版便捷重载位于 `MochiSelectionState.kt`，与控件同在 `ui.feice.mochi.basic` 包。

```kotlin
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.rememberMochiSegmentedState

val state = rememberMochiSegmentedState(initial = Range.Week)

MochiSegmentedControl(
    state = state,
    items = rangeItems,
    modifier = Modifier.fillMaxWidth(),
)
```

- `state.selected` 是当前选中的业务值；没有值相等的项时表示什么都没选中（选中块隐藏，不会夹紧到第一项）。值域本身可空且某一项的 `value` 为 `null` 时，`state.selected = null` 就表示选中的正是那一项。
- `rememberMochiSegmentedState(initial)` 默认用 `MochiSegmentedState.autoSaver()` 保存（旋转屏幕、恢复状态后仍在），要求值类型是 Android Bundle 能保存的类型（String、Int、Long、Boolean、Float 等基本类型及其可保存集合，或 Parcelable 类型）；恢复按值相等匹配，不是按下标，重排 `items` 后仍选中原来的那一项。
- 自定义类型（比如枚举）用 `MochiSegmentedState.saver(save, restore)` 工厂提供存取转换（比如枚举转成 `name`），把得到的 Saver 传给 `rememberSaveable(saver = ...)` 创建状态。

## 参数

### MochiSegmentedControl（泛型版，推荐）

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `selected` | `T?` | 必填 | 当前选中值；`items` 中没有值相等的项时不选中任何一段（选中块隐藏，不夹紧到第一段）。值域可空且某项 `value` 为 `null` 时，`selected = null` 表示选中的正是那一项 |
| `onValueChange` | `(T) -> Unit` | 必填 | 选中项变更回调，参数为新选中项的业务值；点击已选中项不重复触发 |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | 必填 | 各段项列表（值与文案见下方 `MochiSegmentedItem`） |
| `modifier` | `Modifier` | `Modifier` | 修饰符 |
| `enabled` | `Boolean` | `true` | 是否可用；为 `false` 时整体不透明度降至 `0.38f` 并关闭手势输入 |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | 轨道、滑块、选中文字、未选中文字与滑块投影配色 |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | 高度、文字左右内边距、果冻拉伸、拖尾系数、按压放大与触感反馈配置 |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | 每项文字溢出时的处理（固定宽度下文字放不下时省略） |

### MochiMultiSegmentedControl（多选版）

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `selectedValues` | `ImmutableSet<T>` | 必填 | 当前选中的业务值集合；值不在 `items` 中的成员不画任何段，但翻转回调会原样保留它们 |
| `onSelectionChange` | `(ImmutableSet<T>) -> Unit` | 必填 | 点一项翻转（加入或取消）后的新集合回调；已选再点是取消选中，不防重复触发 |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | 必填 | 各段项列表（值与文案见下方 `MochiSegmentedItem`） |
| `modifier` | `Modifier` | `Modifier` | 修饰符 |
| `enabled` | `Boolean` | `true` | 是否可用；为 `false` 时整体不透明度降至 `0.38f` 并关闭手势输入 |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | 轨道、滑块、选中文字、未选中文字与滑块投影配色 |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | 高度、文字左右内边距、果冻拉伸、拖尾系数、按压放大与触感反馈配置 |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | 每项文字溢出时的处理（固定宽度下文字放不下时省略） |

多选的逐项语义与视觉取舍见上方「多选」小节；逐项带 `toggleableState`（checked = 已选），轨道里只有一块跟随最近加入项的滑动选中块。

### MochiSegmentedControl（状态版）与 `MochiSegmentedState`

状态版便捷重载位于 `MochiSelectionState.kt`，同在 `ui.feice.mochi.basic` 包：选中值和回调都走 `state`，其余参数（`modifier` / `enabled` / `colors` / `behavior` / `overflow`）和数据驱动版一致。

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `state` | `MochiSegmentedState<T>` | 必填 | 选中状态，用 `rememberMochiSegmentedState()` 创建 |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | 必填 | 各段项列表（值与文案见下方 `MochiSegmentedItem`） |
| `modifier` | `Modifier` | `Modifier` | 修饰符 |
| `enabled` | `Boolean` | `true` | 是否可用；为 `false` 时整体不透明度降至 `0.38f` 并关闭手势输入 |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | 轨道、滑块、选中文字、未选中文字与滑块投影配色 |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | 高度、文字左右内边距、果冻拉伸、拖尾系数、按压放大与触感反馈配置 |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | 每项文字溢出时的处理（固定宽度下文字放不下时省略） |

`MochiSegmentedState(initial)` 的 `selected` 是当前选中的业务值；没有值相等的项时表示什么都没选中。`rememberMochiSegmentedState(initial = null)` 默认用 `MochiSegmentedState.autoSaver()` 跨重建保存，要求值类型是 Android Bundle 能保存的类型，恢复按值相等匹配而不是按下标；自定义类型用 `MochiSegmentedState.saver(save, restore)` 工厂自配 Saver 后传给 `rememberSaveable(saver = ...)`。

### MochiSegmentedItem

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `value` | `T` | 必填 | 该项的业务值，与 `selected` 按相等比较 |
| `label` | `String` | 必填 | 该段单行文案 |
| `icon` | `(@Composable (tint: Color) -> Unit)?` | `null` | 文字前的图标插槽，着色跟选中态（选中用 `selectedContent`，未选中用 `content`） |
| `enabled` | `Boolean` | `true` | `false` 时该项点不到；按住滑动跳过它，松手停在它上面时落到最近的可用项 |
| `trailing` | `(@Composable () -> Unit)?` | `null` | 文字后的内容插槽（如角标） |

### MochiSegmentedControl（下标版，已废弃）

下标版 `selectedIndex` / `onSelect` / `items: ImmutableList<String>` 签名保留但已废弃（`@Deprecated`），新代码请用上面的泛型版。下标版参数语义如下：

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `selectedIndex` | `Int` | 必填 | 当前选中段的下标（自动钳制在 `0..items.lastIndex` 范围内；`items` 为空时不渲染）。已废弃，用泛型版 |
| `onSelect` | `(Int) -> Unit` | 必填 | 选中项变更回调。已废弃，用泛型版 |
| `items` | `ImmutableList<String>` | 必填 | 各段单行文案列表。已废弃，用泛型版 |
| `modifier` | `Modifier` | `Modifier` | 修饰符 |
| `enabled` | `Boolean` | `true` | 是否可用；为 `false` 时整体不透明度降至 `0.38f` 并关闭手势输入 |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | 轨道、滑块、选中文字、未选中文字与滑块投影配色 |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | 高度、文字左右内边距、果冻拉伸、拖尾系数、按压放大与触感反馈配置 |

### MochiSegmentedBehavior

通过 `MochiSegmentedDefaults.behavior(...)` 创建：

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `height` | `Dp` | `36.dp` | 胶囊轨道高度（设置行内紧凑排布可使用 `32.dp`） |
| `segmentPadding` | `Dp` | `14.dp` | 未指定固定宽度时每段文字左右两侧的最小内边距 |
| `gel` | `Float` | `0.6f` | 滑块移动过程中的果冻形变与拉长变薄强度；传 `0f` 关闭 |
| `trail` | `Float` | `0.55f` | 滑块移动时后沿滞后比例（`0f..1f`）；传 `0f` 关闭拖尾并切换为按速度对称果冻拉伸 |
| `pressScale` | `Float` | `1.14f` | 按住当前选中滑块时的放大倍数，滑块纵向会轻微胀出轨道上下缘 |
| `hapticProfile` | `MochiHapticProfile` | `MochiHapticProfile.IosLike` | 点选切换与按住滑选经过分段时的触感反馈档位 |

### MochiSegmentedColors

通过 `MochiSegmentedDefaults.colors(...)` 创建：

| 参数 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `track` | `Color` | `MochiSegmentedDefaults.trackColor()` | 胶囊轨道的不透明底色 |
| `thumb` | `Color` | 浅色 `surfaceContainerLowest` / 深色 `surfaceBright` | 抬升选中滑块的填充色 |
| `selectedContent` | `Color` | `onSurface` | 选中段的文字颜色 |
| `content` | `Color` | `onSurface` | 未选中段的文字颜色（与 iOS 26 一致，默认与选中段同色，靠字重区分） |
| `shadow` | `Color` | `shadow` | 选中滑块的接触投影基色（内部按 `22%` 浓度绘制软影） |

## 默认值

`MochiSegmentedDefaults` 提供以下方法：

| 名称 | 值 | 说明 |
|---|---|---|
| `trackColor()` | `Color` | 将系统填充色（`MochiDefaults.fill()`）预合成至分组底色（深色）或 `surfaceContainer`（浅色）之上，生成放在卡片、面板、玻璃或网页上方都不透底的统一灰色轨道 |
| `colors(...)` | `MochiSegmentedColors` | 基于当前 `MochiTheme.colorScheme` 生成分段选择器配色 |
| `behavior(...)` | `MochiSegmentedBehavior` | 创建尺寸、弹性形变与触感参数实例 |

## 交互与几何细节

- **轻点切换与单胶囊拖尾**：轻点未选中段时，按住期间该段文字不透明度降至 `0.55f`；在轨道有效范围内抬手触发轻震并驱动滑块滑向目标段，滑出轨道外抬手则取消切换。当 `trail > 0f` 时，滑块前沿跟随目标位置、后沿落在滞后位置上，整块连成单条拉长且略微收窄的胶囊，到达目标段后收回，全程保持单一轮廓而不会在中间鼓起。
- **按住滑块拖动滑选**：直接在当前选中滑块上按下时，滑块横向放大至 `pressScale`（纵向按 `0.6×` 增幅轻微胀出轨道边界），同时点亮滑块与轨道双层高光；不松手横向拖动即可连续滑选，滑过每一段都会触发轻震。拖出左右两端时受橡皮筋阻尼约束，轨道横向包住滑块同步拉长，整条控件随手指产生最高横向 `4.dp`、纵向 `2.dp` 的跟手微移。
- **字重连续过渡**：分段文案采用 `footnote` 字阶，普通态与 `FontWeight.SemiBold` 加粗态双层叠放，不透明度随滑块实时位置连续交叉过渡，滑块掠过任意分段时文字粗细与颜色平滑变化。
- **宽度测量与同心圆角**：滑块四周与轨道保持 `2.dp` 同心内缩，并挂载 `mochiConcentricOutline()` 保证内外圆角同心。各段始终等宽：传入固定宽度约束（如 `Modifier.fillMaxWidth()`）时均分扣除两侧内缩后的总宽；未传固定宽度时按 `n × (最长文案宽 + 2 × segmentPadding) + 4.dp` 自适应收拢。每个分段向无障碍语义树暴露 `Role.Tab`、`selected` 与点击动作。
