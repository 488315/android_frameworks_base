# One UI 8 Battery Style Implementation Plan

> **For chatgpt:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Add an exact One UI 8 status bar battery style to LineageOS as a live-switchable option.

**Architecture:** Reuse Lineage's existing battery style setting and repository observer as the
runtime switch, but route the One UI 8 option to a Samsung-derived status bar battery stack in
SystemUI. Keep Settings as a thin UI layer and limit framework changes to shared style plumbing.

**Tech Stack:** Android framework Java, SystemUI Java/Kotlin, Android resources/XML drawables,
Lineage settings plumbing.

---

### Task 1: Shared Battery Style Constant

**Files:**
- Modify: `core/java/lineageos/providers/LineageSettings.java`
- Modify: battery-style shared constants file if one exists in SystemUI or Settings

**Step 1: Inspect existing battery style values**

Run: `rg -n "STATUS_BAR_BATTERY_STYLE|BATTERY_STYLE" /home/kjones/android/lineage/frameworks/base /home/kjones/android/lineage/packages/apps/Settings -S`
Expected: current Lineage style constants and style consumers

**Step 2: Add One UI 8 style constant**

Implement one new stable integer constant for the One UI 8 style.

**Step 3: Verify all style consumers can compile against the new constant**

Run: `rg -n "STATUS_BAR_BATTERY_STYLE" /home/kjones/android/lineage/frameworks/base/packages/SystemUI /home/kjones/android/lineage/packages/apps/Settings -S`
Expected: all consumers still reference the same setting key

**Step 4: Commit**

```bash
git add core/java/lineageos/providers/LineageSettings.java
git commit -m "lineage: add One UI battery style constant"
```

### Task 2: Locate Samsung Status Bar Battery Entry Points

**Files:**
- Inspect only: `/home/kjones/Downloads/SAMFW.COM_SM-X710_XAR_X710XXS6DZB6_fac/out/frameworks/base/packages/SystemUI`

**Step 1: Identify Samsung battery view and drawable classes**

Run: `find /home/kjones/Downloads/SAMFW.COM_SM-X710_XAR_X710XXS6DZB6_fac/out/frameworks/base/packages/SystemUI -iname '*battery*'`
Expected: Samsung status bar battery classes, layouts, and drawables

**Step 2: Narrow to status bar battery stack only**

Run: `rg -n "BatteryMeter|battery_unified|stat_sys_battery|BatteryDrawable|BatteryController" /home/kjones/Downloads/SAMFW.COM_SM-X710_XAR_X710XXS6DZB6_fac/out/frameworks/base/packages/SystemUI -S`
Expected: exact SystemUI code paths for status bar battery rendering

**Step 3: Record the minimal class/resource set**

Write down only the files required for status bar icon fidelity.

**Step 4: Commit notes only if needed**

No code commit required for this task.

### Task 3: Port Samsung Battery Resources into SystemUI

**Files:**
- Create/Modify: exact Samsung battery drawables under `packages/SystemUI/res/drawable*`
- Create/Modify: any supporting dimensions/colors/strings under `packages/SystemUI/res/values*`

**Step 1: Add Samsung battery drawables**

Port the exact status bar battery drawable assets required for the One UI 8 icon.

**Step 2: Add supporting resource values**

Port only the dimensions and colors that the status bar battery stack actually uses.

**Step 3: Build resource references**

Run the relevant compile target later to catch missing resources.

**Step 4: Commit**

```bash
git add /home/kjones/android/lineage/frameworks/base/packages/SystemUI/res
git commit -m "SystemUI: add One UI battery resources"
```

### Task 4: Port Samsung Status Bar Battery Rendering Classes

**Files:**
- Create/Modify: Samsung-derived battery renderer classes under `packages/SystemUI/src`
- Modify: current battery view/binding classes that dispatch by battery style

**Step 1: Identify current Lineage style switch point**

Run: `rg -n "STATUS_BAR_BATTERY_STYLE|battery style" /home/kjones/android/lineage/frameworks/base/packages/SystemUI/src -S`
Expected: the current branch that selects battery style behavior

**Step 2: Add Samsung renderer classes**

Port the Samsung status bar battery implementation classes with only the dependencies needed for
the status bar icon path.

**Step 3: Adapt the current style switch**

Route the new One UI 8 style value to the Samsung renderer path while preserving live observer
behavior.

**Step 4: Verify no restart assumptions**

Ensure renderer/view replacement happens from the style observer path instead of a one-time
inflation path.

**Step 5: Commit**

```bash
git add /home/kjones/android/lineage/frameworks/base/packages/SystemUI/src
git commit -m "SystemUI: port One UI battery renderer"
```

### Task 5: Add Settings Picker Entry

**Files:**
- Modify: relevant battery style preference files under `/home/kjones/android/lineage/packages/apps/Settings`
- Modify: strings/arrays resources for battery styles

**Step 1: Find existing battery style preference implementation**

Run: `rg -n "STATUS_BAR_BATTERY_STYLE|battery style" /home/kjones/android/lineage/packages/apps/Settings -S`
Expected: battery style preference controller and resource arrays

**Step 2: Add One UI 8 entry**

Add the new list entry and backing value matching the shared constant.

**Step 3: Verify the value mapping**

Ensure Settings writes exactly the value SystemUI expects.

**Step 4: Commit**

```bash
git add /home/kjones/android/lineage/packages/apps/Settings
git commit -m "Settings: add One UI battery style option"
```

### Task 6: Compile and Fix

**Files:**
- Modify: only files needed to resolve actual compile/runtime integration errors

**Step 1: Build framework and SystemUI targets**

Run the smallest useful compile targets for shared settings plumbing and SystemUI.

**Step 2: Fix one error class at a time**

Resolve resource mismatches, missing imports, or Samsung helper dependencies in separate focused
edits.

**Step 3: Rebuild after each fix slice**

Do not batch unrelated fixes together.

**Step 4: Commit each fix separately**

```bash
git add <exact files>
git commit -m "SystemUI: fix One UI battery integration"
```

### Task 7: Runtime Validation

**Files:**
- No required source changes unless bugs are found

**Step 1: Confirm live switching**

Change the battery style setting and verify the icon swaps without restarting SystemUI.

**Step 2: Confirm state coverage**

Validate normal, charging, low battery, power save, and unknown battery states.

**Step 3: Confirm no regressions in non-One UI styles**

Switch back to existing Lineage styles and verify they still render correctly.

**Step 4: Commit only if runtime fixes are needed**

```bash
git add <exact files>
git commit -m "SystemUI: polish One UI battery runtime behavior"
```
