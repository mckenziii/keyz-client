# KeYZ global chat protocol

Every KeYZ Client build (any Minecraft version, any loader), KeYZCPvP, BseFndr and the stand-alone Global Chat mod/plugins
(`mod/` = Fabric jar that is also a Meteor addon, `mod-rusherhack/` = RusherHack plugin, both on the shared `mod/src/core`)
talk to the same relay, so they all share one chat.
Messages are JSON text frames over a WebSocket to `wss://<relay>/ws`.

## Connecting

1. Client opens the WebSocket and sends
   `{"type":"hello","client":"KeYZ Client","version":"1.0","mc":"1.21.11","loader":"Fabric"}`
   (`"client":"KeYZCPvP"` from the crystal PvP client, `"client":"BseFndr"` from the base finding client,
   `"client":"BseFndr (Meteor Client)"` / `"client":"BseFndr (RusherHack)"` from the BseFndr plugin inside those clients,
   `"client":"Global Chat"` / `"Global Chat (Meteor Client)"` / `"Global Chat (RusherHack)"` from the Global Chat mod;
   the relay turns `client` into the `tag` shown before names).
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
- Relay sends everyone `{"type":"chat","name":"Steve","title":"DEV","text":"hello","mc":"1.21.11","loader":"Fabric","client":"KeYZ Client","tag":"KeYZ"}`.
  `tag` is `"Meteor"` / `"RshHack"` for the BseFndr or Global Chat plugin in Meteor Client / RusherHack, `"Global Chat"` for
  the stand-alone Global Chat mod, `"BFndr"` for BseFndr users,
  `"CPvP"` for KeYZCPvP users and `"KeYZ"` for everyone else (older relays send no tag: treat it as `"KeYZ"`).
  `title` is null for most players; titles are set on the relay (by UUID) and can't be claimed by a client.
- Relay may send `{"type":"error","text":"..."}` (e.g. rate limit: 5 messages, then one every 2 s) or
  `{"type":"system","text":"..."}`.

Clients should strip `§` codes and control characters before showing text, and reconnect with backoff
(5, 10, 20, 40, 60 s) when the connection drops.

## In the client

- `,message` in chat sends to global chat; `.gc` shows status, `.gc on` / `.gc off` toggles it (GlobalChat module).
- Messages show as `[KeYZ] [DEV] name: text`, `[CPvP] name: text`, `[BFndr] name: text`, `[Meteor] name: text` or
  `[RshHack] name: text` (the sender's client); hover the name to see
  which client, game version and loader they're on.
