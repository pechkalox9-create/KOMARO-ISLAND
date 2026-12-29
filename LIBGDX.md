# KOMARO ISLAND — libGDX native Android prototype

This branch is the native Android migration track. It is separate from `main`; the previous prototypes are preserved.

## Stack
- libGDX 1.14.2
- Java 17
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- Android ARM64 APK, min Android 6.0 (API 23)

## Current first milestone
- Native Android launcher (no WebView and no Unity/Godot runtime).
- First-person 3D camera.
- Procedural test island floor, water, low-poly trees and rocks.
- Basic two-zone touch input: left side moves, right side looks.

All geometry is temporary procedural placeholder art. This is a technical foundation, not a finished game or a realistic Rust-scale environment.

## Build
GitHub Actions workflow: **Build KOMARO ISLAND (libGDX Android)**.
It builds with Gradle and uploads a debug APK artifact. No Unity license or account secrets are required.

Local command: `gradle :android:assembleDebug` (requires JDK 17+, Android SDK platform 35 and build-tools 35.0.0).
