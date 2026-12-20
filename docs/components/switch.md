# MochiSwitch

In `ui.feice.mochi.basic`. Covers the capsule toggle `MochiSwitch` and the circular check control `MochiCheckbox`. Both are in-content controls rendered with solid tracks and vector geometry; `MochiSwitch` stays solid at rest, and when control glass is enabled and the graphics level supports shaders, holding the thumb lifts it into a refractive glass lens with highlight and shadow.

## Usage

Use standalone or inside the `trailing` slot of `MochiListRow`:

```kotlin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection

var notifications by remember { mutableStateOf(true) }

MochiListSection {
    MochiListRow(
        title = "Allow Notifications",
        trailing = {
            MochiSwitch(
                checked = notifications,
                onCheckedChange = { notifications = it },
            )
        },
    )
}
```

## Interaction and colors

- **Geometry**: Draws a `64×28dp` outer track and a `38×24dp` inner thumb (`2dp` inset), both using G2 continuous-curvature capsule paths, and publishes concentric bounds to enclosing list cards via `mochiConcentricOutline()`.
- **Tap to toggle**: Tapping drives the thumb across with spring velocity, stretching along the direction of travel and settling with a slight bounce while interpolating the track color continuously with thumb position.
- **Press and drag**: Holding enlarges the thumb past the track (`1.22×` width, `1.34×` height) with a deeper shadow and pointer-tracking glow. Dragging horizontally tracks the finger, applies rubber-band resistance beyond either end, and resolves to on or off upon release based on whether the thumb crossed the midpoint.
- **Haptic feedback**: Plays a confirmation haptic whenever the state changes. Under `MochiHapticProfile.IosLike`, tapping also plays a light tick; dragging across the midpoint ticks at the crossing and skips a duplicate tick on release.
- **Control palette and disabled state**: `MochiSwitchDefaults.colors()` reads `MochiDefaults.switchTrack()`, `controlTrack()`, and `controlThumb()` from the active theme and `LocalMochiControlPalette` (defaulting to theme `primary` for the active track, `MochiDefaults.fill()` for the inactive track, and `Color.White` for the thumb; `MochiIosTheme` supplies system green for `switchTrack`). Explicit `colors` arguments always take precedence. When `enabled = false`, the entire control composites offscreen at `0.4f` alpha so the track color never bleeds through the thumb.

## Parameters

| Parameter | Type | Default | Description |
|---|---|---|---|
| `checked` | `Boolean` | Required | Current checked state |
| `onCheckedChange` | `((Boolean) -> Unit)?` | Required | Callback invoked when state changes; pass `null` for display-only mode so an enclosing row can own the tap target |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the switch |
| `enabled` | `Boolean` | `true` | Whether the switch is interactive; composites at `0.4f` alpha when `false` |
| `colors` | `MochiSwitchColors` | `MochiSwitchDefaults.colors()` | Active track, inactive track, thumb, and thumb shadow colors |
| `gel` | `Float` | `0.6f` | Velocity-based jelly stretch factor; `0f` disables deformation |
| `hapticProfile` | `MochiHapticProfile` | `MochiHapticProfile.IosLike` | Haptic feedback profile |

## MochiSwitchDefaults

| Name | Value | Description |
|---|---|---|
| `IosGreen` | `Color(0xFF34C759)` | iOS system green constant for `MochiSwitchDefaults.colors(checkedTrack = MochiSwitchDefaults.IosGreen)` |

`MochiSwitchDefaults.colors(...)` defaults to `checkedTrack = MochiDefaults.switchTrack()`, `uncheckedTrack = MochiDefaults.controlTrack()`, `thumb = MochiDefaults.controlThumb()`, and `thumbShadow = Color.Black.copy(alpha = 0.22f)`.

## MochiCheckbox

Circular check control for multi-select items and "Don't show again" rows, sharing the same drawing implementation as `MochiSelectableRow` in list edit mode. Draws a `1.5dp` ring when unchecked; checking expands a solid disc, strokes the checkmark along its path, and triggers a confirmation haptic.

