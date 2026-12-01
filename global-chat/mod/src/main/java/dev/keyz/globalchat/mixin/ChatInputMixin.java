package dev.keyz.globalchat.mixin;

import dev.keyz.globalchat.GlobalChatMod;
import dev.keyz.globalchat.core.ChatCore;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ",message" (and "," / ",on" / ",off") goes to global chat, never to the server. ",," is normal chat. */
@Mixin(ClientPlayNetworkHandler.class)
public class ChatInputMixin {
   @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
   private void keyzGlobalChat$onChat(String content, CallbackInfo ci) {
      ChatCore chat = GlobalChatMod.core();
      if (chat != null && ChatCore.isGlobalChatInput(content)) {
         chat.onChatInput(content);
         ci.cancel();
      }
   }
}
