# OPPO Glass UI — how to open and build

## Requirements
- Android Studio **Otter (2025.2.1) or newer**, with JDK 17+ (the bundled JDK is fine).
- Android SDK Platform **36** (Studio offers to install it on first sync).
- Internet on the first sync (to download Gradle 8.13 and the libraries).

## Open
1. Android Studio -> File -> Open -> select the folder `oppo-glass-ui` (the one containing `settings.gradle.kts`).
2. Trust the project. Studio downloads Gradle 8.13 automatically from `gradle/wrapper/gradle-wrapper.properties`.
3. If Studio suggests "Upgrade AGP to 9.x", choose **not now** (this project is verified on AGP 8.13).
4. Wait for Gradle sync, then Build -> Make Project.
5. Plug in the phone (USB debugging on) and press Run.

## gradle-wrapper.jar (only needed for the command line `./gradlew`)
This archive does not include `gradle/wrapper/gradle-wrapper.jar` (a binary file). Android Studio does NOT need it.
To get it, do ONE of:
- Copy `gradle/wrapper/gradle-wrapper.jar` from any other Android project that uses Gradle 8.x.
- After the first sync, run the Gradle that Studio downloaded:
  `~/.gradle/wrapper/dists/gradle-8.13-bin/<hash>/gradle-8.13/bin/gradle wrapper --gradle-version 8.13`
  (Windows: `%USERPROFILE%\.gradle\wrapper\dists\...\bin\gradle.bat`) from the project folder.

## Verified versions
AGP 8.13.2 · Gradle 8.13 · Kotlin 2.2.20 (+ Compose compiler plugin, same version) · Compose BOM 2025.10.01 ·
Lifecycle 2.9.4 · Activity 1.11.0 · DataStore 1.2.1 · compileSdk/targetSdk 36 · minSdk 31 · JVM 17.

## Privacy check
Open app/src/main/AndroidManifest.xml -> "Merged Manifest" tab: there must be NO INTERNET permission.
