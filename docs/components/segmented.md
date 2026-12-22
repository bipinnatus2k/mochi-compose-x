# Segmented Control

In `ui.feice.mochi.basic`.

`MochiSegmentedControl` implements the iOS 26 equal-width capsule segmented control: an opaque neutral gray track holding a raised light capsule thumb with a soft contact shadow (`MochiTheme.shadows.contact`), sharing its radial glow, follow spring, and trailing-capsule deformation engine with the [Tab bar](tabbar.md). It stays solid at rest; when control glass is enabled and the graphics level supports shaders, holding the selection lifts it into a refractive glass lens with highlight and shadow that refracts the track and labels.

## Usage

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
    items = persistentListOf("Day", "Week", "Month", "Year"),
    modifier = Modifier.fillMaxWidth(),
)

// Compact intrinsic-width control inside a settings row
MochiSegmentedControl(
    selectedIndex = unitIndex,
    onSelect = { unitIndex = it },
    items = persistentListOf("°C", "°F"),
    behavior = MochiSegmentedDefaults.behavior(height = 32.dp),
)
```

New code should use the generic overload: state holds the business value (an enum, data class, or any type) instead of an index, and each segment is described by a `MochiSegmentedItem`, which can also carry per-item icons, trailing content, or disabled state. The index-based signature below is kept but deprecated.

```kotlin
import androidx.compose.runtime.mutableStateOf
import ui.feice.mochi.basic.MochiSegmentedItem

enum class Range { Day, Week, Month, Year }

var range by remember { mutableStateOf(Range.Week) }
val rangeItems = remember {
    persistentListOf(
        MochiSegmentedItem(Range.Day, "Day"),
        MochiSegmentedItem(Range.Week, "Week"),
        MochiSegmentedItem(Range.Month, "Month"),
        MochiSegmentedItem(Range.Year, "Year"),
    )
}

