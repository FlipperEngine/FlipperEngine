package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Mc;
import net.minecraft.class_304;

/** Tells the player's own hotbar changes from the client's, so a module never pulls him back to a slot he just left. */
public final class SlotGuard {
   private static int expected = -1;
   private static int pressed = -1;
   private static int changes;
   private static int picks;
   private static boolean rightDown;
   private static boolean yielding;
   private static boolean clicked;
   private static int clicks;
   private static boolean moving;

   private SlotGuard() {
   }

   /** The client selected this slot. */
   public static void sent(int slot) {
      expected = slot;
   }

   /** A key or mouse button the player really pressed. */
   public static void onPress(int button) {
      // Counted here, since a quick click is over before the next tick looks.
      if (button == 1) {
         clicked = true;
         clicks++;
      }

      if (FrTlean.mc.field_1690 != null && FrTlean.mc.field_1755 == null && FrTlean.mc.field_1724 != null) {
         class_304[] keys = FrTlean.mc.field_1690.field_1852;

         for (int slot = 0; slot < keys.length; slot++) {
            if (Press.keyCode(keys[slot]) == button) {
               pressed = slot;
            }
         }
      }
   }

   /** Once per game tick, before any module and before the game handles its keys. */
   public static void tick() {
      if (FrTlean.mc == null || FrTlean.mc.field_1724 == null) {
         expected = -1;
         pressed = -1;
         yielding = false;
         moving = false;
         return;
      }

      int slot = Mc.slot(FrTlean.mc.field_1724.method_31548());
      boolean changed = expected >= 0 && slot != expected;
      moving = pressed >= 0 && pressed != slot;
      expected = slot;
      if (changed || pressed >= 0) {
         picks++;
      }

      if (pressed >= 0) {
         // The game selects it later in this tick.
         changed |= pressed != slot;
         expected = pressed;
         pressed = -1;
      }

      boolean down = Press.mouseHeld(1);
      yielding &= !clicked;
      clicked = false;
      if (changed) {
         changes++;
         yielding |= down && rightDown;
      }

      rightDown = down;
   }

   /** He pressed the key of another slot, and the game only gets there later in this tick: what is in his hand now is on its way out. */
   public static boolean moving() {
      return moving;
   }

   /** Goes up each time the player really presses right click. */
   public static int clicks() {
      return clicks;
   }

   /** Goes up each time the player changes his slot himself. */
   public static int changes() {
      return changes;
   }

   /** Like {@link #changes}, and also when he presses the key of the slot he is on already. */
   public static int picks() {
      return picks;
   }

   /** The player changed his slot while holding right click: he keeps it until his next right click. */
   public static boolean yields() {
      return yielding;
   }
}
