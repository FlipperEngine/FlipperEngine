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
import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.class_640;
import net.minecraft.class_746;

/**
 * Looking at the feet of a player, or at the block he stands on or walks to, puts a cobweb into the block he is about to stand in.
 *
 * <p>The look decides everything: without the crosshair there nothing happens, and the block has to lie on the look or right beside it. The head is
 * never turned. Only which of those blocks it is comes from where he will be once the web reaches the server.
 */
public final class WebAssist extends Module implements TickListener {
   /** The server sends a step every second tick, so ways are measured over pairs of ticks. */
   private static final int MEMORY = 5;
   /** Ticks of his way after the web lands that it should lie on. */
   private static final int ONWARD = 3;
   /** Blocks around the feet that still count as looking at them. */
   private static final double AROUND = 0.35;
   /** How far from the block that is looked at a player may stand. */
   private static final double NEAR = 2.5;
   private static final class_2350[] SIDES = {class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034};
   private static final class_2350[] FACES = {class_2350.field_11033, class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034};
   private final NumberSetting prediction = new NumberSetting(EncryptedString.of("Prediction"), 0.0, 200.0, 100.0, 5.0)
      .setDescription(EncryptedString.of("How far ahead it thinks. 100 = exactly your ping, 0 = the block the server last saw him in"));
   private final NumberSetting beside = new NumberSetting(EncryptedString.of("Side Blocks"), 0.0, 1.5, 0.75, 0.05)
      .setDescription(EncryptedString.of("How far beside your crosshair the web may go. 0 = only a block you look straight through"));
   private final NumberSetting feet = new NumberSetting(EncryptedString.of("Feet Height"), 10.0, 100.0, 45.0, 5.0)
      .setDescription(EncryptedString.of("How much of him counts as feet, from the ground up in percent"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 1.0, 40.0, 6.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between two webs. 20 = one second"));
   private final NumberSetting webs = new NumberSetting(EncryptedString.of("Webs"), 1.0, 5.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("How many webs one player gets. The first catches him, the others go around it and over it while you keep looking"));
   private final BooleanSetting itself = new BooleanSetting(EncryptedString.of("Take Web Itself"), true)
      .setDescription(EncryptedString.of("Takes the web from your hotbar when you look at the block and goes back to your slot. Off: only with a web in your hand"));
   /** Ticks a slot trip waits for the next web before it goes home. */
   private static final int LINGER = 2;
   private final SlotTrip trip = new SlotTrip();
   private int idle;
   private final Map<Integer, class_243[]> trails = new HashMap<>();
   private int clock;

   public WebAssist() {
      super(
         EncryptedString.of("Web Assist"),
         EncryptedString.of("Look at a player's feet or at the block he walks to: it puts a cobweb there by itself"),
         -1,
         Category.SWORD
      );
      this.addSettings(new Setting[]{this.prediction, this.beside, this.feet, this.delay, this.webs, this.itself});
   }

   @Override
   public void onEnable() {
      this.trails.clear();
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
      this.trails.clear();
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1687 == null) {
         this.trails.clear();
         return;
      }

      this.follow(me);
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
      if (this.clock > 0 || this.mc.field_1755 != null || me.method_6115() || !held && (slot < 0 || this.trip.blocked())) {
         return;
      }

      class_243 eyes = me.method_33571();
      class_243 end = Look.end(me.method_55754());
      class_1657 target = this.lookedAt(me, eyes, end);
      class_3965 spot = target != null ? this.spot(me, target, eyes, end) : this.floor(me, eyes, end);
      if (spot != null) {
         if (!held) {
            this.trip.to(slot);
         }

         Look.useOn(spot);
         this.clock = this.delay.getValueInt();
         // The next web may follow right away, so he does not jump between the slots for each one.
         this.idle = LINGER;
      }
   }

   /** He looks at a block and not at a player: whoever stands on it or walks to it. */
   private class_3965 floor(class_746 me, class_243 eyes, class_243 end) {
      class_3965 ground = Look.between(eyes, end, class_3959.class_242.field_1348);
      if (ground.method_17783() != class_239.class_240.field_1332) {
         return null;
      }

      class_1657 best = null;
      double nearest = NEAR * NEAR;

      for (class_1657 player : this.mc.field_1687.method_18456()) {
         if (this.fair(me, player)) {
            double distance = Mc.pos(player).method_1025(ground.method_17784());
            if (distance < nearest) {
               nearest = distance;
               best = player;
            }
         }
      }

      return best == null ? null : this.spot(me, best, eyes, end);
   }

   private boolean fair(class_746 me, class_1657 player) {
      return player != me && player.method_5805() && !player.method_7325() && !FrTlean.INSTANCE.getFriendManager().isFriend(player);
   }

   /** Where the server said everybody near is in the last ticks, newest first. What is drawn runs some ticks behind that. */
   private void follow(class_746 me) {
      Map<Integer, class_243[]> before = new HashMap<>(this.trails);
      this.trails.clear();

      for (class_1657 player : this.mc.field_1687.method_18456()) {
         if (player != me && player.method_5858(me) < 144.0) {
            class_243[] old = before.get(player.method_5628());
            class_243[] trail = new class_243[MEMORY];
            trail[0] = player.method_43390();
            // Further than any run in one tick: he was teleported, and the way before that says nothing.
            if (old != null && old[0].method_1025(trail[0]) < 9.0) {
               System.arraycopy(old, 0, trail, 1, MEMORY - 1);
            }

            this.trails.put(player.method_5628(), trail);
         }
      }
   }

   /** His way in one tick: the newest pair counts double, so a turn is seen at once. */
   private class_243 stride(class_1657 player) {
      class_243[] trail = this.trails.get(player.method_5628());
      if (trail == null || trail[2] == null) {
         return class_243.field_1353;
      }

      class_243 now = trail[0].method_1020(trail[2]).method_1021(0.5);
      return trail[4] == null ? now : now.method_1021(2.0).method_1019(trail[2].method_1020(trail[4]).method_1021(0.5)).method_1021(1.0 / 3.0);
   }

   private class_1657 lookedAt(class_746 me, class_243 eyes, class_243 end) {
      class_3965 wall = Look.between(eyes, end, class_3959.class_242.field_1348);
      double free = wall.method_17783() == class_239.class_240.field_1333 ? Double.MAX_VALUE : wall.method_17784().method_1022(eyes) + 0.6;
      class_1657 best = null;
      double nearest = Double.MAX_VALUE;

      for (class_1657 player : this.mc.field_1687.method_18456()) {
         if (!this.fair(me, player)) {
            continue;
         }

         class_238 body = player.method_5829();
         double height = (body.field_1325 - body.field_1322) * this.feet.getValue() / 100.0;
         class_238 low = new class_238(
            body.field_1323 - AROUND, body.field_1322 - 0.2, body.field_1321 - AROUND, body.field_1320 + AROUND, body.field_1322 + height, body.field_1324 + AROUND
         );
         class_243 entry = low.method_1006(eyes) ? eyes : low.method_992(eyes, end).orElse(null);
         if (entry != null) {
            double distance = entry.method_1022(eyes);
            if (distance < nearest && distance < free) {
               nearest = distance;
               best = player;
            }
         }
      }

      return best;
   }

   /** What is seen of him is already old, and the web needs its way to the server as well: together one ping, and the tick between two news of him. */
   private int ahead(class_746 me) {
      class_640 entry = this.mc.method_1562() == null ? null : this.mc.method_1562().method_2871(me.method_5667());
      double ping = entry == null ? 0.0 : Math.min(500, Math.max(0, entry.method_2959()));
      return (int)Math.round((ping / 50.0 + 1.0) * this.prediction.getValue() / 100.0);
   }

   /** Walks him on through the world, step by step, with walls and falling. @return where he is after each tick, the first is now */
   private class_238[] walk(class_1657 player, int ticks) {
      class_238[] way = new class_238[ticks + 1];
      class_238 box = player.method_5829().method_997(player.method_43390().method_1020(Mc.pos(player)));
      way[0] = box;
      class_243 stride = this.stride(player);
      double x = stride.field_1352;
      double y = stride.field_1351;
      double z = stride.field_1350;
      boolean ground = player.method_24828();

      for (int i = 0; i < ticks; i++) {
         if (!player.method_6128()) {
            y = ground ? -0.08 : (y - 0.08) * 0.98;
         }

         class_238 next = box.method_989(0.0, y, 0.0);
         if (this.free(player, next)) {
            box = next;
            ground = false;
         } else {
            if (y < 0.0) {
               ground = true;
               box = this.settle(player, box, y);
            }

            y = 0.0;
         }

         next = box.method_989(x, 0.0, 0.0);
         if (this.free(player, next)) {
            box = next;
         } else {
            x = 0.0;
         }

         next = box.method_989(0.0, 0.0, z);
         if (this.free(player, next)) {
            box = next;
         } else {
            z = 0.0;
         }

         way[i + 1] = box;
      }

      return way;
   }

   private class_238 settle(class_1657 player, class_238 box, double y) {
      for (int i = 0; i < 6; i++) {
         y /= 2.0;
         class_238 next = box.method_989(0.0, y, 0.0);
         if (this.free(player, next)) {
            box = next;
         }
      }

      return box;
   }

   private boolean free(class_1657 player, class_238 box) {
      return this.mc.field_1687.method_8587(player, box);
   }

   /** The block his way crosses the most from the moment the web lands. */
   private class_3965 spot(class_746 me, class_1657 target, class_243 eyes, class_243 end) {
      if (this.around(target) >= this.webs.getValueInt()) {
         return null;
      }

      int first = this.ahead(me);
      class_238[] way = this.walk(target, first + (int)Math.round(ONWARD * Math.min(1.0, this.prediction.getValue() / 100.0)));
      Map<class_2338, Double> blocks = new HashMap<>();

      for (int i = first; i < way.length; i++) {
         class_238 box = way[i];
         int y = (int)Math.floor(box.field_1322 + 0.05);
         for (int x = (int)Math.floor(box.field_1323); x <= (int)Math.floor(box.field_1320 - 1.0E-6); x++) {
            for (int z = (int)Math.floor(box.field_1321); z <= (int)Math.floor(box.field_1324 - 1.0E-6); z++) {
               double wide = Math.min(box.field_1320, x + 1.0) - Math.max(box.field_1323, x);
               double deep = Math.min(box.field_1324, z + 1.0) - Math.max(box.field_1321, z);
               blocks.merge(new class_2338(x, y, z), wide * deep, Double::sum);
               // Under him only when nothing at his height works.
               blocks.merge(new class_2338(x, y - 1, z), wide * deep * 0.01, Double::sum);
               if (this.webs.getValueInt() > 1) {
                  // He is caught already when these come up: over his feet first, then around them.
                  blocks.merge(new class_2338(x, y + 1, z), wide * deep * 0.1, Double::sum);

                  for (class_2350 side : SIDES) {
                     blocks.merge(new class_2338(x, y, z).method_10093(side), wide * deep * 0.005, Double::sum);
                  }
               }
            }
         }
      }

      class_3965 best = null;
      double most = 0.0;
      for (Map.Entry<class_2338, Double> block : blocks.entrySet()) {
         if (block.getValue() > most) {
            class_3965 click = this.click(me, block.getKey(), eyes, end);
            if (click != null) {
               most = block.getValue();
               best = click;
            }
         }
      }

      return best;
   }

   /** The webs that wait for him already, right where he is. */
   private int around(class_1657 target) {
      class_2338 at = target.method_24515();
      int count = 0;

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = -1; y <= 2; y++) {
               if (this.mc.field_1687.method_8320(at.method_10069(x, y, z)).method_27852(class_2246.field_10343)) {
                  count++;
               }
            }
         }
      }

      return count;
   }

   /** The click that puts a web into this block, or null if there is none in reach of the hand and of the look. */
   private class_3965 click(class_746 me, class_2338 at, class_243 eyes, class_243 end) {
      class_2680 state = this.mc.field_1687.method_8320(at);
      class_238 cell = new class_238(at);
      if (!state.method_45474() || !state.method_26227().method_15769() || cell.method_994(me.method_5829())) {
         return null;
      }

      class_238 wide = cell.method_1014(this.beside.getValue() + 1.0E-3);
      if (!wide.method_1006(eyes) && wide.method_992(eyes, end).isEmpty()) {
         return null;
      }

      for (class_2350 side : FACES) {
         class_2338 support = at.method_10093(side);
         class_2350 face = side.method_10153();
         if (!this.holds(support, face) || Look.squaredTo(eyes, support) > me.method_55754() * me.method_55754()) {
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
   private boolean holds(class_2338 support, class_2350 face) {
      class_2680 state = this.mc.field_1687.method_8320(support);
      if (state.method_27852(class_2246.field_10343)) {
         return true;
      }

      return state.method_26206(this.mc.field_1687, support, face)
         && state.method_26196(this.mc.field_1687, support) == null
         && !state.method_27852(class_2246.field_23152);
   }
}
