package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.Press;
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
import net.minecraft.class_239;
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
 * Fights with a sword and everything that comes with it: healing and strength potions and their refill for NethPot; cobwebs, water, shield, pearls, totems and
 * apples for DiaSMP. The sword itself is in {@link SwordBot}; here is what to do when, and with which item.
 */
public final class CombatsBot extends SwordBot {
   private static final int OFF_HAND = 40;
   /** How many ticks behind the others are drawn. */
   private static final double LATE = 3.0;
   /** A splash potion straight down: a little before the feet, so it goes with the run. */
   private static final float DOWN = 86.0F;
   private final ModeSetting<Kit> kit = new ModeSetting<>(EncryptedString.of("Kit"), Kit.Auto, Kit.class)
      .setDescription(EncryptedString.of("Auto looks at what you carry: healing potions are NethPot; cobwebs, a shield or pearls are DiaSMP; anything else is Sword"));
   private final NumberSetting healAt = new NumberSetting(EncryptedString.of("Pot At Health"), 2.0, 19.0, 13.0, 1.0)
      .setDescription(EncryptedString.of("At this health (2 = one heart) it steps away from them, throws healing potions at the ground and comes back. Below half of it, at once. Not when a hit or two more would end it"));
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
   private final BooleanSetting pearls = new BooleanSetting(EncryptedString.of("Pearls"), true)
      .setDescription(EncryptedString.of("Goes after somebody who is far away or heals, gets away when low, and breaks a combo with a pearl under itself"));
   private final BooleanSetting totems = new BooleanSetting(EncryptedString.of("Totems"), true)
      .setDescription(EncryptedString.of("Keeps a totem ready in the hotbar and puts it into the other hand when one popped or the next hits could kill. In NethPot it then heals at once: two potions if there are any, and a golden apple. Until then that hand holds golden apples to eat"));
   private final BooleanSetting getAway = new BooleanSetting(EncryptedString.of("Get Away"), true)
      .setDescription(EncryptedString.of("Turns and runs to heal or refill, but only with a head start: a pearl, a web, or right after a hit that threw them back"));
   private final MinMaxSetting response = new MinMaxSetting(EncryptedString.of("NethPot Cooldown"), 92.0, 100.0, 1.0, 95.0, 100.0)
      .setDescription(EncryptedString.of("Only for NethPot: how full the attack bar is when it hits, in percent. Another value for every hit, now the low one, now the high one. Sword and DiaSMP go by Hit Charge"));
   private final NumberSetting before = new NumberSetting(EncryptedString.of("Apples Before Fight"), 0.0, 3.0, 3.0, 1.0)
      .setDescription(EncryptedString.of("Eats golden apples while they are still on the way: two, and a third if that did not fill the food bar. 0 = none"));
   /** Health at which it goes to eat, and the least with which it lands from a pearl: that fall takes up to five. */
   private static final float LEAVES = 8.0F;
   private static final float FALL = 6.0F;
   private Job job = Job.NONE;
   /** Ticks the job has run, and ticks until its next step. */
   private int age;
   private int clock;
   private long startedAt;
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
   private long awaySince;
   private long awayUntil;
   private long awayNext;
   private float awayYaw;
   private long totemNext;
   private boolean potted;
   /** Nearly dead: first the totem, then potions and an apple, and only then the fight goes on. */
   private boolean recovering;
   private long recoverUntil;
   /** A splash potion heals everybody within four blocks, and breaks a little ahead of where he looks. */
   private static final double CLEAR = 3.3;
   private boolean runs;
   private long runUntil;
   private long turnsUntil;
   private long lowSince;
   private int prepared;
   private boolean preparing;
   private long respondedAt = -1L;
   private double respondsAt = 95.0;

   public CombatsBot() {
      super("Combats Bot", "Fights on its own with what you carry: Sword, NethPot or DiaSMP. Set a key under Keybind to turn it on and off", 11.0);
      this.addSettings(
         new Setting[]{
            this.kit, this.healAt, this.buffs, this.refill, this.refillDelay, this.webs, this.webDelay, this.leaveWebs, this.shield, this.pearls, this.totems, this.getAway, this.response, this.before
         }
      );
   }

