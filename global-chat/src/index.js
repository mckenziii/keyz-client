// KeYZ global chat relay: one chat room for every KeYZ client, on any server or game version.
// Runs on Cloudflare Workers; the room is a Durable Object using WebSocket hibernation (idle sockets cost nothing).
// Protocol: see ../PROTOCOL.md.
import { DurableObject } from "cloudflare:workers";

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
        mc: short(msg.mc), loader: short(msg.loader), version: short(msg.version),
      });
      return send(ws, { type: "challenge", serverId });
    }

    if (msg.type === "auth" && state.stage === "challenged") {
      const name = String(msg.name || "");
      if (!NAME.test(name)) return this.fail(ws, "Invalid name.", true);

      let verified = false, uuid = null, canonical = name;
      if (!msg.unverified) {
        const profile = await hasJoined(name, state.serverId);
        if (profile) { verified = true; uuid = profile.id; canonical = profile.name; }
      }
      if (!verified && this.env.ALLOW_UNVERIFIED === "1") verified = true; // local testing only

      const banned = list(this.env.BANNED);
      if (uuid && banned.includes(uuid)) return this.fail(ws, "You are banned from KeYZ global chat.", true);

      const title = uuid ? (json(this.env.TITLES)[uuid] || null) : null;
      ws.serializeAttachment({
        stage: "ready", name: canonical, uuid, verified, title,
        mc: state.mc, loader: state.loader, tokens: BUCKET_SIZE, last: Date.now(),
      });
      return send(ws, { type: "welcome", verified, name: canonical, title, online: this.online() });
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
      this.broadcast({ type: "chat", name: state.name, title: state.title, text, mc: state.mc, loader: state.loader });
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

/** Mojang's check that this player just did joinServer with this serverId (what Minecraft servers do). */
async function hasJoined(name, serverId) {
  const url = `https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${serverId}`;
  try {
    const res = await fetch(url);
    if (res.status !== 200) return null;
    const profile = await res.json();
    return profile && profile.id && profile.name ? { id: profile.id, name: profile.name } : null;
  } catch {
    return null;
  }
}

function send(ws, message) {
  try { ws.send(JSON.stringify(message)); } catch {}
}

/** No Minecraft color codes, control characters or line breaks. */
function clean(text) {
  return text.replace(/§./g, "").replace(/[\u0000-\u001f\u007f]/g, " ");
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
