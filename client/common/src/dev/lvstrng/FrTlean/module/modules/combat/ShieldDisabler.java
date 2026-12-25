package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_3966;

public final class ShieldDisabler extends Module implements TickListener {
   private final NumberSetting axeDelay = new NumberSetting(EncryptedString.of("Axe Delay"), 0.0, 1000.0, 250.0, 1.0)
      .setDescription(EncryptedString.of("Milliseconds between the player taking out his shield and your axe hit. 1000 = 1 second, 500 = half, 0 = instantly"));
   private class_1657 holder;
   private long holdSince;
   private long holdWait;
   private boolean hitWhileHolding;
   private boolean hitWhileBlocking;
   private class_1657 target;
   private int phase;
   private int clock;
   private int previousSlot = -1;
   private int slotChanges;

   public ShieldDisabler() {
      super(
         EncryptedString.of("Shield Macro"), EncryptedString.of("Axes a player as soon as he holds a shield, after the Axe Delay you set"), -1, Category.COMBAT
      );
      this.addSettings(new Setting[]{this.axeDelay});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.goBack();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.goBack();
   }

   private void reset() {
      this.holder = null;
      this.target = null;
      this.phase = 0;
      this.clock = 0;
      this.previousSlot = -1;
      this.hitWhileHolding = false;
      this.hitWhileBlocking = false;
   }

   private void goBack() {
      if (this.mc.field_1724 != null && this.previousSlot >= 0 && this.previousSlot <= 8 && this.slotChanges == SlotGuard.changes()) {
         InventoryUtils.setInvSlot(this.previousSlot);
      }

      this.previousSlot = -1;
      this.phase = 0;
      this.target = null;
   }

   private static boolean holdsShield(class_1657 var0) {
      return var0.method_6047().method_31574(class_1802.field_8255) || var0.method_6079().method_31574(class_1802.field_8255);
   }

   private void hit(class_1297 var1) {
      MouseSimulation.mouseClick(0);
      WorldUtils.hitEntity(var1, true);
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 != null && this.mc.field_1687 != null) {
         if (this.mc.field_1755 != null) {
            if (this.phase != 0) {
               this.goBack();
            }
         } else if (this.phase == 1) {
            if (this.target != null && this.target.method_5805() && this.mc.field_1765 instanceof class_3966 var7 && var7.method_17782() == this.target) {
               this.hit(this.target);
               this.markHit(this.target);
            }

            this.phase = 2;
            this.clock = 2 + Human.slipTicks(0.35);
         } else if (this.phase == 2) {
            if (--this.clock <= 0) {
               this.goBack();
            }
         } else {
            class_1657 var1 = this.mc.field_1765 instanceof class_3966 var3 && var3.method_17782() instanceof class_1657 var2 && var2 != this.mc.field_1724
               ? var2
               : null;
            if (var1 != null && holdsShield(var1)) {
               long var8 = System.currentTimeMillis();
               if (var1 != this.holder) {
                  this.holder = var1;
                  this.holdSince = var8;
                  this.holdWait = Human.spreadMs(this.axeDelay.getValue(), 0.12) + Human.reactionMs(20.0, 60.0);
                  this.hitWhileHolding = false;
                  this.hitWhileBlocking = false;
               }

               boolean var11 = var1.method_6039();
               if (var11 ? !this.hitWhileBlocking : !this.hitWhileHolding) {
                  if (var8 - this.holdSince >= this.holdWait && !this.mc.field_1724.method_6115()) {
                     int var5 = InventoryUtils.getAxeSlot();
                     if (var5 >= 0 && var5 <= 8) {
                        int var6 = Mc.slot(this.mc.field_1724.method_31548());
                        this.target = var1;
                        if (var6 == var5) {
                           this.hit(var1);
                           this.markHit(var1);
                           this.target = null;
                        } else {
                           this.previousSlot = var6;
                           this.slotChanges = SlotGuard.changes();
                           InventoryUtils.setInvSlot(var5);
                           this.phase = 1;
                        }
                     }
                  }
               }
            } else {
               if (var1 == null || var1 == this.holder) {
                  this.holder = null;
               }
            }
         }
      }
   }

   private void markHit(class_1657 var1) {
      if (var1.method_6039()) {
         this.hitWhileBlocking = true;
      }

      this.hitWhileHolding = true;
   }
}
