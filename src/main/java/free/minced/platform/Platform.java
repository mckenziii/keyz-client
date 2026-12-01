package free.minced.platform;

import com.mojang.authlib.GameProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.nio.file.Path;

/**
 * Everything KeYZ Client needs from the mod loader. This is the Fabric version; the Forge and NeoForge builds
 * replace this file with their own class of the same name and methods (see forge-neoforge/).
 */
public final class Platform {
    public static final String LOADER = "Fabric";
    public static final String MOD_ID = "keyz-client";

    private Platform() {
    }

    public static Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    public static boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    /** This jar's version, e.g. "1.0". */
    public static String modVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("1.0");
    }

    /** End of the game's startup (MinecraftClient constructor). Fabric starts KeYZ earlier, from FabricEntry. */
    public static void onClientConstructed() {
    }

    /** A server-side player the client sees like any other (self-test only). */
    public static ServerPlayerEntity fakePlayer(ServerWorld world, GameProfile profile) {
        return net.fabricmc.fabric.api.entity.FakePlayer.get(world, profile);
    }
}