```kotlin
var dontAskAgain by remember { mutableStateOf(false) }

MochiCheckbox(
    checked = dontAskAgain,
    onCheckedChange = { dontAskAgain = it },
)
```

When the entire row is clickable, pass `onCheckedChange = null` and handle the click on the row so the label and check circle share a single hit target.

### MochiCheckbox tri-state overload (`ToggleableState`)

For a half-checked state (such as a select-all checkbox showing partial selection), use the tri-state overload: `checked` and `onCheckedChange` take `ToggleableState`, while the remaining parameters (`modifier` / `enabled` / `colors`) match the Boolean overload. The tap cycle is `On → Off`, `Off → On`, `Indeterminate → On`, following the Material tri-state convention; the reported `toggleableState` semantics value is the incoming `ToggleableState` unchanged.

```kotlin
import androidx.compose.ui.state.ToggleableState

var selectAllState by remember { mutableStateOf(ToggleableState.Indeterminate) }

MochiCheckbox(
    checked = selectAllState,
    onCheckedChange = { selectAllState = it },
)
```

The indeterminate state (animation target `0.5`) reuses the existing progress interpolation: for `0 < p < 1` it draws a translucent disc and clips the checkmark path to the clamped fraction, so at rest it shows as a translucent disc plus a half-drawn checkmark, with no new drawing branch. While converging to or away from half-checked, a briefly half-drawn checkmark interpolation is visible — the same interpolation the two-state animation already produces.

Semantics contract: when `onCheckedChange` is `null`, the control still reports `Role.Checkbox` and `toggleableState` but carries no click action (display only, no tap or pointer handling), matching `MochiSwitch` — null means "not interactive", not "no state". In whole-row-clickable scenes where the parent row owns the tap and accessibility state, this control is display-only so screen readers announce the parent row's single report; do not report `toggleableState` from both the row and the checkbox, or the state gets announced twice.

| Parameter | Type | Default | Description |
|---|---|---|---|
| `checked` | `ToggleableState` | Required | Current state: `On` / `Off` / `Indeterminate` (half-checked animation target `0.5`) |
| `onCheckedChange` | `((ToggleableState) -> Unit)?` | Required | Callback invoked on toggle; cycle is `On → Off`, `Off → On`, `Indeterminate → On`. Pass `null` for display only (role and state still reported, no click); click handling goes to the enclosing row |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the checkbox |
| `enabled` | `Boolean` | `true` | Whether the checkbox is interactive; lowers alpha to `0.4f`, ignores taps, and additionally marks disabled semantics when `false` |
| `colors` | `MochiCheckboxColors` | `MochiCheckboxDefaults.colors()` | Checked disc (`checked`), checkmark (`checkmark`), and unchecked ring (`ring`) colors |

The Boolean overload is kept and not deprecated; it forwards into the tri-state overload (`ToggleableState(checked)` in, `value == ToggleableState.On` out), so two-state scenes can keep using the Boolean signature above.

### MochiCheckbox parameters

| Parameter | Type | Default | Description |
|---|---|---|---|
| `checked` | `Boolean` | Required | Current checked state |
| `onCheckedChange` | `((Boolean) -> Unit)?` | Required | Callback invoked when toggled; pass `null` to delegate click handling to an enclosing row |
| `modifier` | `Modifier` | `Modifier` | Modifier applied to the checkbox |
| `enabled` | `Boolean` | `true` | Whether the checkbox is interactive; lowers alpha to `0.4f` when `false` |
| `colors` | `MochiCheckboxColors` | `MochiCheckboxDefaults.colors()` | Checked disc (`checked`), checkmark (`checkmark`), and unchecked ring (`ring`) colors |

### MochiCheckboxDefaults

| Name | Value | Description |
|---|---|---|
| `Size` | `24.dp` | Check circle diameter |

`MochiCheckboxDefaults.colors(...)` defaults to `checked = MochiTheme.colorScheme.primary`, `checkmark = MochiTheme.colorScheme.onPrimary`, and `ring = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)`.
