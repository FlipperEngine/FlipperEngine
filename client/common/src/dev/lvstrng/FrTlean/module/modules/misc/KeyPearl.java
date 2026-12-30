package dev.lvstrng.FrTlean.module.modules.misc;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.modules.spear.PearlCatch;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.TickDelay;
import java.util.Iterator;
import net.minecraft.class_1268;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3532;

public final class KeyPearl extends Module implements TickListener, HudListener {
   private final BooleanSetting pearlCatch = new BooleanSetting(EncryptedString.of("Pearl Catch"), false)
      .setDescription(EncryptedString.of("The key turns your head smoothly to the nearest player and throws the pearl at him"));
   private static final double FASTEST = 20.0;
   private static final double BEFORE = 10.0;
   private final NumberSetting speed = new NumberSetting(EncryptedString.of("Speed"), 1.0, FASTEST, BEFORE, 0.1)
      .setDescription(EncryptedString.of("20 = takes the pearl, throws it and goes back to your slot in one tick. 10 = a tick (50ms) between each. Pearl Catch turns faster too"));
   private final TickDelay pace = new TickDelay(() -> (FASTEST - this.speed.getValue()) / BEFORE);
   private int clock;
   private int step;
   private int ticks;
   private int oldSlot = -1;
   private int slotChanges;
   private class_1657 target;
   private float aimYaw;
   private float aimPitch;
   private boolean aiming;
   private long lastNanos;
   private int throwSlip;
   private float turnRate = 20.0F;
   private float haste = 1.0F;
   private float aimErrYaw;
   private float aimErrPitch;

   public KeyPearl() {
      super(
         EncryptedString.of("Key Pearl"),
         EncryptedString.of("Bind a key: pressing it moves to your pearl, throws it and moves back to your slot"),
         -1,
         Category.MISC
      );
      this.addSettings(new Setting[]{this.pearlCatch, this.speed});
   }

   @Override
   public void onEnable() {
      this.step = 0;
      this.clock = 0;
      this.ticks = 0;
      this.oldSlot = -1;
      this.target = null;
      this.aiming = false;
      this.lastNanos = 0L;
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      if (this.mc.field_1724 != null && this.oldSlot >= 0 && this.oldSlot <= 8 && this.slotChanges == SlotGuard.changes() && Mc.slot(this.mc.field_1724.method_31548()) != this.oldSlot) {
         InventoryUtils.setInvSlot(this.oldSlot);
      }

      this.oldSlot = -1;
      this.aiming = false;
      this.target = null;
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.finish();
   }

   private void finish() {
      if (this.mc.field_1724 != null && this.oldSlot >= 0 && this.oldSlot <= 8 && this.slotChanges == SlotGuard.changes() && Mc.slot(this.mc.field_1724.method_31548()) != this.oldSlot) {
         InventoryUtils.setInvSlot(this.oldSlot);
      }

      this.oldSlot = -1;
      this.setEnabled(false);
   }

   @Override
   public void onTick() {
      if (this.clock > 0) {
         this.clock--;
      }

      while (this.isEnabled() && this.clock == 0) {
         int before = this.step;
         this.act();
         if (this.step == before) {
            return;
         }

         this.clock = this.pace.next();
      }
   }

   private void act() {
      try {
         if (this.mc.field_1724 == null || this.mc.field_1687 == null || this.mc.field_1755 != null) {
            this.finish();
            return;
         }

         if (this.step == 0) {
            PearlCatch catcher = FrTlean.INSTANCE.getModuleManager().getModule(PearlCatch.class);
            if (catcher != null && catcher.isEnabled()) {
               if (this.hasWindCharge()) {
                  // Pearl Catch is set to launch here and it can: leave the key to it.
                  this.setEnabled(false);
                  return;
               }

               // Pearl Catch cannot launch without a wind charge: switch it off so this runs instead.
               catcher.setEnabled(false);
            }

            int var4 = this.findPearlSlot();
            if (var4 != -1 && !this.mc.field_1724.method_6115() && !Mc.onCooldown(this.mc.field_1724, class_1802.field_8634)) {
               if (this.pearlCatch.getValue()) {
                  this.target = this.nearestPlayer();
                  if (this.target == null) {
                     this.setEnabled(false);
                     return;
                  }

                  this.solve();
                  this.aiming = true;
               }

               this.oldSlot = Mc.slot(this.mc.field_1724.method_31548());
               this.slotChanges = SlotGuard.changes();
               if (this.oldSlot != var4) {
                  InventoryUtils.setInvSlot(var4);
               }

               this.step = 1;
               this.ticks = 0;
               this.throwSlip = this.speed.getValue() >= FASTEST ? 0 : Human.slipTicks(0.25);
               this.haste = (float)Math.max(1.0, (this.speed.getValue() - BEFORE) / (FASTEST - BEFORE) * 3.0);
               this.turnRate = (float)Human.gauss(19.0, 2.5, 14.0, 25.0) * this.haste;
               this.aimErrYaw = (float)Human.gauss(0.0, 0.25, -0.6, 0.6);
               this.aimErrPitch = (float)Human.gauss(0.0, 0.2, -0.5, 0.5);
               return;
            }

            this.setEnabled(false);
            return;
         }

         if (this.step == 1) {
            this.ticks++;
            if (this.mc.field_1724.method_6047().method_7909() != class_1802.field_8634) {
               this.finish();
               return;
            }

            if (this.pearlCatch.getValue()) {
               if (this.lastNanos == 0L || System.nanoTime() - this.lastNanos > 100000000L) {
                  this.turn(0.05F);
               }

               if (this.target == null || !this.target.method_5805() || this.ticks > 25) {
                  this.aiming = false;
                  this.finish();
                  return;
               }

               this.solve();
               float var1 = Math.abs(class_3532.method_15393(this.aimYaw - this.mc.field_1724.method_36454()));
               float var2 = Math.abs(this.aimPitch - this.mc.field_1724.method_36455());
               if (var1 > 3.0F || var2 > 2.5F) {
                  return;
               }
            }

            if (this.ticks <= this.throwSlip) {
               return;
            }

            MouseSimulation.mouseClick(1);
            this.mc.field_1761.method_2919(this.mc.field_1724, class_1268.field_5808);
            this.mc.field_1724.method_6104(class_1268.field_5808);
            this.aiming = false;
            this.step = 2;
            return;
         }

         this.finish();
      } catch (Throwable var3) {
         this.finish();
      }
   }

