package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import flipperv2.rt.Mc;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_746;

/**
 * Looking at the block a player stands in puts a cobweb into exactly that block, as a click of your own would.
 *
 * <p>The look decides everything: the crosshair has to rest on that block for a moment. The head is never turned, no other block is taken, and nothing is
 * guessed about where he will go.
 */
public final class WebAssist extends Module implements TickListener {
   /** How much of a block he has to fill to stand in it. */
   private static final double INSIDE = 0.04;
   private static final class_2350[] FACES = {class_2350.field_11033, class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034};
   private final NumberSetting look = new NumberSetting(EncryptedString.of("Look Time"), 1.0, 20.0, 3.0, 1.0)
      .setDescription(EncryptedString.of("Ticks your crosshair has to stay on his block first, so nothing happens when you only look past him. 20 = one second"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 1.0, 40.0, 12.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between two webs. 20 = one second"));
   private final BooleanSetting itself = new BooleanSetting(EncryptedString.of("Take Web Itself"), true)
      .setDescription(EncryptedString.of("Takes the web from your hotbar when you look at the block and goes back to your slot. Off: only with a web in your hand"));
   /** Ticks a slot trip waits before it goes home. */
   private static final int LINGER = 2;
   private final SlotTrip trip = new SlotTrip();
   private int idle;
   private int clock;
   /** Whose block the crosshair rests on, and for how many ticks. */
   private int watched = -1;
   private int seen;

   public WebAssist() {
      super(
         EncryptedString.of("Web Assist"),
         EncryptedString.of("Look at the block a player stands in: it puts a cobweb into that block and nowhere else"),
         -1,
         Category.SWORD
      );
      this.addSettings(new Setting[]{this.look, this.delay, this.itself});
   }

   @Override
   public void onEnable() {
      this.forget();
      this.clock = 0;
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      if (this.mc.field_1724 != null) {
         this.trip.back();
      }

      super.onDisable();
   }

   @Override
   public void onHold() {
      this.trip.back();
      this.forget();
   }

   private void forget() {
      this.watched = -1;
      this.seen = 0;
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1687 == null) {
         this.forget();
         return;
      }

      if (this.clock > 0) {
         this.clock--;
      }

      if (this.trip.interrupted()) {
         this.trip.back();
      }

      if (this.idle > 0 && --this.idle == 0) {
         this.trip.back();
      }

      boolean held = me.method_6047().method_31574(class_1802.field_8786);
      int slot = held ? -1 : this.itself.getValue() ? SlotTrip.find(stack -> stack.method_31574(class_1802.field_8786)) : -1;
      if (this.mc.field_1755 != null || me.method_6115() || !held && (slot < 0 || this.trip.blocked())) {
         this.forget();
         return;
      }

      class_243 eyes = me.method_33571();
      class_243 end = Look.end(me.method_55754());
      class_1657 target = null;
      class_3965 spot = null;
      double nearest = Double.MAX_VALUE;

      for (class_1657 player : this.mc.field_1687.method_18456()) {
         double distance = player.method_5858(me);
         if (distance < nearest && distance < 64.0 && this.fair(me, player)) {
            class_3965 click = spot(me, player, eyes, end);
            if (click != null) {
               nearest = distance;
               target = player;
               spot = click;
            }
         }
      }

      if (target == null) {
         this.forget();
         return;
      }

      this.seen = target.method_5628() == this.watched ? this.seen + 1 : 1;
      this.watched = target.method_5628();
      if (this.clock > 0 || this.seen < this.look.getValueInt()) {
         return;
      }

      if (!held) {
         this.trip.to(slot);
      }

      Look.useOn(spot);
      this.clock = this.delay.getValueInt();
      this.idle = LINGER;
   }

   private boolean fair(class_746 me, class_1657 player) {
      return player != me && player.method_5805() && !player.method_7325() && !FrTlean.INSTANCE.getFriendManager().isFriend(player);
   }

   /** The block his feet are in, if the crosshair is on it. Between two blocks it is the one he fills more of. */
   static class_3965 spot(class_746 me, class_1657 player, class_243 eyes, class_243 end) {
      class_238 box = player.method_5829();
      int y = (int)Math.floor(box.field_1322 + 0.05);
      class_3965 best = null;
      double most = INSIDE;

      for (int x = (int)Math.floor(box.field_1323); x <= (int)Math.floor(box.field_1320 - 1.0E-6); x++) {
         for (int z = (int)Math.floor(box.field_1321); z <= (int)Math.floor(box.field_1324 - 1.0E-6); z++) {
            class_2338 at = new class_2338(x, y, z);
            if (FrTlean.mc.field_1687.method_8320(at).method_27852(class_2246.field_10343)) {
               // He is caught already.
               return null;
            }

            double wide = Math.min(box.field_1320, x + 1.0) - Math.max(box.field_1323, x);
            double deep = Math.min(box.field_1324, z + 1.0) - Math.max(box.field_1321, z);
            if (wide * deep > most) {
               class_3965 click = click(me, at, eyes, end);
               if (click != null) {
                  most = wide * deep;
                  best = click;
               }
            }
         }
      }

      return best;
   }

   /** The click that puts a web into this block, or null if there is none in reach of the hand and of the look. */
   static class_3965 click(class_746 me, class_2338 at, class_243 eyes, class_243 end) {
      class_2680 state = FrTlean.mc.field_1687.method_8320(at);
      class_238 cell = new class_238(at);
      if (!state.method_45474() || !state.method_26227().method_15769() || cell.method_994(me.method_5829())) {
         return null;
      }

      // The crosshair itself goes through the block, and no wall comes before it.
      class_243 entry = cell.method_1006(eyes) ? eyes : cell.method_992(eyes, end).orElse(null);
      if (entry == null) {
         return null;
      }

      class_3965 wall = Look.between(eyes, end, class_3959.class_242.field_1348);
      if (wall.method_17783() == class_239.class_240.field_1332 && wall.method_17784().method_1025(eyes) < entry.method_1025(eyes) - 1.0E-3) {
         return null;
      }

      for (class_2350 side : FACES) {
         class_2338 support = at.method_10093(side);
         class_2350 face = side.method_10153();
         if (!holds(support, face) || Look.squaredTo(eyes, support) > me.method_55754() * me.method_55754()) {
            continue;
         }

         class_243 point = class_243.method_24953(support).method_1019(class_243.method_24954(Mc.normal(face)).method_1021(0.5));
         // The face has to be turned to him, with nothing in front of it.
         if (eyes.method_1020(point).method_1026(class_243.method_24954(Mc.normal(face))) <= 0.0) {
            continue;
         }

         class_3965 seen = Look.between(eyes, point.method_1019(point.method_1020(eyes).method_1029().method_1021(0.05)), class_3959.class_242.field_1348);
         if (seen.method_17783() == class_239.class_240.field_1332 && seen.method_17777().equals(support)) {
            return new class_3965(point, face, support, false);
         }
      }

      return null;
   }

   /** A full face, on a block that does nothing of its own when it is clicked. */
   private static boolean holds(class_2338 support, class_2350 face) {
      class_2680 state = FrTlean.mc.field_1687.method_8320(support);
      if (state.method_27852(class_2246.field_10343)) {
         return true;
      }

      return state.method_26206(FrTlean.mc.field_1687, support, face)
         && state.method_26196(FrTlean.mc.field_1687, support) == null
         && !state.method_27852(class_2246.field_23152);
   }
}
