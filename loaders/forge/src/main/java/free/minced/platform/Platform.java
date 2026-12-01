package free.minced.platform;

import com.mojang.authlib.GameProfile;
import free.minced.Minced;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/** Forge version of the loader layer (same methods as the Fabric Platform in src/main/java). */
public final class Platform {
    public static final String LOADER = "Forge";
    public static final String MOD_ID = "keyz_client";

    private Platform() {
    }

    public static Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    public static boolean isModLoaded(String id) {
        ModList list = ModList.get();
        return list != null && list.isLoaded(id);
    }

    public static String modVersion() {
        ModList list = ModList.get();
        if (list == null) return "1.0";
        return list.getModContainerById(MOD_ID).map(mod -> mod.getModInfo().getVersion().toString()).orElse("1.0");
    }

    /** End of the game's startup: Forge has no Fabric-style entrypoint, so KeYZ starts here. */
    public static void onClientConstructed() {
        Minced.getInstance().onInitialize();
    }

    public static ServerPlayerEntity fakePlayer(ServerWorld world, GameProfile profile) {
        return ForgeTestPlayer.get(world, profile);
    }
}
