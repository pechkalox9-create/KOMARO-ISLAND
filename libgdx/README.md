# KOMARO ISLAND — libGDX Android prototype

Native Java/OpenGL ES 3 project. No Unity or Godot runtime is required.

## Build
The Android APK is built by GitHub Actions using Gradle 8.9 and JDK 17:
`./gradlew :android:assembleDebug`

The first prototype contains a 3D island, ocean, procedural tree/rock placement, first-person camera and touch/keyboard movement. It is not yet a full survival game; inventory, persistence, multiplayer and construction are future work.
