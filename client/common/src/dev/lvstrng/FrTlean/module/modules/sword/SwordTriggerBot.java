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
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_304;
import net.minecraft.class_3966;
import net.minecraft.class_746;

public final class SwordTriggerBot extends Module implements TickListener {
   /** A crit needs the attack bar above nine tenths. */
   private static final double CRIT_CHARGE = 0.91;
   private final NumberSetting cooldown = new NumberSetting(EncryptedString.of("Cooldown"), 0.0, 1.0, 0.92, 0.01)
      .setDescription(EncryptedString.of("The cooldown threshold: hits once the attack bar is at least this full (1 = full)"));
   private final BooleanSetting attackInAir = new BooleanSetting(EncryptedString.of("Attack In Air"), true)
      .setDescription(EncryptedString.of("Whether or not to attack a player who is in mid air"));
   private final BooleanSetting attackOnJump = new BooleanSetting(EncryptedString.of("Attack On Jump"), true)
      .setDescription(EncryptedString.of("Whether or not to attack when you are going upwards"));
   private final MinMaxSetting hitRange = new MinMaxSetting(EncryptedString.of("Hit Range"), 0.0, 3.0, 0.05, 0.0, 3.0)
      .setDescription(EncryptedString.of("Only hits when they are this far (blocks from your eyes to their hitbox). 2.8-3 = the edge of reach. Closer: no hit"));
   private final ModeSetting<SwordTriggerBot.Crits> crits = new ModeSetting<>(EncryptedString.of("Crits"), SwordTriggerBot.Crits.Smart, SwordTriggerBot.Crits.class)
      .setDescription(EncryptedString.of("Smart: you jump and it waits for the fall to hit a crit, on the ground it hits normally. Always: only crits. Off: hits whenever the sword is ready"));
   private final BooleanSetting elytra = new BooleanSetting(EncryptedString.of("Elytra Targets"), true)
      .setDescription(EncryptedString.of("Also hits players who fly with an elytra, at any distance you can reach"));
   private final BooleanSetting skipShields = new BooleanSetting(EncryptedString.of("Skip Shields"), true)
      .setDescription(EncryptedString.of("Does not hit into a raised shield"));
   private final BooleanSetting afterHit = new BooleanSetting(EncryptedString.of("After My Hit"), true)
      .setDescription(EncryptedString.of("On: it only goes on with the player you hit yourself, and rests once you sneak and hit him. Off: it hits everybody under your crosshair"));
   private int wait;
   private boolean walking;
   private boolean sticky;
   private boolean struck;

   public SwordTriggerBot() {
      super(EncryptedString.of("TriggerBot"), EncryptedString.of("Hit a player yourself and it goes on with him at the right moment. Sneak and hit him: it rests until your next hit"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.cooldown, this.attackInAir, this.attackOnJump, this.hitRange, this.crits, this.elytra, this.skipShields, this.afterHit});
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
      this.walking = false;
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
      } else if (me.method_6115() || !Mc.isSword(me.method_6047().method_7909()) || !this.strike(me)) {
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

      if (this.skipShields.getValue() && target.method_6039() && !WorldUtils.isShieldFacingAway(target)) {
         return false;
      }

      double reach = reachTo(me, target);
      if (target.method_6128()) {
         if (!this.elytra.getValue()) {
            return false;
         }
      } else if (reach < this.hitRange.getMinValue() || !target.method_24828() && !this.attackInAir.getValue()) {
         return false;
      }

      if (reach > this.hitRange.getMaxValue()) {
         return false;
      }

      float charge = me.method_7261(0.5F);
      double needed = this.cooldown.getValue();
      if (SwordAutoWTap.uppercuts()) {
         // The hit belongs to the way up.
         if (!me.method_24828() && me.method_18798().field_1351 < -0.1 && charge < needed) {
            return true;
         }
      } else if (!this.crits.isMode(Crits.Off) && canCrit(me)) {
         needed = Math.max(needed, CRIT_CHARGE);
         double speed = me.method_18798().field_1351;
         boolean falling = speed < 0.0 && me.field_6017 > 0.0F;
         boolean landing = falling && !this.mc.field_1687.method_8587(me, me.method_5829().method_989(0.0, speed * 2.0, 0.0));
         if (me.method_5624() && !landing) {
            // The server gives no crit to somebody who sprints, and it hears of the change one tick later.
            if (speed < 0.1 && charge + 2.0F / me.method_7279() >= needed) {
               this.walk(me);
            }

            return true;
         }

         if (!falling || me.method_5624() && this.crits.isMode(Crits.Always)) {
            return true;
         }
      } else if (this.crits.isMode(Crits.Always)) {
         return false;
      } else if (this.crits.isMode(Crits.Smart) && me.method_24828() && this.mc.field_1690.field_1903.method_1434()) {
         // He is about to jump, and the fall after it is worth more.
         return true;
      } else if (me.method_23318() > me.field_6036 && !this.attackOnJump.getValue()) {
         return false;
      }

      if (charge < needed) {
         return true;
      }

      Press.key(this.mc.field_1690.field_1886);
      this.struck = true;
      this.wait = 1;
      return true;
   }

   /** In the air in a way that ends in a fall. */
   private static boolean canCrit(class_746 me) {
      return !me.method_24828()
         && !me.method_6128()
         && !me.method_6101()
         && !me.method_5799()
         && !me.method_5771()
         && !me.method_5765()
         && !me.method_31549().field_7479
         && !me.method_6059(class_1294.field_5919)
         && !me.method_6059(class_1294.field_5906)
         && !me.method_6059(class_1294.field_5902);
   }

   /** Whether it keeps him from sprinting right now, for a crit. */
   public static boolean walks() {
      SwordTriggerBot module = FrTlean.INSTANCE.getModuleManager().getModule(SwordTriggerBot.class);
      return module.isEnabled() && module.walking;
   }

   private void walk(class_746 me) {
      this.walking = true;
      me.method_5728(false);
      class_304 key = this.mc.field_1690.field_1867;
      if (key.method_1434()) {
         key.method_23481(false);
         if (key.method_1434()) {
            // Sprint is set to toggle, there only another press lets go of it.
            key.method_23481(true);
            this.sticky = true;
         }
      }
   }

   private void sprintAgain() {
      this.struck = false;
      if (this.walking) {
         this.walking = false;
         class_304 key = this.mc.field_1690.field_1867;
         if (!this.sticky) {
            key.method_23481(HitTap.physical(key));
         } else if (!key.method_1434()) {
            key.method_23481(true);
         }

         this.sticky = false;
         if (this.mc.field_1724 != null && this.mc.field_1690.field_1894.method_1434() && !this.mc.field_1724.method_6115()) {
            this.mc.field_1724.method_5728(true);
         }
      }
   }

   public enum Crits {
      Smart,
      Always,
      Off;
   }
}
