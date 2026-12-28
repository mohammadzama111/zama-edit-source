# Zama Edit — Android source

Zama Edit is Mohd's own Android video editor (Kotlin + Jetpack Compose, native, offline-first).
It is not a WebView wrapper. It is built for a low-end phone: Infinix Smart 9 HD, 2-3 GB RAM,
armeabi-v7a.

| | |
|---|---|
| Package | `com.zama.edit` (full flavor) · `com.zama.edit.lite` (lite flavor) |
| Current version in this tree | `versionCode 14`, `versionName 0.2.6` |
| minSdk / targetSdk / compileSdk | 24 / 35 / 35 |
| ABIs | `armeabi-v7a`, `arm64-v8a` |
| Language / UI | Kotlin 2.0.21, Jetpack Compose, Media3 (ExoPlayer) + MediaCodec export |

This repository exists so a build can be reproduced in minutes instead of being
recovered from agent transcripts. The tree was reconstructed on 28 Dec 2026 by replaying
the original build commands; the last APK built from it is `0.2.6-full-vc14`
(sha256 `a91099d5cbb661ac2b700305ae92741d3cf6c8f4abf7c365d8bcc2c74f390d6b`).

## Toolchain (exact versions used)

| Part | Version | Where it came from |
|---|---|---|
| JDK | 17.0.2 (Temurin/GPL build) | `https://download.java.net/java/GA/jdk17.0.2/dfd4a8d0985749f896bed50d7138ee7f/8/GPL/openjdk-17.0.2_linux-x64_bin.tar.gz` |
| Android platform | `android-35` (platform-35_r02) | `https://dl.google.com/android/repository/platform-35_r02.zip` |
| Build tools | 34.0.0 | `https://dl.google.com/android/repository/build-tools_r34-linux.zip` |
| Gradle | 8.7 | `https://services.gradle.org/distributions/gradle-8.7-bin.zip` |
| AGP | 8.6.1 | resolved by Gradle |
| Kotlin / Compose plugin | 2.0.21 | resolved by Gradle |

`gradle.properties` is tuned for a small machine: `-Xmx900m`, serial GC, no daemon, no
parallel builds, in-process Kotlin compilation. Keep it that way on a 2 GB box.

## Build

```bash
export JAVA_HOME=$HOME/tc/jdk-17.0.2
export ANDROID_HOME=$HOME/tc/sdk
export ANDROID_SDK_ROOT=$HOME/tc/sdk
export PATH=$JAVA_HOME/bin:$PATH
export ZAMA_EDIT_STORE_PASSWORD='<from the vault entry below>'
export ZAMA_EDIT_KEY_PASSWORD='<same>'

# full app (com.zama.edit)
$HOME/gt/gradle-8.7/bin/gradle --no-daemon --console=plain :app:assembleFullRelease

# lite app (com.zama.edit.lite)
$HOME/gt/gradle-8.7/bin/gradle --no-daemon --console=plain :app:assembleLiteRelease
```

Outputs:

* `app/build/outputs/apk/full/release/app-full-release.apk`
* `app/build/outputs/apk/lite/release/app-lite-release.apk`

A clean release build takes roughly 6-10 minutes on one core. R8 minification
(`isMinifyEnabled = true`) is part of the release build.

## Signing

The keystore is **not** in this repository and never will be.

| | |
|---|---|
| Keystore file | `zama-edit-signing-0.2.2.jks` — Google Drive file id `1UESBNtD_YyDo6LXX3cSsfrPMvX5CgjuH` |
| Keystore sha256 | `f0717e3fbd5b51d6244da6a42a5ac6109438d81c22fb765302ab31c2b39c5a41` |
| Key alias | `zama` |
| Cert SHA-256 | `909ef4c09ea47a159ba722dd7ffd8f654d3c21e32fa59ec85230a45c2cc9e37a` |
| Password | Instinct vault entry `Zama Edit signing key (zama.jks)` (store password = key password) |
| Details file | Drive `zama-edit-signing-KEY-DETAILS.txt` (file id `1mGC38EGAUDmJfuQpxvT9Q2hARvEq1r0t`) |

`app/build.gradle.kts` reads the secrets at build time from, in order:
`local.properties` (`zama.storePassword`, `zama.keyPassword`, `zama.storeFile`,
`zama.keyAlias`), then the environment variables `ZAMA_EDIT_STORE_PASSWORD` /
`ZAMA_EDIT_KEY_PASSWORD`.

Create a gitignored `local.properties` for a build machine:

```properties
sdk.dir=/path/to/android-sdk
zama.storeFile=/path/to/zama-edit-signing-0.2.2.jks
zama.storePassword=<vault>
zama.keyPassword=<vault>
```

**A different key breaks updates.** An APK signed with another key will not install over
the existing app; the user would have to uninstall first, which wipes his projects. Every
build of `com.zama.edit` and `com.zama.edit.lite` must use this keystore and alias.

## Version rules

* Bump `versionCode` for every build that leaves the box; the in-app updater compares it.
* Never overwrite an older APK file name. Old builds stay on Hugging Face
  (`husainilibrary/zama-direct-dl-builds`, folder `zama-edit-builds/`) so the user can roll back.
* `versionName` follows `0.2.x`; the flavor appends `-full` / `-lite`.

## What is verified, and what is not

* Verified: this tree compiles, signs and produces an APK with package `com.zama.edit`,
  versionCode 14, minSdk 24, targetSdk 35, native `arm64-v8a` + `armeabi-v7a`.
* Not verified: anything on a real device. Playback, trim, text and export are compiled but
  have never been run on hardware. The build box cannot run an armv7 APK and the emulator
  route is closed (API 25 decoder crash, API 28 out of memory).
* Only Mohd can confirm device behaviour. Ask for his test result before claiming a feature
  works.

## Layout

```
app/src/main/java/com/zama/edit/
  MainActivity.kt          entry point
  ui/ZamaEditApp.kt        app shell + navigation
  ui/HomeScreen.kt         project list / new project
  ui/EditorScreen.kt       timeline, trim, text, speed, transitions
  ui/SettingsScreen.kt     settings
  ui/Components.kt         shared UI pieces
  ui/TourOverlay.kt        first-run tour
  model/Project.kt         project model
  model/ProjectJson.kt     project save/load
  data/ProjectStore.kt     project storage
  export/VideoExporter.kt  MediaCodec export pipeline
  export/TextBurner.kt     text overlay rendering
  export/GalleryPublisher.kt  save to gallery
app/src/test/java/com/zama/edit/ScreenshotTest.kt  Paparazzi screenshot test
```
