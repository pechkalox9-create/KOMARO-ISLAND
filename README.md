# KOMARO ISLAND

Native Android survival prototype using **jMonkeyEngine 3.10**.

## Current client
- Original dark survival-style account/menu UI.
- Email registration and login with password confirmation.
- Server browser with separate per-server player profile.
- Inventory and cosmetic shop using in-game currency (no real-money checkout).
- Server-validated cosmetic ownership and equip state.
- Player position and cosmetic selection saved through the account API.
- 2300 × 2300 world, procedural hills, grass, trees, rocks, ore deposits, cave entrances and directional shadows.
- Touch movement and camera controls.

## Account API
The Java 21 API is in `jme/server/`. It stores account hashes, sessions, player state, owned cosmetics and wallet in SQLite. Passwords are PBKDF2-HMAC-SHA256 hashed. Persistent storage is required for the SQLite database.

The client needs the public HTTPS address of a deployed API entered on the login screen. The repository does not yet contain a live hosted server; GitHub Actions builds a server distribution artifact but does not deploy it. See `jme/server/README.md`.

## Build
GitHub Actions → **Build KOMARO ISLAND (jMonkeyEngine Android + API)**. It builds the debug APK and the account-server distribution.

## Current limitations
The server browser and persistent account/profile layer are implemented, but the listed shards are not yet authoritative realtime multiplayer servers. World synchronization, gathering resources, crafting, construction, character models and fully realized cave interiors still need implementation. Cosmetic purchases currently use prototype soft currency, not real-money payments.