MochiSegmentedControl(
    selected = range,
    onValueChange = { range = it },
    items = rangeItems,
    modifier = Modifier.fillMaxWidth(),
)
```

### Multi-select: `MochiMultiSegmentedControl`

Tapping a segment flips its business value in the selected set (add or remove) and reports the new set, with selection driven entirely by the set — no per-item wiring. Tapping an already-selected segment deselects it; this is not the single-select guard against re-firing. Holding a selected segment and dragging to another enabled segment adds the target while keeping the original selected; holding a selected segment and releasing in place deselects itself. Holding an unselected segment behaves like single-select (the thumb slides over on release, signaling the add).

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

- **Per-item semantics**: Each item carries `toggleableState` (checked = selected) instead of the single-select `selected` property. Members of the set that are not in `items` draw no segment, but flip callbacks preserve them unchanged. Items with `MochiSegmentedItem.enabled = false` cannot be tapped and scrubbing skips them, same as single-select; disable the whole group with `enabled`.
- **Visual trade-off**: The track still holds a single sliding thumb (reusing the single-select position spring), and it follows only the most recently added item. Other selected segments have no thumb and are distinguished by bold text plus `MochiSegmentedColors.selectedContent`, so multiple selections remain readable in a static screenshot. Deselecting the thumb's item slides the thumb to the last item in the set, and an empty set hides the thumb. On first composition or an external set change the thumb rests on the last item of the set. Giving every selected segment its own resting capsule would need one position spring per segment, which is out of scope here.

### Selection state: `MochiSegmentedState`

When handling `selected` / `onValueChange` yourself is unnecessary overhead, hold the value in a state object and pass it to the state-based `MochiSegmentedControl(state = ..., items = ...)`; every other parameter matches the data-driven overload. The state-based convenience overload lives in `MochiSelectionState.kt`, in the same `ui.feice.mochi.basic` package.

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

- `state.selected` is the current business value; when no item equals it, nothing is selected (the thumb hides instead of clamping to the first item). With a nullable value type whose null-valued item exists, `state.selected = null` selects that item.
- `rememberMochiSegmentedState(initial)` saves by default with `MochiSegmentedState.autoSaver()` (surviving rotation and state restoration), which requires the value type to be an Android Bundle-savable type (String, Int, Long, Boolean, Float and savable collections, or Parcelable). Restoration matches by value equality, not by index, so reordering `items` keeps the same item selected.
- For custom types (such as enums), build a saver with the `MochiSegmentedState.saver(save, restore)` factory (for example converting an enum to its `name`) and create the state via `rememberSaveable(saver = ...)`.

## Parameters

### MochiSegmentedControl (generic, recommended)

| Parameter | Type | Default | Description |
|---|---|---|---|
| `selected` | `T?` | Required | Currently selected value; no segment is selected (the thumb hides instead of clamping to the first segment) when no item equals it. With a nullable value type whose item value is `null`, `selected = null` selects that item |
| `onValueChange` | `(T) -> Unit` | Required | Callback invoked with the newly selected item's value; tapping the already-selected segment does not re-fire it |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | Required | Segment items (value and label; see `MochiSegmentedItem` below) |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the control |
| `enabled` | `Boolean` | `true` | Controls the enabled state; lowers overall alpha to `0.38f` and disables pointer input when `false` |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | Track, thumb, selected label, unselected label, and thumb shadow colors |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | Height, segment padding, jelly stretch, trailing lag, press scale, and haptic profile |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | How label overflow is handled (ellipsizes at fixed width) |

### MochiMultiSegmentedControl (multi-select)

| Parameter | Type | Default | Description |
|---|---|---|---|
| `selectedValues` | `ImmutableSet<T>` | Required | Currently selected business values; set members absent from `items` draw no segment but are preserved by flip callbacks |
| `onSelectionChange` | `(ImmutableSet<T>) -> Unit` | Required | Invoked with the new set after a tap flips one value (add or remove); tapping a selected segment deselects it rather than being ignored |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | Required | Segment items (value and label; see `MochiSegmentedItem` below) |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the control |
| `enabled` | `Boolean` | `true` | Controls the enabled state; lowers overall alpha to `0.38f` and disables pointer input when `false` |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | Track, thumb, selected label, unselected label, and thumb shadow colors |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | Height, segment padding, jelly stretch, trailing lag, press scale, and haptic profile |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | How label overflow is handled (ellipsizes at fixed width) |

See Multi-select above for per-item semantics and the visual trade-off: each item carries `toggleableState` (checked = selected), and the lone sliding thumb follows only the most recently added item.

### MochiSegmentedControl (state-based) and `MochiSegmentedState`

The state-based convenience overload lives in `MochiSelectionState.kt`, in the same `ui.feice.mochi.basic` package: selection and its callback both go through `state`, and every other parameter (`modifier` / `enabled` / `colors` / `behavior` / `overflow`) matches the data-driven overload.

| Parameter | Type | Default | Description |
|---|---|---|---|
| `state` | `MochiSegmentedState<T>` | Required | Selection state, created with `rememberMochiSegmentedState()` |
| `items` | `ImmutableList<MochiSegmentedItem<T>>` | Required | Segment items (value and label; see `MochiSegmentedItem` below) |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the control |
| `enabled` | `Boolean` | `true` | Controls the enabled state; lowers overall alpha to `0.38f` and disables pointer input when `false` |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | Track, thumb, selected label, unselected label, and thumb shadow colors |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | Height, segment padding, jelly stretch, trailing lag, press scale, and haptic profile |
| `overflow` | `TextOverflow` | `TextOverflow.Ellipsis` | How label overflow is handled (ellipsizes at fixed width) |

`MochiSegmentedState(initial)` exposes `selected`, the current business value; when no item equals it, nothing is selected. `rememberMochiSegmentedState(initial = null)` saves across rebuilds by default with `MochiSegmentedState.autoSaver()`, which requires an Android Bundle-savable value type and restores by value equality rather than index; for custom types, build a saver with `MochiSegmentedState.saver(save, restore)` and pass it to `rememberSaveable(saver = ...)`.

### MochiSegmentedItem

| Parameter | Type | Default | Description |
|---|---|---|---|
| `value` | `T` | Required | The item's business value, matched against `selected` by equality |
| `label` | `String` | Required | Single-line segment label |
| `icon` | `(@Composable (tint: Color) -> Unit)?` | `null` | Leading icon slot tinted by selection state (`selectedContent` when selected, `content` otherwise) |
| `enabled` | `Boolean` | `true` | When `false`, the item cannot be tapped; hold-and-scrub skips it and releasing on it settles on the nearest enabled item |
| `trailing` | `(@Composable () -> Unit)?` | `null` | Trailing content slot (such as a badge) |

### MochiSegmentedControl (index-based, deprecated)

The index-based `selectedIndex` / `onSelect` / `items: ImmutableList<String>` signature is kept but deprecated (`@Deprecated`); new code should use the generic overload above. Index-based parameter semantics:

| Parameter | Type | Default | Description |
|---|---|---|---|
| `selectedIndex` | `Int` | Required | Currently selected segment index (coerced to `0..items.lastIndex`; renders nothing when `items` is empty). Deprecated, use the generic overload |
| `onSelect` | `(Int) -> Unit` | Required | Callback invoked with the newly selected segment index. Deprecated, use the generic overload |
| `items` | `ImmutableList<String>` | Required | Single-line segment labels. Deprecated, use the generic overload |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the control |
| `enabled` | `Boolean` | `true` | Controls the enabled state; lowers overall alpha to `0.38f` and disables pointer input when `false` |
| `colors` | `MochiSegmentedColors` | `MochiSegmentedDefaults.colors()` | Track, thumb, selected label, unselected label, and thumb shadow colors |
| `behavior` | `MochiSegmentedBehavior` | `MochiSegmentedDefaults.behavior()` | Height, segment padding, jelly stretch, trailing lag, press scale, and haptic profile |

### MochiSegmentedBehavior

Create an instance with `MochiSegmentedDefaults.behavior(...)`:

| Parameter | Type | Default | Description |
|---|---|---|---|
| `height` | `Dp` | `36.dp` | Capsule track height (`32.dp` fits compact setting rows) |
| `segmentPadding` | `Dp` | `14.dp` | Minimum horizontal padding on each side of a label when measuring intrinsic width |
| `gel` | `Float` | `0.6f` | Jelly stretch and elongation-thinning intensity during thumb travel; `0f` disables |
| `trail` | `Float` | `0.55f` | Trailing-edge lag factor (`0f..1f`) during thumb travel; `0f` disables trailing lag in favor of symmetric velocity-based jelly stretch |
| `pressScale` | `Float` | `1.14f` | Thumb scale factor while held on the selected segment, expanding slightly past the top and bottom track edges |
| `hapticProfile` | `MochiHapticProfile` | `MochiHapticProfile.IosLike` | Haptic feedback profile used on segment taps and drag-scrubbing |

### MochiSegmentedColors

Create an instance with `MochiSegmentedDefaults.colors(...)`:

| Parameter | Type | Default | Description |
|---|---|---|---|
| `track` | `Color` | `MochiSegmentedDefaults.trackColor()` | Opaque capsule track fill |
| `thumb` | `Color` | `surfaceContainerLowest` (light) / `surfaceBright` (dark) | Raised selected thumb fill |
| `selectedContent` | `Color` | `onSurface` | Text color of the selected segment |
| `content` | `Color` | `onSurface` | Text color of unselected segments (matches `selectedContent` by default as in iOS 26, differentiated by font weight) |
| `shadow` | `Color` | `shadow` | Base color for the thumb's soft contact shadow (rendered at `22%` of its alpha) |

## Defaults

`MochiSegmentedDefaults` provides color and behavior factories:

| Name | Value | Description |
|---|---|---|
| `trackColor()` | `Color` | Pre-composites `MochiDefaults.fill()` over the grouped container (dark) or `surfaceContainer` (light) to produce a consistent opaque gray over cards, sheets, glass, or web content |
| `colors(...)` | `MochiSegmentedColors` | Default segmented control colors derived from `MochiTheme.colorScheme` |
| `behavior(...)` | `MochiSegmentedBehavior` | Creates dimension, elastic motion, and haptic settings |

## Interaction and Geometry

- **Tap switching and trailing capsule**: Pressing an unselected segment dims its label to `0.55f` alpha; releasing inside the track fires a haptic tick and slides the thumb to that segment, whereas sliding outside before release cancels. When `trail > 0f`, the thumb's leading edge tracks the target while its trailing edge lags behind, forming one elongated, slightly thinned capsule that settles on arrival without mid-flight bulging.
- **Hold and drag-scrubbing**: Pressing directly on the selected thumb scales it horizontally to `pressScale` (with `0.6×` proportional vertical growth expanding slightly past the track bounds) and lights radial glows on both the thumb and track; with control glass enabled it becomes a glass lens that refracts the labels and track. Dragging horizontally scrubs across segments with a haptic tick on each step; dragging past either end stretches the track around the thumb with rubber-band resistance while shifting the entire control up to `4.dp` horizontally and `2.dp` vertically.
- **Continuous weight crossfade**: Labels render in `footnote` style using two stacked text layers (regular weight and `FontWeight.SemiBold`) whose alphas crossfade continuously with the live thumb position, smoothly transitioning weight and color as the thumb passes.
- **Width measurement and concentric corners**: The track insets the thumb by `2.dp` on all sides and applies `mochiConcentricOutline()` to keep inner and outer corners concentric. All segments share equal width: with fixed width constraints (such as `Modifier.fillMaxWidth()`), segments divide the usable width evenly; without fixed width, total width wraps tightly to `n × (widestLabel + 2 × segmentPadding) + 4.dp`. Each segment exposes `Role.Tab`, `selected`, and click semantics.
