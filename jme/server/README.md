# KOMARO ISLAND account and persistence API

Java 21 HTTP API with SQLite persistence. Passwords are PBKDF2-HMAC-SHA256 hashes; sessions use random bearer tokens. Player positions, selected cosmetics, inventory and wallet are stored per account and server shard.

## Endpoints
- POST /api/auth/register — email, username, password
- POST /api/auth/login — email, password
- GET /api/servers
- GET /api/player — Authorization: Bearer token; X-KOMARO-SERVER header
- POST /api/player/state — serverId, x, z, selectedSkin; bearer token
- GET /api/shop/catalog
- POST /api/shop/buy — serverId, itemId; bearer token

The shop uses server-side soft currency only. It does not process real-money payments. Currency starts at 1,000 for the prototype.

## Run
From `jme/`:
`gradle :server:installDist`
`PORT=8080 KOMARO_DB=./data/komaro.db server/build/install/server/bin/server`

For a hosted deployment, build the image from the repository root with `docker build -f jme/server/Dockerfile -t komaro-api jme` after running `gradle :server:installDist`. Mount a persistent volume at `/data`. Put the public HTTPS API URL into the Android app's server address field. Do not expose a plain HTTP production endpoint or commit secrets.
