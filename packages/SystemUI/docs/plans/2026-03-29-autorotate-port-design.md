# Autorotate Package Port Design

**Date:** 2026-03-29

**Scope:** Port `com.google.android.systemui.autorotate` from the Pixel Tablet OTA into
`frameworks/base/packages/SystemUI`, then wire it into SystemUI startup in a follow-up commit.

## Context

The OTA slice is small and self-contained:

- `AutorotateDataService.java`
- `DataLogger.java`
- `SensorData.java`
- `AutorotateDataService$$ExternalSyntheticLambda0.java`
- `proto/nano/AutorotateProto$*.java`

The current tree has no `com/google/android/systemui/autorotate` package yet, but it already
contains the framework pieces this code depends on:

- `BroadcastDispatcher`
- `DelayableExecutor`
- `DeviceConfigProxy`
- `LatencyTracker`
- `StatsManager`
- `libprotobuf-java-nano` (already added during the Elmyra port)

## Approaches Considered

### 1. Stage the port, then wire it

First land the plain Java package and proto support, then add Dagger/startup wiring in a narrow
follow-up commit.

**Pros**
- Keeps reviewable commit boundaries
- Makes decompiler cleanup separate from startup wiring
- Easier to bisect if the build breaks

**Cons**
- Requires two integration passes

### 2. Port and wire everything in one commit

Bring over the package, proto classes, and startup integration at once.

**Pros**
- Fewer commits
- Fastest path if the slice is perfectly understood

**Cons**
- Harder to review
- Harder to isolate whether failures come from translation or wiring

### 3. Rewrite to a more idiomatic Kotlin/SystemUI shape

Re-express the service as a new Kotlin startable with repository-style helpers.

**Pros**
- Could align more closely with newer SystemUI patterns

**Cons**
- Unnecessary churn for a straight port
- Higher risk of behavioral drift

## Chosen Design

Use **Approach 1**.

The port will land in these phases:

1. Port `SensorData`, `DataLogger`, and `AutorotateDataService` into
   `src/com/google/android/systemui/autorotate/`, adding the 2026 AOSP license header, removing
   JADX comments, deleting R8 artifacts, and reconstructing the synthetic lambda as a normal
   `Runnable`.
2. Port the autorotate proto source into
   `src/com/google/android/systemui/autorotate/proto/AutorotateProto.proto`, relying on
   SystemUI's existing nano protobuf generation rather than checking in generated Java.
3. Wire startup through a small Google-side `CoreStartable` plus Dagger bindings, following the
   same pattern already used in the tree for other Google startables.
4. Run narrow verification first (`git diff --check`, structural greps), then a broader
   `mka SystemUI` verification pass if the worktree environment allows it.

## Translation Rules

- Every new source file gets the 2026 AOSP Apache 2.0 header.
- All `/* JADX INFO */` and `/* JADX WARN */` comments are removed.
- `$$ExternalSyntheticLambda*.java` files are not copied; their behavior is reconstructed inline.
- `java.lang.invoke.VarHandle.storeStoreFence()` calls are removed.
- Generated proto Java is not checked in when a source `.proto` can express the same schema.
- Public fields created by decompilation are tightened to private/final where the translated code
  naturally allows it.
- Logging and stats atom behavior stay functionally aligned with the OTA unless a compile-time API
  mismatch forces a small compatibility adjustment.

## Wiring Shape

The startup integration will use a dedicated Google-side startable rather than overloading the
service class itself with extra responsibilities. That keeps the translated service focused on
sensor collection and flag handling, while Dagger owns lifecycle creation.

Expected pieces:

- `AutorotateDataService` as the main service object
- `AutorotateDataServiceStartable` implementing `CoreStartable`
- A small Dagger module/binding entry in the Google package

## Verification Strategy

- `git diff --check`
- `rg` checks for leftover `JADX`, `$$ExternalSyntheticLambda`, and `VarHandle.storeStoreFence`
- File-by-file review of package names and imports
- `mka SystemUI` if the environment is clean enough to run Soong without duplicate-worktree noise
