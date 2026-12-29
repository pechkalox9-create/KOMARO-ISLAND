# KOMARO ISLAND — 0.2.0

Original browser-based 3D survival prototype inspired by the broad ideas documented in Rust Devblog 192. It does not copy Facepunch source code, proprietary models, textures, sounds, maps, or branding.

## Included
- Mobile-first 3D island, shoreline and varied conifer-like tree meshes.
- Trees can be harvested and replaced visually by stumps.
- Rock and wood resource counters.
- Basic foundation placement.
- Touch joystick, mobile action buttons and keyboard controls.
- WebSocket player-position synchronization.
- Shared low-overhead geometry/material setup.

## Run
Node.js 18+, then `npm install` and `npm start`; open port 3000.

## Scope notes
The Devblog 192 article discusses tree/foliage replacement, third-person melee audio, and scientist combat AI. This project recreates safe environmental and survival-building ideas with original code and assets. It intentionally does not implement weapon/combat mechanics or combat AI. The server currently synchronizes positions only; persistence, authoritative shared resources, accounts and production deployment remain future work.

GitHub Pages alone cannot host the Node/WebSocket server. Deploy to a Node host that supports persistent WebSocket connections.
