// KeYZ global chat relay: one chat room for every KeYZ client, on any server or game version.
// Runs on Cloudflare Workers; the room is a Durable Object using WebSocket hibernation (idle sockets cost nothing).
// Protocol: see ../PROTOCOL.md.
import { DurableObject } from "cloudflare:workers";
import { PROFILE_PROPERTY_KEYS, PLAYER_CERTIFICATE_KEYS } from "./mojang-keys.js";

const MAX_LENGTH = 256;
const BUCKET_SIZE = 5;        // messages you can send in a burst
const REFILL_PER_SEC = 0.5;   // then one every 2 seconds
const NAME = /^[A-Za-z0-9_]{1,16}$/;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === "/ws") {
      if (request.headers.get("Upgrade") !== "websocket") return new Response("Expected a WebSocket", { status: 426 });
      const room = env.CHAT.get(env.CHAT.idFromName("global"));
      return room.fetch(request);
    }
    return new Response("KeYZ Client global chat relay. Connect a KeYZ client to /ws.\n", { headers: { "content-type": "text/plain" } });
  },
};

export class ChatRoom extends DurableObject {
  async fetch(request) {
    const [client, server] = Object.values(new WebSocketPair());
    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ stage: "new" });
    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(ws, raw) {
    let msg;
    try {
      msg = JSON.parse(typeof raw === "string" ? raw : new TextDecoder().decode(raw));
    } catch {
      return this.fail(ws, "Bad message.");
    }
    const state = ws.deserializeAttachment() || { stage: "new" };

    if (msg.type === "hello" && state.stage === "new") {
      const serverId = randomHex(20);
      ws.serializeAttachment({
        stage: "challenged", serverId,
        mc: short(msg.mc), loader: short(msg.loader), version: short(msg.version), client: short(msg.client),
      });
      return send(ws, { type: "challenge", serverId });
    }

    if (msg.type === "auth" && state.stage === "challenged") {
      const name = String(msg.name || "");
      if (!NAME.test(name)) return this.fail(ws, "Invalid name.", true);

      let verified = false, uuid = null, canonical = name, reason = null;
      if (msg.unverified) {
        reason = "your game couldn't prove your account" + (msg.error ? " (" + String(msg.error).slice(0, 120) + ")" : "");
      } else {
        const check = await verifyAccount(msg, state.serverId);
        if (check.uuid) { verified = true; uuid = check.uuid; canonical = check.name; }
        else reason = check.why;
      }
      if (!verified && this.env.ALLOW_UNVERIFIED === "1") verified = true; // local testing only

      const banned = list(this.env.BANNED);
      if (uuid && banned.includes(uuid)) return this.fail(ws, "You are banned from KeYZ global chat.", true);

      const title = uuid ? (json(this.env.TITLES)[uuid] || null) : null;
      ws.serializeAttachment({
        stage: "ready", name: canonical, uuid, verified, title,
        mc: state.mc, loader: state.loader, client: state.client, tag: tagFor(state.client), tokens: BUCKET_SIZE, last: Date.now(),
      });
      return send(ws, { type: "welcome", verified, name: canonical, title, online: this.online(), reason: verified ? null : reason });
    }

    if (msg.type === "chat" && state.stage === "ready") {
      if (!state.verified) return send(ws, { type: "error", text: "Only verified Minecraft accounts can send in global chat." });

      // token bucket rate limit
      const now = Date.now();
      state.tokens = Math.min(BUCKET_SIZE, state.tokens + (now - state.last) / 1000 * REFILL_PER_SEC);
      state.last = now;
      if (state.tokens < 1) {
        ws.serializeAttachment(state);
        return send(ws, { type: "error", text: "Slow down a little." });
      }
      state.tokens -= 1;
      ws.serializeAttachment(state);

      const text = clean(String(msg.text || "")).slice(0, MAX_LENGTH).trim();
      if (!text) return;
      this.broadcast({
        type: "chat", name: state.name, title: state.title, text, mc: state.mc, loader: state.loader,
        client: state.client, tag: state.tag || "KeYZ",
      });
      return;
    }

    // anything else is out of order
    return send(ws, { type: "error", text: "Unexpected message." });
  }

  async webSocketClose(ws, code) {
    try { ws.close(code === 1005 ? 1000 : code, "bye"); } catch {}
  }

  async webSocketError(ws) {
    try { ws.close(1011, "error"); } catch {}
  }

  broadcast(message) {
    const data = JSON.stringify(message);
    for (const ws of this.ctx.getWebSockets()) {
      const s = ws.deserializeAttachment();
      if (s && s.stage === "ready") {
        try { ws.send(data); } catch {}
      }
    }
  }

  online() {
    let n = 0;
    for (const ws of this.ctx.getWebSockets()) {
      const s = ws.deserializeAttachment();
      if (s && s.stage === "ready") n++;
    }
    return n;
  }

  fail(ws, text, close = false) {
    send(ws, { type: "error", text });
    if (close) try { ws.close(1008, text.slice(0, 100)); } catch {}
  }
}