   @Override
   public void onRenderHud(HudListener.HudEvent var1) {
      long var2 = System.nanoTime();
      float var4 = this.lastNanos == 0L ? 0.016F : Math.min(0.05F, (float)(var2 - this.lastNanos) / 1.0E9F);
      this.lastNanos = var2;
      this.turn(var4);
   }

   private void turn(float var1) {
      if (this.aiming && this.mc.field_1724 != null && !(var1 <= 0.0F)) {
         float var2 = this.mc.field_1724.method_36454();
         float var3 = this.mc.field_1724.method_36455();
         float var4 = class_3532.method_15393(this.aimYaw - var2);
         float var5 = this.aimPitch - var3;
         float var6 = 1.0F - (float)Math.exp(-this.turnRate * var1);
         float var7 = 900.0F * this.haste * var1;
         float var8 = Math.max(-var7, Math.min(var7, var4 * var6));
         float var9 = Math.max(-var7, Math.min(var7, var5 * var6));
         if (Math.abs(var4) < 0.05F) {
            var8 = var4;
         }

         if (Math.abs(var5) < 0.05F) {
            var9 = var5;
         }

         this.mc.field_1724.method_36456(var2 + var8);
         this.mc.field_1724.method_36457(class_3532.method_15363(var3 + var9, -90.0F, 90.0F));
      }
   }

   private void solve() {
      class_243 var1 = this.mc.field_1724.method_33571();
      double var2 = var1.field_1352;
      double var4 = var1.field_1351 - 0.1;
      double var6 = var1.field_1350;
      class_243 var8 = this.target.method_18798();
      double var9 = this.target.method_23317();
      double var11 = this.target.method_23318();
      double var13 = this.target.method_23321();
      int var15 = 10;

      for (int var16 = 0; var16 < 3; var16++) {
         double var17 = var9 + var8.field_1352 * var15;
         double var19 = var13 + var8.field_1350 * var15;
         double var21 = var17 - var2;
         double var23 = var19 - var6;
         double var25 = Math.sqrt(var21 * var21 + var23 * var23);
         this.aimYaw = (float)(Math.toDegrees(Math.atan2(var23, var21)) - 90.0) + this.aimErrYaw;
         float var27 = (float)(-Math.toDegrees(Math.atan2(var11 - var4, var25)));
         double var28 = Double.MAX_VALUE;
         int var30 = var15;

         for (float var31 = -80.0F; var31 <= 80.0F; var31 += 0.25F) {
            double var32 = Math.toRadians(var31);
            double var34 = Math.cos(var32) * 1.5;
            double var36 = -Math.sin(var32) * 1.5;
            double var38 = 0.0;
            double var40 = var4;
            int var42 = 0;

            while (var38 < var25 && var42 < 120) {
               var38 += var34;
               var40 += var36;
               var34 *= 0.99;
               var36 = var36 * 0.99 - 0.03;
               var42++;
               if (var40 < var11 - 30.0) {
                  break;
               }
            }

            if (!(var38 < var25)) {
               double var43 = Math.abs(var40 - var11);
               if (var43 + var42 * 0.02 < var28) {
                  var28 = var43 + var42 * 0.02;
                  var27 = var31;
                  var30 = var42;
               }
            }
         }

         this.aimPitch = class_3532.method_15363(var27 + this.aimErrPitch, -89.0F, 89.0F);
         var15 = var30;
      }
   }

   private class_1657 nearestPlayer() {
      class_1657 var1 = null;
      double var2 = 4096.0;
      Iterator var4 = this.mc.field_1687.method_18456().iterator();

      while (true) {
         class_1657 var5;
         while (true) {
            if (!var4.hasNext()) {
               return var1;
            }

            var5 = (class_1657)var4.next();
            if (var5 != this.mc.field_1724 && var5.method_5805() && !var5.method_7325()) {
               try {
                  if (FrTlean.INSTANCE.getFriendManager().isFriend(var5)) {
                     continue;
                  }
               } catch (Throwable var8) {
               }
               break;
            }
         }

         double var6 = var5.method_5858(this.mc.field_1724);
         if (var6 < var2) {
            var2 = var6;
            var1 = var5;
         }
      }
   }

   private boolean hasWindCharge() {
      for (int var1 = 0; var1 < 9; var1++) {
         if (this.mc.field_1724.method_31548().method_5438(var1).method_31574(class_1802.field_49098)) {
            return true;
         }
      }

      return false;
   }

   private int findPearlSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         if (this.mc.field_1724.method_31548().method_5438(var1).method_7909() == class_1802.field_8634) {
            return var1;
         }
      }

      return -1;
   }
}
