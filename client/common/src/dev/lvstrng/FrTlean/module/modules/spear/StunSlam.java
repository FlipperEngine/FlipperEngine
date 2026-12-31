package dev.lvstrng.FrTlean.module.modules.spear;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Gear;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1893;
import net.minecraft.class_3966;
import net.minecraft.class_746;

/**
 * Falling onto a player: a raised shield is broken with the axe first, then the mace lands.
 *
 * <p>The blow of the axe is swallowed by the shield, so it does not protect him from the mace that follows. What the fall adds to the mace does not depend
 * on the attack bar, that is why it still hits hard right after the axe. He has to be under the crosshair; only Spear Aim helps with that.
 */
public final class StunSlam extends Module implements TickListener, HudListener {
   /** Ticks after a slam before the next one may begin. */
   private static final int REST = 10;
   /** Ticks the mace waits for him to come under the crosshair again. */
   private static final int PATIENCE = 6;
   private final NumberSetting minFall = new NumberSetting(EncryptedString.of("Min Fall"), 1.5, 20.0, 1.6, 0.1)
      .setDescription(EncryptedString.of("How many blocks you have to fall first. A mace smashes from 1.5 on, and harder the deeper you fall"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Mace Delay"), 0.0, 5.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between the axe and the mace. 0 = both at once, before he can raise anything again"));
   private final BooleanSetting breakShield = new BooleanSetting(EncryptedString.of("Break Shield"), true)
      .setDescription(EncryptedString.of("Uses the axe first when he holds his shield up"));
   private final BooleanSetting takeMace = new BooleanSetting(EncryptedString.of("Take Mace"), true)
      .setDescription(EncryptedString.of("Also when you hold something else: it takes the mace and goes back to your slot. Off: only with the mace in your hand"));
   private final BooleanSetting aim = new BooleanSetting(EncryptedString.of("Spear Aim"), false)
      .setDescription(EncryptedString.of("While you fall it helps your crosshair to the player you hit last. Only in the fall"));
   private final NumberSetting aimSpeed = new NumberSetting(EncryptedString.of("Aim Speed"), 1.0, 10.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("Spear Aim: how fast it drifts to him. It starts softly and slows down before it is there"));
   private final NumberSetting aimRange = new NumberSetting(EncryptedString.of("Aim Range"), 3.0, 40.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("Spear Aim: how far away he may be, in blocks"));
   private final NumberSetting aimFov = new NumberSetting(EncryptedString.of("Aim FOV"), 5.0, 180.0, 90.0, 1.0)
      .setDescription(EncryptedString.of("Spear Aim: only helps while he is this near to your crosshair, in degrees"));
   private final SpearAim spear = new SpearAim();
   private final SlotTrip trip = new SlotTrip();
   private boolean slam;
   private int clock;
   private int waited;
   private int rest;

   public StunSlam() {
      super(
         EncryptedString.of("Auto Stun Slam"),
         EncryptedString.of("Fall onto the player you look at: it smashes him with the mace, and breaks his shield with the axe first"),
         -1,
         Category.SPEAR_MACE
      );
      this.addSettings(new Setting[]{this.minFall, this.delay, this.breakShield, this.takeMace, this.aim, this.aimSpeed, this.aimRange, this.aimFov});
   }

   @Override
   public void onEnable() {
      this.stop();
      this.rest = 0;
      this.spear.fresh();
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      this.stop();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.stop();
      this.spear.rest();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      if (this.aim.getValue()) {
         this.spear.aim(event.delta, this.aimSpeed.getValueFloat(), this.aimRange.getValue(), this.aimFov.getValue());
      } else {
         this.spear.rest();
      }
   }

   private void stop() {
      this.trip.back();
      this.slam = false;
      this.waited = 0;
   }

   private static boolean isAxe(class_1799 stack) {
      return stack.method_7909() instanceof class_1743;
   }

   static boolean isMace(class_1799 stack) {
      return stack.method_31574(class_1802.field_49814);
   }

   /** The mace in the hand, otherwise the one with the most Density, which counts every block of the fall. */
   private static int mace(class_746 me) {
      if (isMace(me.method_6047())) {
         return SlotTrip.find(StunSlam::isMace);
      }

      int best = -1;
      int most = -1;

      for (int slot = 0; slot < 9; slot++) {
         class_1799 stack = me.method_31548().method_5438(slot);
         if (isMace(stack) && Gear.level(stack, class_1893.field_50157) > most) {
            most = Gear.level(stack, class_1893.field_50157);
            best = slot;
         }
      }

      return best;
   }

   private class_1657 target() {
      // Where the crosshair is in this very tick: falling fast, the last picture is a block too high.
      this.mc.field_1773.method_3190(1.0F);
      return this.mc.field_1765 instanceof class_3966 hit
            && hit.method_17782() instanceof class_1657 player
            && player.method_5805()
            && !FrTlean.INSTANCE.getFriendManager().isFriend(player)
         ? player
         : null;
   }

   private static boolean shielded(class_1657 player) {
      return (player.method_6039() || player.method_6115() && player.method_6030().method_31574(class_1802.field_8255)) && !WorldUtils.isShieldFacingAway(player);
   }

   private static void strike(class_1657 player) {
      MouseSimulation.mouseClick(0);
      WorldUtils.hitEntity(player, true);
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1687 == null || this.mc.field_1755 != null || !me.method_5805()) {
         this.stop();
         return;
      }

      if (this.trip.interrupted()) {
         this.stop();
      }

      if (this.rest > 0) {
         if (--this.rest == REST - 1) {
            // One tick after the blow, so the swing is seen with the mace.
            this.trip.back();
         }

         return;
      }

      if (this.clock > 0) {
         this.clock--;
      }

      if (!this.slam && (!falling(me) || me.field_6017 < this.minFall.getValue() || this.trip.blocked())) {
         return;
      }

      int mace = mace(me);
      if (mace < 0 || !this.slam && !this.takeMace.getValue() && !isMace(me.method_6047())) {
         this.stop();
         return;
      }

      class_1657 target = this.target();
      if (target == null) {
         if (this.slam && (++this.waited > PATIENCE || !falling(me))) {
            this.stop();
         }

         return;
      }

      if (!this.slam && shielded(target)) {
         int axe = SlotTrip.find(StunSlam::isAxe);
         if (!this.breakShield.getValue() || axe < 0) {
            return;
         }

         this.trip.to(axe);
         strike(target);
         this.slam = true;
         this.waited = 0;
         this.clock = this.delay.getValueInt();
      }

      if (this.slam && this.clock > 0) {
         return;
      }

      this.trip.to(mace);
      strike(target);
      this.slam = false;
      this.rest = REST;
   }

   static boolean falling(class_746 me) {
      return !me.method_24828()
         && !me.method_6128()
         && !me.method_5799()
         && !me.method_6101()
         && !me.method_5765()
         && !me.method_31549().field_7479
         && me.method_18798().field_1351 < 0.0;
   }
}
