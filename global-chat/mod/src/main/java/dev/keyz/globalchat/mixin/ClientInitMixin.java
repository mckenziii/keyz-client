package dev.keyz.globalchat.mixin;

import dev.keyz.globalchat.platform.Loader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.RunArgs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge/NeoForge have no Fabric-style entrypoint: Global Chat starts at the end of the game's startup there. */
@Mixin(MinecraftClient.class)
public class ClientInitMixin {
   @Inject(method = "<init>", at = @At("TAIL"))
   private void keyzGlobalChat$constructed(RunArgs args, CallbackInfo ci) {
      Loader.onClientConstructed();
   }
}
