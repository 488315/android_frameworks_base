# One UI 8 Battery Style Design

## Goal

Add an exact One UI 8 status bar battery style as a user-selectable option in LineageOS, with
live switching at runtime and no SystemUI restart.

## Scope

In scope:

- Add a new battery style option for One UI 8.
- Port the Samsung status bar battery icon stack needed for exact status bar rendering.
- Keep style switching wired through the existing Lineage battery style setting and observer path.
- Add the new option to Settings.

Out of scope:

- QS battery visuals
- charging chip visuals
- keyguard battery visuals
- unrelated Samsung battery features

## Constraints

- The option must switch live without restarting SystemUI.
- Fidelity matters more than minimizing code volume.
- The port should reuse Samsung's status bar battery resources and rendering model where possible.
- Settings should remain a thin selector layer and not own Samsung-specific logic.

## Architecture

The implementation will preserve Lineage's existing `STATUS_BAR_BATTERY_STYLE` setting as the
single runtime switch. A new style constant will be introduced for One UI 8. SystemUI will keep
observing the same setting and will swap to a Samsung battery implementation path whenever the new
style value is selected.

The Samsung port will be limited to the status bar battery stack. This means porting the rendering
path, supporting drawables, and any battery-specific helper classes required to display the Samsung
status bar icon accurately. The rest of Lineage's battery pipeline remains the owner of battery
state observation and style selection.

## Module Split

### `frameworks/base`

- Add the new battery style constant in the shared settings contract if needed by both SystemUI and
  Settings.
- Keep this slice as small as possible so it only carries shared style plumbing.

### `frameworks/base/packages/SystemUI`

- Port the Samsung status bar battery stack.
- Integrate Samsung resources and exact drawing behavior.
- Hook the new stack into the current live battery style switching path.
- Preserve existing Lineage battery data flow so battery level, charging state, unknown state, and
  power-save state continue to update without bespoke Samsung observers.

### `packages/apps/Settings`

- Add a new picker entry for One UI 8.
- Reuse the current Lineage battery style preference infrastructure.
- Do not duplicate SystemUI logic here.

## Runtime Data Flow

1. Settings writes `LineageSettings.System.STATUS_BAR_BATTERY_STYLE`.
2. SystemUI's battery repository observes the setting change.
3. The status bar battery view model or binding path resolves the selected style.
4. If the style is One UI 8, SystemUI instantiates the Samsung battery implementation path.
5. Battery state continues to arrive from the existing Lineage battery pipeline.
6. The icon updates immediately, without restarting SystemUI.

## Risks

- Samsung's resources may depend on dimensions or view assumptions that differ from current
  Lineage SystemUI.
- The Samsung battery stack may reference shared helpers that also need to be ported.
- A literal Samsung port may overlap with current AOSP/Lineage battery rendering classes, so
  adapter code will be needed to avoid invasive rewrites.

## Recommended Commit Order

1. Shared style constant/plumbing in `frameworks/base`
2. Samsung battery stack and assets in `frameworks/base/packages/SystemUI`
3. Settings picker integration in `packages/apps/Settings`
4. Compile-fix follow-ups as separate small commits