   @Override
   public void onEnable() {
      this.job = Job.NONE;
      this.aim = null;
      this.water = null;
      this.blocking = false;
      this.potted = false;
      this.recovering = false;
      this.prepared = 0;
      this.preparing = false;
      this.healNext = this.buffNext = this.webNext = this.waterNext = this.shieldNext = this.pearlNext = this.refillNext = this.awayNext = this.awayUntil = this.totemNext = 0L;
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
         this.use(false);
      }

      this.awayUntil = 0L;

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

      if (Have.any(CombatsBot::heals)) {
         this.potted = true;
         return Kit.NethPot;
      }

      // The last potion is thrown, the fight is still the same one.
      if (this.potted && !Have.any(stack -> web(stack) || stack.method_31574(class_1802.field_8255))) {
         return Kit.NethPot;
      }

      return Have.any(stack -> web(stack) || stack.method_31574(class_1802.field_8255) || stack.method_31574(class_1802.field_8634)
            || totem(stack))
         ? Kit.DiaSMP
         // Without a potion to heal the ones for strength and speed still count.
         : Have.any(CombatsBot::strong) ? Kit.NethPot : Kit.Sword;
   }

   private static boolean strong(class_1799 stack) {
      return effect(stack, class_1294.field_5910) != null || effect(stack, class_1294.field_5904) != null;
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

   private static boolean totem(class_1799 stack) {
      return stack.method_31574(class_1802.field_8288);
   }

   private static boolean pearl(class_1799 stack) {
      return stack.method_31574(class_1802.field_8634);
   }

   private static boolean web(class_1799 stack) {
      return stack.method_31574(class_1802.field_8786);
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
      return this.kit() != Kit.NethPot || !Have.any(CombatsBot::heals);
   }

   @Override
   protected double eatsAt() {
      // Apples count for more where the hits are this strong.
      return this.kit() == Kit.Sword ? super.eatsAt() : super.eatsAt() * 1.235;
   }

   @Override
   protected boolean eatsMore() {
      return this.kit() != Kit.Sword;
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
      // On the run he looks where he runs.
      return this.aim != null ? this.aim : this.away() ? new float[]{this.awayYaw, 6.0F} : null;
   }

   @Override
   protected boolean backsOff(class_746 me, double distance) {
      // And not away from the water it wants back.
      return this.job == Job.DRINK || this.job == Job.WATER;
   }

   @Override
   protected String doing() {
      return this.job != Job.NONE ? this.job.words : this.away() ? "Getting away" : null;
   }

   @Override
   protected String because() {
      return this.job != Job.NONE ? this.job.why : "Heals where they are not";
   }

   // Away from them

   private boolean away() {
      return System.currentTimeMillis() < this.awayUntil;
   }

   private boolean canPearl(class_746 me, long now) {
      return this.pearls.getValue() && now >= this.pearlNext && !Mc.onCooldown(me, class_1802.field_8634) && this.hotbar(me, CombatsBot::pearl) >= 0;
   }

   /** Two more of their best hits end it. */
   private boolean low(class_746 me) {
      return healthOf(me) <= this.theirHit(me, true) * 2.0;
   }

   /** Something to do for which they have to be away, and that is worth the way. */
   private boolean wantsAway(class_746 me, long now) {
      if (this.finishes(me)) {
         return false;
      }

      if (this.kit() == Kit.NethPot) {
         return this.count(me, 0, 9, CombatsBot::heals) == 0 && this.count(me, 9, 36, CombatsBot::heals) > 0 && me.method_6032() < 14.0F;
      }

      return this.hungry(me, now) && (healthOf(me) <= LEAVES || this.low(me) || this.losing(now));
   }

   private void run(class_746 me, long now, long most) {
      this.awaySince = now;
      this.awayUntil = now + most;
      this.awayNext = now + most + 3500L;
      this.awayYaw = this.wayOut(me);
   }

   /** The direction away from them with room to run; straight back if it can be. */
   private float wayOut(class_746 me) {
      float back = rotationTo(Mc.pos(this.target()), Mc.pos(me))[0];

      for (float turn : new float[]{0.0F, 25.0F, -25.0F, 50.0F, -50.0F, 80.0F, -80.0F}) {
         class_243 chest = Mc.pos(me).method_1031(0.0, 1.1, 0.0);
         class_243 end = chest.method_1019(class_243.method_1030(0.0F, back + turn).method_1021(9.0));
         if (Look.between(chest, end, class_3959.class_242.field_1348).method_17783() == class_239.class_240.field_1333) {
            return back + turn;
         }
      }

      return back;
   }

   @Override
   protected Steer steer(class_746 me, double distance, long now) {
      if (this.job == Job.REFILL) {
         return new Steer(false, false, 0, false, false);
      }

      if (this.job == Job.THROW && this.runs) {
         boolean turned = Math.abs(class_3532.method_15393(this.awayYaw - me.method_36454())) < 90.0F;
         // No further than it takes.
         return new Steer(turned && distance < CLEAR + 0.3, !turned && distance < CLEAR, 0, false, turned);
      }

      if (this.away()) {
         boolean healed = me.method_6032() >= me.method_6063() - 5.0F && !this.wantsAway(me, now) && !this.hungry(me, now) && !this.isEating();
         boolean caught = now - this.awaySince > 900L && distance < 4.2 && this.job == Job.NONE || this.webbed(me);
         if (healed || caught) {
            this.awayUntil = 0L;
            return null;
         }

         float off = Math.abs(class_3532.method_15393(this.wayOut(me) - this.awayYaw));
         if (off > 20.0F) {
            this.awayYaw = this.wayOut(me);
         }

         boolean turned = Math.abs(class_3532.method_15393(this.awayYaw - me.method_36454())) < 60.0F;
         boolean far = distance > 16.0;
         return new Steer(turned && !far, false, 0, turned && !far && me.method_5624() && !me.method_6115() && this.job != Job.THROW, true);
      }

      if (this.pinned() && this.hungry(me, now) && distance < 5.0) {
         // They sit in the web: a few steps back, and there is time for an apple.
         return new Steer(false, true, 0, false, false);
      }

      return null;
   }

   // What to do next

   @Override
   protected boolean support(class_746 me, double distance, long now) {
      Kit kit = this.kit();
      if (kit != Kit.Sword && this.dying(me)) {
         this.recovering = true;
         this.recoverUntil = now + 6000L;
      } else if (now > this.recoverUntil) {
         this.recovering = false;
      }

      // The totem comes before the potion that is already in the hand.
      if (this.job != Job.NONE && !(this.job == Job.THROW && this.urgent(me))) {
         return this.work(me, distance, now);
      }

      if (kit == Kit.Sword) {
         return false;
      }

      float charge = me.method_7261(0.5F);
      if (this.wantsSwap(me, charge, now)) {
         this.totemNext = now + 700L;
         boolean back = totem(me.method_6079()) || !this.dying(me) && this.applesAside(me) && !SwordBot.apple(me.method_6079());
         return this.start(Job.TOTEM, !back ? CombatsBot::totem : this.applesAside(me) ? SwordBot::apple : stack -> stack.method_31574(class_1802.field_8255), 1) && this.work(me, distance, now);
      }

      if (kit == Kit.NethPot && this.needsPotion(me, charge, now)) {
         class_1799 potion = me.method_31548().method_5438(this.hotbar(me, CombatsBot::heals));
         float missing = me.method_6063() - me.method_6032();
         int each = healing(potion);
         return this.toss(me, CombatsBot::heals, this.recovering || missing > each * 1.35F ? 2 : 1, distance, now);
      }

      if (!this.prepares(me, now) && this.finishes(me)) {
         this.awayUntil = 0L;
         return this.pearled(me, distance, charge, now) || this.guard(me, distance, charge, now);
      }

      if ((this.recovering || this.prepares(me, now)) && this.applesLeft(me)) {
         return false;
      }

      if (this.pearled(me, distance, charge, now) || kit == Kit.DiaSMP && this.support(me, distance, charge, now)) {
         return true;
      }

      if (this.getAway.getValue() && !this.away() && now >= this.awayNext && this.wantsAway(me, now) && distance > 3.3
         && (this.webbed(this.target()) || now - this.lastHitAt() < 600L && awaySpeed(me, this.target()) > 0.12)) {
         this.run(me, now, 3500L);
      }

      if (this.buffs.getValue() && now >= this.buffNext && (distance > 6.0 || distance > 2.5 && charge < 0.35F)) {
         if (this.hotbar(me, stack -> splash(stack) && this.strengthens(me, stack)) >= 0) {
            // One at a time: until the first one works the second would be the same again, and wasted.
            this.buffNext = now + 600L + 2L * this.ping(me);
            return this.toss(me, stack -> splash(stack) && this.strengthens(me, stack), 1, distance, now);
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

   /** Whether the other hand should hold something else: a totem before the next hits could kill, the shield again when that is over. */
   private boolean wantsSwap(class_746 me, float charge, long now) {
      if (!this.totems.getValue() || now < this.totemNext || this.recovering && totem(me.method_6079())) {
         return false;
      }

      class_1799 other = me.method_6079();
      if (this.applesAside(me)) {
         // Apples in the other hand, a totem there only while the next hits could kill.
         boolean well = me.method_6032() > this.healAt.getValue() && !this.dying(me);
         return SwordBot.apple(other) ? this.dying(me) && this.hotbar(me, CombatsBot::totem) >= 0
            : this.dying(me) ? !totem(other) && this.hotbar(me, CombatsBot::totem) >= 0
            : well && (charge < 0.4F || me.method_5739(this.target()) > 5.0);
      }

      if (totem(other)) {
         return this.shield.getValue() && !this.low(me) && me.method_6032() > 13.0F && charge < 0.4F && this.hotbar(me, stack -> stack.method_31574(class_1802.field_8255)) >= 0;
      }

      return this.hotbar(me, CombatsBot::totem) >= 0 && (other.method_7960() || this.low(me) || this.dying(me));
   }

   /** NethPot, with golden apples in the other hand or ready to go there. */
   private boolean applesAside(class_746 me) {
      return this.kit() == Kit.NethPot && (SwordBot.apple(me.method_6079()) || this.hotbar(me, SwordBot::apple) >= 0);
   }

   @Override
   protected boolean snacks(class_746 me) {
      // Potions first: apples only on top of good health, or when there is nothing left to throw.
      return this.kit() == Kit.NethPot && SwordBot.apple(me.method_6079()) && (me.method_6032() > this.healAt.getValue() || this.hotbar(me, CombatsBot::heals) < 0);
   }

   private boolean applesLeft(class_746 me) {
      return SwordBot.apple(me.method_6079()) || this.hotbar(me, SwordBot::apple) >= 0;
   }

   @Override
   protected boolean recovers(class_746 me) {
      // Potions first: they work at once.
      return this.recovering && this.job == Job.NONE && !this.finishes(me) && (me.method_6032() > this.healAt.getValue() || this.hotbar(me, CombatsBot::heals) < 0);
   }

   @Override
   protected void ate() {
      this.recovering = false;
      if (this.preparing) {
         this.preparing = false;
         this.prepared++;
      }
   }

   @Override
   protected boolean prepares(class_746 me, long now) {
      if (now - this.lastBlowAt() < 10000L) {
         // In the middle of it; the next fight is a new one.
         this.prepared = 0;
         this.preparing = false;
         return false;
      }

      boolean full = me.method_7344().method_7586() >= 20 && me.method_7344().method_7589() >= 18.0F;
      this.preparing = this.job == Job.NONE && this.prepared < this.before.getValue() && !(full && (this.prepared >= 2 || me.method_6067() > 0.0F && this.prepared == 0))
         && this.kit() != Kit.Sword && !me.method_31549().field_7477 && this.applesLeft(me) && this.somebodyComes(me);
      return this.preparing;
   }

   /** Somebody he could fight is in sight, and far enough away to finish an apple. */
   private boolean somebodyComes(class_746 me) {
      boolean there = false;

      for (class_1657 player : this.mc.field_1687.method_18456()) {
         if (this.valid(me, player, 48.0) && me.method_6057(player)) {
            if (me.method_5739(player) < 7.0F) {
               return false;
            }

            there = true;
         }
      }

      return there;
   }

   @Override
   protected boolean urgent(class_746 me) {
      return this.totems.getValue() && this.kit() != Kit.Sword && this.dying(me) && !totem(me.method_6079()) && this.hotbar(me, CombatsBot::totem) >= 0;
   }

   private boolean dying(class_746 me) {
      return healthOf(me) <= Math.max(Math.min(6.0, this.healAt.getValue() / 2.0), this.theirHit(me, true) * 1.3);
   }

   /** The three planned pearls: away from them, onto them, and under himself. */
   private boolean pearled(class_746 me, double distance, float charge, long now) {
      if (!this.canPearl(me, now) || this.away()) {
         return false;
      }

      class_1657 them = this.target();
      boolean stuck = healthOf(me) > FALL && this.webbed(me) && this.hotbar(me, stack -> stack.method_31574(class_1802.field_8705)) < 0;
      if (stuck || this.getAway.getValue() && now >= this.awayNext && distance < 9.0 && healthOf(me) > FALL && this.wantsAway(me, now) && !this.webbed(them)) {
         this.pearlNext = now + 8000L;
         this.awayYaw = this.wayOut(me);
         return this.start(Job.ESCAPE, CombatsBot::pearl, 1) && this.work(me, distance, now);
      }

      // Whoever heals or refills far away cannot hit back when he lands there.
      if (distance > (this.defenceless() ? 7.0 : 18.0) && distance < 45.0 && me.method_6032() > 9.0F && awaySpeed(me, them) > -0.05) {
         this.pearlNext = now + 4000L;
         return this.start(Job.PEARL, CombatsBot::pearl, 1) && this.work(me, distance, now);
      }

      // The fall of a pearl hurts a little, and for half a second after it no hit throws him anywhere: that ends a combo.
      if (this.losing(now) && this.hitsInARow() >= 4 && charge < 0.5F && distance < 4.5 && healthOf(me) > 9.0F) {
         this.pearlNext = now + 12000L;
         return this.start(Job.UNDER, CombatsBot::pearl, 1) && this.work(me, distance, now);
      }

      return false;
   }

   /** So many of his hits it takes until they are down, crits and plain ones mixed. */
   private int hitsForThem(class_746 me) {
      double hit = (this.ourNextHit(me, false) + this.ourNextHit(me, true)) * 0.45;
      return (int)Math.ceil(this.theirHealth() / Math.max(0.1, hit));
   }

   /** So many of their best hits he still survives. */
   private int hitsForMe(class_746 me) {
      return (int)((healthOf(me) - 0.01) / Math.max(0.1, this.theirNextHit(me, true)));
   }

   @Override
   protected boolean finishes(class_746 me) {
      class_1657 them = this.target();
      if (them == null || !them.method_5805() || this.kit() == Kit.Sword) {
         return false;
      }

      int left = this.hitsForThem(me);
      int mine = this.hitsForMe(me);
      long now = System.currentTimeMillis();
      if (this.sinceTheirPop(now) < 4000L && mine >= 2) {
         // Their totem is gone and they have next to nothing: now is the time, not later.
         return true;
      }

      if (mine < 1 && (totem(them.method_6079()) || totem(them.method_6047()))) {
         // The hit would only cost them a totem, and theirs comes back.
         return false;
      }

      return left <= 1 ? mine >= 1 || this.swordIn(me) < this.theirSwordIn(now) : left == 2 ? mine >= 2 : left == 3 && mine >= 4;
   }

   @Override
   protected double needed() {
      if (this.kit() != Kit.NethPot) {
         return super.needed();
      }

      long hit = this.lastHitAt();
      if (hit != this.respondedAt) {
         this.respondedAt = hit;
         this.respondsAt = Human.chance(0.5) ? this.response.getMinValue() : this.response.getMaxValue();
      }

      // The setting is what the bar shows at the end of the tick, the game asks for its middle: half a tick of a sword, four percent.
      return this.respondsAt / 100.0 - 0.041;
   }

   @Override
   protected boolean hurries() {
      return this.job == Job.THROW || System.currentTimeMillis() < this.turnsUntil;
   }

   private boolean needsPotion(class_746 me, float charge, long now) {
      if (this.finishes(me)) {
         return false;
      }

      if (me.method_6032() > this.healAt.getValue()) {
         this.lowSince = now;
      }

      if (now < this.healNext || me.method_6032() > this.healAt.getValue() || this.hotbar(me, CombatsBot::heals) < 0) {
         return false;
      }

      if (me.method_6032() <= this.healAt.getValue() / 2.0) {
         return true;
      }

      // Well ahead in hits: on with it instead of a pause in which they heal.
      if (this.hitsForMe(me) >= this.hitsForThem(me) + 2) {
         return false;
      }

      // Another item in the hand empties the attack bar, so the best moment is right after a hit, but it is not waited for long. He goes away from them first, so the splash does not reach them.
      return charge < 0.75F || me.method_5739(this.target()) > 3.3 || now - this.lowSince > 150L;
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
      if (this.webs.getValue() && (now >= this.webNext || flee && now >= this.webNext - 2500L) && distance > 1.5 && distance < 4.3 && (flee || charge < 0.8F && !this.losing(now))
         && this.settled(me, them, now, 0.16)
         && Mc.pos(them).field_1351 - Mc.pos(me).field_1351 < 0.8 && !this.webbed(them) && !this.webbed(me)
         && this.hotbar(me, CombatsBot::web) >= 0) {
         return this.start(Job.WEB, CombatsBot::web, 1) && this.work(me, distance, now);
      }

      return false;
   }

   @Override
   protected boolean pots() {
      return this.kit() == Kit.NethPot;
   }

   @Override
   protected boolean steady(class_746 me, long now) {
      return this.pots() || this.kit() == Kit.DiaSMP && this.webs.getValue() && now >= this.webNext && this.hotbar(me, CombatsBot::web) >= 0;
   }

   /** Whether a web would still meet him: right after a hit he flies off, out of any block that was picked for him. */
   private boolean settled(class_746 me, class_1657 them, long now, double most) {
      return now - this.lastHitAt() > 200L + this.ping(me) && awaySpeed(me, them) < most;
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
      this.startedAt = System.currentTimeMillis();
      this.age = 0;
      this.clock = 0;
      return true;
   }

   /** Throws potions under himself. With them near he runs a few blocks first: the splash would do them just as much good. */
   private boolean toss(class_746 me, Predicate<class_1799> wanted, int many, double distance, long now) {
      this.runs = distance < CLEAR + 0.8;
      this.awayYaw = this.runs ? this.wayOut(me) : me.method_36454();
      this.runUntil = now + (this.dying(me) ? 450L : 700L);
      return this.start(Job.THROW, wanted, many) && this.work(me, distance, now);
   }

   /** Back to the sword. */
   private boolean done(class_746 me) {
      if (this.job == Job.THROW) {
         this.turnsUntil = System.currentTimeMillis() + 350L;
      }

      this.job = Job.NONE;
      this.aim = null;
      this.use(false);
      InventoryUtils.selectSword();
      return false;
   }

   /** Given up after so many ticks. By the clock: behind a slow picture many ticks come at once, and the crosshair has not moved in between. */
   private boolean late(int ticks, long now) {
      return now - this.startedAt > ticks * 50L;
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
            boolean clear = !this.runs || distance > CLEAR || now > this.runUntil;
            this.aim = new float[]{this.runs ? this.awayYaw : me.method_36454(), DOWN};
            if (clear && this.runs) {
               // He stays at it, should they come near again.
               this.runUntil = 0L;
            }

            if (this.late(this.runs ? 26 : 16, now) || this.hotbar(me, this.wanted) < 0) {
               this.healNext = now + 350L;
               return this.done(me);
            }

            if (ready && clear && this.clock == 0 && me.method_36455() > 70.0F && (!this.runs || Math.abs(class_3532.method_15393(this.awayYaw - me.method_36454())) < 60.0F)) {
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
            if (this.late(45, now) || !this.wanted.test(me.method_6047()) && this.age > 3 || distance < 6.0) {
               return this.done(me);
            }

            if (ready) {
               this.use(true);
            }
         }
         case WEB -> {
            class_1657 them = this.target();
            if (them == null || this.late(9, now) || this.webbed(them) || distance > 4.9) {
               this.webNext = now + (them != null && this.webbed(them) ? (long)(this.webDelay.getValue() * 1000.0) : 700L);
               return this.done(me);
            }

            // He is seen a few ticks late, so the web goes to where he will be, into the middle of that block. Thrown back by a hit he slows down on the way.
            double late = LATE + Math.min(4.0, this.ping(me) / 50.0);
            double slides = awaySpeed(me, them) > 0.05 ? (1.0 - Math.pow(0.8, late)) / 0.2 : late;
            class_243 feet = Mc.pos(them).method_1019(motion(them).method_18805(slides, 0.0, slides));
            class_2338 cell = class_2338.method_49637(feet.field_1352, Math.floor(feet.field_1351 + 0.05), feet.field_1350);
            this.aim = rotationTo(me.method_33571(), class_243.method_24953(cell).method_1031(0.0, -0.35, 0.0));
            if (ready && this.clock == 0 && this.settled(me, them, now, 0.25)
               && WebAssist.click(me, cell, me.method_33571(), me.method_33571().method_1019(this.sentLook().method_1021(me.method_55754()))) != null) {
               class_3965 spot = WebAssist.click(me, cell, me.method_33571(), Look.end(me.method_55754()));
               if (spot != null) {
                  Look.useOn(spot);
                  this.clock = 3;
               }
            }
         }
         case WATER -> {
            this.aim = new float[]{me.method_36454(), 90.0F};
            if (this.late(14, now)) {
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
            if (this.late(30, now) || this.age > 3 && this.mc.field_1687.method_8316(this.water).method_15769()) {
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
            if (line == null || this.late(24, now)) {
               this.pearlNext = now + 500L;
               return this.done(me);
            }

            this.aim = line;
            if (ready && Math.abs(class_3532.method_15393(line[0] - me.method_36454())) < 2.0F && Math.abs(line[1] - me.method_36455()) < 1.5F) {
               Look.useItem();
               return this.done(me);
            }
         }
         case ESCAPE -> {
            class_243 to = Mc.pos(me).method_1019(class_243.method_1030(0.0F, this.awayYaw).method_1021(26.0));
            float[] line = arc(me.method_33571(), to);
            if (line == null || this.late(36, now)) {
               this.pearlNext = now + 500L;
               return this.done(me);
            }

            this.aim = line;
            if (ready && Math.abs(class_3532.method_15393(line[0] - me.method_36454())) < 6.0F && Math.abs(line[1] - me.method_36455()) < 5.0F) {
               Look.useItem();
               this.run(me, now, 6000L);
               return this.done(me);
            }
         }
         case REFILL -> {
            if (this.opensAt(me)) {
               return true;
            }
         }
         case UNDER -> {
            this.aim = new float[]{me.method_36454(), 89.0F};
            if (this.late(14, now)) {
               return this.done(me);
            }

            if (ready && me.method_36455() > 80.0F) {
               Look.useItem();
               return this.done(me);
            }
         }
         case TOTEM -> {
            if (this.late(10, now) || this.wanted.test(me.method_6079())) {
               return this.done(me);
            }

            if (ready && this.clock == 0) {
               Press.key(this.mc.field_1690.field_1831);
               this.clock = 5;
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

      this.use(true);
      return false;
   }

   private void lower() {
      if (this.blocking) {
         this.blocking = false;
         this.use(false);
      }
   }

   // Between fights

   @Override
   protected void quiet(class_746 me, long now) {
      this.lower();
      this.potted = false;
      this.recovering = false;
      if (this.job == Job.REFILL) {
         this.opensAt(me);
         this.age++;
      } else if (this.job == Job.DRINK) {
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

      if (distance > 9.0 || this.away() && distance > 5.5) {
         return true;
      }

      // Strength or speed has run out and the next one still lies in the inventory.
      if (this.buffs.getValue() && distance > 4.5 && this.hotbar(me, stack -> this.strengthens(me, stack)) < 0 && this.find(me, stack -> this.strengthens(me, stack)) >= 0) {
         return true;
      }

      // In a fight only for what it cannot live without: the last potion is gone, or they have been thrown away.
      int ready = this.count(me, 0, 9, CombatsBot::heals);
      return this.kit() == Kit.NethPot && this.count(me, 9, 36, CombatsBot::heals) > 0 && (ready == 0 || ready <= 2 && distance > 4.5 && !this.losing(now));
   }

   private void open(class_746 me, long now) {
      this.start(Job.REFILL, stack -> false, 1);
      this.opensAt(me);
   }

   /** Comes to a stop first; whoever runs or flies into his inventory goes on gliding in there. */
   private boolean opensAt(class_746 me) {
      boolean still = me.method_24828() && Math.hypot(me.method_18798().field_1352, me.method_18798().field_1350) < 0.06;
      if (still || this.age > 12) {
         this.age = 0;
         this.clock = this.refillDelay.getValueInt() + 1;
         this.mc.method_1507(new class_490(me));
         return true;
      }

      return false;
   }

   /** The next item to move: the slot it lies in and where it goes. */
   private int[] move(class_746 me) {
      if (me.method_6079().method_7960()) {
         int totem = this.find(me, CombatsBot::totem);
         if (totem >= 0) {
            return new int[]{totem, OFF_HAND};
         }
      }

      int empty = this.hotbar(me, class_1799::method_7960);
      if (empty < 0) {
         return null;
      }

      if (this.totems.getValue() && this.hotbar(me, CombatsBot::totem) < 0) {
         int spare = this.find(me, CombatsBot::totem);
         if (spare >= 0) {
            return new int[]{spare, empty};
         }
      }

      if (this.count(me, 0, 9, stack -> Mc.isSword(stack.method_7909())) == 0) {
         int sword = this.find(me, stack -> Mc.isSword(stack.method_7909()));
         if (sword >= 0) {
            return new int[]{sword, empty};
         }
      }

      for (Predicate<class_1799> one : new Predicate[]{
         (Predicate<class_1799>)(stack -> this.strengthens(me, stack)),
         (Predicate<class_1799>)SwordBot::apple,
         (Predicate<class_1799>)(CombatsBot::web),
         (Predicate<class_1799>)(CombatsBot::pearl)
      }) {
         if (this.hotbar(me, one) < 0) {
            int from = this.find(me, one);
            if (from >= 0) {
               return new int[]{from, empty};
            }
         }
      }

      int potion = this.find(me, CombatsBot::heals);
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
      boolean pressed = them != null && them.method_5805() && me.method_5739(them) < 3.5 && (this.count(me, 0, 9, CombatsBot::heals) >= 2 || this.kit() != Kit.NethPot);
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
      NONE("", ""),
      THROW("Potting", "Away from them, at the ground"),
      DRINK("Drinking", "They are far away"),
      WEB("Webbing them", "Where they will be next"),
      WATER("Washes the web away", "Nobody fights in a web"),
      SCOOP("Takes the water back", "For the next web"),
      PEARL("Pearls onto them", "They must not heal"),
      ESCAPE("Pearls away", "To heal where they are not"),
      UNDER("Pearl under itself", "Ends their combo"),
      TOTEM("Changes the other hand", "The next hits could kill"),
      REFILL("Refilling", "Stands still, like anybody");

      private final String words;
      private final String why;

      Job(String words, String why) {
         this.words = words;
         this.why = why;
      }
   }
}
