# Fix KSP IllegalStateException: unexpected jvm signature V

The error `unexpected jvm signature V` occurs because Room 2.6.1's KSP processor does not correctly handle `suspend` functions returning `Unit` (which has the JVM signature `V`) when using KSP2. This is common when upgrading to Kotlin 2.1.0 or higher.

Additionally, there is a version mismatch between Kotlin (`2.2.10`) and KSP (`2.1.10-1.0.30`) in the current configuration. KSP versions must strictly match the Kotlin version they are built for.

## User Review Required

> [!IMPORTANT]
> This plan upgrades Room from `2.6.1` to `2.8.4`. Room 2.7.0+ is required to support KSP2 and Kotlin 2.1+.
> If you prefer to stay on Room 2.6.1, we must disable KSP2 by adding `ksp.useKSP2=false` to `gradle.properties`, but upgrading is recommended for long-term compatibility.

> [!NOTE]
> The KSP version is also being updated to `2.2.10-2.0.2` to match your Kotlin version `2.2.10`.


### Build Configuration

#### [MODIFY] [libs.versions.toml](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/gradle/libs.versions.toml)
- Update `room` version to `2.8.4` (or latest stable) to ensure compatibility with KSP2 and Kotlin 2.2.x.
- Update `ksp` version to `2.2.10-2.0.2` to match the `kotlin` version `2.2.10`.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:kspDebugKotlin` to verify that KSP processing completes without the `IllegalStateException`.
- Run a full build: `./gradlew assembleDebug`.

### Manual Verification
- Verify that the Room components (Dao, Database) are correctly generated.