/**
 * Proves who's connecting without asking Mojang (Mojang answers 403 to Cloudflare Workers), using what signed
 * chat already relies on:
 *  1. the player's chat key, with Mojang's certificate tying it to their UUID (playerCertificateKeys, SHA-1 RSA)
 *  2. this connection's challenge signed with that key (SHA-256 RSA) - only the key's owner can do this
 *  3. Mojang-signed profile textures for that UUID (profilePropertyKeys, SHA-1 RSA), which carry the current name
 */
async function verifyAccount(msg, challenge) {
  const uuid = String(msg.uuid || "").replace(/-/g, "").toLowerCase();
  if (!/^[0-9a-f]{32}$/.test(uuid)) return { why: "no account id" };
  const key = fromBase64(msg.publicKey), certificate = fromBase64(msg.keySignature);
  const expiresAt = Number(msg.keyExpiresAt);
  if (!key || !certificate || !Number.isFinite(expiresAt)) return { why: "no Mojang chat key" };
  if (expiresAt < Date.now()) return { why: "chat key expired, restart the game" };

  const signed = new Uint8Array(24 + key.length);
  signed.set(hexToBytes(uuid), 0);
  new DataView(signed.buffer).setBigInt64(16, BigInt(expiresAt));
  signed.set(key, 24);
  if (!(await anyKeyVerifies(PLAYER_CERTIFICATE_KEYS, "SHA-1", certificate, signed))) return { why: "chat key isn't certified by Mojang" };

  if (!(await verifyWith(key, "SHA-256", fromBase64(msg.challengeSignature), utf8(challenge)))) return { why: "challenge wasn't signed by that key" };

  const textures = msg.textures || {};
  if (!textures.value || !(await anyKeyVerifies(PROFILE_PROPERTY_KEYS, "SHA-1", fromBase64(textures.signature), utf8(textures.value)))) {
    return { why: "profile isn't signed by Mojang" };
  }
  let profile;
  try { profile = JSON.parse(new TextDecoder().decode(fromBase64(textures.value))); } catch { return { why: "bad profile" }; }
  if (!profile || profile.profileId !== uuid || !NAME.test(String(profile.profileName || ""))) return { why: "profile is for another player" };
  return { uuid, name: profile.profileName };
}

// Mojang's keys are imported once per instance; players' chat keys are imported per login (not kept)
const mojangKeys = new Map();

function rsaKey(der, hash) {
  return crypto.subtle.importKey("spki", der, { name: "RSASSA-PKCS1-v1_5", hash: { name: hash } }, false, ["verify"]);
}

async function verifyWith(der, hash, signature, data) {
  if (!der || !signature) return false;
  try {
    return await crypto.subtle.verify("RSASSA-PKCS1-v1_5", await rsaKey(der, hash), signature, data);
  } catch {
    return false;
  }
}

async function anyKeyVerifies(keys, hash, signature, data) {
  if (!signature) return false;
  for (const k of keys) {
    const id = hash + ":" + k;
    if (!mojangKeys.has(id)) mojangKeys.set(id, rsaKey(fromBase64(k), hash));
    try {
      if (await crypto.subtle.verify("RSASSA-PKCS1-v1_5", await mojangKeys.get(id), signature, data)) return true;
    } catch {
    }
  }
  return false;
}

function fromBase64(text) {
  if (typeof text !== "string" || !text) return null;
  try { return Uint8Array.from(atob(text), (c) => c.charCodeAt(0)); } catch { return null; }
}

function hexToBytes(hex) {
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) out[i] = parseInt(hex.substr(i * 2, 2), 16);
  return out;
}

function utf8(text) {
  return new TextEncoder().encode(String(text));
}

function send(ws, message) {
  try { ws.send(JSON.stringify(message)); } catch {}
}

/** No Minecraft color codes, control characters or line breaks. */
function clean(text) {
  return text.replace(/§./g, "").replace(/[\u0000-\u001f\u007f]/g, " ");
}

/**
 * Which client someone is on, shown before their name: "Meteor" / "RshHack" for the BseFndr or Global Chat plugin
 * inside Meteor Client / RusherHack, "Global Chat" for the stand-alone Global Chat mod, "BFndr" for BseFndr on its own,
 * "CPvP" for KeYZCPvP, "KeYZ" for KeYZ Client (and old builds).
 */
function tagFor(client) {
  const name = String(client || "");
  if (/meteor/i.test(name)) return "Meteor";
  if (/rusher|rshhack/i.test(name)) return "RshHack";
  if (/^global chat/i.test(name)) return "Global Chat";
  if (/bsefndr|bfndr/i.test(name)) return "BFndr";
  return /cpvp/i.test(name) ? "CPvP" : "KeYZ";
}

function short(value) {
  return value == null ? null : String(value).slice(0, 32);
}

function randomHex(bytes) {
  const b = new Uint8Array(bytes);
  crypto.getRandomValues(b);
  return [...b].map((x) => x.toString(16).padStart(2, "0")).join("");
}

function json(value) {
  try { return value ? JSON.parse(value) : {}; } catch { return {}; }
}

function list(value) {
  return value ? String(value).split(",").map((s) => s.trim().replace(/-/g, "").toLowerCase()).filter(Boolean) : [];
}
