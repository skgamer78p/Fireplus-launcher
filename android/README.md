# Fireplus Launcher for Android

This directory is the beginning of the Android port. The original application in the repository is a Novus desktop application and is not directly buildable as an Android app.

## Build the Android shell

Requirements: JDK 17, Android SDK platform 35 and Gradle 8.9.

```sh
cd android
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Porting status

The current Android module only provides a native application shell. It does **not** yet implement Minecraft account authentication, version installation, mod-loader installation, Java runtime management, game launching, or the desktop app's other backend features.

Those features need to be ported and tested individually using Android-compatible APIs. The desktop Novus sources are intentionally preserved.
