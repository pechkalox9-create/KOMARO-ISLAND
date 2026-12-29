# KOMARO ISLAND — Unity 6

Native Unity project scaffold targeting Android ARM64.

## Open
Open the `UnityProject` directory in Unity Hub with Unity 6.0 (6000.0.60f1) or a compatible later 6000.0 release. Install Android Build Support, Android SDK/NDK tools, and OpenJDK through Unity Hub.

## Current prototype
- Runtime-generated 2.3 km island terrain mesh and ocean plane.
- Procedural scatter for basic trees and rocks.
- First-person CharacterController and basic touch/keyboard input.
- Runtime-created scene; no imported third-party assets.

## Important
This is an early playable scaffold, not a finished Rust-like game. Models are primitive placeholders. Inventory, persistence, accounts, multiplayer, crafting and building systems are not implemented yet.

## Android build (GitHub Actions)

The Android workflow uses GameCI and requires a valid Unity Personal license. This is a Unity licensing requirement; the workflow cannot legally create or bypass a license on its own.

Before running the workflow, add three repository Actions secrets:

1. Open the repository on GitHub.
2. Go to **Settings → Secrets and variables → Actions → New repository secret**.
3. Add:
   - `UNITY_LICENSE` — contents of your Unity Personal `.ulf` license file.
   - `UNITY_EMAIL` — email for the Unity account that owns that license.
   - `UNITY_PASSWORD` — password for that Unity account.
4. Open **Actions → Build KOMARO ISLAND (Unity Android) → Run workflow**.

For the free Personal license, GameCI's documented setup requires a one-time license activation in Unity Hub to produce the `.ulf` file. Follow the current [GameCI activation guide](https://game.ci/docs/github/activation/). Do not commit the license file or share account credentials in chat.

The workflow now checks all three secrets first and reports exactly which are missing. Once configured, it builds an Android APK and uploads it as an Actions artifact.

Use Unity Hub's Android Build Support for a local build. The GitHub Actions workflow expects a valid Unity Personal/Pro license file in the repository secret `UNITY_LICENSE`. The project cannot be exported by GitHub Actions until that secret is configured.
