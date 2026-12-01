# KeYZ global chat protocol

Every KeYZ Client build (any Minecraft version, any loader) talks to the same relay, so they all share one chat.
Messages are JSON text frames over a WebSocket to `wss://<relay>/ws`.

## Connecting

1. Client opens the WebSocket and sends
   `{"type":"hello","client":"KeYZ Client","version":"1.0","mc":"1.21.11","loader":"Fabric"}`
2. Relay answers `{"type":"challenge","serverId":"<40 hex chars>"}`
3. Client proves who it is with what signed chat already uses (Mojang blocks requests from Cloudflare, so the relay
   can't ask Mojang): it signs the `serverId` text (UTF-8) with its Mojang chat key (SHA256withRSA) and sends
   ```
   {"type":"auth","name":"<username>","uuid":"<32 hex>",
    "publicKey":"<base64 X.509 chat key>","keyExpiresAt":<epoch ms>,"keySignature":"<base64 Mojang certificate (v2)>",
    "challengeSignature":"<base64>",
    "textures":{"value":"<base64>","signature":"<base64>"}}
   ```
   `textures` is the player's own profile property from `sessionserver.mojang.com/session/minecraft/profile/<uuid>?unsigned=false`.
   If it can't (offline/cracked account) it sends `{"type":"auth","name":"<username>","unverified":true,"error":"..."}`.
   **No token or private key ever leaves the player's PC.**
4. The relay checks, with Mojang's public keys built in (`src/mojang-keys.js`):
   - `keySignature` over `uuid (16 bytes) + keyExpiresAt (8 bytes, big-endian) + publicKey` with a playerCertificateKey (SHA1withRSA), key not expired;
   - `challengeSignature` over `serverId` with `publicKey` (SHA256withRSA);
   - `textures.signature` over `textures.value` with a profilePropertyKey (SHA1withRSA), and that its `profileId` is `uuid`.
   The name shown is the one in the Mojang-signed profile. It answers
   `{"type":"welcome","verified":true,"name":"<name>","title":"DEV"|null,"online":3,"reason":null}`
   (`reason` explains why when `verified` is false).

Unverified clients can read but not send.

## Chatting

- Client sends `{"type":"chat","text":"hello"}` (only when verified; up to 256 characters).
- Relay sends everyone `{"type":"chat","name":"Steve","title":"DEV","text":"hello","mc":"1.21.11","loader":"Fabric"}`.
  `title` is null for most players; titles are set on the relay (by UUID) and can't be claimed by a client.
- Relay may send `{"type":"error","text":"..."}` (e.g. rate limit: 5 messages, then one every 2 s) or
  `{"type":"system","text":"..."}`.

Clients should strip `§` codes and control characters before showing text, and reconnect with backoff
(5, 10, 20, 40, 60 s) when the connection drops.

## In the client

- `,message` in chat sends to global chat; `.gc` shows status, `.gc on` / `.gc off` toggles it (GlobalChat module).
- Messages show as `[KeYZ] [DEV] name: text`; hover the name to see which game version and loader they're on.
