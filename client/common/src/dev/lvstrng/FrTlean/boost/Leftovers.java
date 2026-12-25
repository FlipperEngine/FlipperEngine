package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_631;
import net.minecraft.class_638;

/**
 * After leaving a server the game's camera and Fabric still hold the last world with all its chunks and entities, until
 * another one is drawn. On a computer with little memory that is worth letting go.
 */
final class Leftovers {
   /** Menu ticks before the memory is handed back, so a change of dimension or server never waits for it. */
   private static final int PATIENCE = 60;
   /** Ticks before a world that was left is emptied, so that everyone who still had work with it is done. */
   private static final int REST = 50;
   private static WeakReference<class_638> current = new WeakReference<>(null);
   private static WeakReference<class_638> old = new WeakReference<>(null);
   private static int due;
   private static int played;
   private static int away;

   private Leftovers() {
   }

   static void tick(boolean playing, boolean wanted) {
      class_638 world = FrTlean.mc.field_1687;
      if (world != current.get()) {
         empty(old.get(), wanted);
         old = current;
         current = new WeakReference<>(world);
         due = REST;
      } else if (due > 0 && --due == 0) {
         empty(old.get(), wanted);
         old = new WeakReference<>(null);
      }

      if (playing) {
         played++;
         away = 0;
      } else if (played > 0 && wanted) {
         if (away++ == 0) {
            release();
         }

         if (away == PATIENCE) {
            // Nobody sees a short pause in the menu, and Java gives memory back to the computer only then.
            if (played > 600) {
               System.gc();
            }

            played = 0;
         }
      }
   }

   /** Other mods too forget to let go of a world they once saw. Without its chunks it weighs next to nothing. */
   private static void empty(class_638 world, boolean wanted) {
      if (world == null || !wanted || world == FrTlean.mc.field_1687) {
         return;
      }

      try {
         Field map = class_631.class.getDeclaredField("field_16246");
         map.setAccessible(true);
         Object chunks = map.get(world.method_2935());
         for (Field field : chunks.getClass().getDeclaredFields()) {
            if (field.getType() == AtomicReferenceArray.class) {
               field.setAccessible(true);
               AtomicReferenceArray<?> all = (AtomicReferenceArray<?>)field.get(chunks);
               for (int i = 0; i < all.length(); i++) {
                  all.set(i, null);
               }
            }
         }

         // Its lists of moving blocks, and those of other mods, lead to the chunks as well.
         for (Class<?> type = world.getClass(); type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
               if (Collection.class.isAssignableFrom(field.getType()) && (field.getModifiers() & Modifier.STATIC) == 0) {
                  field.setAccessible(true);
                  if (field.get(world) instanceof Collection<?> list) {
                     try {
                        list.clear();
                     } catch (UnsupportedOperationException fixed) {
                        // Nothing was ever added to it.
                     }
                  }
               }
            }
         }
      } catch (ReflectiveOperationException | RuntimeException error) {
         Boost.failed("memory", error);
      }
   }

   private static void release() {
      try {
         forget(FrTlean.mc.field_1773.method_19418());
         Object renderer = FrTlean.mc.field_1769;
         for (Field field : renderer.getClass().getDeclaredFields()) {
            if (field.getType().getName().startsWith("net.fabricmc.fabric.impl.client.rendering")) {
               field.setAccessible(true);
               forget(field.get(renderer));
            }
         }
      } catch (ReflectiveOperationException | RuntimeException error) {
         Boost.failed("memory", error);
      }
   }

   private static void forget(Object holder) throws ReflectiveOperationException {
      if (holder == null) {
         return;
      }

      for (Class<?> type = holder.getClass(); type != Object.class; type = type.getSuperclass()) {
         for (Field field : type.getDeclaredFields()) {
            if (field.getType().isPrimitive() || (field.getModifiers() & (Modifier.STATIC | Modifier.FINAL)) != 0) {
               continue;
            }

            field.setAccessible(true);
            Object value = field.get(holder);
            if (value instanceof class_1937 || value instanceof class_1297) {
               field.set(holder, null);
            }
         }
      }
   }
}
