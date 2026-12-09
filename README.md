# Albatros

This is a Kotlin Multiplatform project targeting Android and iOS. The **Моя жизнь** screen shows a 12-area balance wheel, focus areas and locally saved audit history. On first launch it displays a labeled example. Completing an audit replaces the example with the user's own scores. [MVP specification (in Russian)](docs/mvp.md)

## Project layout

- [androidApp](androidApp) contains the Android application and its launch activity.
- [iosApp](iosApp/iosApp) contains the iOS application and its SwiftUI views.
- [sharedLogic](sharedLogic/src) contains Kotlin code shared between Android and iOS. Put shared logic in [commonMain](sharedLogic/src/commonMain/kotlin) and platform-specific implementations in the corresponding source sets.
- [sharedUI](sharedUI/src) contains the Compose UI used by the Android app. The iOS app uses SwiftUI and imports the `SharedLogic` framework.

## Before you build

Run the commands below from the repository root. Use the included Gradle Wrapper (`./gradlew` on macOS and Linux, `.\gradlew.bat` on Windows). The first build needs internet access to download Gradle and dependencies.

Install Azul Zulu JDK 21, the JDK selected by the project's [Gradle daemon configuration](gradle/gradle-daemon-jvm.properties). Make Java available to the wrapper through `JAVA_HOME` or `PATH`. On macOS, install the JDK system-wide so the Gradle build phase in Xcode can find it too.

## Android

1. Open the repository root in Android Studio and let Gradle sync. In **SDK Manager**, install Android SDK Platform **37.1** and Android SDK Platform-Tools. For a terminal-only build, set `ANDROID_HOME` to the SDK directory and add its `platform-tools` directory to `PATH` for `adb`.
2. Start an emulator in **Device Manager**, or connect a device with USB debugging enabled. The app supports Android API **24** and later.
3. Select the `androidApp` run configuration and the device, then click **Run**.

Build the debug APK from a terminal with the Gradle Wrapper.

```sh
./gradlew :androidApp:assembleDebug
```

The APK is written to `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. For a terminal launch, connect one device and check that `adb devices` lists its status as `device`. Then install the debug build and start its main activity.

```sh
./gradlew :androidApp:installDebug
adb shell am start -W -n org.reysl.albatros/.MainActivity
```

## iOS

1. On a Mac with Apple silicon, install Xcode and an iOS Simulator runtime for **iOS 18.2 or later**. Open Xcode once to finish component installation. In **Xcode → Settings → Locations**, select that Xcode installation under **Command Line Tools**.
2. Open the [Xcode project](iosApp/iosApp.xcodeproj) from the repository root.

   ```sh
   open iosApp/iosApp.xcodeproj
   ```

3. Select the **iosApp** scheme and an iPhone simulator. Choose **Product → Run** (⌘R) to build and launch Albatros. The **Compile Kotlin Framework** build phase runs Gradle to build and embed `SharedLogic`.
4. To run on a physical iPhone, select your Apple development team under **iosApp → Signing & Capabilities**, select the connected iPhone as the destination, and run the same scheme.

You can also build the debug app for the simulator from a terminal.

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -configuration Debug -destination 'generic/platform=iOS Simulator' build
```

## Pull request checks

Every pull request targeting `main` runs Mobile CI. Changes confined to `androidApp` or `sharedUI` select Android, and changes confined to `iosApp` select iOS. Changes to `sharedLogic`, build settings, the workflow, or any unclassified file select both platforms. Pull requests limited to `README.md`, `AGENTS.md`, or Markdown files in `docs/` skip both platform jobs. [Mobile CI workflow](.github/workflows/mobile.yml)

- **Android** builds the debug APK and runs JVM unit tests for the app, shared logic and Compose UI. Run the tests locally with `./gradlew :androidApp:testDebugUnitTest :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest`.
- **iOS** builds the SwiftUI app for the simulator on the GitHub-hosted `macos-26` runner and runs the shared Kotlin tests with `./gradlew :sharedLogic:iosSimulatorArm64Test` on an Apple silicon Mac with Xcode.

Tests in `sharedLogic/src/commonTest` run on both platforms.

GitHub requires the **Mobile CI result** check before merging into `main`. It passes when platform selection and every selected job succeed.

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html).
