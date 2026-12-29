# KOMARO ISLAND — jMonkeyEngine 3.10

Active native Android engine migration. This project uses the official jMonkeyEngine Android fragment host and GLES3 renderer.

## Build
Requires JDK 21, Android SDK platform 36, and Gradle 9.8.2.
Run from this directory:
`gradle :android:assembleDebug`

The GitHub Actions workflow builds the debug APK and publishes it as an artifact.

## Prototype content
- jMonkeyEngine 3.10 Android backend / GLES3.
- Height-varied island mesh and surrounding ocean.
- Procedurally placed trees and rocks.
- First-person camera with touch look and virtual movement stick.
- Landscape immersive Android activity.

This is an early playable foundation, not a finished survival game. Inventory, gathering, crafting, building, saving, multiplayer, detailed terrain textures and optimized chunk streaming remain to be developed.
