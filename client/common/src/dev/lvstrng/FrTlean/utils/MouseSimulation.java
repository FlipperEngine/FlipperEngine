package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

public final class MouseSimulation {
   public static HashMap<Integer, Boolean> mouseButtons = new HashMap<>();
   public static ExecutorService clickExecutor = newExecutor(4);
   private static int clickDelay = 35;
   private static boolean instant;
   private static boolean staleInputFix;

   private MouseSimulation() {
   }

   private static ExecutorService newExecutor(int var0) {
      return Executors.newFixedThreadPool(Math.max(1, var0), var0x -> {
         Thread var1 = new Thread(var0x, "FlipperEngineV2 click");
         var1.setDaemon(true);
         return var1;
      });
   }

   public static int getClickDelay() {
      return clickDelay;
   }

   public static void setClickDelay(int var0) {
      clickDelay = Math.max(0, var0);
   }

   public static boolean isInstant() {
      return instant;
   }

   public static void setInstant(boolean var0) {
      instant = var0;
   }

   public static boolean isStaleInputFix() {
      return staleInputFix;
   }

   public static void setStaleInputFix(boolean var0) {
      staleInputFix = var0;
   }

   public static int getThreadCount() {
      return clickExecutor instanceof ThreadPoolExecutor ? ((ThreadPoolExecutor)clickExecutor).getCorePoolSize() : -1;
   }

   public static void setThreadCount(int var0) {
      int var1 = Math.max(1, Math.min(100, var0));
      if (var1 != getThreadCount()) {
         ExecutorService var2 = clickExecutor;
         clickExecutor = newExecutor(var1);
         var2.shutdown();
      }
   }

   /** Ends the click threads once their last click is over. New ones only start with the next click. */
   public static ExecutorService rest() {
      ExecutorService old = clickExecutor;
      clickExecutor = newExecutor(getThreadCount());
      old.shutdown();
      return old;
   }

   public static void reset() {
      clickDelay = 35;
      instant = false;
      staleInputFix = false;
      setThreadCount(4);
   }

   public static boolean isMouseButtonPressed(int var0) {
      Boolean var1 = mouseButtons.get(var0);
      return var1 != null ? var1 : false;
   }

   public static void mousePress(int var0) {
      mouseButtons.put(var0, true);
      Press.mouse(var0, 1);
   }

   public static void mouseRelease(int var0) {
      if (staleInputFix) {
         mouseButtons.remove(var0);
      }

      FrTlean.mc.execute(() -> {
         if (!Press.mouseHeld(var0)) {
            Press.mouse(var0, 0);
         }
      });
   }

   /** Runs something once a key or button has been down as long as a click is. */
   public static void later(Runnable task) {
      if (instant || clickDelay <= 0) {
         task.run();
         return;
      }

      clickExecutor.submit(() -> {
         try {
            Thread.sleep(clickDelay);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
         }

         task.run();
      });
   }

   public static void mouseClickInstant(int var0) {
      mousePress(var0);
      mouseRelease(var0);
   }

   public static void mouseClick(int var0, int var1) {
      if (!instant && var1 > 0) {
         mousePress(var0);
         clickExecutor.submit(() -> {
            try {
               Thread.sleep(var1);
            } catch (InterruptedException var3) {
               Thread.currentThread().interrupt();
            }

            mouseRelease(var0);
         });
      } else {
         mouseClickInstant(var0);
      }
   }

   public static void mouseClick(int var0) {
      mouseClick(var0, clickDelay);
   }
}
