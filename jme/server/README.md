# KOMARO ISLAND account and persistence API

Java 21 HTTP API with SQLite persistence. Passwords are PBKDF2-HMAC-SHA256 hashes; sessions use random bearer tokens. Player positions, selected cosmetics, inventory and wallet are stored per account and server shard.

## Endpoints
- POST /api/auth/register — email, username, password
- POST /api/auth/login — email, password
- GET /api/servers
- GET /api/player — Authorization: Bearer token; X-KOMARO-SERVER header
- POST /api/player/state — serverId, x, z, selectedSkin; bearer token
- POST /api/player/equip — serverId, itemId; bearer token
- GET /api/shop/catalog
- POST /api/shop/buy — serverId, itemId; bearer token

The shop uses server-side soft currency only. It does not process real-money payments. Currency starts at 1,000 for the prototype.

## Run locally
From `jme/`:
`gradle :server:installDist`
`PORT=8080 KOMARO_DB=./data/komaro.db server/build/install/server/bin/server`

## Container
Build from `jme/server/`:
`docker build -t komaro-api .`

Run with a persistent volume mounted at `/data`. The Dockerfile builds the server distribution itself. Terminate TLS at the hosting provider or reverse proxy and enter the public HTTPS URL in the Android login screen. SQLite data must live on persistent storage; ephemeral container storage will lose accounts after restart.

The API source is ready, but this repository does not deploy or host it automatically. The server browser currently lists save-profile shards; they are not realtime multiplayer game servers yet.
