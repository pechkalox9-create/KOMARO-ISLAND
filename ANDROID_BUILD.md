# Android build

KOMARO ISLAND is being packaged as an Android app with Capacitor. The APK contains the app shell and the current game client; large world assets should be delivered later as versioned downloadable asset packs rather than being padded into the APK.

## Build from GitHub on a phone

1. Open the repository's **Actions** tab.
2. Select **Build KOMARO ISLAND Android APK**.
3. Tap **Run workflow** and wait for the run to finish.
4. Open the completed run and download the **KOMARO-ISLAND-debug-apk** artifact.

The workflow creates the native Android project in the runner and builds a debug APK. This is an early development build, not a Play Store release.

## Current limitations

- The online server still needs a public HTTPS/WSS hosting address. The current client derives its WebSocket address from the page host, so the packaged app needs a configured production endpoint before online multiplayer can work outside the browser-hosted prototype.
- The current game is a small prototype, not a 3–4 GB finished game. Large original models, textures, audio, levels, and downloadable asset-pack delivery have not yet been created.
- The first APK build is a packaging milestone, not proof of performance or full gameplay on every Android device.
