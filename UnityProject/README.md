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

## Android build
Use Unity Hub's Android Build Support for a local build. The GitHub Actions workflow expects a valid Unity Personal/Pro license file in the repository secret `UNITY_LICENSE`. The project cannot be exported by GitHub Actions until that secret is configured.
