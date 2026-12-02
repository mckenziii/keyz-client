// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Simulated mouse clicks ("Click Simulation"): a button counts as held for a moment; the next matching click the
 * game would handle meanwhile is consumed (free.minced.mixin.crystal.CrystalMinecraftClientMixin).
 */
public final class MouseSimulation {
   /** Written by the click threads, read on the game thread. */
   public static final Map<Integer, Boolean> mouseButtons = new ConcurrentHashMap<>();
   public static ExecutorService clickExecutor = Executors.newFixedThreadPool(100, runnable -> {
      Thread thread = new Thread(runnable, "KeYZ crystal click simulation");
      thread.setDaemon(true);
      return thread;
   });

   public static boolean isMouseButtonPressed(int keyCode) {
      Boolean key = mouseButtons.get(keyCode);
      return key != null ? key : false;
   }

   /** If the button is held by a simulated click, releases it and returns true (the real click is then skipped). */
   public static boolean consume(int keyCode) {
      if (!isMouseButtonPressed(keyCode)) {
         return false;
      }

      mouseButtons.put(keyCode, false);
      return true;
   }

   public static void mousePress(int keyCode) {
      mouseButtons.put(keyCode, true);
   }

   public static void mouseRelease(int keyCode) {
      mouseButtons.put(keyCode, false);
   }

   public static void mouseClick(int keyCode, int millis) {
      clickExecutor.submit(() -> {
         try {
            mousePress(keyCode);
            Thread.sleep(millis);
            mouseRelease(keyCode);
         } catch (InterruptedException var3) {
         }
      });
   }

   public static void mouseClick(int keyCode) {
      mouseClick(keyCode, 35);
   }
}
