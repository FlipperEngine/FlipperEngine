package dev.lvstrng.FrTlean.module.modules.sword;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import dev.lvstrng.FrTlean.module.modules.combat.TriggerBot;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.CritWalk;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3966;
import net.minecraft.class_746;

public final class SwordTriggerBot extends Module implements TickListener {
   /** A crit needs the attack bar above nine tenths. */
   private static final double CRIT_CHARGE = 0.91;
   private final MinMaxSetting hitRange = new MinMaxSetting(EncryptedString.of("Hit Range"), 0.0, 3.0, 0.05, 0.0, 3.0)
      .setDescription(EncryptedString.of("Only hits when they are this far (blocks from your eyes to their hitbox). 2.8-3 = the edge of reach. Closer: no hit"));
   private final NumberSetting bar = new NumberSetting(EncryptedString.of("Attack Bar"), 0.0, 1.0, 0.92, 0.01)
      .setDescription(EncryptedString.of("How full the attack bar has to be for a hit (1 = full)"));
   private final NumberSetting jitter = new NumberSetting(EncryptedString.of("Jitter"), 0.0, 0.3, 0.02, 0.01)
      .setDescription(EncryptedString.of("Waits for up to this much more of the bar, another bit for every hit"));
   private final BooleanSetting airCrits = new BooleanSetting(EncryptedString.of("Air Crits"), true)
      .setDescription(EncryptedString.of("In the air it holds the hit until you fall, so it is a crit. On the ground it hits normally"));
   private final BooleanSetting checkShield = new BooleanSetting(EncryptedString.of("Check Shield"), true)
      .setDescription(EncryptedString.of("Does not hit into a raised shield that faces you"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Weapon Only"), true)
      .setDescription(EncryptedString.of("Only with a sword or an axe in your hand. Off: with anything"));
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only while you hold left click"));
   private final BooleanSetting afterHit = new BooleanSetting(EncryptedString.of("After My Hit"), true)
      .setDescription(EncryptedString.of("On: it only goes on with the player you hit yourself, and rests once you sneak and hit him. Off: it hits everybody under your crosshair"));
   private int wait;
   /** What the jitter adds to the bar for the next hit. */
   private double extra;
   private final CritWalk critWalk = new CritWalk();
   private boolean struck;

   public SwordTriggerBot() {
      super(EncryptedString.of("TriggerBot"), EncryptedString.of("Hit a player yourself and it goes on with him at the right moment. Sneak and hit him: it rests until your next hit"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.hitRange, this.bar, this.jitter, this.airCrits, this.checkShield, this.onlyWeapon, this.onLeftClick, this.afterHit});
   }

   public static double reachTo(class_746 var0, class_1297 var1) {
      class_243 var2 = var0.method_33571();
      class_238 var3 = var1.method_5829();
      double var4 = Math.max(var3.field_1323, Math.min(var3.field_1320, var2.field_1352));
      double var6 = Math.max(var3.field_1322, Math.min(var3.field_1325, var2.field_1351));
      double var8 = Math.max(var3.field_1321, Math.min(var3.field_1324, var2.field_1350));
      double var10 = var4 - var2.field_1352;
      double var12 = var6 - var2.field_1351;
      double var14 = var8 - var2.field_1350;
      return Math.sqrt(var10 * var10 + var12 * var12 + var14 * var14);
   }

   @Override
   public void onEnable() {
      this.wait = 0;
      Fight.rest();
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.sprintAgain();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.sprintAgain();
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1761 == null || this.mc.field_1755 != null
         || Have.crystals() && FrTlean.INSTANCE.getModuleManager().getModule(TriggerBot.class).isEnabled()) {
         this.sprintAgain();
         return;
      }

      if (this.struck) {
         this.sprintAgain();
      }

      if (this.wait > 0) {
         this.wait--;
      } else if (me.method_6115()
         || this.onlyWeapon.getValue() && !Mc.isSword(me.method_6047().method_7909()) && !(me.method_6047().method_7909() instanceof class_1743)
         || this.onLeftClick.getValue() && !HitTap.physical(this.mc.field_1690.field_1886)
         || !this.strike(me)) {
         this.sprintAgain();
      }
   }

   /** @return whether it hits or is about to, so what it has prepared stays */
   private boolean strike(class_746 me) {
      // Where the crosshair is in this very tick, not where the last picture showed it.
      this.mc.field_1773.method_3190(1.0F);
      if (!(this.mc.field_1765 instanceof class_3966 hit) || !(hit.method_17782() instanceof class_1657 target) || !target.method_5805() || this.afterHit.getValue() && !Fight.goesOn(target)) {
         return false;
      }

      Friends friends = FrTlean.INSTANCE.getModuleManager().getModule(Friends.class);
      if (friends != null && friends.antiAttack.getValue() && FrTlean.INSTANCE.getFriendManager().isFriend(target)) {
         return false;
      }

      if (this.checkShield.getValue() && target.method_6039() && !WorldUtils.isShieldFacingAway(target)) {
         return false;
      }

      double reach = reachTo(me, target);
      // Somebody with an elytra is hit at any distance you can reach.
      if (reach > this.hitRange.getMaxValue() || reach < this.hitRange.getMinValue() && !target.method_6128()) {
         return false;
      }

      float charge = me.method_7261(0.5F);
      double needed = Math.min(1.0, this.bar.getValue() + this.extra);
      if (SwordAutoWTap.uppercuts()) {
         // The hit belongs to the way up.
         if (!me.method_24828() && me.method_18798().field_1351 < -0.1 && charge < needed) {
            return true;
         }
      } else if (this.airCrits.getValue() && CritWalk.canCrit(me)) {
         needed = Math.max(needed, CRIT_CHARGE);
         double speed = me.method_18798().field_1351;
         boolean falling = speed < 0.0 && me.field_6017 > 0.0F;
         boolean landing = falling && !this.mc.field_1687.method_8587(me, me.method_5829().method_989(0.0, speed * 2.0, 0.0));
         if (me.method_5624() && !landing) {
            // The server gives no crit to somebody who sprints, and it hears of the change one tick later.
            if (speed < 0.1 && charge + 2.0F / me.method_7279() >= needed) {
               this.critWalk.walk(me);
            }

            return true;
         }

         if (!falling) {
            return true;
         }
      } else if (this.airCrits.getValue() && me.method_24828() && this.mc.field_1690.field_1903.method_1434()) {
         // He is about to jump, and the fall after it is worth more.
         return true;
      }

      if (charge < needed) {
         return true;
      }

      Press.key(this.mc.field_1690.field_1886);
      this.struck = true;
      this.wait = 1;
      this.extra = Human.uniform(0.0, this.jitter.getValue());
      return true;
   }

   private void sprintAgain() {
      this.struck = false;
      this.critWalk.sprintAgain();
   }
}
