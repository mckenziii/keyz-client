package dev.keyz.globalchat;

import dev.keyz.globalchat.core.ChatCore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import dev.keyz.globalchat.platform.Loader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.TranslatableTextContent;
import org.lwjgl.glfw.GLFW;

/**
 * gradlew prodClient -Ptest -PglobalChatUrl=ws://127.0.0.1:8787/ws [-Pmeteor]: a real (muted) game makes a world and
 * types ",message", "," , ",off" and ",on" through the real chat path, against a local test relay, then writes
 * chattest-report.txt and quits. With -Pmeteor it also checks the Meteor module and the [Meteor] tag.
 */
public final class ChatTest {
   public static final boolean ACTIVE = Boolean.getBoolean("globalchat.test");
   private static final MinecraftClient mc = MinecraftClient.getInstance();
   private static final List<String> report = new ArrayList();
   private static final Deque<BooleanSupplier> steps = new ArrayDeque();
   private static int ticks;
   private static int wait;
   private static boolean worldRequested;
   private static boolean planned;
   private static int passed;
   private static int failed;

   private ChatTest() {
   }

   public static void tick() {
      ++ticks;
      mc.options.pauseOnLostFocus = false;
      if (mc.options.getSoundVolumeOption(SoundCategory.MASTER).getValue() > 0.0D) {
         mc.options.getSoundVolumeOption(SoundCategory.MASTER).setValue(0.0D);
      }
      try {
         if (wait > 0) {
            --wait;
            return;
         }
         if (mc.world == null || mc.player == null) {
            if (!planned) {
               createWorld();
            }
            return;
         }
         if (!planned) {
            planned = true;
            wait = 60;
            plan();
            return;
         }
         BooleanSupplier step = steps.peek();
         if (step != null && step.getAsBoolean()) {
            steps.poll();
         }
      } catch (Throwable t) {
         GlobalChatMod.LOGGER.error("[ChatTest] harness error", t);
         report.add("HARNESS ERROR: " + t);
         steps.clear();
         finish();
      }
   }

   private static void createWorld() {
      if (mc.getOverlay() != null) {
         return;
      }
      if (!worldRequested && ticks > 100 && !(mc.currentScreen instanceof CreateWorldScreen)) {
         worldRequested = true;
         CreateWorldScreen.show(mc, () -> {
         });
         wait = 40;
         return;
      }
      if (mc.currentScreen instanceof CreateWorldScreen screen) {
         for (var child : screen.children()) {
            if (child instanceof ButtonWidget button && button.getMessage().getContent() instanceof TranslatableTextContent t
                  && t.getKey().equals("selectWorld.create")) {
               button.onPress(new KeyInput(GLFW.GLFW_KEY_ENTER, 0, 0));
               wait = 60;
               return;
            }
         }
      }
   }

   private static void plan() {
      boolean meteor = Loader.isModLoaded("meteor-client");
      String expectedTag = meteor ? "Meteor" : "Global Chat";
      ChatCore chat = GlobalChatMod.core();
      steps.add(() -> {
         report.add("== Global Chat" + (meteor ? " (with Meteor)" : ""));
         check("chat is running (no KeYZ/BseFndr here)", chat != null, null);
         check("client name sent to the relay", GlobalChatMod.clientName().equals(meteor ? "Global Chat (Meteor Client)" : "Global Chat"), GlobalChatMod.clientName());
         if (meteor) {
            check("Meteor addon added its global-chat module", GlobalChatMod.meteorModuleAdded, null);
         }
         return true;
      });
      if (chat == null) {
         steps.add(() -> {
            finish();
            return true;
         });
         return;
      }
      int[] left = {400};
      steps.add(() -> chat.isConnected() && chat.isVerified() || --left[0] <= 0);
      steps.add(() -> {
         check("connected to the test relay", chat.isConnected(), null);
         mc.player.networkHandler.sendChatMessage(",hello from the Global Chat test");
         return true;
      });
      int[] left2 = {200};
      steps.add(() -> chat.received > 0 || --left2[0] <= 0);
      steps.add(() -> {
         check(",message comes back tagged [" + expectedTag + "]", expectedTag.equals(chat.lastTag), "received " + chat.received + ", tag " + chat.lastTag);
         mc.player.networkHandler.sendChatMessage(",");
         mc.player.networkHandler.sendChatMessage(",off");
         return true;
      });
      int[] t = {0};
      steps.add(() -> ++t[0] >= 10);
      steps.add(() -> {
         Path config = Loader.configDir().resolve("global-chat.json");
         String saved = "";
         try {
            saved = Files.readString(config);
         } catch (Exception ignored) {
         }
         check(",off switches it off and remembers it", !chat.isWanted() && !chat.isConnected() && saved.contains("false"), saved);
         if (meteor) {
            check("the Meteor module follows ,off", GlobalChatMod.meteorModuleActive != null && !GlobalChatMod.meteorModuleActive.getAsBoolean(), null);
         }
         mc.player.networkHandler.sendChatMessage(",on");
         return true;
      });
      int[] left3 = {400};
      steps.add(() -> chat.isConnected() && chat.isVerified() || --left3[0] <= 0);
      steps.add(() -> {
         check(",on connects again", chat.isWanted() && chat.isConnected(), null);
         finish();
         return true;
      });
   }

   private static void check(String what, boolean ok, String detail) {
      if (ok) {
         ++passed;
      } else {
         ++failed;
      }
      report.add((ok ? "  PASS " : "  FAIL ") + what + (ok || detail == null ? "" : "  -> " + detail));
   }

   private static void finish() {
      report.add(0, "Global Chat self-test: " + passed + " passed, " + failed + " failed");
      try {
         Files.write(mc.runDirectory.toPath().resolve("chattest-report.txt"), report);
      } catch (Exception e) {
         GlobalChatMod.LOGGER.error("[ChatTest] couldn't write the report", e);
      }
      mc.scheduleStop();
   }
}
