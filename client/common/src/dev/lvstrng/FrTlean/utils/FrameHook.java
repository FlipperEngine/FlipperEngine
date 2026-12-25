package dev.lvstrng.FrTlean.utils;

import java.util.concurrent.CopyOnWriteArrayList;

public final class FrameHook {
   private static final CopyOnWriteArrayList<Runnable> TASKS = new CopyOnWriteArrayList<>();
   private static boolean warned;

   private FrameHook() {
   }

   public static void add(Runnable var0) {
      TASKS.addIfAbsent(var0);
   }

   public static void remove(Runnable var0) {
      TASKS.remove(var0);
   }

   public static void run() {
      for (Runnable var1 : TASKS) {
         try {
            var1.run();
         } catch (Throwable var3) {
            warned = true;
         }
      }
   }
}
