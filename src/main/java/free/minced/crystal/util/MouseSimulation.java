// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import free.minced.crystal.CrystalPvP;

public final class MouseSimulation {
   public static HashMap<Integer, Boolean> mouseButtons = new HashMap<>();
   public static ExecutorService clickExecutor = Executors.newFixedThreadPool(100);

   public static boolean isMouseButtonPressed(int keyCode) {
      Boolean key = mouseButtons.get(keyCode);
      return key != null ? key : false;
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
