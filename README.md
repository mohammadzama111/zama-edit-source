# Zama Edit — Android source

Zama Edit is Mohd's own Android video editor (Kotlin + Jetpack Compose, native, offline-first).
It is not a WebView wrapper. It is built for a low-end phone: Infinix Smart 9 HD, 2-3 GB RAM,
armeabi-v7a.

| | |
|---|---|
| Package | `com.zama.edit` (full flavor; there is no lite flavor - see Version rules) |
| Current version in this tree | `versionCode 21`, `versionName 0.3.3` |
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
```

Outputs:

* `app/build/outputs/apk/full/release/app-full-release.apk`

A clean release build on one core does not fit in a single bash call (about 120 s), and
detached background builds are killed when the bash call returns, so run the same command
twice: the first call compiles and dexes, the second finishes the APK in roughly 85 s.

```bash
export JAVA_HOME=/workspace/tc/jdk-17.0.2 ANDROID_HOME=/workspace/tc/sdk
for i in 1 2; do
  timeout 112 /workspace/tc/gradle-8.7/bin/gradle --no-daemon --offline --console=plain \
    -Dorg.gradle.jvmargs=-Xmx1024m :app:assembleFullRelease > /tmp/rel.log 2>&1
  grep -q 'BUILD SUCCESSFUL' /tmp/rel.log && break
done
```

`gradle.properties` is tuned for 1 CPU / 2 GB: `-Xmx1536m`, serial GC, no parallel builds,
`org.gradle.workers.max=1`, in-process Kotlin compilation.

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
* `versionName` follows `0.2.x`; the flavor appends `-full`.
* There is no lite flavor right now. Removed 29 Dec 2026: it differed from full only by
  package name and a hardcoded `versionCode 13` (so its updater could never offer an update),
  with no feature, size or RAM difference. A real lite build waits for device-test data from
  the 2-3 GB phone.
* Release builds are unminified (`isMinifyEnabled = false`). R8 alone exceeded the build box's
  per-call time limit; the APK goes from 2.3 MB minified to 14.4 MB, which is fine.

## What is verified, and what is not

* Verified on the build box (29 Dec 2026): a clean clone of this tree **compiles**, and
  `:app:testFullDebugUnitTest` runs three JVM guards green - tapping a project opens that
  exact project, `BuildConfig` version matches `app/build.gradle.kts`, and no `voiceEnhance`
  dead switch is left anywhere in the sources.
* Verified: the release APK builds, is signed with the key above, and carries package
  `com.zama.edit`, `versionCode 15`, `versionName 0.2.7-full`, minSdk 24, targetSdk 35.
* **Not verified: anything on a real device.** Playback, trim, text, transitions, music and
  export are compiled but have never been run on hardware. The build box has no KVM, so the
  emulator route is closed.
* Only Mohd can confirm device behaviour. Ask for his test result before claiming a feature works.

## What the app can do (0.2.9)

Every item below is wired to real code and has no placeholder controls:

* Import up to 20 videos at once (system photo picker), trim handles, split at the playhead.
* Per clip: speed 0.25-3x, volume 0-200%, colour filter (Warm / Cool / Vivid / Mono / Bright / Soft).
* Text: size, 6 colours, 8 fonts, rotation, enter animation (fade / slide / pop), exit animation
  (fade / slide), drag + pinch-resize + rotate on the preview, drag on the timeline to move it in time.
* One music track: volume, change, remove; it loops to the length of the video on export.
* Transitions between clips: fade to black or white at 0.3 / 0.5 / 1 s.
* Timeline: scroll, pinch zoom, playhead, undo/redo, autosave to JSON in app storage.
* Export: Media3 Transformer (H.264 + AAC), text and transitions burned in, saved to
  `Movies/Zama Edit` in the gallery, with a share sheet. 720p or 1080p from Settings.
* Settings: dark mode, beginner/advanced mode, autosave, export quality, and **Update** - the in-app
  patch updater. It reads `update.json` from this repo, checks only when he taps it, downloads the APK
  into the cache and hands it to Android's installer. No background network at all.
* **Voice clean** per clip (Speed panel): two high-pass stages at 120 Hz, an adaptive noise gate that
  learns the recording's own noise floor, and a slow leveler. Real DSP in `export/VoiceCleanCore.kt`,
  wired into the export through `export/VoiceCleanProcessor.kt`. `VoiceCleanTest` measures it on a
  synthetic noisy-voice signal and writes before/after WAVs for listening.

Preview and export share their maths: `Transitions.alphaAt` and `Filters.effects()` feed both
`ExoPlayer.setVideoEffects`/the preview wash and the Transformer, so a change cannot land on one
side only. They are still two renderers, so the device checklist checks them side by side.

## Transitions (29 Dec 2026)

`model/Transitions.kt` holds the only transition maths (`alphaAt`). The editor preview uses it to
wash the player black/white, and `export/TransitionBurner.kt` burns the same alpha into the file,
so preview and export cannot drift apart. Options: none, fade to black, fade to white, at 0.3 s /
0.5 s / 1 s, applied at every clip boundary.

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
