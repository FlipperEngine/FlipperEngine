package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.RenderUtils;
import dev.lvstrng.FrTlean.utils.Utils;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.TickDelay;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3965;
import net.minecraft.class_239.class_240;

public final class SafeAnchor extends Module implements TickListener, ItemUseListener, GameRenderListener {
   private final NumberSetting range = new NumberSetting(EncryptedString.of("Range"), 0.0, 10.0, 6.0, 1.0)
      .setDescription(EncryptedString.of("Maximum distance to the anchor the module will work at"));
   private final NumberSetting chargeDelay = new NumberSetting(EncryptedString.of("Charge Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before the glowstone. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting explodeDelay = new NumberSetting(EncryptedString.of("Explode Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before the blow. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting explodeSlot = new NumberSetting(EncryptedString.of("Explode Slot"), 1.0, 9.0, 1.0, 1.0);
   private final BooleanSetting autoCharge = new BooleanSetting(EncryptedString.of("Auto Charge"), true)
      .setDescription(EncryptedString.of("Automatically charges placed anchors with glowstone"));
   private final BooleanSetting onlyCharge = new BooleanSetting(EncryptedString.of("Only Charge"), false)
      .setDescription(EncryptedString.of("Only charges the anchor and never explodes it"));
   private final BooleanSetting onlyOwn = new BooleanSetting(EncryptedString.of("Only Own"), true)
      .setDescription(EncryptedString.of("Only manages anchors that you placed yourself, otherwise it uses the anchor you're looking at"));
   private final BooleanSetting clickSimulation = new BooleanSetting(EncryptedString.of("Click Simulation"), false)
      .setDescription(EncryptedString.of("Makes the CPS hud think you're legit"));
   private final BooleanSetting blockOutline = new BooleanSetting(EncryptedString.of("Block Outline"), true)
      .setDescription(EncryptedString.of("Renders an outline around the anchor being managed"));
   private final NumberSetting outlineAlpha = new NumberSetting(EncryptedString.of("Outline Alpha"), 0.0, 255.0, 150.0, 1.0);
   private static final int RETRY_TICKS = 6;
   private final TickDelay chargeTicks = new TickDelay(() -> this.pace() + this.chargeDelay.getValue());
   private final TickDelay explodeTicks = new TickDelay(() -> this.pace() + this.explodeDelay.getValue());
   private class_2338 anchor;
   private class_2338 triggerPos;
   private boolean charged;
   private int chargeClock;
   private int explodeClock;

   public SafeAnchor() {
      super(
         EncryptedString.of("Safe Anchor"),
         EncryptedString.of("Charges your placed anchors with glowstone and only explodes them once you place a glowstone block on the ground as a trigger. It is always as fast as the Speed bar of Anchor Macro says. With Anchor Macro on as well, sneak while you place one to pick this; the explode slot is shared"),
         -1,
         Category.COMBAT
      );
      this.addSettings(
         new Setting[]{
            this.range,
            this.chargeDelay,
            this.explodeDelay,
            this.explodeSlot,
            this.autoCharge,
            this.onlyCharge,
            this.onlyOwn,
            this.clickSimulation,
            this.blockOutline,
            this.outlineAlpha
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.eventManager.add(GameRenderListener.class, this);
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      this.eventManager.remove(GameRenderListener.class, this);
      super.onDisable();
   }

   private void reset() {
      this.anchor = null;
      this.triggerPos = null;
      this.charged = false;
      this.chargeClock = 0;
      this.explodeClock = 0;
   }

   public int explodeSlot() {
      return this.explodeSlot.getValueInt();
   }

   /** Whether this module looks after the anchor. The other anchor module leaves those alone. */
   public boolean owns(class_2338 anchor) {
      return this.isEnabled() && anchor.equals(this.resolveTarget());
   }

   /** With both anchor modules on, sneaking picks this one. */
   private boolean isPicked() {
      return this.mc.field_1724.method_5715() || !macro().isEnabled();
   }

   private static AnchorMacro macro() {
      return FrTlean.INSTANCE.getModuleManager().getModule(AnchorMacro.class);
   }

   /** Both anchor modules move at one speed, the Speed bar of Anchor Macro, whether that one is on or not. */
   private double pace() {
      return macro().stepTicks();
   }

   private class_2338 resolveTarget() {
      if (this.onlyOwn.getValue()) {
         return this.anchor;
      } else {
         return this.isPicked()
               && this.mc.field_1765 instanceof class_3965 var1
               && var1.method_17783() == class_240.field_1332
               && BlockUtils.isBlock(var1.method_17777(), class_2246.field_23152)
            ? var1.method_17777()
            : null;
      }
   }

   // Sneaking makes the game put the glowstone on top of the anchor instead of into it.
   private void useAnchor(class_2338 anchor, class_243 center) {
      Mc.withoutSneaking(() -> WorldUtils.placeBlock(new class_3965(center, class_2350.field_11036, anchor, false), true));
   }

   private boolean isLookingAt(class_2338 var1) {
      return this.mc.field_1765 instanceof class_3965 var2 && var2.method_17783() == class_240.field_1332 && var2.method_17777().equals(var1);
   }

   @Override
   public void onTick() {
      if (this.mc.field_1755 == null && this.mc.field_1724 != null && this.mc.field_1687 != null && !SlotGuard.yields() && !DoubleAnchor.isBusy()
         && (!macro().isEnabled() || macro().mayAct())) {
         class_2338 var1 = this.resolveTarget();
         if (var1 == null) {
            this.reset();
         } else if (!BlockUtils.isBlock(var1, class_2246.field_23152)) {
            this.reset();
         } else {
            class_243 var2 = class_243.method_24953(var1);
            if (!(this.mc.field_1724.method_5707(var2) > (double)this.range.getValueInt() * this.range.getValueInt())) {
               if (BlockUtils.isAnchorCharged(var1) || macro().hasGlowstone(var1)) {
                  this.charged = true;
               }

               if (!this.charged) {
                  if (this.autoCharge.getValue()) {
                     if (!this.mc.field_1724.method_6047().method_31574(class_1802.field_8801)) {
                        if (this.chargeClock > 0) {
                           this.chargeClock--;
                        } else if (InventoryUtils.selectItemFromHotbar(class_1802.field_8801)) {
                           this.chargeClock = this.chargeTicks.next();
                        }
                     }

                     // Without a wait the slot and the click come in the same tick, as in Anchor Macro.
                     if (!this.mc.field_1724.method_6047().method_31574(class_1802.field_8801)) {
                        return;
                     }

                     if (this.chargeClock > 0) {
                        this.chargeClock--;
                     } else {
                        if (this.clickSimulation.getValue()) {
                           MouseSimulation.mouseClick(1);
                        }

                        this.useAnchor(var1, var2);
                        this.chargeClock = RETRY_TICKS + this.chargeTicks.next();
                     }
                  }
               } else if (!this.onlyCharge.getValue() && this.triggerPos != null) {
                  if (!BlockUtils.isBlock(this.triggerPos, class_2246.field_10171)) {
                     this.triggerPos = null;
                  } else if (this.isLookingAt(var1)) {
                     int var3 = this.explodeSlot.getValueInt() - 1;
                     if (Mc.slot(this.mc.field_1724.method_31548()) != var3) {
                        if (this.explodeClock > 0) {
                           this.explodeClock--;
                        } else {
                           InventoryUtils.setInvSlot(var3);
                           this.explodeClock = this.explodeTicks.next();
                        }
                     }

                     if (Mc.slot(this.mc.field_1724.method_31548()) != var3) {
                        return;
                     }

                     if (this.explodeClock > 0) {
                        this.explodeClock--;
                     } else {
                        if (this.clickSimulation.getValue()) {
                           MouseSimulation.mouseClick(1);
                        }

                        this.useAnchor(var1, var2);
                        this.reset();
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent var1) {
      if (this.mc.field_1724 != null
         && this.mc.field_1687 != null
         && this.mc.field_1765 instanceof class_3965 var2
         && var2.method_17783() == class_240.field_1332) {
         class_2338 var6 = var2.method_17777();
         class_2350 var4 = var2.method_17780();
         if (this.mc.field_1724.method_6047().method_31574(class_1802.field_23141)) {
            class_2338 var5 = this.mc.field_1687.method_8320(var6).method_45474() ? var6 : var6.method_10081(Mc.normal(var4));
            if (this.anchor != null && this.charged && !this.anchor.equals(var5)) {
               macro().takeOver(this.anchor);
            }

            this.anchor = this.isPicked() ? var5 : null;
            this.charged = false;
            this.triggerPos = null;
            this.chargeClock = 0;
            this.explodeClock = 0;
         }

         if (this.mc.field_1724.method_6047().method_31574(class_1802.field_8801) && !BlockUtils.isBlock(var6, class_2246.field_23152)) {
            this.triggerPos = this.mc.field_1687.method_8320(var6).method_45474() ? var6 : var6.method_10081(Mc.normal(var4));
         }
      }
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent var1) {
      if (this.blockOutline.getValue()) {
         class_2338 var2 = this.resolveTarget();
         if (var2 != null && BlockUtils.isBlock(var2, class_2246.field_23152)) {
            RenderUtils.renderBlockOutline(var1.matrices, var2, Utils.getMainColor(this.outlineAlpha.getValueInt(), 2));
         }
      }
   }
}
