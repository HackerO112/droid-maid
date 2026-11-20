# Droid Maid — Build Instructions

This guide provides step-by-step instructions to compile, test, and package **Droid Maid** from source.

---

## 1. Prerequisites

- **Java Development Kit (JDK)**: OpenJDK 17 or higher
- **Android SDK**:
  - Android SDK Platform 36 (Android 16)
  - Android SDK Platform 35
  - Android SDK Build-Tools 36.0.0
- **Gradle**: 8.9 (included via Gradle Wrapper `./gradlew`)

---

## 2. Environment Setup

Set your environment variables:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH
```

Create `local.properties` in the project root:
```properties
sdk.dir=/path/to/android-sdk
```

---

## 3. Run Unit Tests

Execute the unit test suite:

```bash
./gradlew test
```

Test reports are generated at:
`app/build/reports/tests/testDebugUnitTest/index.html`

---

## 4. Build APKs

### Build Debug APK:
```bash
./gradlew assembleDebug
```
Output:
`app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK:
The project is configured with a release signing configuration using a keystore located at `app/keystore/release.jks`.

```bash
./gradlew assembleRelease
```
Output:
`app/build/outputs/apk/release/app-release.apk`

---

## 5. Verify APK Metadata

Verify package metadata using `aapt2`:

```bash
$ANDROID_HOME/build-tools/36.0.0/aapt2 dump badging app/build/outputs/apk/release/app-release.apk
```

---

## 6. Install on Device via ADB

Connect your Android device (or launch an emulator) and run:

```bash
adb devices -l
adb install -r release/Droid-Maid-v0.1.0-alpha.apk
```

Launch the application:

```bash
adb shell am start -n com.freedroid.maid/.MainActivity
```
