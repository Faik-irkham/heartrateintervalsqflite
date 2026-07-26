# Implementation Plan - Fix Room KSP Build Error

The build error `[ksp] java.lang.IllegalStateException: unexpected jvm signature V` occurs because of a version mismatch between Kotlin and KSP, and a known issue in Room 2.6.1 when processing `suspend` functions returning `Unit` (represented as `V` in JVM signatures) in a Kotlin 2.x environment.

## User Review Required

> [!IMPORTANT]
> This plan upgrades Room from `2.6.1` to `2.8.4` and KSP from `2.1.10-1.0.30` to `2.2.10-2.0.2`. These updates are necessary to support the project's Kotlin version (`2.2.10`) and the advanced Android Gradle Plugin (`9.3.0`).

## Proposed Changes

### Build Configuration

#### [MODIFY] [libs.versions.toml](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/gradle/libs.versions.toml)
- Update `room` version to `2.8.4`.
- Update `ksp` version to `2.2.10-2.0.2` to align with `kotlin = "2.2.10"`.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:kspDebugKotlin` to verify that the KSP symbol processing completes successfully.
- Run `./gradlew assembleDebug` to confirm the entire project builds without errors.

### Manual Verification
- Deploy the app to a Wear OS device or emulator.
- Verify that heart rate records are correctly saved and retrieved from the database, confirming the generated Room code is functional.
