# KOMARO ISLAND

Native Android 3D prototype. The active engine migration target is **libGDX (Java + OpenGL ES 3)** in `libgdx/`.

## Current libGDX prototype
- Native Android application module and Java game core.
- Procedurally generated island surface, ocean, trees and rocks.
- First-person camera with touch look and basic movement.
- Android ARM64 and ARMv7 native runtime dependencies.
- APK built through GitHub Actions without Unity licensing.

## Build
Open **Actions → Build KOMARO ISLAND (libGDX Android)**. The workflow installs JDK 17, Android SDK and Gradle, then builds a debug APK artifact.

## Status
This is an early prototype, not a finished survival game. Terrain height variation, proper collision, optimized instancing/chunk streaming, touch joystick UI, inventory, construction, persistence and multiplayer still need implementation. The older Godot, Unity and web prototypes are retained as reference material; libGDX is the active native direction.
