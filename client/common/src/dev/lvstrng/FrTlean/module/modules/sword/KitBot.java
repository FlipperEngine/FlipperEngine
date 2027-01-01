package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.Look;
import flipperv2.rt.Mc;
import java.util.function.Predicate;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1657;
import net.minecraft.class_1713;
import net.minecraft.class_1743;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1844;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_481;
import net.minecraft.class_490;
import net.minecraft.class_6880;
import net.minecraft.class_640;
import net.minecraft.class_746;

/**
 * The sword bot with the rest of the kit: healing and strength potions and their refill for NethPot; cobwebs, water, shield, pearls and apples for DiaSMP.
 * How it fights with the sword is the same in all of them.
 */
public final class KitBot extends SwordBot {
   private static final int OFF_HAND = 40;
   /** How many ticks behind the others are drawn. */
   private static final double LATE = 3.0;
   /** A splash potion straight down: a little before the feet, so it goes with the run. */
   private static final float DOWN = 86.0F;
   private final ModeSetting<Kit> kit = new ModeSetting<>(EncryptedString.of("Kit"), Kit.Auto, Kit.class)
      .setDescription(EncryptedString.of("Auto looks at what you carry: healing potions are NethPot; cobwebs, a shield or pearls are DiaSMP; anything else is Sword"));
   private final NumberSetting healAt = new NumberSetting(EncryptedString.of("Pot At Health"), 2.0, 19.0, 12.0, 1.0)
      .setDescription(EncryptedString.of("Throws healing potions under you at this health (2 = one heart), right after a hit of its own. Below half of it, at once"));
   private final BooleanSetting buffs = new BooleanSetting(EncryptedString.of("Keep Effects"), true)
      .setDescription(EncryptedString.of("Throws or drinks strength and speed again when they run out and there is room for it"));
   private final BooleanSetting refill = new BooleanSetting(EncryptedString.of("Refill"), true)
      .setDescription(EncryptedString.of("Opens the inventory and fills the empty hotbar slots: potions, apples, webs, and a totem for the other hand"));
   private final NumberSetting refillDelay = new NumberSetting(EncryptedString.of("Refill Delay"), 1.0, 10.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between two items while it refills. 20 = one second"));
   private final BooleanSetting webs = new BooleanSetting(EncryptedString.of("Webs"), true)
      .setDescription(EncryptedString.of("Puts a cobweb into the block they stand in, then crits them from outside their reach, or gets away to eat"));
   private final NumberSetting webDelay = new NumberSetting(EncryptedString.of("Web Delay"), 1.0, 20.0, 4.0, 0.5)
      .setDescription(EncryptedString.of("Seconds between two webs"));
   private final BooleanSetting leaveWebs = new BooleanSetting(EncryptedString.of("Leave Webs"), true)
      .setDescription(EncryptedString.of("Caught in a web, it washes it away with the water bucket and takes the water back"));
   private final BooleanSetting shield = new BooleanSetting(EncryptedString.of("Shield"), true)
      .setDescription(EncryptedString.of("Raises the shield while your sword loads and theirs is ready. Never against an axe"));
   private final BooleanSetting pearls = new BooleanSetting(EncryptedString.of("Pearl Chase"), true)
      .setDescription(EncryptedString.of("Throws a pearl after somebody who gets far away"));
   private Job job = Job.NONE;
   /** Ticks the job has run, and ticks until its next step. */
   private int age;
   private int clock;
   private int left;
   private Predicate<class_1799> wanted = stack -> false;
   private float[] aim;
   private long healNext;
   private long buffNext;
   private long webNext;
   private long waterNext;
   private long shieldNext;
   private long pearlNext;
   private long refillNext;
   private class_2338 water;
   private boolean blocking;
   private int blocked;

   public KitBot() {
      super("Kit Bot", "The Sword Bot for whole kits: NethPot, DiaSMP and Sword. It pots, refills, eats, webs, blocks and pearls on its own", 11.0);
      this.addSettings(
         new Setting[]{
            this.kit, this.healAt, this.buffs, this.refill, this.refillDelay, this.webs, this.webDelay, this.leaveWebs, this.shield, this.pearls
         }
      );
   }

   @Override
   public void onEnable() {
      this.job = Job.NONE;
      this.aim = null;
      this.water = null;
      this.blocking = false;
      this.healNext = this.buffNext = this.webNext = this.waterNext = this.shieldNext = this.pearlNext = this.refillNext = 0L;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.drop();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.drop();
      super.onHold();
   }

   private void drop() {
      this.lower();
      if (this.job == Job.DRINK) {
         this.release();
      }

      if (this.job == Job.REFILL && this.mc.field_1724 != null && this.mc.field_1755 instanceof class_490) {
         this.mc.field_1724.method_7346();
      }

      this.job = Job.NONE;
      this.aim = null;
   }

   // What is in the kit

   private Kit kit() {
      if (!this.kit.isMode(Kit.Auto)) {
         return this.kit.getMode();
      }

      if (Have.any(KitBot::heals)) {
         return Kit.NethPot;
      }

      return Have.any(stack -> stack.method_31574(class_1802.field_8786) || stack.method_31574(class_1802.field_8255) || stack.method_31574(class_1802.field_8634))
         ? Kit.DiaSMP
         : Kit.Sword;
   }

   private static boolean splash(class_1799 stack) {
      return stack.method_31574(class_1802.field_8436) || stack.method_31574(class_1802.field_8150);
   }

   private static class_1293 effect(class_1799 stack, class_6880<class_1291> kind) {
      class_1844 contents = splash(stack) || stack.method_31574(class_1802.field_8574) ? Mc.brew(stack) : null;
      if (contents != null) {
         for (class_1293 one : contents.method_57397()) {
            if (one.method_5579().equals(kind)) {
               return one;
            }
         }
      }

      return null;
   }

   /** Health one of these gives. */
   static int healing(class_1799 stack) {
      return 4 << Math.min(3, effect(stack, class_1294.field_5915).method_5578());
   }

   static boolean heals(class_1799 stack) {
      return splash(stack) && effect(stack, class_1294.field_5915) != null;
   }

   private boolean lacks(class_746 me, class_6880<class_1291> kind) {
      class_1293 now = me.method_6112(kind);
      return now == null || now.method_5584() >= 0 && now.method_5584() < 60;
   }

   private boolean strengthens(class_746 me, class_1799 stack) {
      return this.lacks(me, class_1294.field_5910) && effect(stack, class_1294.field_5910) != null
         || this.lacks(me, class_1294.field_5904) && effect(stack, class_1294.field_5904) != null;
   }

   private boolean webbed(class_1657 player) {
      class_238 box = player.method_5829().method_1011(0.01);

      for (class_2338 at : class_2338.method_10097(class_2338.method_49637(box.field_1323, box.field_1322, box.field_1321), class_2338.method_49637(box.field_1320, box.field_1325, box.field_1324))) {
         if (this.mc.field_1687.method_8320(at).method_27852(class_2246.field_10343)) {
            return true;
         }
      }

      return false;
   }

   // What the sword asks

   @Override
   protected boolean eats() {
      return this.kit() != Kit.NethPot;
   }

   @Override
   protected boolean eatsUnderFire(class_746 me) {
      // Every step back was followed. An apple gives more than two hits take.
      return healthOf(me) > 3.0F;
   }

   @Override
   protected boolean pinned() {
      return this.target() != null && this.kit() == Kit.DiaSMP && this.webbed(this.target());
   }

   @Override
   protected float[] looksAt(class_746 me, class_243 eyes, float tick) {
      return this.aim;
   }

   @Override
   protected boolean backsOff(class_746 me, double distance) {
      // Out of the splash: a potion heals everybody around it.
      // And not away from the water it wants back.
      return this.job == Job.THROW && distance < 2.6 || this.job == Job.DRINK || this.job == Job.WATER;
   }

   @Override
   protected String doing() {
      return this.job == Job.NONE ? null : this.job.words;
   }

   // What to do next

   @Override
   protected boolean support(class_746 me, double distance, long now) {
      if (this.job != Job.NONE) {
         return this.work(me, distance, now);
      }

      Kit kit = this.kit();
      if (kit == Kit.Sword) {
         return false;
      }

      float charge = me.method_7261(0.5F);
      if (kit == Kit.NethPot && this.needsPotion(me, charge, now)) {
         class_1799 potion = me.method_31548().method_5438(this.hotbar(me, KitBot::heals));
         float missing = me.method_6063() - me.method_6032();
         int each = healing(potion);
         return this.start(Job.THROW, KitBot::heals, missing > each * 1.35F ? 2 : 1) && this.work(me, distance, now);
      }

      if (kit == Kit.DiaSMP && this.support(me, distance, charge, now)) {
         return true;
      }

      if (this.buffs.getValue() && now >= this.buffNext && (distance > 6.0 || distance > 3.2 && charge < 0.35F && !this.losing(now))) {
         if (this.hotbar(me, stack -> splash(stack) && this.strengthens(me, stack)) >= 0) {
            this.buffNext = now + 1500L;
            return this.start(Job.THROW, stack -> splash(stack) && this.strengthens(me, stack), 2) && this.work(me, distance, now);
         }

         if (distance > 14.0 && this.drink(me)) {
            return true;
         }
      }

      if (this.wantsRefill(me, distance, now)) {
         this.open(me, now);
         return true;
      }

      return this.guard(me, distance, charge, now);
   }

   private boolean needsPotion(class_746 me, float charge, long now) {
      if (now < this.healNext || me.method_6032() > this.healAt.getValue() || this.hotbar(me, KitBot::heals) < 0) {
         return false;
      }

      // Another item in the hand empties the attack bar, so the best moment is the one after a hit.
      return me.method_6032() <= this.healAt.getValue() / 2.0 || charge < 0.4F;
   }

   private boolean support(class_746 me, double distance, float charge, long now) {
      if (this.leaveWebs.getValue() && now >= this.waterNext && this.webbed(me) && this.hotbar(me, stack -> stack.method_31574(class_1802.field_8705)) >= 0) {
         this.waterNext = now + 1500L;
         return this.start(Job.WATER, stack -> stack.method_31574(class_1802.field_8705), 1) && this.work(me, distance, now);
      }

      // Something came between the first try and the bucket: again while it is within reach.
      if (this.water != null && now >= this.waterNext && !this.webbed(me)) {
         if (!this.mc.field_1687.method_8316(this.water).method_15771() || this.hotbar(me, stack -> stack.method_31574(class_1802.field_8550)) < 0) {
            this.water = null;
         } else if (me.method_33571().method_1022(class_243.method_24953(this.water)) < 4.0) {
            this.waterNext = now + 1500L;
            return this.start(Job.SCOOP, stack -> stack.method_31574(class_1802.field_8550), 1) && this.work(me, distance, now);
         }
      }

      class_1657 them = this.target();
      boolean flee = this.hungry(me, now);
      if (this.webs.getValue() && (now >= this.webNext || flee && now >= this.webNext - 2500L) && distance > 1.5 && distance < 3.9 && (flee || charge < 0.8F && !this.losing(now))
         && this.settled(me, them, now)
         && Mc.pos(them).field_1351 - Mc.pos(me).field_1351 < 0.8 && !this.webbed(them) && !this.webbed(me)
         && this.hotbar(me, stack -> stack.method_31574(class_1802.field_8786)) >= 0) {
         return this.start(Job.WEB, stack -> stack.method_31574(class_1802.field_8786), 1) && this.work(me, distance, now);
      }

      if (this.pearls.getValue() && now >= this.pearlNext && distance > 13.0 && distance < 45.0 && me.method_6032() > 9.0F && awaySpeed(me, them) > -0.05 && !Mc.onCooldown(me, class_1802.field_8634)
         && this.hotbar(me, stack -> stack.method_31574(class_1802.field_8634)) >= 0) {
         this.pearlNext = now + 4000L;
         return this.start(Job.PEARL, stack -> stack.method_31574(class_1802.field_8634), 1) && this.work(me, distance, now);
      }

      return false;
   }

   /** Whether a web would still meet him: right after a hit he flies off, out of any block that was picked for him. */
   private boolean settled(class_746 me, class_1657 them, long now) {
      return now - this.lastHitAt() > 200L + this.ping(me) && awaySpeed(me, them) < 0.08;
   }

   private int ping(class_746 me) {
      class_640 entry = this.mc.method_1562() == null ? null : this.mc.method_1562().method_2871(me.method_5667());
      return entry == null ? 0 : entry.method_2959();
   }

   private boolean start(Job job, Predicate<class_1799> wanted, int left) {
      this.lower();
      this.job = job;
      this.wanted = wanted;
      this.left = left;
      this.age = 0;
      this.clock = 0;
      return true;
   }

   /** Back to the sword. */
   private boolean done(class_746 me) {
      this.job = Job.NONE;
      this.aim = null;
      this.release();
      InventoryUtils.selectSword();
      return false;
   }

   /** Has the item in the hand. False while there is none or it only came there in this tick. */
   private boolean holds(class_746 me) {
      if (this.wanted.test(me.method_6047())) {
         return true;
      }

      int slot = this.hotbar(me, this.wanted);
      if (slot >= 0) {
         InventoryUtils.setInvSlot(slot);
      }

      return false;
   }

   private boolean work(class_746 me, double distance, long now) {
      this.age++;
      if (this.clock > 0) {
         this.clock--;
      }

      boolean ready = this.holds(me);
      switch (this.job) {
         case THROW -> {
            this.aim = new float[]{me.method_36454(), DOWN};
            if (this.age > 16 || this.hotbar(me, this.wanted) < 0) {
               this.healNext = now + 350L;
               return this.done(me);
            }

            if (ready && this.clock == 0 && me.method_36455() > 70.0F) {
               Look.useItem();
               this.clock = 1;
               if (--this.left <= 0) {
                  // The health comes a moment after the potion breaks.
                  this.healNext = now + 350L;
                  return this.done(me);
               }
            }
         }
         case DRINK -> {
            if (this.age > 45 || !this.wanted.test(me.method_6047()) && this.age > 3 || distance < 6.0) {
               return this.done(me);
            }

            if (ready) {
               this.mc.field_1690.field_1904.method_23481(true);
            }
         }
         case WEB -> {
            class_1657 them = this.target();
            if (them == null || this.age > 9 || this.webbed(them) || distance > 4.6) {
               this.webNext = now + (them != null && this.webbed(them) ? (long)(this.webDelay.getValue() * 1000.0) : 700L);
               return this.done(me);
            }

            // He is seen a few ticks late, so the web goes to where he will be, into the middle of that block.
            double late = LATE + Math.min(4.0, this.ping(me) / 50.0);
            class_243 feet = Mc.pos(them).method_1019(motion(them).method_18805(late, 0.0, late));
            class_2338 cell = class_2338.method_49637(feet.field_1352, Math.floor(feet.field_1351 + 0.05), feet.field_1350);
            this.aim = rotationTo(me.method_33571(), class_243.method_24953(cell).method_1031(0.0, -0.35, 0.0));
            if (ready && this.clock == 0 && this.settled(me, them, now)) {
               class_3965 spot = WebAssist.click(me, cell, me.method_33571(), Look.end(me.method_55754()));
               if (spot != null) {
                  Look.useOn(spot);
                  this.clock = 3;
               }
            }
         }
         case WATER -> {
            this.aim = new float[]{me.method_36454(), 90.0F};
            if (this.age > 14) {
               return this.done(me);
            }

            if (ready && this.clock == 0 && me.method_36455() > 75.0F) {
               class_3965 hit = Look.block(class_3959.class_242.field_1348);
               if (hit != null) {
                  Look.useItem();
                  this.water = hit.method_17777().method_10093(hit.method_17780());
                  this.start(Job.SCOOP, stack -> stack.method_31574(class_1802.field_8550), 1);
                  this.clock = 6;
               }
            }
         }
         case SCOOP -> {
            // The fight goes on while the water runs, so by now it may stand beside it.
            boolean inside = me.method_5829().method_1014(0.1).method_1006(class_243.method_24953(this.water));
            this.aim = inside ? new float[]{me.method_36454(), 90.0F} : rotationTo(me.method_33571(), class_243.method_24953(this.water));
            if (this.age > 30 || this.age > 3 && this.mc.field_1687.method_8316(this.water).method_15769()) {
               return this.done(me);
            }

            if (ready && this.clock == 0) {
               class_3965 hit = Look.block(class_3959.class_242.field_1345);
               if (hit != null && hit.method_17777().equals(this.water)) {
                  Look.useItem();
                  return this.done(me);
               }
            }
         }
         case PEARL -> {
            class_1657 them = this.target();
            float[] line = them == null ? null : arc(me.method_33571(), Mc.pos(them).method_1019(motion(them).method_1021(distance * 0.8)));
            if (line == null || this.age > 14) {
               return this.done(me);
            }

            this.aim = line;
            if (ready && Math.abs(class_3532.method_15393(line[0] - me.method_36454())) < 2.0F && Math.abs(line[1] - me.method_36455()) < 1.5F) {
               Look.useItem();
               return this.done(me);
            }
         }
         default -> {
            return this.done(me);
         }
      }

      return true;
   }

   /** Yaw and pitch with which a pearl comes down there, or null if it is too far. */
   private static float[] arc(class_243 eyes, class_243 to) {
      float yaw = rotationTo(eyes, to)[0];
      double far = Math.hypot(to.field_1352 - eyes.field_1352, to.field_1350 - eyes.field_1350);
      double high = to.field_1351 - eyes.field_1351;

      for (float pitch = 20.0F; pitch >= -45.0F; pitch -= 0.5F) {
         double x = 0.0;
         double y = -0.1;
         double across = 1.5 * Math.cos(Math.toRadians(pitch));
         double up = -1.5 * Math.sin(Math.toRadians(pitch));

         for (int tick = 0; tick < 120 && (up > 0.0 || y > high); tick++) {
            x += across;
            y += up;
            across *= 0.99;
            up = up * 0.99 - 0.03;
         }

         if (x >= far) {
            return new float[]{yaw, pitch};
         }
      }

      return null;
   }

   // Shield

   private boolean guard(class_746 me, double distance, float charge, long now) {
      class_1657 them = this.target();
      boolean wants = this.shield.getValue()
         && this.kit() == Kit.DiaSMP
         && now >= this.shieldNext
         && me.method_6079().method_31574(class_1802.field_8255)
         && !Mc.onCooldown(me, class_1802.field_8255)
         && !(them.method_6047().method_7909() instanceof class_1743)
         && distance < 4.2
         && charge < 0.62F
         && this.theirSwordIn(now) < 9.0
         && !this.webbed(them);
      if (!wants || this.blocking && ++this.blocked > 14) {
         if (this.blocking) {
            this.lower();
            this.shieldNext = now + 400L;
         }

         return false;
      }

      if (!this.blocking) {
         this.blocking = true;
         this.blocked = 0;
      }

      this.mc.field_1690.field_1904.method_23481(true);
      return false;
   }

   private void lower() {
      if (this.blocking) {
         this.blocking = false;
         this.release();
      }
   }

   private void release() {
      this.mc.field_1690.field_1904.method_23481(this.physical(this.mc.field_1690.field_1904));
   }

   // Between fights

   @Override
   protected void quiet(class_746 me, long now) {
      this.lower();
      if (this.job == Job.DRINK) {
         this.work(me, 100.0, now);
      } else if (this.job != Job.NONE) {
         this.done(me);
      } else if (this.kit() != Kit.Sword) {
         if (this.wantsRefill(me, 100.0, now)) {
            this.open(me, now);
         } else if (this.buffs.getValue() && now >= this.buffNext) {
            this.drink(me);
         }
      }
   }

   private boolean drink(class_746 me) {
      Predicate<class_1799> bottle = stack -> !splash(stack) && this.strengthens(me, stack);
      if (this.hotbar(me, bottle) < 0) {
         return false;
      }

      this.start(Job.DRINK, bottle, 1);
      this.holds(me);
      return true;
   }

   // The inventory

   private int count(class_746 me, int from, int to, Predicate<class_1799> wanted) {
      int count = 0;

      for (int i = from; i < to; i++) {
         count += wanted.test(me.method_31548().method_5438(i)) ? 1 : 0;
      }

      return count;
   }

   private boolean wantsRefill(class_746 me, double distance, long now) {
      if (!this.refill.getValue() || me.method_31549().field_7477 || now < this.refillNext || this.move(me) == null) {
         return false;
      }

      if (distance > 9.0) {
         return true;
      }

      // In a fight only for what it cannot live without: the last potion is gone, or they have been thrown away.
      int ready = this.count(me, 0, 9, KitBot::heals);
      return this.kit() == Kit.NethPot && this.count(me, 9, 36, KitBot::heals) > 0 && (ready == 0 || ready <= 2 && distance > 4.5 && !this.losing(now));
   }

   private void open(class_746 me, long now) {
      this.start(Job.REFILL, stack -> false, 1);
      this.clock = this.refillDelay.getValueInt() + 1;
      this.mc.method_1507(new class_490(me));
   }

   /** The next item to move: the slot it lies in and where it goes. */
   private int[] move(class_746 me) {
      if (me.method_6079().method_7960()) {
         int totem = this.find(me, stack -> stack.method_31574(class_1802.field_8288));
         if (totem >= 0) {
            return new int[]{totem, OFF_HAND};
         }
      }

      int empty = this.hotbar(me, class_1799::method_7960);
      if (empty < 0) {
         return null;
      }

      if (this.count(me, 0, 9, stack -> Mc.isSword(stack.method_7909())) == 0) {
         int sword = this.find(me, stack -> Mc.isSword(stack.method_7909()));
         if (sword >= 0) {
            return new int[]{sword, empty};
         }
      }

      for (Predicate<class_1799> one : new Predicate[]{
         (Predicate<class_1799>)SwordBot::apple,
         (Predicate<class_1799>)(stack -> stack.method_31574(class_1802.field_8786)),
         (Predicate<class_1799>)(stack -> stack.method_31574(class_1802.field_8634)),
         (Predicate<class_1799>)(stack -> this.strengthens(me, stack))
      }) {
         if (this.hotbar(me, one) < 0) {
            int from = this.find(me, one);
            if (from >= 0) {
               return new int[]{from, empty};
            }
         }
      }

      int potion = this.find(me, KitBot::heals);
      return potion >= 0 ? new int[]{potion, empty} : null;
   }

   private int find(class_746 me, Predicate<class_1799> wanted) {
      for (int i = 9; i < 36; i++) {
         if (wanted.test(me.method_31548().method_5438(i))) {
            return i;
         }
      }

      return -1;
   }

   @Override
   protected boolean inScreen(class_746 me) {
      if (this.job != Job.REFILL || !(this.mc.field_1755 instanceof class_490)) {
         if (this.job == Job.REFILL && this.mc.field_1755 instanceof class_481) {
            // The server changed the game mode meanwhile, and the game put the creative screen in the place of ours.
            me.method_7346();
         }

         this.lower();
         this.job = Job.NONE;
         this.aim = null;
         return false;
      }

      if (--this.clock > 0) {
         return true;
      }

      int[] move = this.move(me);
      class_1657 them = this.target();
      boolean pressed = them != null && them.method_5805() && me.method_5739(them) < 3.5 && (this.count(me, 0, 9, KitBot::heals) >= 2 || this.kit() != Kit.NethPot);
      if (move == null || pressed || ++this.age > 40) {
         me.method_7346();
         this.job = Job.NONE;
         this.refillNext = System.currentTimeMillis() + 1000L;
         return true;
      }

      this.mc.field_1761.method_2906(me.field_7498.field_7763, move[0], move[1], class_1713.field_7791, me);
      this.clock = this.refillDelay.getValueInt();
      return true;
   }

   public enum Kit {
      Auto,
      Sword,
      NethPot,
      DiaSMP;
   }

   private enum Job {
      NONE(""),
      THROW("Potting"),
      DRINK("Drinking"),
      WEB("Webbing them"),
      WATER("Washes the web away"),
      SCOOP("Takes the water back"),
      PEARL("Pearls after them"),
      REFILL("Refilling");

      private final String words;

      Job(String words) {
         this.words = words;
      }
   }
}
