package dev.keyz.globalchat.mixin;

import dev.keyz.globalchat.ChatTest;
import dev.keyz.globalchat.GlobalChatMod;
import dev.keyz.globalchat.core.ChatCore;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one-time "how to use it" line when you first join a world, and the self-test. */
@Mixin(MinecraftClient.class)
public class ClientTickMixin {
   @Inject(method = "tick", at = @At("TAIL"))
   private void keyzGlobalChat$tick(CallbackInfo ci) {
      ChatCore chat = GlobalChatMod.core();
      if (chat != null) {
         MinecraftClient mc = (MinecraftClient)(Object)this;
         chat.onTick(mc.player != null && mc.inGameHud != null);
      }
      if (ChatTest.ACTIVE) {
         ChatTest.tick();
      }
   }
}
