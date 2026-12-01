package dev.keyz.globalchat.meteor;

import dev.keyz.globalchat.GlobalChatMod;
import dev.keyz.globalchat.core.ChatCore;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;

/**
 * Global Chat as a Meteor addon (only runs when Meteor is installed): a "global-chat" module in Meteor's Misc category
 * that switches the chat on and off. You show as [Meteor]; ",message" works the same as without Meteor.
 */
public class GlobalChatMeteor extends MeteorAddon {
   private GlobalChatModule module;

   @Override
   public void onInitialize() {
      ChatCore chat = GlobalChatMod.core();
      if (chat == null) {
         return; // KeYZ / BseFndr run global chat in this game
      }
      this.module = new GlobalChatModule(chat);
      Modules.get().add(this.module);
      MeteorClient.EVENT_BUS.subscribe(this);
      GlobalChatMod.meteorModuleAdded = true;
      GlobalChatMod.meteorModuleActive = this.module::isActive;
   }

   /** The module follows the chat (",off" in chat switches the module off too). */
   @EventHandler
   private void onTick(TickEvent.Pre event) {
      this.module.follow();
   }

   @Override
   public String getPackage() {
      return "dev.keyz.globalchat.meteor";
   }

   @Override
   public GithubRepo getRepo() {
      return null;
   }

   /** On = global chat connected and ",message" working; off = disconnected. Remembered like ",on" / ",off". */
   public static final class GlobalChatModule extends Module {
      private final ChatCore chat;

      GlobalChatModule(ChatCore chat) {
         super(Categories.Misc, "global-chat", "KeYZ global chat: type ,message to talk with everyone on Global Chat, KeYZ Client and BseFndr, on any server. You show as [Meteor].");
         this.chat = chat;
         this.runInMainMenu = true;
         this.autoSubscribe = false;
      }

      @Override
      public void onActivate() {
         if (!this.chat.isWanted()) {
            this.chat.setEnabled(true);
         }
      }

      @Override
      public void onDeactivate() {
         if (this.chat.isWanted()) {
            this.chat.setEnabled(false);
         }
      }

      void follow() {
         if (this.isActive() != this.chat.isWanted()) {
            boolean feedback = this.chatFeedback;
            this.chatFeedback = false;
            this.toggle();
            this.chatFeedback = feedback;
         }
      }
   }
}
