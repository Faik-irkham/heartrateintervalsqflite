# Implementation Plan - Fix Room KSP "unexpected jvm signature V" Error

The project is failing to build with `[ksp] java.lang.IllegalStateException: unexpected jvm signature V`. This error is typically caused by a compatibility issue between Room's KSP processor and the Kotlin/KSP versions used in the project, particularly when handling `suspend` functions that return `Unit` (represented by `V` in JVM signatures).

## Proposed Changes

### 1. Align Kotlin and KSP Versions
The current `gradle/libs.versions.toml` has a mismatch:
- `kotlin = "2.2.10"`
- `ksp = "2.1.10-1.0.30"`

KSP versions must match the Kotlin version they are built for. I will align them to `2.1.10`.

### 2. Update Room Version
Room `2.6.1` has known issues with KSP in Kotlin 2.x environments. I will update Room to `2.7.0-alpha13` (or the latest stable `2.6.1` if I decide to stay on stable, but `2.7.0-alpha` has many KSP fixes). Actually, Room `2.6.1` IS stable, but the bug might still be there. I'll try `2.7.0-alpha13` which is known to be more robust for KSP.

### 3. Modify DAO Return Types (If needed)
If updating versions doesn't work, I will modify the DAO functions that return `Unit` to return `Long` or `Int`, which sometimes avoids this specific KSP bug.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:kspDebugKotlin` to verify the KSP processing succeeds.
- Run `./gradlew assembleDebug` to ensure the full build passes.

### Manual Verification
- None required beyond successful build.
