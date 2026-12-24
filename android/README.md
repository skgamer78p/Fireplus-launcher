# Fireplus Launcher for Android

This directory contains the native Android port work. The original Novus desktop application remains preserved in the repository. The Android module is being ported feature by feature and is not yet a complete Minecraft launcher.

## Build

Requirements: JDK 17, Android SDK platform 35 and Gradle 8.9.

```sh
cd android
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Implemented in the native Android module

- Loads Mojang's official version manifest.
- Shows release and snapshot lists and lets the user select a version.
- Downloads and saves the selected version's JSON metadata.
- Downloads the official Minecraft client JAR.
- Downloads library artifacts listed in the version metadata.
- Downloads the version's asset-index JSON.
- Downloads asset objects into Mojang's hash-based directory layout.
- Verifies asset SHA-1 hashes and reuses already verified files.
- Verifies SHA-1 checksums when Mojang provides them.
- Stores downloaded files in the app's private files directory.

## Still required before this is a playable launcher

- Apply platform-specific library rules and acquire required native libraries.
- Provision a compatible Java runtime for Android.
- Implement Microsoft account authentication and token refresh.
- Implement Fabric, Forge, NeoForge and Quilt installation.
- Build the launch command, process output and game lifecycle handling.
- Add worlds, mods, resource packs, settings and parity with the original desktop UI.
- Test on physical Android devices.

A successful APK build verifies compilation only; it does not prove the game can launch.
