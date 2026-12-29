# KOMARO ISLAND — 0.4.0

Original mobile-first 3D online survival prototype using original code and simple procedural geometry. Inspired by broad world-building ideas in Rust, without copying proprietary assets, maps, source code, textures, sounds, or branding.

## Current world
- Procedural 800 × 800 m island with a heightmapped terrain mesh.
- Multiple visual biomes: temperate forest, jungle, desert, swamp, snow highlands, and beaches.
- Mountain ridge, river, lake, coastal road, and four original landmarks.
- Instanced trees and rocks for lower draw-call overhead on mobile devices.
- Resource gathering, stump replacement, basic foundation placement, touch joystick, and map overlay.
- WebSocket player position synchronization and nickname entry.

## Run
Node.js 18+, then \`npm install\` and \`npm start\`; open port 3000.

## Online status
The repository includes the Node.js/WebSocket server, but it must be deployed to a persistent Node host with WebSocket support before players can connect over the public internet. The Android package build does not itself host the game server.

## Android
GitHub Actions builds a debug APK artifact. The APK contains the current web client; multiplayer in the installed app still requires a configured reachable game-server URL and a deployed server.

## Scope
This is an early prototype, not a finished Rust-scale game. World persistence, authenticated accounts, authoritative resource/build state, chunk streaming, production networking, and optimized downloadable asset packs remain future work. It intentionally focuses on exploration and construction rather than combat.
