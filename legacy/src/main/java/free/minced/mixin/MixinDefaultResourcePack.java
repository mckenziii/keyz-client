package free.minced.mixin;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resource.DefaultResourcePack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * KeYZ's own assets (assets/minced/..., textures and shaders) through the game's built-in resource pack: old
 * Minecraft only reads the minecraft and realms namespaces from the classpath, and has no mod resource loading.
 */
@Mixin(DefaultResourcePack.class)
public abstract class MixinDefaultResourcePack {
    private static final String KEYZ_NAMESPACE = "minced";

    private static InputStream keyz$open(Identifier id) {
        return DefaultResourcePack.class.getClassLoader().getResourceAsStream("assets/" + KEYZ_NAMESPACE + "/" + id.getPath());
    }

    @Inject(method = "getNamespaces", at = @At("RETURN"), cancellable = true)
    private void keyz$namespaces(CallbackInfoReturnable<Set<String>> cir) {
        Set<String> namespaces = new HashSet<>(cir.getReturnValue());
        namespaces.add(KEYZ_NAMESPACE);
        cir.setReturnValue(namespaces);
    }

    @Inject(method = "open", at = @At("HEAD"), cancellable = true)
    private void keyz$open(Identifier id, CallbackInfoReturnable<InputStream> cir) {
        if (!KEYZ_NAMESPACE.equals(id.getNamespace())) return;
        InputStream in = keyz$open(id);
        if (in != null) cir.setReturnValue(in);
    }

    @Inject(method = "contains", at = @At("HEAD"), cancellable = true)
    private void keyz$contains(Identifier id, CallbackInfoReturnable<Boolean> cir) {
        if (!KEYZ_NAMESPACE.equals(id.getNamespace())) return;
        InputStream in = keyz$open(id);
        if (in != null) {
            try {
                in.close();
            } catch (java.io.IOException ignored) {
            }
        }
        cir.setReturnValue(in != null);
    }
}
