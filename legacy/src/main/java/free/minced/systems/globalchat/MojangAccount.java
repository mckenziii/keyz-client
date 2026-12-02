package free.minced.systems.globalchat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;

/**
 * Proves who you are to the relay with Mojang's own signatures, on any Minecraft version: gets your chat key pair
 * from Mojang with the game's login (the same request newer games make; 1.8 and 1.12 never had chat keys), signs the
 * relay's challenge with it, and adds your Mojang-signed profile. The login and the private key only ever go to
 * Mojang's own servers; the relay gets the public key, Mojang's signatures and the challenge signature.
 * <p>
 * Same as the stand-alone Global Chat mod's; keep them in step.
 */
public final class MojangAccount {
    private static final String CERTIFICATES = "https://api.minecraftservices.com/player/certificates";
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";

    private static String cachedFor;
    private static PrivateKey cachedKey;
    private static String cachedPublicKey;
    private static String cachedKeySignature;
    private static long cachedExpiresAt;
    private static long cachedRefreshAfter;

    private MojangAccount() {
    }

    /**
     * Fills in the auth message (PROTOCOL.md): uuid, publicKey, keyExpiresAt, keySignature, challengeSignature,
     * textures. Throws with a readable reason when the account can't be proven (offline account, Mojang unreachable).
     */
    public static void signIn(JsonObject auth, String serverId, String uuid, String accessToken) throws Exception {
        if (uuid == null || accessToken == null || accessToken.trim().isEmpty() || accessToken.length() < 20) {
            throw new IllegalStateException("no Mojang login (offline account?)");
        }
        String id = uuid.replace("-", "").toLowerCase();
        synchronized (MojangAccount.class) {
            long now = System.currentTimeMillis();
            String owner = id + ":" + accessToken.hashCode();
            if (!owner.equals(cachedFor) || now >= cachedRefreshAfter || now >= cachedExpiresAt - 60000L) {
                fetchKeyPair(accessToken);
                cachedFor = owner;
            }
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(cachedKey);
            signer.update(serverId.getBytes(StandardCharsets.UTF_8));
            auth.addProperty("uuid", id);
            auth.addProperty("publicKey", cachedPublicKey);
            auth.addProperty("keyExpiresAt", cachedExpiresAt);
            auth.addProperty("keySignature", cachedKeySignature);
            auth.addProperty("challengeSignature", Base64.getEncoder().encodeToString(signer.sign()));
        }
        auth.add("textures", signedTextures(id));
    }

    private static void fetchKeyPair(String accessToken) throws Exception {
        JsonObject cert = request("POST", CERTIFICATES, accessToken);
        JsonObject pair = cert.getAsJsonObject("keyPair");
        if (pair == null || !cert.has("publicKeySignatureV2") || !cert.has("expiresAt")) {
            throw new IllegalStateException("Mojang sent no chat key");
        }
        byte[] privateKey = pem(pair.get("privateKey").getAsString());
        byte[] publicKey = pem(pair.get("publicKey").getAsString());
        cachedKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(privateKey));
        cachedPublicKey = Base64.getEncoder().encodeToString(publicKey);
        cachedKeySignature = cert.get("publicKeySignatureV2").getAsString().replaceAll("\\s", "");
        cachedExpiresAt = Instant.parse(cert.get("expiresAt").getAsString()).toEpochMilli();
        cachedRefreshAfter = cert.has("refreshedAfter")
            ? Instant.parse(cert.get("refreshedAfter").getAsString()).toEpochMilli() : cachedExpiresAt - 3600000L;
    }

    /** The Mojang-signed "textures" property, which carries the player's current name and UUID. */
    private static JsonObject signedTextures(String id) throws Exception {
        JsonObject profile = request("GET", PROFILE + id + "?unsigned=false", null);
        JsonArray properties = profile.getAsJsonArray("properties");
        if (properties != null) {
            for (JsonElement e : properties) {
                JsonObject p = e.getAsJsonObject();
                if ("textures".equals(p.get("name").getAsString()) && p.has("signature")) {
                    JsonObject tex = new JsonObject();
                    tex.addProperty("value", p.get("value").getAsString());
                    tex.addProperty("signature", p.get("signature").getAsString());
                    return tex;
                }
            }
        }
        throw new IllegalStateException("profile has no Mojang signature");
    }

    private static JsonObject request(String method, String url, String bearer) throws IOException {
        HttpURLConnection c = (HttpURLConnection)new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "KeYZ-Global-Chat");
        c.setRequestProperty("Accept", "application/json");
        if (bearer != null) {
            c.setRequestProperty("Authorization", "Bearer " + bearer);
        }
        if ("POST".equals(method)) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            OutputStream o = c.getOutputStream();
            o.write("{}".getBytes(StandardCharsets.UTF_8));
            o.close();
        }
        int code = c.getResponseCode();
        if (code == 401 || code == 403) {
            throw new IllegalStateException("Mojang didn't accept your login (offline account?)");
        }
        if (code < 200 || code >= 300) {
            throw new IOException("Mojang answered HTTP " + code);
        }
        String body = readAll(c.getInputStream());
        JsonElement json = new JsonParser().parse(body);
        if (json == null || !json.isJsonObject()) {
            throw new IOException("Mojang sent an empty answer");
        }
        return json.getAsJsonObject();
    }

    private static byte[] pem(String text) {
        String b64 = text.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(b64);
    }

    private static String readAll(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
            }
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }
}
