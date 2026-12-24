# Fireplus Launcher for Android

This directory contains the native Android port work. The original Novus desktop application remains preserved in the repository; the Android module is being ported feature by feature and is not yet a complete Minecraft launcher.

## Build the Android shell

Requirements: JDK 17, Android SDK platform 35 and Gradle 8.9.

```sh
cd android
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Current Android progress

Implemented in the native Android module:
- Loads the official Mojang version manifest.
- Shows the latest release and snapshot lists with a category toggle.
- Lets the user select a version.
- Downloads and saves that version's official JSON metadata under the app's private `files/version-metadata` directory.

Not yet implemented or device-verified:
- Microsoft account authentication.
- Downloading and assembling the Minecraft client, libraries and assets.
- Java runtime provisioning and game process launch.
- Fabric, Forge, NeoForge and Quilt installation.
- Mods, worlds, resource packs and parity with the original desktop UI.

A successful APK build only verifies compilation; it does not imply that the remaining launcher features work.
