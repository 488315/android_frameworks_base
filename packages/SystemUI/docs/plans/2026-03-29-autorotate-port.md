# Autorotate Port Implementation Plan

> **For chatgpt:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan
> task-by-task.

**Goal:** Port Google autorotate logging support into SystemUI, then wire it into startup with
small AOSP-style commits.

**Architecture:** Translate the OTA Java package into AOSP-style source under
`com/google/android/systemui/autorotate`, keep nanoproto support in its own commit, then add a
small `CoreStartable` + Dagger binding for startup. Treat decompiler cleanup and startup wiring as
separate changes.

**Tech Stack:** Java 11, AOSP SystemUI, Dagger 2, `StatsManager`, `BroadcastDispatcher`,
`DelayableExecutor`, protobuf nano

---

### Task 1: Port the core autorotate package

**Files:**
- Create: `packages/SystemUI/src/com/google/android/systemui/autorotate/SensorData.java`
- Create: `packages/SystemUI/src/com/google/android/systemui/autorotate/DataLogger.java`
- Create: `packages/SystemUI/src/com/google/android/systemui/autorotate/AutorotateDataService.java`

**Step 1: Translate `SensorData.java`**

- Add the 2026 AOSP license header.
- Remove JADX comments.
- Keep it as a lightweight sensor sample holder.

**Step 2: Translate `DataLogger.java`**

- Rebuild the stats pull callback as a normal inner class.
- Remove the decompiler warning block.
- Keep the stats atom payload construction behavior aligned with the OTA.

**Step 3: Translate `AutorotateDataService.java`**

- Remove JADX comments and `VarHandle.storeStoreFence()` artifacts.
- Inline the synthetic lambda as a normal `Runnable`.
- Reconstruct the screen on/off receiver and sensor listener as readable inner classes.
- Prefer private/final fields where the translated code naturally supports it.

**Step 4: Verify package structure**

Run:

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git diff --check
rg -n "JADX|\\$\\$ExternalSyntheticLambda|VarHandle\\.storeStoreFence" \
    packages/SystemUI/src/com/google/android/systemui/autorotate
```

Expected:
- `git diff --check` prints nothing
- `rg` finds no matches

**Step 5: Commit**

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git add packages/SystemUI/src/com/google/android/systemui/autorotate/
git commit -m "SystemUI: add Google autorotate logging package"
```

### Task 2: Port the autorotate proto source

**Files:**
- Create: `packages/SystemUI/src/com/google/android/systemui/autorotate/proto/AutorotateProto.proto`

**Step 1: Reconstruct the schema from the split OTA proto classes**

- Read the three OTA files:
  - `AutorotateProto$DeviceRotatedSensorData.java`
  - `AutorotateProto$DeviceRotatedSensorHeader.java`
  - `AutorotateProto$DeviceRotatedSensorSample.java`
- Rebuild them as one `proto2` source with `java_package` set to
  `com.google.android.systemui.autorotate.proto.nano` and `java_outer_classname` set to
  `AutorotateProto`.

**Step 2: Keep the generated shape intact**

- Preserve the same message fields and numeric tags.
- Express the constrained `sensorType` values as a proto enum instead of checked-in generated Java.

**Step 3: Verify structure**

Run:

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git diff --check
rg -n "JADX|public final class AutorotateProto\\$" \
    packages/SystemUI/src/com/google/android/systemui/autorotate/proto
test ! -e packages/SystemUI/src/com/google/android/systemui/autorotate/proto/nano/AutorotateProto.java
```

Expected:
- `git diff --check` prints nothing
- `rg` finds no matches
- the checked-in generated Java file is absent

**Step 4: Commit**

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git add packages/SystemUI/src/com/google/android/systemui/autorotate/proto/AutorotateProto.proto \
        packages/SystemUI/docs/plans/2026-03-29-autorotate-port-design.md \
        packages/SystemUI/docs/plans/2026-03-29-autorotate-port.md
git commit -m "SystemUI: add Google autorotate proto source"
```

### Task 3: Wire autorotate into startup

**Files:**
- Create: `packages/SystemUI/src/com/google/android/systemui/autorotate/AutorotateDataServiceStartable.java`
- Create or modify: Google-side Dagger module under
  `packages/SystemUI/src/com/google/android/systemui/dagger/`
- Modify: `packages/SystemUI/Android.bp` only if new source glob or dependency changes are needed

**Step 1: Add a startable wrapper**

- Create a small `CoreStartable` that invokes `AutorotateDataService.readFlagsToControlSensorLogging()`
  at startup.
- Keep the service lifecycle code out of Dagger modules themselves.

**Step 2: Bind it in Dagger**

- Add a `@Binds`, `@IntoMap`, `@ClassKey(...)` entry following the pattern used by other
  Google-side startables.

**Step 3: Verify imports and module wiring**

Run:

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git diff --check
rg -n "AutorotateDataServiceStartable|AutorotateDataService" \
    packages/SystemUI/src/com/google/android/systemui
```

Expected:
- `git diff --check` prints nothing
- `rg` shows the service and binding points

**Step 4: Commit**

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git add packages/SystemUI/src/com/google/android/systemui/autorotate/ \
        packages/SystemUI/src/com/google/android/systemui/dagger/ \
        packages/SystemUI/Android.bp
git commit -m "SystemUI: wire Google autorotate service into startup"
```

### Task 4: Verify the slice

**Files:**
- Review: `packages/SystemUI/src/com/google/android/systemui/autorotate/`
- Review: `packages/SystemUI/src/com/google/android/systemui/dagger/`

**Step 1: Run local structural verification**

```bash
cd /home/kjones/android/lineage/frameworks/base/.worktrees/autorotate-port
git diff --check
rg -n "JADX|\\$\\$ExternalSyntheticLambda|VarHandle\\.storeStoreFence" \
    packages/SystemUI/src/com/google/android/systemui/autorotate \
    packages/SystemUI/src/com/google/android/systemui/dagger
```

**Step 2: Run build verification**

```bash
cd /home/kjones/android/lineage
source build/envsetup.sh
lunch lineage_gts9wifi-bp4a-userdebug
mka SystemUI
```

Expected:
- Soong reaches the SystemUI compile without duplicate-worktree source collisions
- `mka SystemUI` exits 0

**Step 3: If build passes, stop and prepare merge**

- Summarize the commit stack
- Request final review or cherry-pick into the real `frameworks/base` checkout
